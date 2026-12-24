package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.GuestAuthPromptBottomSheet
import com.example.ui.components.PreConsultationDisclaimerBottomSheet
import com.example.ui.models.AppConfig
import com.example.ui.models.SadhakItem
import com.example.utils.AppLocaleManager
import com.example.utils.PreferredPaymentMethod
import com.example.utils.Pricing
import com.example.utils.RazorpayPaymentManager
import com.example.utils.RemoteConfigManager
import com.example.utils.SessionType
import com.example.utils.UserManager
import com.example.utils.UserSession
import com.example.utils.WalletRepository
import com.example.utils.localizedString
import com.google.firebase.auth.FirebaseAuth
import java.util.Locale

@Composable
internal fun HomeModalOverlays(
    context: Context,
    userSession: UserSession,
    targetUserDocId: String,
    userDisplayName: String,
    userEmail: String,
    walletBalance: Double?,
    freeMins: Int,
    language: String,
    isHindi: Boolean,
    isFirstRechargeEligible: Boolean,
    isSyncingBalance: Boolean,
    walletSyncMessage: String?,
    appConfig: AppConfig?,
    lastSeenAnnouncement: String,
    onLastSeenAnnouncementChange: (String) -> Unit,
    saadhakList: List<SadhakItem>,
    selectedCategoryId: String?,
    onClearSelectedCategory: () -> Unit,
    chatPrefill: String,
    onClearChatPrefill: () -> Unit,
    pendingConsultationSadhak: SadhakItem?,
    pendingConsultationType: String,
    showPreConsultationWarningSheet: Boolean,
    onDismissPreConsultation: () -> Unit,
    onConfirmPreConsultation: (SadhakItem, String, SessionType?) -> Unit,
    showGuestAuthSheet: Boolean,
    guestAuthFeatureContext: String,
    onDismissGuestAuth: () -> Unit,
    onRequestAuthFeature: (String) -> Unit,
    showRechargeSheet: Boolean,
    onDismissRecharge: () -> Unit,
    showPoochhoSheet: Boolean,
    onDismissPoochho: () -> Unit,
    showProfileSheet: Boolean,
    onDismissProfile: () -> Unit,
    showNotificationsDialog: Boolean,
    onDismissNotifications: () -> Unit,
    onNavigate: (String) -> Unit,
    onOpenHelpSupport: () -> Unit,
    onLanguageUpdated: (String) -> Unit,
    onStartConsultation: (SadhakItem, String, String) -> Unit,
    onLogoutClick: () -> Unit,
    showToast: (String) -> Unit
) {
    // Pre-Consultation Price Confirm + Disclaimer Bottom Sheet
    val confirmSadhak = pendingConsultationSadhak
    if (showPreConsultationWarningSheet && confirmSadhak != null) {
        val confirmRate = when (pendingConsultationType) {
            "chat" -> Pricing.displayChatRate(confirmSadhak)
            "session" -> if (confirmSadhak.sessionPrice30Min <= 0) {
                Pricing.MIN_SESSION_30_RUPEES
            } else {
                Pricing.clampSession30Price(confirmSadhak.sessionPrice30Min)
            }
            else -> Pricing.displayCallRate(confirmSadhak)
        }
        PreConsultationDisclaimerBottomSheet(
            isHindi = isHindi,
            sadhakName = if (isHindi) {
                confirmSadhak.nameHi.ifBlank { confirmSadhak.nameEn }
            } else {
                confirmSadhak.nameEn.ifBlank { confirmSadhak.nameHi }
            },
            mode = pendingConsultationType,
            ratePerMin = confirmRate,
            walletBalance = walletBalance ?: 0.0,
            showLongDisclaimer = pendingConsultationType == "session" || !userSession.isConsultationDisclaimerDismissed(),
            questionNote = chatPrefill,
            onConfirm = { dontShowAgain ->
                if (dontShowAgain && pendingConsultationType != "session") {
                    userSession.setConsultationDisclaimerDismissed(true)
                }
                val sessionType = when (pendingConsultationType) {
                    "chat" -> null
                    "session" -> SessionType.SESSION_30
                    else -> SessionType.CALL_PER_MIN
                }
                onConfirmPreConsultation(confirmSadhak, pendingConsultationType, sessionType)
            },
            onDismiss = {
                onDismissPreConsultation()
                onClearChatPrefill()
            }
        )
    }

    // Contextual Guest Auth Prompt Bottom Sheet
    if (showGuestAuthSheet) {
        GuestAuthPromptBottomSheet(
            featureContext = guestAuthFeatureContext,
            isHindi = isHindi,
            onSignInClick = {
                onDismissGuestAuth()
                onLogoutClick()
            },
            onDismiss = onDismissGuestAuth
        )
    }

    // Bottom Sheet: Recharge Sheet
    if (showRechargeSheet) {
        val isCreatingOrder by RazorpayPaymentManager.isCreatingOrderFlow.collectAsStateWithLifecycle()
        val startPayment: (Int, PreferredPaymentMethod) -> Unit = { addedAmt, method ->
            val activity = context as? Activity
            if (activity != null) {
                val expectedBonus = if (isFirstRechargeEligible && addedAmt >= WalletRepository.FIRST_RECHARGE_MIN_RUPEES) {
                    WalletRepository.FIRST_RECHARGE_BONUS_RUPEES.toDouble()
                } else {
                    0.0
                }
                RazorpayPaymentManager.startRechargePayment(
                    activity = activity,
                    amount = addedAmt.toDouble(),
                    userId = targetUserDocId,
                    userName = userDisplayName,
                    userPhone = userSession.getPhoneNumber(),
                    userEmail = userEmail,
                    expectedBonusRupees = expectedBonus,
                    preferredMethod = method,
                    onCheckoutOpened = onDismissRecharge
                )
            } else {
                showToast(context.localizedString(R.string.home_payment_start_error, isHindi))
            }
        }
        BentoEditorialRechargeSheet(
            currentBalance = walletBalance,
            language = language,
            isFirstRechargeEligible = isFirstRechargeEligible,
            isSyncingBalance = isSyncingBalance,
            syncStatusMessage = walletSyncMessage,
            isCreatingOrder = isCreatingOrder,
            onDismiss = { if (!isCreatingOrder) onDismissRecharge() },
            onConfirmRecharge = { addedAmt -> startPayment(addedAmt, PreferredPaymentMethod.UPI_INTENT) },
            onConfirmRechargeWithMethod = startPayment
        )
    }

    // Bottom Sheet: Poochho Problem & Consult Sheet
    if (showPoochhoSheet) {
        val categoryMap = mapOf(
            "family" to context.localizedString(R.string.home_cat_family, isHindi),
            "career" to context.localizedString(R.string.home_cat_career, isHindi),
            "marriage" to context.localizedString(R.string.home_cat_marriage, isHindi),
            "health" to context.localizedString(R.string.home_cat_health, isHindi)
        )
        PoochhoProblemConsultSheet(
            sadhaks = saadhakList,
            onStartChat = { sadhak, problemText -> onStartConsultation(sadhak, "chat", problemText) },
            onStartCall = { sadhak, problemText -> onStartConsultation(sadhak, "call", problemText) },
            onDismiss = {
                onDismissPoochho()
                onClearSelectedCategory()
            },
            initialCategory = selectedCategoryId?.let { categoryMap[it] },
            isHindi = isHindi,
            language = language
        )
    }

    // Bottom Sheet: Profile Sheet
    if (showProfileSheet) {
        BentoEditorialProfileSheet(
            userName = userDisplayName,
            userEmail = userEmail,
            balanceAmount = walletBalance,
            freeMins = freeMins,
            language = language,
            onDismiss = onDismissProfile,
            onEditProfile = {
                onDismissProfile()
                onNavigate("profile")
            },
            onLanguageChange = { newLang ->
                val normalizedLang = if (newLang == "hi") "hi" else "en"
                onLanguageUpdated(normalizedLang)
                userSession.setLanguage(normalizedLang)
                UserManager.updateLanguagePreference(targetUserDocId, normalizedLang)
                AppLocaleManager.applyAppLocale(context, normalizedLang)
                val localizedConfig = Configuration(context.resources.configuration).apply {
                    setLocale(Locale.forLanguageTag(normalizedLang))
                }
                val localizedContext = context.createConfigurationContext(localizedConfig)
                val langStr = if (normalizedLang == "hi") {
                    localizedContext.getString(R.string.language_name_hi)
                } else {
                    localizedContext.getString(R.string.language_name_en)
                }
                showToast(localizedContext.getString(R.string.language_changed_toast, langStr))
                onDismissProfile()
            },
            onHelpClick = {
                onOpenHelpSupport()
                onDismissProfile()
            },
            onLogoutClick = {
                onDismissProfile()
                onLogoutClick()
            },
            onBalanceClick = {
                onDismissProfile()
                val isGuest = targetUserDocId.isBlank() ||
                    targetUserDocId == "guest_explorer" ||
                    FirebaseAuth.getInstance().currentUser == null
                if (isGuest) {
                    onRequestAuthFeature("wallet")
                } else {
                    onRequestAuthFeature("open_recharge")
                }
            }
        )
    }

    // Notifications Dialog
    if (showNotificationsDialog) {
        val remoteCfg by RemoteConfigManager.configState.collectAsStateWithLifecycle()
        val liveNotice = appConfig?.announcement?.takeIf { it.isNotBlank() }
            ?: remoteCfg.announcementBannerText.takeIf { it.isNotBlank() }
        LaunchedEffect(liveNotice) {
            if (!liveNotice.isNullOrBlank() && liveNotice != lastSeenAnnouncement) {
                userSession.setLastSeenAnnouncement(liveNotice)
                onLastSeenAnnouncementChange(liveNotice)
            }
        }
        HomeNotificationsDialog(
            liveNotice = liveNotice,
            isHindi = isHindi,
            onManageAlerts = {
                onDismissNotifications()
                onNavigate("settings")
            },
            onDismiss = onDismissNotifications
        )
    }
}
