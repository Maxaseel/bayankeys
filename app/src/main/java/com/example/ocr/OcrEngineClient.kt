package com.example.ocr

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Rect
import android.graphics.Bitmap
import android.os.IBinder
import android.os.ParcelFileDescriptor
import com.example.ocripc.IOcrEngine
import com.example.bubble.AccessibleText
import com.example.bubble.opticalLine
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val ENGINE_PACKAGE = "com.aistudio.bayankeys.kxmpzq.ocr"
private const val ENGINE_SERVICE = "com.example.ocrengine.OcrEngineService"
internal const val ENGINE_DOWNLOAD_URL = "https://t.me/bayankeys/19"

internal fun Context.hasTrustedOcrEngine(): Boolean =
    packageManager.checkSignatures(packageName, ENGINE_PACKAGE) == PackageManager.SIGNATURE_MATCH

@Suppress("DEPRECATION")
internal fun Context.supportsOcrLines(): Boolean = runCatching {
    packageManager.getPackageInfo(ENGINE_PACKAGE, 0).versionCode >= 2
}.getOrDefault(false)

internal suspend fun recognizeOcrArea(context: Context, image: Bitmap, area: Rect,
    models: List<Pair<OcrModel, File>>): List<AccessibleText>? =
    withContext(Dispatchers.IO) {
        if (!context.hasTrustedOcrEngine()) return@withContext null
        fun openModel(entry: Pair<OcrModel, File>) =
            ParcelFileDescriptor.open(File(entry.second, "tessdata/${entry.first.language.code}.traineddata"),
                ParcelFileDescriptor.MODE_READ_ONLY)
        val primary = models.first()
        val secondary = models.getOrNull(1)
        val supportsLines = context.supportsOcrLines()
        try {
            val connection = EngineConnection(context)
            val remote = withTimeoutOrNull(10_000) { connection.connect() } ?: return@withContext null
            try {
                coroutineScope {
                    val pipe = ParcelFileDescriptor.createPipe()
                    try {
                        val writer = async(Dispatchers.IO) {
                            try {
                                ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use {
                                    image.compress(Bitmap.CompressFormat.PNG, 100, it)
                                }
                            } catch (_: java.io.IOException) {
                                false
                            }
                        }
                        val result = openModel(primary).use { modelFd ->
                            if (supportsLines) {
                                secondary?.let(::openModel).use { secondFd ->
                                    remote.recognizeLines(pipe[0], modelFd, primary.first.language.code,
                                        secondFd, secondary?.first?.language?.code)
                                }?.mapNotNull { line ->
                                    val bounds = line.getIntArray("bounds")?.takeIf { it.size == 4 } ?: return@mapNotNull null
                                    opticalLine(line.getString("text").orEmpty(),
                                        Rect(bounds[0], bounds[1], bounds[2], bounds[3]), image.width, image.height, area)
                                }
                            } else {
                                remote.recognize(pipe[0], modelFd, primary.first.language.code)
                                    ?.trim()?.takeIf { it.any(Char::isLetterOrDigit) }
                                    ?.let { listOf(AccessibleText(it, area)) }
                            }
                        }
                        pipe[0].close()
                        writer.await()
                        result
                    } finally {
                        runCatching { pipe[0].close() }
                        runCatching { pipe[1].close() }
                    }
                }
            } finally {
                connection.close()
            }
        } catch (_: SecurityException) {
            null
        } catch (_: android.os.RemoteException) {
            null
        } catch (_: java.io.IOException) {
            null
        }
    }

private class EngineConnection(private val context: Context) {
    private var bound = false
    private val lock = Any()
    private fun unbind() = synchronized(lock) {
        if (bound) {
            bound = false
            context.unbindService(connection)
        }
    }
    private lateinit var connection: ServiceConnection

    suspend fun connect(): IOcrEngine? = suspendCancellableCoroutine { continuation ->
        connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                if (service == null) {
                    unbind()
                    if (continuation.isActive) continuation.resume(null) { _, _, _ -> }
                } else if (continuation.isActive) {
                    continuation.resume(IOcrEngine.Stub.asInterface(service)) { _, _, _ -> unbind() }
                }
            }
            override fun onServiceDisconnected(name: ComponentName?) = Unit
            override fun onBindingDied(name: ComponentName?) {
                unbind()
                if (continuation.isActive) continuation.resume(null) { _, _, _ -> }
            }
            override fun onNullBinding(name: ComponentName?) {
                unbind()
                if (continuation.isActive) continuation.resume(null) { _, _, _ -> }
            }
        }
        val intent = Intent().setComponent(ComponentName(ENGINE_PACKAGE, ENGINE_SERVICE))
        synchronized(lock) {
            bound = try { context.bindService(intent, connection, Context.BIND_AUTO_CREATE) }
                catch (_: SecurityException) { false }
        }
        if (!bound && continuation.isActive) continuation.resume(null) { _, _, _ -> }
        continuation.invokeOnCancellation { unbind() }
    }

    fun close() = unbind()
}
