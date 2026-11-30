package com.example.utils

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Foreground service keeping the microphone and Agora RTC voice stream alive
 * while a live audio consultation is active.
 */
class CallForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val hasMicPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPermission) {
            stopSelf()
            return START_NOT_STICKY
        }

        val sadhakName = intent?.getStringExtra(EXTRA_SADHAK_NAME)?.takeIf { it.isNotBlank() } ?: "Sadhak"
        val isHindi = intent?.getBooleanExtra(EXTRA_IS_HINDI, false) ?: false
        val notification = buildNotification(sadhakName, isHindi)

        try {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopForegroundCompat()
        super.onDestroy()
    }

    private fun stopForegroundCompat() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Voice Consultation",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing Devbhasha voice consultation status"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(sadhakName: String, isHindi: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val contentIntent = PendingIntent.getActivity(this, 0, openIntent, pendingFlags)

        val title = if (isHindi) "वैदिक ऑडियो परामर्श चालू है" else "Active Voice Consultation"
        val body = if (isHindi) "$sadhakName के साथ कॉल जारी है" else "In call with $sadhakName"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_call_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "devbhasha_voice_call"
        private const val NOTIFICATION_ID = 4108
        private const val ACTION_START = "com.example.action.START_CALL_FGS"
        private const val ACTION_STOP = "com.example.action.STOP_CALL_FGS"
        private const val EXTRA_SADHAK_NAME = "extra_sadhak_name"
        private const val EXTRA_IS_HINDI = "extra_is_hindi"

        fun start(context: Context, sadhakName: String, isHindi: Boolean) {
            val hasMicPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasMicPermission) return

            val appContext = context.applicationContext
            val intent = Intent(appContext, CallForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SADHAK_NAME, sadhakName)
                putExtra(EXTRA_IS_HINDI, isHindi)
            }
            try {
                ContextCompat.startForegroundService(appContext, intent)
            } catch (e: Exception) {
                android.util.Log.w("CallForegroundService", "Unable to start foreground service: ${e.message}")
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            try {
                appContext.stopService(Intent(appContext, CallForegroundService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
