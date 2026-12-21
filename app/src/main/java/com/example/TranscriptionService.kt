package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TranscriptionService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val center get() = (application as BayanApplication).transcriptionCenter
    private val isAr get() = resources.configuration.locales[0].language == "ar"
    private var observation: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == CANCEL) center.cancelBatch()
        try {
            ServiceCompat.startForeground(this, ACTIVE, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } catch (_: RuntimeException) {
            stopSelfResult(startId)
            return START_NOT_STICKY
        }
        val sequence = intent?.getLongExtra(SEQUENCE, center.uiState.value.completedBatchSequence)
            ?: center.uiState.value.completedBatchSequence
        observation?.cancel()
        observation = scope.launch {
            val final = center.uiState.first { !it.isTranscribing }
            if (final.completedBatchSequence > sequence && (Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(this@TranscriptionService, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
            ) {
                val successful = final.completedTranscriptCount
                val total = final.completedFileCount
                val summary = if (isAr) "نجح تفريغ $successful من $total ملفات" else "$successful of $total files transcribed"
                val note = builder(DONE_CHANNEL).setContentTitle(if (isAr) "انتهى التفريغ الصوتي" else "Transcription finished")
                    .setContentText(summary).setAutoCancel(true).build()
                getSystemService(NotificationManager::class.java).notify(DONE, note)
            }
            stopSelfResult(startId)
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        center.cancelBatch()
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun notification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(
                WORK_CHANNEL, if (isAr) "التفريغ الجاري" else "Transcription progress", NotificationManager.IMPORTANCE_LOW
            ))
            manager.createNotificationChannel(NotificationChannel(
                DONE_CHANNEL, if (isAr) "نتائج التفريغ" else "Transcription results", NotificationManager.IMPORTANCE_DEFAULT
            ))
        }
        val cancel = PendingIntent.getService(this, ACTIVE, Intent(this, TranscriptionService::class.java).setAction(CANCEL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return builder(WORK_CHANNEL).setContentTitle(if (isAr) "جارٍ التفريغ الصوتي" else "Transcribing audio")
            .setOngoing(true).setProgress(0, 0, true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, if (isAr) "إلغاء" else "Cancel", cancel).build()
    }

    private fun builder(channel: String): NotificationCompat.Builder {
        val open = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_OPEN_TRANSCRIPTION, true)
        }
        return NotificationCompat.Builder(this, channel)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentIntent(PendingIntent.getActivity(this, DONE, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
    }

    companion object {
        internal const val EXTRA_OPEN_TRANSCRIPTION = "com.example.OPEN_TRANSCRIPTION"
        private const val SEQUENCE = "batch_sequence"
        private const val CANCEL = "com.example.CANCEL_TRANSCRIPTION"
        private const val ACTIVE = 114
        private const val DONE = 115
        private const val WORK_CHANNEL = "transcription_work"
        private const val DONE_CHANNEL = "transcription_results"

        internal fun start(context: Context, completedSequence: Long) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, TranscriptionService::class.java).putExtra(SEQUENCE, completedSequence))
            } catch (_: RuntimeException) {
                // A platform restriction can prevent foreground service startup. The app can finish while it is running.
            }
        }
    }
}
