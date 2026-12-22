package com.example.security

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Configures Firebase App Check with Play Integrity (release) or Debug Provider (debug)
 * at Application startup before any Firebase services (Firestore, Auth, Functions) are accessed.
 */
object AppCheckInitializer {
    private const val TAG = "AppCheckInit"
    private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
    private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
    private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

    private val isInitialized = AtomicBoolean(false)

    fun markInitialized() {
        isInitialized.set(true)
    }

    fun configureAppCheck(context: Context, intent: Intent? = null): Boolean {
        return try {
            val appContext = context.applicationContext ?: context
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }

            val firebaseAppCheck = FirebaseAppCheck.getInstance()
            firebaseAppCheck.setTokenAutoRefreshEnabled(true)

            if (BuildConfig.DEBUG) {
                val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
                if (!debugToken.isNullOrEmpty()) {
                    val persistenceKey = FirebaseApp.getInstance().persistenceKey
                    val prefs = appContext.getSharedPreferences(
                        "$DEBUG_STORE_PREFIX$persistenceKey",
                        Context.MODE_PRIVATE
                    )
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, debugToken)
                        .apply()
                    Log.d(TAG, "App Check debug secret configured from intent.")
                }

                if (isInitialized.compareAndSet(false, true) || !debugToken.isNullOrEmpty()) {
                    val factory = Class.forName("com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory")
                        .getMethod("getInstance")
                        .invoke(null) as AppCheckProviderFactory
                    firebaseAppCheck.installAppCheckProviderFactory(factory, true)
                    Log.d(TAG, "Firebase App Check initialized with DebugAppCheckProviderFactory.")
                }
            } else {
                if (isInitialized.compareAndSet(false, true)) {
                    firebaseAppCheck.installAppCheckProviderFactory(
                        PlayIntegrityAppCheckProviderFactory.getInstance(),
                        true
                    )
                    Log.i(TAG, "Firebase App Check initialized with PlayIntegrityAppCheckProviderFactory.")
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firebase App Check", e)
            com.example.utils.CrashlyticsUtils.logNonFatal(e)
            false
        }
    }
}
