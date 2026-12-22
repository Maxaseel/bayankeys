package com.example.ocr

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.IBinder
import android.os.ParcelFileDescriptor
import com.example.ocripc.IOcrEngine
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val ENGINE_PACKAGE = "com.aistudio.bayankeys.kxmpzq.ocr"
private const val ENGINE_SERVICE = "com.example.ocrengine.OcrEngineService"
internal const val ENGINE_DOWNLOAD_URL = "https://github.com/Maxaseel/bayankeys/releases/latest/download/bayan-ocr-engine.apk"

internal fun Context.hasTrustedOcrEngine(): Boolean =
    packageManager.checkSignatures(packageName, ENGINE_PACKAGE) == PackageManager.SIGNATURE_MATCH

internal suspend fun recognizeOcrArea(context: Context, image: Bitmap, modelRoot: File, model: OcrModel): String? =
    withContext(Dispatchers.IO) {
        if (!context.hasTrustedOcrEngine()) return@withContext null
        val modelFile = File(modelRoot, "tessdata/${model.language.code}.traineddata")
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
                        val result = ParcelFileDescriptor.open(modelFile, ParcelFileDescriptor.MODE_READ_ONLY).use { modelFd ->
                            remote.recognize(pipe[0], modelFd, model.language.code)
                        }
                        pipe[0].close()
                        writer.await()
                        result?.trim()?.takeIf { it.any(Char::isLetterOrDigit) }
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
