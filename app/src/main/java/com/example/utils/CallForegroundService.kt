package com.example.utils

import android.Manifest
import android.app.ActivityManager
import android.app.ForegroundServiceStartNotAllowedException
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
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service keeping the microphone and Agora RTC voice stream alive
 * while a live audio consultation is active.
 */
class CallForegroundService : Service() {

    @Volatile
    private var activeSessionId: String? = null
    private val serviceScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    private var heartbeatJob: kotlinx.coroutines.Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopHeartbeat()
            activeSessionId = null
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val sadhakName = intent?.getStringExtra(EXTRA_SADHAK_NAME)?.takeIf { it.isNotBlank() } ?: "Sadhak"
        val isHindi = intent?.getBooleanExtra(EXTRA_IS_HINDI, false) ?: false
        val notification = buildNotification(sadhakName, isHindi)

        // Promote to foreground immediately before any early-return stopSelf() so Android never throws
        // ForegroundServiceDidNotStartInTimeException when started via startForegroundService().
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        } catch (e: SecurityException) {
            Log.w(TAG, "Microphone FGS denied by OS security policy: ${e.message}")
            CrashlyticsUtils.logNonFatal(e)
            stopSelf()
            return START_NOT_STICKY
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Log.w(TAG, "Microphone FGS start not allowed from background: ${e.message}")
            } else {
                Log.e(TAG, "Unable to promote CallForegroundService to foreground: ${e.message}", e)
            }
            CrashlyticsUtils.logNonFatal(e)
            stopSelf()
            return START_NOT_STICKY
        }

        val hasMicPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPermission) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val incomingSessionId = intent?.getStringExtra(EXTRA_SESSION_ID)?.takeIf { it.isNotBlank() }
        val resolvedSessionId = incomingSessionId ?: activeSessionId
        if (resolvedSessionId.isNullOrBlank()) {
            Log.w(TAG, "Ignoring microphone foreground service start without active sessionId")
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }
        activeSessionId = resolvedSessionId

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isEligibleForForegroundStart()) {
            Log.w(TAG, "App not in foreground-eligible state for microphone FGS; stopping cleanly")
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        startHeartbeat(resolvedSessionId)
        return START_NOT_STICKY
    }

    private fun startHeartbeat(sessionId: String) {
        heartbeatJob?.cancel()
        heartbeatJob = serviceScope.launch {
            while (kotlinx.coroutines.currentCoroutineContext().isActive && activeSessionId == sessionId) {
                SessionBilling.sendHeartbeat(sessionId)
                kotlinx.coroutines.delay(15_000L)
            }
        }
    }

    private fun stopHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopHeartbeat()
        val sessionIdToEnd = activeSessionId
        activeSessionId = null
        try {
            AgoraVoiceManager.leave()
        } catch (e: Exception) {
            CrashlyticsUtils.logNonFatal(e)
        }
        if (!sessionIdToEnd.isNullOrBlank()) {
            SessionEndWorker.enqueue(applicationContext, sessionIdToEnd)
        }
        stopForegroundCompat()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        stopHeartbeat()
        serviceScope.cancel()
        activeSessionId = null
        stopForegroundCompat()
        super.onDestroy()
    }

    private fun stopForegroundCompat() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            CrashlyticsUtils.logNonFatal(e)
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
        private const val TAG = "CallForegroundService"
        private const val CHANNEL_ID = "devbhasha_voice_call"
        private const val NOTIFICATION_ID = 4108
        private const val ACTION_START = "com.example.action.START_CALL_FGS"
        private const val ACTION_STOP = "com.example.action.STOP_CALL_FGS"
        private const val EXTRA_SADHAK_NAME = "extra_sadhak_name"
        private const val EXTRA_IS_HINDI = "extra_is_hindi"
        private const val EXTRA_SESSION_ID = "extra_session_id"

        private fun isEligibleForForegroundStart(): Boolean {
            return try {
                val info = ActivityManager.RunningAppProcessInfo()
                ActivityManager.getMyMemoryState(info)
                val maxAllowedImportance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
                } else {
                    ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE
                }
                info.importance <= maxAllowedImportance
            } catch (e: Exception) {
                Log.w(TAG, "Could not inspect process importance: ${e.message}")
                true
            }
        }

        fun start(context: Context, sadhakName: String, isHindi: Boolean, sessionId: String = "") {
            if (sessionId.isBlank()) return
            val hasMicPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasMicPermission) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isEligibleForForegroundStart()) {
                Log.w(TAG, "Skipping microphone FGS start: app not in foreground-eligible state")
                return
            }

            val appContext = context.applicationContext
            val intent = Intent(appContext, CallForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SADHAK_NAME, sadhakName)
                putExtra(EXTRA_IS_HINDI, isHindi)
                putExtra(EXTRA_SESSION_ID, sessionId)
            }
            try {
                ContextCompat.startForegroundService(appContext, intent)
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                    Log.w(TAG, "Unable to start microphone FGS from background: ${e.message}")
                } else {
                    Log.w(TAG, "Unable to start foreground service: ${e.message}")
                }
                CrashlyticsUtils.logNonFatal(e)
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            try {
                appContext.startService(
                    Intent(appContext, CallForegroundService::class.java).apply {
                        action = ACTION_STOP
                    }
                )
            } catch (e: Exception) {
                try {
                    appContext.stopService(Intent(appContext, CallForegroundService::class.java))
                } catch (_: Exception) {
                }
                CrashlyticsUtils.logNonFatal(e)
            }
        }
    }
}
