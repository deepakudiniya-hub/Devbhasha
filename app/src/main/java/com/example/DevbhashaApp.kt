package com.example

import android.app.Application
import android.util.Log
import androidx.annotation.Keep
import com.example.security.AppCheckInitializer
import com.example.utils.AnalyticsHelper
import com.example.utils.CrashlyticsUtils
import com.example.utils.PerformanceMonitor
import com.example.utils.RemoteConfigManager
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Application class that initializes Firebase and enforces Firebase App Check
 * with the Play Integrity provider in production builds (and Debug provider in debug builds)
 * before any Firebase backend services (Firestore, Auth, Cloud Functions, Storage, or Messaging)
 * are accessed.
 */
@Keep
open class DevbhashaApp : Application() {

    override fun onCreate() {
        super.onCreate()
        initializeFirebaseAppCheck()
    }

    private fun initializeFirebaseAppCheck() {
        try {
            // 1. Initialize Firebase SDK
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }

            // 2. Configure Firebase App Check with Play Integrity (release) or Debug Provider (debug)
            val firebaseAppCheck = FirebaseAppCheck.getInstance()
            firebaseAppCheck.setTokenAutoRefreshEnabled(true)

            if (BuildConfig.DEBUG) {
                val debugFactory = Class.forName(
                    "com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory"
                )
                    .getMethod("getInstance")
                    .invoke(null) as AppCheckProviderFactory
                firebaseAppCheck.installAppCheckProviderFactory(debugFactory, true)
            } else {
                firebaseAppCheck.installAppCheckProviderFactory(
                    PlayIntegrityAppCheckProviderFactory.getInstance(),
                    true
                )
            }

            // 3. Synchronize state with AppCheckInitializer and start core telemetry
            AppCheckInitializer.markInitialized()
            PerformanceMonitor.initAndStartAppStartupTrace()
            AnalyticsHelper.init(this)
            RemoteConfigManager.initAndFetch()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firebase App Check in DevbhashaApp", e)
            CrashlyticsUtils.logNonFatal(e)
        }
    }

    companion object {
        private const val TAG = "DevbhashaApp"
    }
}
