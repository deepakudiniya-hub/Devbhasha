package com.example.ui.screens

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.R
import com.example.ui.models.AppConfig
import com.example.ui.models.SadhakItem
import com.example.ui.models.WalletTransaction
import com.example.utils.HapticFeedbackHelper
import com.example.utils.UserSession
import com.example.utils.localizedString

@Composable
internal fun HomeMainTabContent(
    view: String,
    userSession: UserSession,
    haptic: HapticFeedback,
    targetUserDocId: String,
    userDisplayName: String,
    userEmail: String,
    walletBalance: Double?,
    walletTransactions: List<WalletTransaction>?,
    isHindi: Boolean,
    language: String,
    isFirstRechargeEligible: Boolean,
    appConfig: AppConfig?,
    searchQuery: String,
    homeInlineTopicId: String?,
    selectedCardId: String?,
    saadhakList: List<SadhakItem>,
    isSadhaksLoading: Boolean,
    sadhaksLoadError: String?,
    isNetworkOffline: Boolean,
    dreamCount: Int,
    remedyFeedState: RemedyFeedState,
    activeRemedyCount: Int,
    totalRemedyCount: Int,
    openDreamComposerOnLaunch: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onHomeInlineTopicChange: (String?) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenProfile: () -> Unit,
    onNavigateView: (String) -> Unit,
    onOpenCard: (String, String) -> Unit,
    onOpenDreamComposer: () -> Unit,
    onComposerOpened: () -> Unit,
    onRetrySadhaks: () -> Unit,
    onRetryRemedies: () -> Unit,
    onShowGuestAuth: (String) -> Unit,
    onShowRechargeSheet: () -> Unit,
    onShowHelpSupport: () -> Unit,
    onLogoutClick: () -> Unit,
    onThemeToggle: ((Boolean) -> Unit)?,
    onSetChatPrefill: (String) -> Unit,
    onStartConsultation: (SadhakItem, String, String) -> Unit,
    showToast: (String) -> Unit
) {
    val context = LocalContext.current
    when (view) {
        "today" -> {
            HomeTodayTabContent(
                userSession = userSession,
                haptic = haptic,
                userDisplayName = userDisplayName,
                walletBalance = walletBalance,
                isHindi = isHindi,
                isFirstRechargeEligible = isFirstRechargeEligible,
                activeAnnouncementOverride = appConfig?.announcement,
                searchQuery = searchQuery,
                homeInlineTopicId = homeInlineTopicId,
                saadhakList = saadhakList,
                isSadhaksLoading = isSadhaksLoading,
                sadhaksLoadError = sadhaksLoadError,
                onRetrySadhaks = onRetrySadhaks,
                dreamCount = dreamCount,
                activeRemedyCount = activeRemedyCount,
                totalRemedyCount = totalRemedyCount,
                onSearchQueryChange = onSearchQueryChange,
                onHomeInlineTopicChange = onHomeInlineTopicChange,
                onOpenWallet = onOpenWallet,
                onOpenProfile = onOpenProfile,
                onNavigateView = onNavigateView,
                onOpenCard = onOpenCard,
                onOpenDreamComposer = onOpenDreamComposer,
                onClaimFirstRecharge = {
                    if (userSession.isAuthenticatedUser()) {
                        onShowRechargeSheet()
                    } else {
                        onShowGuestAuth("wallet")
                    }
                },
                onStartConsultation = { sadhak, mode -> onStartConsultation(sadhak, mode, "") }
            )
        }

        "sadhak" -> {
            SadhakScreen(
                sadhakList = saadhakList,
                onChatClick = { sadhak -> onStartConsultation(sadhak, "chat", "") },
                onCallClick = { sadhak -> onStartConsultation(sadhak, "call", "") },
                onSessionClick = { sadhak -> onStartConsultation(sadhak, "session", "") },
                onRetry = onRetrySadhaks,
                userName = userDisplayName,
                walletBalance = walletBalance,
                onAddBalance = onOpenWallet,
                onProfileClick = {
                    HapticFeedbackHelper.playClick(haptic)
                    onOpenProfile()
                },
                onRequestReviewsSignIn = { onShowGuestAuth("reviews") },
                isHindi = isHindi,
                isLoading = isSadhaksLoading,
                loadError = sadhaksLoadError,
                isOffline = isNetworkOffline,
                isFirstRechargeEligible = isFirstRechargeEligible || !userSession.isAuthenticatedUser(),
                onClaimFirstRecharge = onShowRechargeSheet,
                modifier = Modifier.testTag("home_tab_sadhak")
            )
        }

        "remedy" -> {
            BentoEditorialRemedyScreen(
                isHindi = isHindi,
                language = language,
                userName = userDisplayName,
                walletBalance = walletBalance,
                onWalletClick = onOpenWallet,
                onProfileClick = {
                    HapticFeedbackHelper.playClick(haptic)
                    onOpenProfile()
                },
                remedyState = remedyFeedState,
                onRetry = onRetryRemedies,
                onConsultSadhakClick = { onNavigateView("sadhak") },
                onFollowUpClick = { remedy ->
                    val targetSadhak = saadhakList.firstOrNull {
                        it.id == remedy.providerId
                    } ?: saadhakList.firstOrNull { it.isOnline }
                        ?: saadhakList.firstOrNull()
                    if (targetSadhak != null) {
                        val title = remedy.remedyTitle.ifBlank {
                            context.localizedString(R.string.remedy_default_title, isHindi)
                        }
                        val prefill = context.localizedString(R.string.remedy_follow_up_prefill, isHindi, title)
                        onStartConsultation(targetSadhak, "chat", prefill)
                    } else {
                        onNavigateView("sadhak")
                        showToast(context.localizedString(R.string.topic_faq_no_verified_sadhaks, isHindi))
                    }
                },
                onShowMessage = showToast,
                modifier = Modifier.testTag("home_tab_remedy")
            )
        }

        "dreams" -> {
            DreamFeedScreen(
                userId = targetUserDocId,
                userName = userDisplayName,
                onBackClick = { onNavigateView("today") },
                onAskSadhakPrivate = { dreamText ->
                    val firstSadhak = saadhakList.firstOrNull { it.isOnline } ?: saadhakList.firstOrNull()
                    if (firstSadhak != null) {
                        onStartConsultation(firstSadhak, "chat", dreamText)
                    } else {
                        onNavigateView("sadhak")
                        showToast(context.localizedString(R.string.home_select_sadhak_dream, isHindi))
                    }
                },
                onRequestLogin = { onShowGuestAuth("consultation") },
                walletBalance = walletBalance,
                onWalletClick = onOpenWallet,
                onProfileClick = {
                    HapticFeedbackHelper.playClick(haptic)
                    onOpenProfile()
                },
                showTopAppBar = false,
                openComposerOnLaunch = openDreamComposerOnLaunch,
                onComposerOpened = onComposerOpened,
                isHindiOverride = isHindi,
                modifier = Modifier.testTag("home_tab_dreams")
            )
        }

        else -> {
            HomeSecondaryDestination(
                view = view,
                targetUserDocId = targetUserDocId,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                userSession = userSession,
                walletBalance = walletBalance,
                walletTransactions = walletTransactions,
                isFirstRechargeEligible = isFirstRechargeEligible,
                selectedCardId = selectedCardId,
                saadhakList = saadhakList,
                isHindi = isHindi,
                language = language,
                onNavigateView = onNavigateView,
                onShowGuestAuth = onShowGuestAuth,
                onShowRechargeSheet = onShowRechargeSheet,
                onShowHelpSupport = onShowHelpSupport,
                onLogoutClick = onLogoutClick,
                onThemeToggle = onThemeToggle,
                onSetChatPrefill = onSetChatPrefill,
                onStartConsultation = { sadhak, mode -> onStartConsultation(sadhak, mode, "") }
            )
        }
    }
}
