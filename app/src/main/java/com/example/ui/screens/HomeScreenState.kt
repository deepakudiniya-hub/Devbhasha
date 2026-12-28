package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.R
import com.example.ui.models.SadhakItem
import com.example.utils.PerformanceMonitor
import com.example.utils.SadhakRepository
import com.example.utils.SessionType
import com.example.utils.localizedString
import com.example.viewmodel.ConsultationViewModel

@Composable
internal fun <T> rememberVmBackedState(
    getter: () -> T,
    setter: (T) -> Unit
): MutableState<T> = remember {
    object : MutableState<T> {
        override var value: T
            get() = getter()
            set(v) { setter(v) }
        override fun component1(): T = value
        override fun component2(): (T) -> Unit = setter
    }
}

internal class HomeConsultationState(
    val currentView: MutableState<String>,
    val selectedCategoryId: MutableState<String?>,
    val selectedCardId: MutableState<String?>,
    val showHelpSupportScreen: MutableState<Boolean>,
    val activeChatSadhak: MutableState<SadhakItem?>,
    val chatPrefill: MutableState<String>,
    val activeCallingSadhak: MutableState<SadhakItem?>,
    val activeCallingSessionType: MutableState<SessionType>,
    val showPreConsultationWarningSheet: MutableState<Boolean>,
    val pendingConsultationSadhak: MutableState<SadhakItem?>,
    val pendingConsultationType: MutableState<String>
)

@Composable
internal fun rememberHomeConsultationState(
    consultationVm: ConsultationViewModel
): HomeConsultationState = HomeConsultationState(
    currentView = rememberVmBackedState(
        getter = { consultationVm.currentView },
        setter = { consultationVm.currentView = it }
    ),
    selectedCategoryId = rememberVmBackedState(
        getter = { consultationVm.selectedCategoryId },
        setter = { consultationVm.selectedCategoryId = it }
    ),
    selectedCardId = rememberVmBackedState(
        getter = { consultationVm.selectedCardId },
        setter = { consultationVm.selectedCardId = it }
    ),
    showHelpSupportScreen = rememberVmBackedState(
        getter = { consultationVm.showHelpSupportScreen },
        setter = { consultationVm.showHelpSupportScreen = it }
    ),
    activeChatSadhak = rememberVmBackedState(
        getter = { consultationVm.activeChatSadhak },
        setter = { consultationVm.activeChatSadhak = it }
    ),
    chatPrefill = rememberVmBackedState(
        getter = { consultationVm.chatPrefill },
        setter = { consultationVm.chatPrefill = it }
    ),
    activeCallingSadhak = rememberVmBackedState(
        getter = { consultationVm.activeCallingSadhak },
        setter = { consultationVm.activeCallingSadhak = it }
    ),
    activeCallingSessionType = rememberVmBackedState(
        getter = { consultationVm.activeCallingSessionType },
        setter = { consultationVm.activeCallingSessionType = it }
    ),
    showPreConsultationWarningSheet = rememberVmBackedState(
        getter = { consultationVm.showPreConsultationWarningSheet },
        setter = { consultationVm.showPreConsultationWarningSheet = it }
    ),
    pendingConsultationSadhak = rememberVmBackedState(
        getter = { consultationVm.pendingConsultationSadhak },
        setter = { consultationVm.pendingConsultationSadhak = it }
    ),
    pendingConsultationType = rememberVmBackedState(
        getter = { consultationVm.pendingConsultationType },
        setter = { consultationVm.pendingConsultationType = it }
    )
)

