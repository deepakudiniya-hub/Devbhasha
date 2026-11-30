package com.example.utils

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Centralized singleton utility for logging non-fatal exceptions, breadcrumb logs,
 * and custom user-related keys (such as user ID) to Firebase Crashlytics.
 */
object CrashlyticsUtils {
    private const val TAG = "CrashlyticsUtils"

    private val crashlytics: FirebaseCrashlytics?
        get() = try {
            FirebaseCrashlytics.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseCrashlytics instance unavailable: ${e.message}")
            null
        }

    /**
     * Logs a non-fatal exception to Firebase Crashlytics.
     */
    fun logNonFatal(exception: Throwable) {
        try {
            crashlytics?.recordException(exception)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to record non-fatal exception: ${e.message}")
        }
    }

    /**
     * Associates the current session with a user ID in Firebase Crashlytics.
     */
    fun setUserId(userId: String) {
        try {
            val sanitizedId = userId.trim()
            val effectiveId = if (sanitizedId.isBlank() || sanitizedId == "guest_explorer") "" else sanitizedId
            crashlytics?.setUserId(effectiveId)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set Crashlytics userId: ${e.message}")
        }
    }

    /**
     * Enables or disables Crashlytics data collection at runtime.
     */
    fun setCrashlyticsCollectionEnabled(enabled: Boolean) {
        try {
            crashlytics?.setCrashlyticsCollectionEnabled(enabled)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update Crashlytics collection state: ${e.message}")
        }
    }

    /**
     * Sets user-related diagnostic context (user ID, role, and language preference) without storing raw PII.
     */
    fun setUserContext(
        userId: String?,
        role: String? = null,
        language: String? = null
    ) {
        setUserId(userId.orEmpty())
        role?.trim()?.takeIf { it.isNotBlank() }?.let { setCustomKey("user_role", it) }
        language?.trim()?.takeIf { it.isNotBlank() }?.let { setCustomKey("user_language", it) }
    }

    /**
     * Clears the user identifier and resets user-scoped keys on sign-out.
     */
    fun clearUserContext() {
        setUserId("")
        setCustomKey("user_role", "logged_out")
    }

    /**
     * Logs a non-fatal exception to Firebase Crashlytics with an optional context tag/message
     * and custom key-value attributes.
     */
    fun logException(
        throwable: Throwable,
        contextMessage: String? = null,
        customKeys: Map<String, Any?> = emptyMap()
    ) {
        try {
            val instance = crashlytics ?: return
            customKeys.forEach { (key, value) ->
                if (key.isNotBlank() && value != null) {
                    setCustomKeyInternal(instance, key, value)
                }
            }
            if (!contextMessage.isNullOrBlank()) {
                instance.log(contextMessage)
            }
            logNonFatal(throwable)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to record non-fatal exception: ${e.message}")
        }
    }

    /**
     * Records a breadcrumb message in Crashlytics that will be attached to subsequent crash or non-fatal reports.
     */
    fun logMessage(message: String) {
        if (message.isBlank()) return
        try {
            crashlytics?.log(message)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to log message to Crashlytics: ${e.message}")
        }
    }

    fun setCustomKey(key: String, value: String) {
        if (key.isBlank()) return
        try {
            crashlytics?.setCustomKey(key, value)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set custom String key '$key': ${e.message}")
        }
    }

    fun setCustomKey(key: String, value: Boolean) {
        if (key.isBlank()) return
        try {
            crashlytics?.setCustomKey(key, value)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set custom Boolean key '$key': ${e.message}")
        }
    }

    fun setCustomKey(key: String, value: Int) {
        if (key.isBlank()) return
        try {
            crashlytics?.setCustomKey(key, value)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set custom Int key '$key': ${e.message}")
        }
    }

    fun setCustomKey(key: String, value: Long) {
        if (key.isBlank()) return
        try {
            crashlytics?.setCustomKey(key, value)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set custom Long key '$key': ${e.message}")
        }
    }

    fun setCustomKey(key: String, value: Float) {
        if (key.isBlank()) return
        try {
            crashlytics?.setCustomKey(key, value)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set custom Float key '$key': ${e.message}")
        }
    }

    fun setCustomKey(key: String, value: Double) {
        if (key.isBlank()) return
        try {
            crashlytics?.setCustomKey(key, value)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set custom Double key '$key': ${e.message}")
        }
    }

    private fun setCustomKeyInternal(instance: FirebaseCrashlytics, key: String, value: Any) {
        when (value) {
            is String -> instance.setCustomKey(key, value)
            is Boolean -> instance.setCustomKey(key, value)
            is Int -> instance.setCustomKey(key, value)
            is Long -> instance.setCustomKey(key, value)
            is Float -> instance.setCustomKey(key, value)
            is Double -> instance.setCustomKey(key, value)
            else -> instance.setCustomKey(key, value.toString())
        }
    }
}
