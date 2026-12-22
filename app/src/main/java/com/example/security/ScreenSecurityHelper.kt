package com.example.security

import android.app.Activity
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Screen Protector & Anti-Snoop Helper.
 * Applies WindowManager.LayoutParams.FLAG_SECURE to sensitive screens (Wallet, Profile, Consultations)
 * to prevent screenshot capture, screen recording, and system recent app thumbnail caching.
 */
object ScreenSecurityHelper {

    private val lockCounts = java.util.concurrent.ConcurrentHashMap<Int, java.util.concurrent.atomic.AtomicInteger>()

    fun acquireScreenProtection(activity: Activity?) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) return
        val key = System.identityHashCode(activity)
        val count = lockCounts.getOrPut(key) { java.util.concurrent.atomic.AtomicInteger(0) }.incrementAndGet()
        if (count >= 1) {
            try {
                activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } catch (_: Exception) {
                // Ignore if window is detached
            }
        }
    }

    fun releaseScreenProtection(activity: Activity?) {
        if (activity == null) return
        val key = System.identityHashCode(activity)
        val counter = lockCounts[key]
        val remaining = counter?.updateAndGet { current -> (current - 1).coerceAtLeast(0) } ?: 0
        if (remaining <= 0) {
            lockCounts.remove(key)
            if (!activity.isFinishing && !activity.isDestroyed) {
                try {
                    activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } catch (_: Exception) {
                    // Ignore if window is detached
                }
            }
        }
    }

    /**
     * Toggles FLAG_SECURE on the given Activity's Window with reference counting.
     */
    fun applyScreenProtection(activity: Activity?, enable: Boolean) {
        if (enable) {
            acquireScreenProtection(activity)
        } else {
            releaseScreenProtection(activity)
        }
    }

    /**
     * Returns true if FLAG_SECURE is currently active on the window.
     */
    fun isScreenProtected(activity: Activity?): Boolean {
        if (activity == null) return false
        val flags = activity.window.attributes.flags
        return (flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
    }
}

/**
 * Jetpack Compose DisposableEffect to protect a screen during its active composition lifecycle.
 * Uses reference counting so overlapping secure screens never clear FLAG_SECURE prematurely.
 */
@Composable
fun SecureScreenEffect(enabled: Boolean = true) {
    val context = LocalContext.current
    DisposableEffect(enabled, context) {
        val activity = context as? Activity
        if (enabled && activity != null) {
            ScreenSecurityHelper.acquireScreenProtection(activity)
        }
        onDispose {
            if (enabled && activity != null) {
                ScreenSecurityHelper.releaseScreenProtection(activity)
            }
        }
    }
}
