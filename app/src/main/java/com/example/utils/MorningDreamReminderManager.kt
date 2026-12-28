package com.example.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

data class DreamReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = MorningDreamReminderManager.DEFAULT_HOUR,
    val minute: Int = MorningDreamReminderManager.DEFAULT_MINUTE
)

/**
 * Manages the opt-in Morning Dream Reminder preference and WorkManager scheduling.
 * All SharedPreferences reads/writes run off the main thread on [Dispatchers.IO].
 */
object MorningDreamReminderManager {
    private const val PREFS_NAME = "devbhasha_dream_reminder"
    private const val KEY_ENABLED = "morning_dream_reminder_enabled"
    private const val KEY_HOUR = "morning_dream_reminder_hour"
    private const val KEY_MINUTE = "morning_dream_reminder_minute"

    const val DEFAULT_HOUR = 7
    const val DEFAULT_MINUTE = 0
    const val UNIQUE_WORK_NAME = "devbhasha_morning_dream_reminder"
    const val CHANNEL_ID = "morning_dream_reminder_channel"
    const val NOTIFICATION_ID = 2407
    const val EXTRA_OPEN_TAB = "EXTRA_OPEN_TAB"
    const val TAB_DREAMS = "dreams"

    suspend fun loadSettings(context: Context): DreamReminderSettings = withContext(Dispatchers.IO) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val hour = prefs.getInt(KEY_HOUR, DEFAULT_HOUR).coerceIn(0, 23)
        val minute = prefs.getInt(KEY_MINUTE, DEFAULT_MINUTE).coerceIn(0, 59)
        DreamReminderSettings(enabled = enabled, hour = hour, minute = minute)
    }

    suspend fun saveAndSchedule(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int
    ): DreamReminderSettings = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_HOUR, safeHour)
            .putInt(KEY_MINUTE, safeMinute)
            .apply()

        if (enabled) {
            scheduleNextReminder(appContext, safeHour, safeMinute)
        } else {
            WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
        DreamReminderSettings(enabled = enabled, hour = safeHour, minute = safeMinute)
    }

    fun scheduleNextReminder(context: Context, hour: Int, minute: Int) {
        val appContext = context.applicationContext
        val delayMs = computeInitialDelayMillis(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        val request = OneTimeWorkRequestBuilder<MorningDreamReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    internal fun computeInitialDelayMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 60_000L) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    fun formatTime(hour: Int, minute: Int, isHindi: Boolean): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
        }
        val locale = if (isHindi) Locale.forLanguageTag("hi-IN") else Locale.ENGLISH
        return SimpleDateFormat("h:mm a", locale).format(cal.time)
    }
}

class MorningDreamReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = MorningDreamReminderManager.loadSettings(applicationContext)
        if (!settings.enabled) {
            return Result.success()
        }

        val canPostNotification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (canPostNotification) {
            showReminderNotification(applicationContext)
        }

        MorningDreamReminderManager.scheduleNextReminder(
            applicationContext,
            settings.hour,
            settings.minute
        )
        return Result.success()
    }

    private fun showReminderNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val isHindi = runCatching { UserSession(context).isHindi() }.getOrDefault(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                MorningDreamReminderManager.CHANNEL_ID,
                context.localizedString(R.string.dream_reminder_channel_name, isHindi),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MorningDreamReminderManager.EXTRA_OPEN_TAB, MorningDreamReminderManager.TAB_DREAMS)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            MorningDreamReminderManager.NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = context.localizedString(R.string.dream_reminder_notif_title, isHindi)
        val body = context.localizedString(R.string.dream_reminder_notif_body, isHindi)

        val notification = NotificationCompat.Builder(context, MorningDreamReminderManager.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(MorningDreamReminderManager.NOTIFICATION_ID, notification)
    }
}
