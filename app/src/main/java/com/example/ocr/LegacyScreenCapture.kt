package com.example.ocr

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** Consent tokens and projection sessions remain in this process and are never persisted. */
internal object LegacyCaptureRequests {
    private val ids = AtomicLong()
    private var pending: Pair<Long, CompletableDeferred<LegacyCaptureService?>>? = null

    @Synchronized fun create(): Pair<Long, CompletableDeferred<LegacyCaptureService?>> {
        pending?.second?.complete(null)
        return (ids.incrementAndGet() to CompletableDeferred<LegacyCaptureService?>()).also { pending = it }
    }

    @Synchronized fun isPending(id: Long) = pending?.first == id && pending?.second?.isActive == true

    @Synchronized fun complete(id: Long, service: LegacyCaptureService?) {
        val request = pending
        if (request?.first == id) {
            pending = null
            if (!request.second.complete(service)) service?.stopSelf()
        } else service?.stopSelf()
    }

    @Synchronized fun cancel(id: Long) {
        if (pending?.first == id) {
            pending?.second?.complete(null)
            pending = null
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun requestLegacyCapture(context: Context): LegacyCaptureService? {
    val (id, result) = LegacyCaptureRequests.create()
    var delivered = false
    try {
        val intent = Intent(context, LegacyCapturePermissionActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(LegacyCapturePermissionActivity.REQUEST_ID, id)
        try {
            context.startActivity(intent)
        } catch (_: RuntimeException) {
            LegacyCaptureRequests.cancel(id)
            return null
        }
        return withTimeoutOrNull(120_000) { result.await() }.also { delivered = it != null }
    } finally {
        if (!delivered && result.isCompleted && !result.isCancelled) {
            runCatching { result.getCompleted()?.stopSelf() }
        }
        LegacyCaptureRequests.cancel(id)
    }
}

/** Requests one system grant only after the user drops the lens. */
class LegacyCapturePermissionActivity : Activity() {
    private var requestId = 0L
    private var handled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestId = intent.getLongExtra(REQUEST_ID, 0)
        if (Build.VERSION.SDK_INT >= 34 || !LegacyCaptureRequests.isPending(requestId)) {
            finish()
            return
        }
        if (savedInstanceState == null) {
            try {
                startActivityForResult(getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent(), 1)
            } catch (_: RuntimeException) {
                LegacyCaptureRequests.cancel(requestId)
                finish()
            }
        }
    }

    @Deprecated("Required on Android 7")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        handled = true
        if (requestCode == 1 && resultCode == RESULT_OK && data != null &&
            LegacyCaptureRequests.isPending(requestId) && Build.VERSION.SDK_INT < 34) {
            val service = Intent(this, LegacyCaptureService::class.java)
                .putExtra(REQUEST_ID, requestId)
                .putExtra(RESULT_CODE, resultCode)
                .putExtra(RESULT_DATA, data)
            try {
                ContextCompat.startForegroundService(this, service)
            } catch (_: RuntimeException) {
                LegacyCaptureRequests.cancel(requestId)
            }
        } else LegacyCaptureRequests.cancel(requestId)
        finish()
    }

    override fun onDestroy() {
        if (isFinishing && !handled) LegacyCaptureRequests.cancel(requestId)
        super.onDestroy()
    }

    companion object {
        internal const val REQUEST_ID = "request_id"
        internal const val RESULT_CODE = "result_code"
        internal const val RESULT_DATA = "result_data"
    }
}

/** Foreground only between consent and the first captured frame. */
class LegacyCaptureService : Service() {
    private var projection: MediaProjection? = null
    private val callback = object : MediaProjection.Callback() {
        override fun onStop() { projection = null; stopSelf() }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @Suppress("DEPRECATION")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getLongExtra(LegacyCapturePermissionActivity.REQUEST_ID, 0) ?: 0
        if (Build.VERSION.SDK_INT >= 34 || !LegacyCaptureRequests.isPending(id)) {
            stopSelfResult(startId)
            return START_NOT_STICKY
        }
        try {
            ServiceCompat.startForeground(this, 114, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            val data = intent?.getParcelableExtra<Intent>(LegacyCapturePermissionActivity.RESULT_DATA)
                ?: throw IllegalStateException("Missing capture consent")
            val result = intent.getIntExtra(LegacyCapturePermissionActivity.RESULT_CODE, Activity.RESULT_CANCELED)
            val current = getSystemService(MediaProjectionManager::class.java).getMediaProjection(result, data)
                ?: throw IllegalStateException("Capture consent unavailable")
            current.registerCallback(callback, Handler(mainLooper))
            projection = current
            LegacyCaptureRequests.complete(id, this)
        } catch (_: RuntimeException) {
            LegacyCaptureRequests.cancel(id)
            stopSelfResult(startId)
        }
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    suspend fun capture(area: Rect): Bitmap? {
        val active = projection ?: return null
        val metrics = DisplayMetrics()
        getSystemService(WindowManager::class.java).defaultDisplay.getRealMetrics(metrics)
        if (metrics.widthPixels <= 0 || metrics.heightPixels <= 0 ||
            !Rect(0, 0, metrics.widthPixels, metrics.heightPixels).contains(area)) return null
        val thread = HandlerThread("bayan-single-capture").apply { start() }
        val reader = ImageReader.newInstance(metrics.widthPixels, metrics.heightPixels, PixelFormat.RGBA_8888, 2)
        var display: VirtualDisplay? = null
        return try {
            withTimeoutOrNull(8_000) {
                suspendCancellableCoroutine { continuation ->
                    val deliveredFrame = AtomicBoolean()
                    reader.setOnImageAvailableListener({ source ->
                        val image = runCatching { source.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                        if (!deliveredFrame.compareAndSet(false, true)) {
                            image.close()
                            return@setOnImageAvailableListener
                        }
                        val cropped = image.use { frame ->
                            runCatching {
                                val plane = frame.planes.single()
                                require(plane.pixelStride == 4 && plane.rowStride % 4 == 0)
                                val paddedWidth = plane.rowStride / 4
                                require(paddedWidth >= frame.width && frame.width == metrics.widthPixels &&
                                    frame.height == metrics.heightPixels)
                                val full = Bitmap.createBitmap(paddedWidth, frame.height, Bitmap.Config.ARGB_8888)
                                try {
                                    full.copyPixelsFromBuffer(plane.buffer)
                                    Bitmap.createBitmap(full, area.left, area.top, area.width(), area.height())
                                        .also { if (it !== full) full.recycle() }
                                } catch (error: RuntimeException) {
                                    full.recycle()
                                    throw error
                                }
                            }.getOrNull()
                        }
                        if (continuation.isActive) continuation.resume(cropped) { _, lost, _ -> lost?.recycle() }
                        else cropped?.recycle()
                    }, Handler(thread.looper))
                    try {
                        display = active.createVirtualDisplay("BayanKeys single capture",
                            metrics.widthPixels, metrics.heightPixels, metrics.densityDpi,
                            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.surface, null, null)
                        if (display == null && continuation.isActive) continuation.resume(null) { _, _, _ -> }
                    } catch (_: RuntimeException) {
                        if (continuation.isActive) continuation.resume(null) { _, _, _ -> }
                    }
                }
            }
        } finally {
            reader.setOnImageAvailableListener(null, null)
            display?.release()
            reader.close()
            thread.quitSafely()
            stopSelf()
        }
    }

    override fun onDestroy() {
        projection?.let {
            runCatching { it.unregisterCallback(callback) }
            runCatching { it.stop() }
        }
        projection = null
        super.onDestroy()
    }

    private fun notification(): Notification {
        val channel = "bayan_screen_capture"
        val arabic = resources.configuration.locales[0].language == "ar"
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(channel, if (arabic) "التقاط العدسة" else "Lens capture", NotificationManager.IMPORTANCE_LOW)
            )
        }
        return NotificationCompat.Builder(this, channel)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle(if (arabic) "تلتقط العدسة صورة واحدة" else "Lens is capturing one image")
            .setOngoing(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build()
    }
}
