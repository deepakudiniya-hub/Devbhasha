package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.ThankYouModalCard
import com.example.ui.models.AppConfig
import com.example.ui.models.SadhakItem
import com.example.ui.models.WalletTransaction
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.HapticFeedbackHelper
import com.example.utils.PriceLabels
import com.example.utils.SessionType
import com.example.utils.UserSession
import com.example.utils.WalletRepository
import com.example.utils.localizedString
import com.example.viewmodel.CommunityDreamViewModel
import com.example.viewmodel.ConsultationViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    userName: String = "Devotee",
    userId: String = "",
    currentUserId: String = userId,
    appConfig: AppConfig? = null,
    onLogoutClick: () -> Unit = {},
    onThemeToggle: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userSession = remember { UserSession(context) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val targetUserDocId = userId.ifBlank { userSession.getUserId() }

    // Dynamic user state
    var userDisplayName by remember(targetUserDocId, userName) {
        mutableStateOf(
            userName.ifBlank { userSession.getUserName() }
        )
    }
    var userEmail by remember { mutableStateOf("") }
    // Server-authoritative wallet with cache-first StateFlow display (0ms delay).
    val repoBalance by WalletRepository.balanceFlow.collectAsStateWithLifecycle()
    val isSyncingBalance by WalletRepository.isSyncingFlow.collectAsStateWithLifecycle()
    val walletSyncMessage by WalletRepository.syncMessageFlow.collectAsStateWithLifecycle()
    val isFirstRechargeEligible by WalletRepository.isFirstRechargeEligibleFlow.collectAsStateWithLifecycle()
    var walletBalance by remember { mutableStateOf<Double?>(userSession.getCachedWalletBalance()) }
    var walletTransactions by remember { mutableStateOf<List<WalletTransaction>?>(null) }
    LaunchedEffect(repoBalance) {
        if (repoBalance != null) {
            walletBalance = repoBalance
        }
    }
    HomeSessionObservers(
        context = context,
        targetUserDocId = targetUserDocId,
        userSession = userSession,
        userDisplayName = userDisplayName,
        onBalanceUpdate = { walletBalance = it },
        onTransactionsUpdate = { walletTransactions = it },
        onUserEmailUpdate = { userEmail = it },
        onUserDisplayNameUpdate = { userDisplayName = it }
    )
    val freeMins = 0 // free time is server-owned; never tracked or granted on device
    var freeDreamUsed by remember { mutableStateOf(false) }
    var isOfferClaimed by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf(userSession.getLanguage()) }
    var isHindi by remember { mutableStateOf(language == "hi") }

    val consultationVm: ConsultationViewModel = viewModel()

    val consultationState = rememberHomeConsultationState(consultationVm)
    // Navigation View: "today", "sadhak", "remedy", "dreams", "wallet"
    var currentView by consultationState.currentView
    var searchQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    val isNetworkOffline = rememberIsNetworkOffline(context)

    BackHandler(enabled = isSearchFocused || searchQuery.isNotEmpty()) {
        isSearchFocused = false
        searchQuery = ""
    }
    var recentSearches by remember { mutableStateOf(userSession.getRecentSearches()) }
    var customFilterDateMillis by remember { mutableStateOf<Long?>(null) }

    // Sheets & Dialogs
    var showProfileSheet by remember { mutableStateOf(false) }
    var showRechargeSheet by remember { mutableStateOf(false) }
    var showPostRechargeThankYou by remember { mutableStateOf(false) }
    var showPoochhoSheet by remember { mutableStateOf(false) }
    var selectedCategoryId by consultationState.selectedCategoryId
    var selectedCardId by consultationState.selectedCardId
    var showHelpSupportScreen by consultationState.showHelpSupportScreen
    var showGuestAuthSheet by remember { mutableStateOf(false) }
    var guestAuthFeatureContext by remember { mutableStateOf("consultation") }

    // Live Consultations (held in Activity-scoped ViewModel so rotation never kills an active session)
    var activeChatSadhak by consultationState.activeChatSadhak
    // Text pre-filled (not sent) in the chat box when a chat is opened from a topic FAQ question.
    var chatPrefill by consultationState.chatPrefill
    var activeCallingSadhak by consultationState.activeCallingSadhak
    var activeCallingSessionType by consultationState.activeCallingSessionType
    var showPreConsultationWarningSheet by consultationState.showPreConsultationWarningSheet
    var pendingConsultationSadhak by consultationState.pendingConsultationSadhak
    var pendingConsultationType by consultationState.pendingConsultationType

    // Toast Notification Banner State
    var toastMessage by remember { mutableStateOf<String?>(null) }

    fun showToast(msg: String) {
        toastMessage = msg
        coroutineScope.launch {
            delay(2200)
            if (toastMessage == msg) {
                toastMessage = null
            }
        }
    }

    var saadhakList by remember { mutableStateOf<List<SadhakItem>>(emptyList()) }
    var sadhakRefreshTrigger by remember { mutableIntStateOf(0) }
    var isSadhaksLoading by remember { mutableStateOf(true) }
    var sadhaksLoadError by remember { mutableStateOf<String?>(null) }
    var homeInlineTopicId by remember { mutableStateOf<String?>(null) }
    var openDreamComposerOnLaunch by remember { mutableStateOf(false) }

    val appApplication = (context.applicationContext as? android.app.Application)
        ?: (context as? android.app.Activity)?.application
    val homeDreamViewModel: CommunityDreamViewModel? = appApplication?.let { app ->
        viewModel(factory = CommunityDreamViewModel.Factory(app))
    }
    val homeDreamState = if (homeDreamViewModel != null) {
        homeDreamViewModel.uiState.collectAsStateWithLifecycle().value
    } else {
        null
    }

    LaunchedEffect(targetUserDocId, homeDreamViewModel) {
        homeDreamViewModel?.syncUserSession(targetUserDocId)
    }

    var remedyRefreshTrigger by remember { mutableIntStateOf(0) }
    val remedyFeedState = rememberLiveSadhakRemedies(
        context = context,
        userId = targetUserDocId,
        retryKey = remedyRefreshTrigger
    )
    val activeRemedyCount = remember(remedyFeedState.items) { countActiveRemedies(remedyFeedState.items) }
    val totalRemedyCount = remedyFeedState.items.size

    HomeApprovedSadhaksObserver(
        context = context,
        targetUserDocId = targetUserDocId,
        refreshTrigger = sadhakRefreshTrigger,
        isHindi = isHindi,
        onLoadingChange = { isSadhaksLoading = it },
        onErrorChange = { sadhaksLoadError = it },
        onListUpdate = { saadhakList = it }
    )

    HomeRazorpayEffects(
        userDisplayName = userDisplayName,
        isHindi = isHindi,
        showToast = ::showToast,
        onWalletRechargeSuccess = {
            showRechargeSheet = false
            showPostRechargeThankYou = true
        }
    )

    // Call / Chat Session Starter. Price, balance check and debit happen on the
    // server in startSession (see SessionBilling); the client sends no amounts.
    fun handleStartConsultation(sadhak: SadhakItem, type: String, prefill: String = "") {
        startHomeConsultationFlow(
            context = context,
            haptic = haptic,
            sadhak = sadhak,
            type = type,
            prefill = prefill,
            currentView = currentView,
            selectedCategoryId = selectedCategoryId,
            selectedCardId = selectedCardId,
            targetUserDocId = targetUserDocId,
            walletBalance = walletBalance,
            isHindi = isHindi,
            onSetChatPrefill = { chatPrefill = it },
            onShowGuestAuth = { feature ->
                guestAuthFeatureContext = feature
                showGuestAuthSheet = true
            },
            onShowRecharge = { showRechargeSheet = true },
            onShowPreConsultation = { target, mode ->
                pendingConsultationSadhak = target
                pendingConsultationType = mode
                showPreConsultationWarningSheet = true
            },
            showToast = ::showToast
        )
    }

    fun handleClaimTicket() {
        HapticFeedbackHelper.playClick(haptic)
        // Free trial (first dream chat, 5 min, once per phone number) is granted
        // only by the server; nothing is credited on the device.
        isOfferClaimed = true
        showToast(context.localizedString(R.string.home_free_trial_eligibility, isHindi, PriceLabels.FREE_TRIAL_BADGE))
    }

    // Full screen overlays vs main Home Scaffold.
    // Using when/else instead of early return keeps modals (such as showRechargeSheet)
    // functional as overlays while activeChatSadhak remains mounted underneath.
    val currentChatSadhak = activeChatSadhak
    val currentCallingSadhak = activeCallingSadhak
    val hasFullScreenOverlay = showHelpSupportScreen || currentChatSadhak != null || currentCallingSadhak != null
    if (hasFullScreenOverlay) {
        HomeFullScreenOverlay(
            showHelpSupportScreen = showHelpSupportScreen,
            activeChatSadhak = currentChatSadhak,
            activeCallingSadhak = currentCallingSadhak,
            activeCallingSessionType = activeCallingSessionType,
            appConfig = appConfig,
            isHindi = isHindi,
            userId = targetUserDocId,
            userName = userDisplayName,
            walletBalance = walletBalance,
            chatPrefill = chatPrefill,
            onCloseHelpSupport = { showHelpSupportScreen = false },
            onCloseChat = {
                activeChatSadhak = null
                chatPrefill = ""
            },
            onSwitchChatToCall = { sadhak ->
                activeChatSadhak = null
                chatPrefill = ""
                handleStartConsultation(sadhak, "call")
            },
            onEndCall = {
                activeCallingSadhak = null
                activeCallingSessionType = SessionType.CALL_PER_MIN
                chatPrefill = ""
            },
            onLowBalanceCall = {
                activeCallingSadhak = null
                activeCallingSessionType = SessionType.CALL_PER_MIN
                chatPrefill = ""
                showRechargeSheet = true
            },
            onShowRecharge = { showRechargeSheet = true }
        )
    } else {
            BackHandler(enabled = currentView != "today") {
                currentView = "today"
            }

            HomeStatusBarAndTraceEffect(
                currentView = currentView,
                isDarkTheme = LocalDarkTheme.current
            )

            val showDock = currentView in listOf("today", "sadhak", "dreams", "remedy")
            val onlineSadhakCount = remember(saadhakList) { saadhakList.count { it.isOnline } }
            val openWalletSheetOrAuth: () -> Unit = {
                HapticFeedbackHelper.playClick(haptic)
                val isGuestSession = targetUserDocId.isBlank() ||
                    targetUserDocId == "guest_explorer" ||
                    com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
                if (isGuestSession) {
                    guestAuthFeatureContext = "wallet"
                    showGuestAuthSheet = true
                } else {
                    showRechargeSheet = true
                }
            }

            LaunchedEffect(currentView, selectedCardId) {
                if (currentView in setOf("remedy", "topic_faq", "firestore_card")) {
                    com.example.utils.AnalyticsHelper.logScriptureExploration(
                        featureName = currentView,
                        topicOrId = selectedCardId ?: currentView
                    )
                }
            }

            // Main Scaffold in Warm Editorial Ivory & Deep Saffron design system
            Scaffold(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("home_screen"),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                        .testTag("home_content_container")
                ) {
                    val saveableStateHolder = rememberSaveableStateHolder()
                    Crossfade(
                        targetState = currentView,
                        animationSpec = tween(durationMillis = 180),
                        label = "bento_view_animation",
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("home_view_$currentView")
                    ) { view ->
                        saveableStateHolder.SaveableStateProvider(key = view) {
                        HomeMainTabContent(
                            view = view,
                            userSession = userSession,
                            haptic = haptic,
                            targetUserDocId = targetUserDocId,
                            userDisplayName = userDisplayName,
                            userEmail = userEmail,
                            walletBalance = walletBalance,
                            walletTransactions = walletTransactions,
                            isHindi = isHindi,
                            language = language,
                            isFirstRechargeEligible = isFirstRechargeEligible,
                            appConfig = appConfig,
                            searchQuery = searchQuery,
                            homeInlineTopicId = homeInlineTopicId,
                            selectedCardId = selectedCardId,
                            saadhakList = saadhakList,
                            isSadhaksLoading = isSadhaksLoading,
                            sadhaksLoadError = sadhaksLoadError,
                            isNetworkOffline = isNetworkOffline,
                            dreamCount = homeDreamState?.dreams?.size ?: 0,
                            remedyFeedState = remedyFeedState,
                            activeRemedyCount = activeRemedyCount,
                            totalRemedyCount = totalRemedyCount,
                            openDreamComposerOnLaunch = openDreamComposerOnLaunch,
                            onSearchQueryChange = { searchQuery = it },
                            onHomeInlineTopicChange = { homeInlineTopicId = it },
                            onOpenWallet = openWalletSheetOrAuth,
                            onOpenProfile = { showProfileSheet = true },
                            onNavigateView = { currentView = it },
                            onOpenCard = { cardId, targetView ->
                                selectedCardId = cardId
                                currentView = targetView
                            },
                            onOpenDreamComposer = {
                                openDreamComposerOnLaunch = true
                                currentView = "dreams"
                            },
                            onComposerOpened = { openDreamComposerOnLaunch = false },
                            onRetrySadhaks = { sadhakRefreshTrigger++ },
                            onRetryRemedies = { remedyRefreshTrigger++ },
                            onShowGuestAuth = { feature ->
                                guestAuthFeatureContext = feature
                                showGuestAuthSheet = true
                            },
                            onShowRechargeSheet = { showRechargeSheet = true },
                            onShowHelpSupport = { showHelpSupportScreen = true },
                            onLogoutClick = onLogoutClick,
                            onThemeToggle = onThemeToggle,
                            onSetChatPrefill = { chatPrefill = it },
                            onStartConsultation = ::handleStartConsultation,
                            showToast = ::showToast
                        )
                    }
                }

            // 5-Tab Floating Bottom Navigation Bar with elevated center Poocha action
            if (showDock) {
                BentoEditorialDock(
                    currentTab = if (showPoochhoSheet) "poocha" else currentView,
                    onTabSelect = { tab ->
                        if (tab == "poocha") {
                            showPoochhoSheet = true
                        } else {
                            currentView = tab
                        }
                    },
                    onlineSadhakCount = onlineSadhakCount,
                    isHindi = isHindi,
                    language = language,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .testTag("home_bottom_dock")
                )
            }

            HomeToastBanner(
                toastMessage = toastMessage,
                showDock = showDock,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .testTag("home_toast_banner")
            )
        }
    }
    }

    HomeModalOverlays(
        context = context,
        userSession = userSession,
        targetUserDocId = targetUserDocId,
        userDisplayName = userDisplayName,
        userEmail = userEmail,
        walletBalance = walletBalance,
        freeMins = freeMins,
        language = language,
        isHindi = isHindi,
        isFirstRechargeEligible = isFirstRechargeEligible,
        isSyncingBalance = isSyncingBalance,
        walletSyncMessage = walletSyncMessage,
        saadhakList = saadhakList,
        selectedCategoryId = selectedCategoryId,
        onClearSelectedCategory = { selectedCategoryId = null },
        chatPrefill = chatPrefill,
        onClearChatPrefill = { chatPrefill = "" },
        pendingConsultationSadhak = pendingConsultationSadhak,
        pendingConsultationType = pendingConsultationType,
        showPreConsultationWarningSheet = showPreConsultationWarningSheet,
        onDismissPreConsultation = {
            showPreConsultationWarningSheet = false
            pendingConsultationSadhak = null
        },
        onConfirmPreConsultation = { sadhak, type, sessionType ->
            showPreConsultationWarningSheet = false
            pendingConsultationSadhak = null
            if (type == "chat") {
                activeChatSadhak = sadhak
            } else {
                activeCallingSessionType = sessionType ?: SessionType.CALL_PER_MIN
                activeCallingSadhak = sadhak
            }
        },
        showGuestAuthSheet = showGuestAuthSheet,
        guestAuthFeatureContext = guestAuthFeatureContext,
        onDismissGuestAuth = { showGuestAuthSheet = false },
        onRequestAuthFeature = { feature ->
            if (feature == "open_recharge") {
                showRechargeSheet = true
            } else {
                guestAuthFeatureContext = feature
                showGuestAuthSheet = true
            }
        },
        showRechargeSheet = showRechargeSheet,
        onDismissRecharge = { showRechargeSheet = false },
        showPoochhoSheet = showPoochhoSheet,
        onDismissPoochho = { showPoochhoSheet = false },
        showProfileSheet = showProfileSheet,
        onDismissProfile = { showProfileSheet = false },
        onNavigate = { route -> currentView = route },
        onOpenHelpSupport = { showHelpSupportScreen = true },
        onLanguageUpdated = { normalized ->
            language = normalized
            isHindi = (normalized == "hi")
        },
        onStartConsultation = { sadhak, mode, note -> handleStartConsultation(sadhak, mode, note) },
        onLogoutClick = onLogoutClick,
        showToast = { msg -> showToast(msg) }
    )

    if (showPostRechargeThankYou) {
        ThankYouModalCard(
            title = context.localizedString(R.string.thank_you_recharge_title, isHindi),
            body = context.localizedString(R.string.thank_you_recharge_body, isHindi),
            primaryLabel = context.localizedString(R.string.thank_you_recharge_primary, isHindi),
            onPrimaryClick = { showPostRechargeThankYou = false },
            onDismiss = { showPostRechargeThankYou = false },
            isHindi = isHindi,
            cardTestTag = "post_recharge_thank_you_card"
        )
    }
}
