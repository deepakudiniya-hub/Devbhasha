package com.example.utils

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView

@Immutable
interface FeedbackHandler {
    fun performTap()
    fun performError()
    fun performSuccess()
}

private class AndroidFeedbackHandler(
    private val haptic: HapticFeedback,
    private val view: View
) : FeedbackHandler {
    override fun performTap() {
        val performed = view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if (!performed) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    override fun performError() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val performed = view.performHapticFeedback(HapticFeedbackConstants.REJECT)
            if (!performed) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    override fun performSuccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val performed = view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            if (!performed) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
}

private object NoOpFeedbackHandler : FeedbackHandler {
    override fun performTap() = Unit
    override fun performError() = Unit
    override fun performSuccess() = Unit
}

val LocalFeedbackHandler = staticCompositionLocalOf<FeedbackHandler> { NoOpFeedbackHandler }

@Composable
fun ProvideFeedbackHandler(content: @Composable () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val handler = remember(haptic, view) { AndroidFeedbackHandler(haptic, view) }
    CompositionLocalProvider(LocalFeedbackHandler provides handler, content = content)
}

object HapticFeedbackHelper {
    fun playLightTap(haptic: HapticFeedback) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun playClick(haptic: HapticFeedback) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun playSuccess(haptic: HapticFeedback) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun playError(haptic: HapticFeedback) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}
