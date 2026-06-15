package com.gameapicapture.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.gameapicapture.MainActivity
import com.gameapicapture.model.CapturedRequest
import com.gameapicapture.model.CapturedResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ProxyForegroundService : Service() {

    private val TAG = "ProxyForegroundService"
    private val CHANNEL_ID = "proxy_channel"
    private val NOTIFICATION_ID = 1001

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var proxyServer: ProxyServer? = null
    private lateinit var loggingManager: LoggingManager

    companion object {
        const val ACTION_START = "com.gameapicapture.START_PROXY"
        const val ACTION_STOP = "com.gameapicapture.STOP_PROXY"

        var captureCallback: ((CapturedRequest, CapturedResponse) -> Unit)? = null
        var logCallback: ((String) -> Unit)? = null

        fun start(context: Context) {
            val intent = Intent(context, ProxyForegroundService::class.java).apply {
                action = ACTION_START
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, ProxyForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        loggingManager = LoggingManager(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startProxy()
            ACTION_STOP -> stopProxy()
        }
        return START_STICKY
    }

    private fun startProxy() {
        startForeground(NOTIFICATION_ID, buildNotification("Proxy running on 127.0.0.1:8080"))

        proxyServer = ProxyServer(
            scope = serviceScope,
            onCapture = { req, res ->
                captureCallback?.invoke(req, res)
                serviceScope.launch {
                    loggingManager.logCapture(req, res)
                    loggingManager.logRawBinary(req, res)
                }
            },
            onLog = { msg ->
                logCallback?.invoke(msg)
                Log.d(TAG, msg)
            }
        )

        try {
            proxyServer?.start()
            Log.i(TAG, "Proxy started on 127.0.0.1:8080")
            logCallback?.invoke("Proxy server started on 127.0.0.1:8080")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start proxy: ${e.message}", e)
            logCallback?.invoke("ERROR: Failed to start proxy: ${e.message}")
            stopSelf()
        }
    }

    private fun stopProxy() {
        try {
            proxyServer?.stop()
            proxyServer = null
            Log.i(TAG, "Proxy stopped")
            logCallback?.invoke("Proxy server stopped")
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping proxy: ${e.message}")
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        proxyServer?.stop()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Game API Capture",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Active proxy capture notification"
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(contentText: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Game API Capture")
            .setContentText(contentText)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }
}
