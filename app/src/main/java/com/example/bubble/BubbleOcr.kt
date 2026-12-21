package com.example.bubble

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.view.Display
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** The screenshot stays in memory. Only the bundled language models are copied to disk. */
internal class BubbleOcr(private val service: AccessibilityService) {
    @RequiresApi(30)
    suspend fun read(windowId: Int, area: Rect, windowBounds: Rect, displayBounds: Rect): String? {
        val windowCapture = Build.VERSION.SDK_INT >= 34
        val bounds = if (windowCapture) windowBounds else displayBounds
        val crop = Rect(area).apply { offset(-bounds.left, -bounds.top) }
        val pixels = suspendCancellableCoroutine<Bitmap?> { continuation ->
            val callback = object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                    val buffer = screenshot.hardwareBuffer
                    try {
                        if (!continuation.isActive) return
                        val result = runCatching {
                            // Do not guess coordinates if the screenshot and accessibility frames disagree.
                            if (buffer.width != bounds.width() || buffer.height != bounds.height() ||
                                !Rect(0, 0, buffer.width, buffer.height).contains(crop)
                            ) return@runCatching null
                            val full = Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace) ?: return@runCatching null
                            try {
                                val region = Bitmap.createBitmap(full, crop.left, crop.top, crop.width(), crop.height())
                                try {
                                    region.copy(Bitmap.Config.ARGB_8888, false)
                                } finally {
                                    if (region !== full) region.recycle()
                                }
                            } finally {
                                full.recycle()
                            }
                        }.getOrNull()
                        continuation.resume(result) { _, bitmap, _ -> bitmap?.recycle() }
                    } finally {
                        buffer.close()
                    }
                }

                override fun onFailure(errorCode: Int) {
                    // A secure-window rejection is terminal: never switch to a display image.
                    if (continuation.isActive) continuation.resume(null)
                }
            }
            try {
                val executor = ContextCompat.getMainExecutor(service)
                if (Build.VERSION.SDK_INT >= 34) service.takeScreenshotOfWindow(windowId, executor, callback)
                else service.takeScreenshot(Display.DEFAULT_DISPLAY, executor, callback)
            } catch (_: Exception) {
                if (continuation.isActive) continuation.resume(null)
            }
        } ?: return null
        return try {
            withContext(Dispatchers.Default) { recognizeBubbleBitmap(service.applicationContext, pixels) }
        } finally {
            pixels.recycle()
        }
    }
}

private val modelLock = Any()

private fun recognizeBubbleBitmap(context: Context, bitmap: Bitmap): String? {
    val directory = File(context.noBackupFilesDir, "bubble-ocr-4.1.0")
    synchronized(modelLock) {
        val models = File(directory, "tessdata")
        if (!models.isDirectory && !models.mkdirs()) return null
        for (name in listOf("ara.traineddata", "eng.traineddata")) {
            val target = File(models, name)
            if (!target.isFile) {
                val temp = File.createTempFile("model-", ".tmp", models)
                try {
                    context.assets.open("bubble-ocr/tessdata/$name").use { model ->
                        temp.outputStream().use { model.copyTo(it) }
                    }
                    if (!temp.renameTo(target)) return null
                } finally {
                    temp.delete()
                }
            }
        }
    }
    val ocr = TessBaseAPI()
    return try {
        if (!ocr.init(directory.absolutePath, "ara+eng")) return null
        ocr.setPageSegMode(TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT)
        ocr.setImage(bitmap)
        ocr.getUTF8Text()?.trim()?.takeIf(String::isNotBlank)?.take(MAX_BUBBLE_TEXT)
    } finally {
        ocr.recycle()
    }
}
