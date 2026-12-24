package com.example.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {

    // Kept on FCM registration tokens until Cloud Functions migrate to Firebase Installation IDs (FID).
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val userSession = UserSession(applicationContext)
        if (userSession.isFcmRegistrationDisabled()) {
            Log.d(TAG, "Skipping onNewToken sync because FCM registration is disabled")
            return
        }
        userSession.setFcmToken(token)

        val currentUid = runCatching {
            FirebaseAuth.getInstance().currentUser?.takeIf { !it.isAnonymous }?.uid
        }.getOrNull()
        if (!currentUid.isNullOrBlank()) {
            UserManager.updateFcmToken(currentUid, token)
        }
        if (!DeviceUtils.isEmulator()) {
            runCatching {
                com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("all_users")
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data = remoteMessage.data
        val notification = remoteMessage.notification

        val title = notification?.title ?: data["title"] ?: "देवभाषा · Devbhasha"
        val body = notification?.body ?: data["body"] ?: ""
        val link = data["link"] ?: ""

        showGenericNotification(applicationContext, title, body, link)
    }

    companion object {
        private const val TAG = "MyFirebaseMessaging"
        const val CHANNEL_ID_GENERIC = "consultation_notifications"
        private val notificationIdSeq = java.util.concurrent.atomic.AtomicInteger(1000)

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID_GENERIC,
                    "Consultation & App Notifications",
                    NotificationManager.IMPORTANCE_HIGH
                )
                notificationManager.createNotificationChannel(channel)
            }
        }

        private fun showGenericNotification(context: Context, title: String, body: String, link: String = "") {
            ensureNotificationChannel(context)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Log.w(TAG, "Skipping notification: POST_NOTIFICATIONS permission not granted")
                return
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val notificationId = notificationIdSeq.incrementAndGet()
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                if (link.isNotBlank()) {
                    putExtra("EXTRA_NOTIFICATION_LINK", link)
                }
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID_GENERIC)
                .setSmallIcon(R.drawable.ic_spiritual_om)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setColor(Color.parseColor("#D97706"))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)

            try {
                notificationManager.notify(notificationId, notificationBuilder.build())
            } catch (se: SecurityException) {
                Log.w(TAG, "Notification blocked by SecurityException: ${se.message}")
                CrashlyticsUtils.logNonFatal(se)
            }
        }
    }
}
