package com.example

import android.app.Application
import android.util.Log
import androidx.annotation.Keep
import com.example.security.AppCheckInitializer
import com.example.utils.AnalyticsHelper
import com.example.utils.MyFirebaseMessagingService
import com.example.utils.PerformanceMonitor
import com.example.utils.RemoteConfigManager

/**
 * Application class that initializes Firebase and enforces Firebase App Check
 * via [AppCheckInitializer] before any Firebase backend services are accessed.
 */
@Keep
open class DevbhashaApp : Application() {

    companion object {
        private const val TAG = "DevbhashaApp"
    }

    override fun onCreate() {
        super.onCreate()
        runCatching { AppCheckInitializer.configureAppCheck(this) }
            .onFailure { Log.e(TAG, "Failed to configure App Check", it) }
        runCatching { com.example.utils.CrashlyticsUtils.setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG) }
            .onFailure { Log.e(TAG, "Failed to configure Crashlytics collection", it) }
        runCatching { MyFirebaseMessagingService.ensureNotificationChannel(this) }
            .onFailure { Log.e(TAG, "Failed to ensure notification channel", it) }
        runCatching {
            val isEmulator = com.example.utils.DeviceUtils.isEmulator()
            com.google.firebase.messaging.FirebaseMessaging.getInstance().isAutoInitEnabled = !isEmulator
        }.onFailure { Log.e(TAG, "Failed to configure FCM auto-init", it) }
        runCatching { PerformanceMonitor.initAndStartAppStartupTrace() }
            .onFailure { Log.e(TAG, "Failed to start performance startup trace", it) }
        runCatching { AnalyticsHelper.init(this) }
            .onFailure { Log.e(TAG, "Failed to initialize AnalyticsHelper", it) }
        runCatching { RemoteConfigManager.initAndFetch() }
            .onFailure { Log.e(TAG, "Failed to initialize RemoteConfigManager", it) }
    }
}
