package com.example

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

/** Keeps only user-started chats in flight when the activity is no longer visible. */
class ChatGenerationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val workspace get() = (application as BayanApplication).chatWorkspace

    private val owned = mutableMapOf<Long, Long>()
    private var idleObserver: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getLongExtra(EXTRA_WINDOW, 0L) ?: 0L
        val token = intent?.getLongExtra(EXTRA_REQUEST, 0L) ?: 0L
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } catch (_: RuntimeException) {
            // Android can reject a background start, for example after the data-sync quota expires.
            workspace.backgroundStartFailed(id, token)
            stopSelfResult(startId)
            return START_NOT_STICKY
        }
        owned.entries.removeAll { (id, token) -> !workspace.isRunning(id, token) }
        if (workspace.isRunning(id, token)) owned[id] = token
        idleObserver?.cancel()
        idleObserver = scope.launch {
            workspace.state.first { owned.none { (id, token) -> workspace.isRunning(id, token) } }
            stopSelfResult(startId)
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        owned.toMap().forEach { (id, token) -> workspace.backgroundTimedOut(id, token) }
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun notification(): Notification {
        val arabic = resources.configuration.locales[0].language == "ar"
        val title = if (arabic) "بانتظار رد الدردشة" else "Chat is generating a reply"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, if (arabic) "ردود الدردشة" else "Chat replies", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val open = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_OPEN_CHAT, true)
        }
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(title)
            .setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setOngoing(true)
            .build()
    }

    companion object {
        internal const val EXTRA_OPEN_CHAT = "com.example.OPEN_CHAT"
        private const val CHANNEL = "chat_generation"
        private const val NOTIFICATION_ID = 113

        private const val EXTRA_WINDOW = "window"
        private const val EXTRA_REQUEST = "request"

        internal fun start(context: Context, id: Long, token: Long): Boolean {
            try {
                ContextCompat.startForegroundService(context, Intent(context, ChatGenerationService::class.java).apply {
                    putExtra(EXTRA_WINDOW, id)
                    putExtra(EXTRA_REQUEST, token)
                })
                return true
            } catch (_: RuntimeException) {
                return false
            }
        }
    }
}
