package com.example

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.annotation.Keep
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
        private const val RAZORPAY_CHECKOUT_ACTIVITY = "com.razorpay.CheckoutActivity"
    }

    override fun onCreate() {
        super.onCreate()
        registerRazorpayEdgeToEdgeFix()
        if (!BuildConfig.DEBUG) {
            runCatching { AppCheckInitializer.configureAppCheck(this) }
                .onFailure { Log.e(TAG, "Failed to configure App Check", it) }
        }
        runCatching {
            val prefs = getSharedPreferences("devbhasha_user_prefs", MODE_PRIVATE)
            val hasChoice = prefs.contains("consent_analytics_enabled")
            val optedIn = prefs.getBoolean("consent_analytics_enabled", false)
            val enableCrashlytics = !BuildConfig.DEBUG && (!hasChoice || optedIn)
            com.example.utils.CrashlyticsUtils.setCrashlyticsCollectionEnabled(enableCrashlytics)
        }.onFailure { Log.e(TAG, "Failed to configure Crashlytics collection", it) }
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

    private fun registerRazorpayEdgeToEdgeFix() {
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                if (Build.VERSION.SDK_INT >= 35 && activity.javaClass.name == RAZORPAY_CHECKOUT_ACTIVITY) {
                    val contentView = activity.findViewById<View>(android.R.id.content) ?: return
                    ViewCompat.setOnApplyWindowInsetsListener(contentView) { v, windowInsets ->
                        val insets = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
                        )
                        v.setPadding(insets.left, insets.top, insets.right, insets.bottom)
                        windowInsets
                    }
                    ViewCompat.requestApplyInsets(contentView)
                    runCatching {
                        WindowInsetsControllerCompat(activity.window, activity.window.decorView)
                            .isAppearanceLightStatusBars = false
                    }.onFailure { Log.w(TAG, "Failed to update status bar appearance for Razorpay", it) }
                }
            }

            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
