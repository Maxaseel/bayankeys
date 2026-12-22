package com.example.ocr

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.graphics.Rect
import androidx.annotation.RequiresApi
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine

/** Window-relative, no output when the snapshot does not match the selected window. */
internal fun ocrBitmapCrop(area: Rect, window: Rect, width: Int, height: Int): Rect? {
    if (area.isEmpty || window.isEmpty || !window.contains(area) || width <= 0 || height <= 0 ||
        abs(width.toLong() * window.height() - height.toLong() * window.width()) >
        maxOf(width, height).toLong() * 2) return null
    fun x(value: Int) = ((value - window.left).toLong() * width / window.width()).toInt()
    fun y(value: Int) = ((value - window.top).toLong() * height / window.height()).toInt()
    return Rect(x(area.left), y(area.top), x(area.right), y(area.bottom)).takeUnless(Rect::isEmpty)
}

@RequiresApi(34)
internal suspend fun AccessibilityService.captureOcrArea(windowId: Int, window: Rect, area: Rect): Bitmap? =
    suspendCancellableCoroutine { continuation ->
        val callback = object : AccessibilityService.TakeScreenshotCallback {
            override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                val bitmap = screenshot.hardwareBuffer.use { buffer ->
                    if (!continuation.isActive) return
                    val bounds = ocrBitmapCrop(area, window, buffer.width, buffer.height)
                    if (bounds == null) null else runCatching {
                        val hardware = Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
                            ?: return@runCatching null
                        try {
                            val software = hardware.copy(Bitmap.Config.ARGB_8888, false)
                                ?: return@runCatching null
                            try {
                                Bitmap.createBitmap(software, bounds.left, bounds.top, bounds.width(), bounds.height())
                                    .also { if (it !== software) software.recycle() }
                            } catch (failure: RuntimeException) {
                                software.recycle()
                                throw failure
                            }
                        } finally {
                            hardware.recycle()
                        }
                    }.getOrNull()
                }
                continuation.resume(bitmap) { _, lostBitmap, _ -> lostBitmap?.recycle() }
            }

            override fun onFailure(errorCode: Int) {
                // Includes secure windows and missing permission. Do not try another capture path.
                continuation.resume(null) { _, _, _ -> }
            }
        }
        try {
            takeScreenshotOfWindow(windowId, Dispatchers.Default.asExecutor(), callback)
        } catch (_: RuntimeException) {
            continuation.resume(null) { _, _, _ -> }
        }
    }

internal fun recognizeOcrArea(bitmap: Bitmap, modelRoot: File, model: OcrModel): String? {
    try {
        val api = TessBaseAPI()
        try {
            if (!api.init(modelRoot.absolutePath, model.language.code, TessBaseAPI.OEM_LSTM_ONLY)) return null
            api.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
            api.setImage(bitmap)
            return api.utF8Text?.trim()?.takeIf { it.any(Char::isLetterOrDigit) }
        } finally {
            api.recycle()
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: LinkageError) {
        return null
    } catch (_: RuntimeException) {
        return null
    }
}
