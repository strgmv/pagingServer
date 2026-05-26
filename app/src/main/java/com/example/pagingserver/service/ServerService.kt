package com.example.pagingserver.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent

import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.pagingserver.MainActivity
import com.example.pagingserver.R
import com.example.pagingserver.network.LocalServerManager
import com.example.pagingserver.settings.SettingsManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ServerService : Service() {

    @Inject
    lateinit var serverManager: LocalServerManager

    @Inject
    lateinit var settingsManager: SettingsManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val notificationId = 1
    private val channelId = "server_service_channel"

    private val _port: StateFlow<Int> = settingsManager.serverPort
        .stateIn(serviceScope, SharingStarted.Lazily, 8080)

    // =================== Intent actions ===================

    companion object {
        private const val ACTION_START = "ACTION_START"
        private const val ACTION_STOP = "ACTION_STOP"

        private const val EXTRA_PORT = "EXTRA_PORT"

        fun newStartIntent(context: Context, port: Int? = null): Intent {
            val intent = Intent(context, ServerService::class.java).apply {
                action = ACTION_START
                if (port != null) putExtra(EXTRA_PORT, port)
            }
            return intent
        }

        fun newStopIntent(context: Context): Intent {
            return Intent(context, ServerService::class.java).apply {
                action = ACTION_STOP
            }
        }
    }

    // =================== Service lifecycle ===================

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val port = intent.getIntExtra(EXTRA_PORT, 0)
                val actualPort = if (port > 0) port else _port.value
                startServer(actualPort)
            }

            ACTION_STOP -> {
                stopServer()
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.launch {
            serverManager.stop()
        }
    }

    // =================== Server control ===================

    private fun startServer(port: Int) {
        serviceScope.launch {
            serverManager.start(port)
            startForeground(notificationId, buildNotification(port))
        }
    }

    private fun stopServer() {
        serviceScope.launch {
            serverManager.stop()
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    // =================== Notifications ===================

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            channelId,
            "Paging Server",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Уведомления о работе локального сервера"
        }

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(port: Int): android.app.Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Paging Server")
            .setContentText("Сервер работает на порту $port")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}