internal fun startHomeConsultationFlow(
    context: android.content.Context,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    sadhak: SadhakItem,
    type: String,
    prefill: String,
    currentView: String,
    selectedCategoryId: String?,
    selectedCardId: String?,
    targetUserDocId: String,
    walletBalance: Double?,
    isHindi: Boolean,
    onSetChatPrefill: (String) -> Unit,
    onShowGuestAuth: (String) -> Unit,
    onShowRecharge: () -> Unit,
    onShowPreConsultation: (SadhakItem, String) -> Unit,
    showToast: (String) -> Unit
) {
    com.example.utils.HapticFeedbackHelper.playClick(haptic)
    if (prefill.isNotBlank()) {
        onSetChatPrefill(prefill)
    }
    if (!sadhak.isOnline && (type == "chat" || type == "call")) {
        showToast(context.localizedString(com.example.R.string.home_sadhak_offline_toast, isHindi))
        return
    }
    com.example.utils.AnalyticsHelper.logSadhakView(
        sadhakId = sadhak.id,
        specialty = sadhak.titleEn.ifBlank { sadhak.titleHi },
        source = "consultation_cta_$currentView",
        isOnline = sadhak.isOnline
    )
    com.example.utils.AnalyticsHelper.logRemedyConsultationStarted(
        sadhakId = sadhak.id,
        consultationType = type,
        topicOrCategory = selectedCategoryId ?: selectedCardId ?: currentView
    )
    val isGuestSession = targetUserDocId.isBlank() ||
        targetUserDocId == "guest_explorer" ||
        com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
    if (isGuestSession) {
        onShowGuestAuth(type)
        return
    }
    val minRequired = when (type) {
        "chat" -> com.example.utils.Pricing.displayChatRate(sadhak).toDouble() * 5.0
        "session" -> (
            if (sadhak.sessionPrice30Min <= 0) com.example.utils.Pricing.MIN_SESSION_30_RUPEES
            else com.example.utils.Pricing.clampSession30Price(sadhak.sessionPrice30Min)
        ).toDouble()
        else -> com.example.utils.Pricing.displayCallRate(sadhak).toDouble() * 5.0
    }
    when {
        walletBalance == null -> showToast(
            context.localizedString(com.example.R.string.home_wallet_loading_toast, isHindi)
        )
        walletBalance < minRequired -> {
            showToast(context.localizedString(com.example.R.string.home_min_balance_required, isHindi, minRequired.toInt()))
            onShowRecharge()
        }
        else -> onShowPreConsultation(sadhak, type)
    }
}

@Composable
internal fun HomeApprovedSadhaksObserver(
    context: Context,
    targetUserDocId: String,
    refreshTrigger: Int,
    isHindi: Boolean,
    onLoadingChange: (Boolean) -> Unit,
    onErrorChange: (String?) -> Unit,
    onListUpdate: (List<SadhakItem>) -> Unit
) {
    DisposableEffect(context, targetUserDocId, refreshTrigger) {
        onLoadingChange(true)
        onErrorChange(null)
        val listener = runCatching {
            SadhakRepository.observeAllApprovedSadhaks(
                context = context,
                onUpdate = { allList ->
                    onListUpdate(allList.sortedByDescending { it.isOnline })
                    onLoadingChange(false)
                    onErrorChange(null)
                },
                onError = { err ->
                    Log.e("HomeScreen", "Error observing approved sadhaks", err)
                    onLoadingChange(false)
                    onErrorChange(context.localizedString(R.string.home_sadhaks_load_error, isHindi))
                }
            )
        }.onFailure { err ->
            Log.e("HomeScreen", "Failed to start approved sadhaks listener", err)
            onLoadingChange(false)
            onErrorChange(context.localizedString(R.string.home_sadhaks_load_error, isHindi))
        }.getOrNull()
        onDispose { listener?.remove() }
    }
}

@Composable
internal fun HomeStatusBarAndTraceEffect(
    currentView: String,
    isDarkTheme: Boolean
) {
    val hostView = LocalView.current
    if (!hostView.isInEditMode) {
        DisposableEffect(currentView, isDarkTheme) {
            val activity = hostView.context as? Activity
            PerformanceMonitor.startScreenRenderTrace(
                screenName = "home_$currentView",
                activity = activity
            )
            val window = activity?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, hostView) }
            val previous = controller?.isAppearanceLightStatusBars
            controller?.isAppearanceLightStatusBars = !isDarkTheme
            onDispose {
                PerformanceMonitor.stopScreenRenderTrace(
                    screenName = "home_$currentView",
                    activity = activity
                )
                if (controller != null && previous != null) {
                    controller.isAppearanceLightStatusBars = previous
                }
            }
        }
    }
}
