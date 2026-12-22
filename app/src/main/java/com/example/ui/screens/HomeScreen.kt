package com.example.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GuestAuthPromptBottomSheet
import com.example.ui.components.PreConsultationDisclaimerBottomSheet
import com.example.ui.components.VedicAnimatedSearchBar
import com.example.ui.models.*
import com.example.ui.theme.*
import com.example.utils.DreamSubmitter
import com.example.utils.DreamSubmitResult
import com.example.utils.HapticFeedbackHelper
import com.example.utils.PaymentResultEvent
import com.example.utils.RazorpayPaymentManager
import com.example.utils.UserManager
import com.example.utils.UserSession
import com.example.utils.WalletRepository
import com.example.utils.PriceLabels
import com.example.utils.SessionType
import com.example.utils.SessionBilling
import com.example.utils.SessionBillingException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import coil.compose.AsyncImage
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.utils.RemedyProgressStore
import com.example.utils.SaralUpayCatalog
import com.example.viewmodel.CommunityDreamViewModel
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.layout.ContentScale

import com.google.firebase.firestore.Query
import com.example.ui.models.AppConfig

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
    var walletTransactions by remember { mutableStateOf<List<WalletTransaction>>(emptyList()) }
    LaunchedEffect(repoBalance) {
        if (repoBalance != null) {
            walletBalance = repoBalance
        }
    }
    DisposableEffect(targetUserDocId) {
        val reg = runCatching {
            WalletRepository.primeFromCache(targetUserDocId, userSession.getCachedWalletBalance())
            RazorpayPaymentManager.recoverPendingVerification(context, targetUserDocId)
            WalletRepository.observeBalance(targetUserDocId) {
                walletBalance = it
                if (!WalletRepository.isSyncingFlow.value) {
                    userSession.setCachedWalletBalance(it)
                }
            }
        }.onFailure {
            android.util.Log.e("HomeScreen", "Failed to start balance observer", it)
        }.getOrNull()
        val txReg = runCatching {
            WalletRepository.observeTransactions(targetUserDocId) {
                walletTransactions = it
            }
        }.onFailure {
            android.util.Log.e("HomeScreen", "Failed to start wallet transaction observer", it)
        }.getOrNull()
        val authUser = runCatching {
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        }.getOrNull()
        val authUid = authUser?.uid ?: ""
        val userDocReg = if (authUser != null && authUid.isNotBlank() && authUid != "guest_explorer") {
            authUser.email?.trim()?.takeIf { it.isNotBlank() }?.let { userEmail = it }
            if (userDisplayName.isBlank() || userDisplayName in listOf("Devotee", "Sadhak", "Guest", "अतिथि")) {
                val authFallback = authUser.displayName?.trim()?.takeIf { it.isNotBlank() }
                    ?: authUser.email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }
                    ?: authUser.phoneNumber?.trim()?.takeIf { it.isNotBlank() }
                if (!authFallback.isNullOrBlank()) {
                    userDisplayName = authFallback
                }
            }
            runCatching {
                com.example.utils.FirestoreProvider.get(context).collection("users").document(authUid)
                    .addSnapshotListener { snap, _ ->
                        if (snap != null && snap.exists()) {
                            val remoteName = (snap.getString("userName") ?: snap.getString("name"))?.trim().orEmpty()
                            if (remoteName.isNotBlank() && remoteName !in listOf("Devotee", "Sadhak", "Guest", "अतिथि")) {
                                userDisplayName = remoteName
                                if (userSession.getUserName() != remoteName) {
                                    userSession.saveUserSession(
                                        userName = remoteName,
                                        isLoggedIn = true,
                                        userId = authUid,
                                        phoneNumber = authUser.phoneNumber ?: userSession.getPhoneNumber()
                                    )
                                }
                            }
                            val remoteAvatar = snap.getString("avatarId")?.trim().orEmpty()
                            if (remoteAvatar.isNotBlank() && remoteAvatar != com.example.utils.UserSessionViewModel.globalAvatarIdFlow.value) {
                                userSession.setAvatarId(remoteAvatar)
                            }
                        }
                    }
            }.onFailure {
                android.util.Log.e("HomeScreen", "Failed to start user profile listener", it)
            }.getOrNull()
        } else null
        onDispose {
            reg?.remove()
            txReg?.remove()
            userDocReg?.remove()
        }
    }
    val freeMins = 0 // free time is server-owned; never tracked or granted on device
    var freeDreamUsed by remember { mutableStateOf(false) }
    var isOfferClaimed by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf(userSession.getLanguage()) }
    var isHindi by remember { mutableStateOf(language == "hi") }

    // Navigation View: "today", "sadhak", "remedy", "dreams", "wallet"
    var currentView by remember { mutableStateOf("today") }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = isSearchFocused || searchQuery.isNotEmpty()) {
        isSearchFocused = false
        searchQuery = ""
    }
    var recentSearches by remember { mutableStateOf(userSession.getRecentSearches()) }
    var customFilterDateMillis by remember { mutableStateOf<Long?>(null) }

    // Sheets & Dialogs
    var showProfileSheet by remember { mutableStateOf(false) }
    var showRechargeSheet by remember { mutableStateOf(false) }
    var showBookingSheet by remember { mutableStateOf(false) }
    var showLogDreamDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showPoochhoSheet by remember { mutableStateOf(false) }
    var showDreamsModalSheet by remember { mutableStateOf(false) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var editedNameInput by remember { mutableStateOf("") }
    var newDreamText by remember { mutableStateOf("") }
    var showHelpSupportScreen by remember { mutableStateOf(false) }
    var showGuestAuthSheet by remember { mutableStateOf(false) }
    var guestAuthFeatureContext by remember { mutableStateOf("consultation") }

    // Live Consultations
    var activeChatSadhak by remember { mutableStateOf<SadhakItem?>(null) }
    // Text pre-filled (not sent) in the chat box when a chat is opened from a topic FAQ question.
    var chatPrefill by remember { mutableStateOf("") }
    var activeCallingSadhak by remember { mutableStateOf<SadhakItem?>(null) }
    var activeCallingSessionType by remember { mutableStateOf(SessionType.CALL_PER_MIN) }
    var showPreConsultationWarningSheet by remember { mutableStateOf(false) }
    var pendingConsultationSadhak by remember { mutableStateOf<SadhakItem?>(null) }
    var pendingConsultationType by remember { mutableStateOf("chat") }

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

    val initialDreams = emptyList<DreamJournalEntry>()

    var saadhakList by remember { mutableStateOf<List<SadhakItem>>(emptyList()) }
    var sadhakRefreshTrigger by remember { mutableIntStateOf(0) }
    var isSadhaksLoading by remember { mutableStateOf(true) }
    var sadhaksLoadError by remember { mutableStateOf<String?>(null) }
    var homeInlineTopicId by remember { mutableStateOf<String?>(null) }
    var openDreamComposerOnLaunch by remember { mutableStateOf(false) }
    var dreamList by remember { mutableStateOf(initialDreams) }

    val appApplication = context.applicationContext as android.app.Application
    val homeDreamViewModel: CommunityDreamViewModel = viewModel(
        factory = CommunityDreamViewModel.Factory(appApplication)
    )
    val homeDreamState by homeDreamViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(targetUserDocId) {
        homeDreamViewModel.syncUserSession(targetUserDocId)
    }

    LaunchedEffect(Unit) {
        RemedyProgressStore.ensureLoaded(context)
    }
    val completedRemedyIds by RemedyProgressStore.completedIds.collectAsStateWithLifecycle()

    // Live listener for sadhaks across sadhaks and providers collections
    DisposableEffect(context, targetUserDocId, sadhakRefreshTrigger) {
        isSadhaksLoading = true
        sadhaksLoadError = null
        val listener = runCatching {
            com.example.utils.SadhakRepository.observeOnlineSadhaks(
                context = context,
                onUpdate = { onlineList ->
                    saadhakList = onlineList
                    isSadhaksLoading = false
                    sadhaksLoadError = null
                },
                onError = { err ->
                    android.util.Log.e("HomeScreen", "Error observing online sadhaks", err)
                    isSadhaksLoading = false
                    sadhaksLoadError = err?.localizedMessage
                        ?: if (isHindi) "साधक सूची लोड नहीं हो सकी।" else "Unable to load Sadhaks right now."
                }
            )
        }.onFailure { err ->
            android.util.Log.e("HomeScreen", "Failed to start online sadhaks listener", err)
            isSadhaksLoading = false
            sadhaksLoadError = err.localizedMessage
                ?: if (isHindi) "साधक सूची लोड नहीं हो सकी।" else "Unable to load Sadhaks right now."
        }.getOrNull()
        onDispose { listener?.remove() }
    }

    // Warm up Razorpay on an idle frame after Home renders (skipped on emulators inside preload).
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching {
            val appCtx = context.applicationContext
            val queue = android.os.Looper.myQueue()
            val idleHandler = android.os.MessageQueue.IdleHandler {
                runCatching { RazorpayPaymentManager.preload(appCtx) }
                    .onFailure { android.util.Log.e("HomeScreen", "Razorpay idle preload failed", it) }
                false
            }
            queue.addIdleHandler(idleHandler)
        }.onFailure {
            android.util.Log.e("HomeScreen", "Failed to schedule Razorpay idle preload", it)
        }
    }

    // Listen to Razorpay
    LaunchedEffect(Unit) {
        RazorpayPaymentManager.paymentEvents.collect { event ->
            when (event) {
                is PaymentResultEvent.Success -> {
                    if (event.purpose == "dream_matlab") {
                        val text = event.dreamText.trim()
                        if (text.isNotBlank()) {
                            // Wallet was credited by the verified payment; the server
                            // now bills the dream session itself (no client amount).
                            val submitRes = DreamSubmitter.submitDream(
                                userName = userDisplayName,
                                dreamText = text,
                                type = SessionType.DREAM_CHAT
                            )
                            when (submitRes) {
                                is DreamSubmitResult.Success -> {
                                    showToast("Payment successful! Dream sent to Sadhak '${submitRes.sadhakName}'.")
                                }
                                is DreamSubmitResult.NoVerifiedSadhak -> {
                                    showToast("Payment successful! Funds added to wallet. No Sadhak is currently online.")
                                }
                                is DreamSubmitResult.InsufficientBalance -> {
                                    showToast("Payment successful! Funds added to wallet. Please resend dream.")
                                }
                                is DreamSubmitResult.Error -> {
                                    showToast("Payment successful! Funds added to wallet. Error submitting dream: ${submitRes.message}")
                                }
                            }
                        }
                    } else {
                        showToast("Payment Successful: ${event.transactionId}")
                    }
                }
                is PaymentResultEvent.PendingSync -> {
                    showToast(event.message)
                }
                is PaymentResultEvent.PendingSync -> {
                    showToast(event.message)
                }
                is PaymentResultEvent.Error -> {
                    showToast("Payment Error: ${event.errorMessage}")
                }
            }
        }
    }

    // Call / Chat Session Starter. Price, balance check and debit happen on the
    // server in startSession (see SessionBilling); the client sends no amounts.
    val handleStartConsultation: (SadhakItem, String) -> Unit = handleStartConsultation@{ sadhak, type ->
        HapticFeedbackHelper.playClick(haptic)
        if (!sadhak.isOnline && (type == "chat" || type == "call")) {
            showToast(
                if (isHindi) "यह साधक अभी ऑफ़लाइन हैं। कृपया ऑनलाइन साधक चुनें या सत्र बुक करें।"
                else "This Sadhak is currently offline. Please select an online Sadhak or book a session."
            )
            return@handleStartConsultation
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
            guestAuthFeatureContext = type
            showGuestAuthSheet = true
        } else {
            val minRequired = when (type) {
                "chat" -> com.example.utils.Pricing.clampPerMinRate(sadhak.chatPricePerMin).toDouble()
                "session" -> (if (sadhak.sessionPrice30Min <= 0) com.example.utils.Pricing.MIN_SESSION_30_RUPEES else com.example.utils.Pricing.clampSession30Price(sadhak.sessionPrice30Min)).toDouble()
                else -> com.example.utils.Pricing.clampPerMinRate(sadhak.callPricePerMin).toDouble()
            }
            val currentBalance = walletBalance ?: 0.0
            if (currentBalance < minRequired) {
                showToast(
                    if (isHindi) "परामर्श शुरू करने के लिए न्यूनतम ₹${minRequired.toInt()} बैलेंस आवश्यक है। कृपया रिचार्ज करें।"
                    else "Minimum ₹${minRequired.toInt()} wallet balance required to start consultation. Please recharge."
                )
                showRechargeSheet = true
            } else if (userSession.isConsultationDisclaimerDismissed()) {
                when (type) {
                    "chat" -> activeChatSadhak = sadhak
                    "session" -> {
                        activeCallingSessionType = SessionType.SESSION_30
                        activeCallingSadhak = sadhak
                    }
                    else -> {
                        activeCallingSessionType = SessionType.CALL_PER_MIN
                        activeCallingSadhak = sadhak
                    }
                }
            } else {
                pendingConsultationSadhak = sadhak
                pendingConsultationType = type
                showPreConsultationWarningSheet = true
            }
        }
    }

    fun handleClaimTicket() {
        HapticFeedbackHelper.playClick(haptic)
        // Free trial (first dream chat, 5 min, once per phone number) is granted
        // only by the server; nothing is credited on the device.
        isOfferClaimed = true
        showToast("${PriceLabels.FREE_TRIAL_BADGE} — पात्रता सत्र शुरू होने पर जाँची जाएगी")
    }

    // Log Dream Dialog
    if (showLogDreamDialog) {
        AlertDialog(
            onDismissRequest = { showLogDreamDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Log Dream",
                    fontFamily = com.example.ui.theme.ManropeHindFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column {
                    Text(
                        text = "Describe the scenes, symbols, and emotions in your dream:",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newDreamText,
                        onValueChange = { newDreamText = it },
                        placeholder = { Text("Write your dream details...", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.fillMaxWidth().height(115.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val text = newDreamText.trim()
                        if (text.isNotBlank()) {
                            val newEntry = DreamJournalEntry(
                                id = "dream_" + System.currentTimeMillis(),
                                title = text.take(42),
                                datePhase = "Today",
                                description = text,
                                tag = "Auspicious",
                                tags = listOf("#lucid", "#spiritual"),
                                timestamp = System.currentTimeMillis()
                            )
                            dreamList = listOf(newEntry) + dreamList
                            newDreamText = ""
                            showLogDreamDialog = false
                            com.example.utils.AnalyticsHelper.logDreamRecorded(
                                source = "home_dream_dialog",
                                isAnonymous = false,
                                categoryTag = "Auspicious"
                            )
                            showToast("Dream saved successfully")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Save",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Dream", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogDreamDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Edit Name Dialog
    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Edit Profile Name",
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column {
                    Text(
                        text = "Enter your sacred name or preferred name for consultations:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = editedNameInput,
                        onValueChange = { editedNameInput = it },
                        placeholder = { Text("e.g. Rahul Sharma", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = editedNameInput.trim()
                        if (trimmed.isNotBlank()) {
                            userDisplayName = trimmed
                            UserSession(context).saveUserSession(
                                userName = trimmed,
                                isLoggedIn = true,
                                userId = targetUserDocId,
                                phoneNumber = userSession.getPhoneNumber()
                            )
                            UserManager.initializeOrSyncUser(
                                uid = targetUserDocId,
                                userName = trimmed,
                                phoneNumber = userSession.getPhoneNumber(),
                                email = userEmail
                            )
                            showToast("Name updated to $trimmed")
                            showEditNameDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Name")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Full screen overlays vs main Home Scaffold.
    // Using when/else instead of early return keeps modals (such as showRechargeSheet)
    // functional as overlays while activeChatSadhak remains mounted underneath.
    val currentChatSadhak = activeChatSadhak
    val currentCallingSadhak = activeCallingSadhak
    when {
        showHelpSupportScreen -> {
            HelpSupportScreen(
                onBack = { showHelpSupportScreen = false },
                appConfig = appConfig
            )
        }

        currentChatSadhak != null -> {
            LiveChatRoomScreen(
                sadhak = currentChatSadhak,
                isHindi = isHindi,
                userId = targetUserDocId,
                userName = userDisplayName,
                walletBalance = walletBalance ?: 0.0,
                onCloseChat = {
                    activeChatSadhak = null
                    chatPrefill = ""
                },
                onStartCall = {
                    activeChatSadhak = null
                    chatPrefill = ""
                    activeCallingSadhak = currentChatSadhak
                },
                onLowBalance = {
                    showRechargeSheet = true
                },
                onAddBalance = {
                    showRechargeSheet = true
                },
                initialMessage = chatPrefill
            )
        }

        currentCallingSadhak != null -> {
            LiveAudioCallScreen(
                sadhak = currentCallingSadhak,
                isHindi = isHindi,
                userId = targetUserDocId,
                userName = userDisplayName,
                walletBalance = walletBalance,
                sessionType = activeCallingSessionType,
                onEndCall = {
                    activeCallingSadhak = null
                    activeCallingSessionType = SessionType.CALL_PER_MIN
                },
                onLowBalance = {
                    activeCallingSadhak = null
                    activeCallingSessionType = SessionType.CALL_PER_MIN
                    showRechargeSheet = true
                }
            )
        }

        else -> {
            BackHandler(enabled = currentView != "today") {
                currentView = "today"
            }

            // Edge-to-edge background across all views: sync status bar icons with theme, and track screen render metrics.
            val hostView = androidx.compose.ui.platform.LocalView.current
            val isDarkTheme = LocalDarkTheme.current
            if (!hostView.isInEditMode) {
                DisposableEffect(currentView, isDarkTheme) {
                    val activity = hostView.context as? Activity
                    com.example.utils.PerformanceMonitor.startScreenRenderTrace(
                        screenName = "home_$currentView",
                        activity = activity
                    )
                    val window = activity?.window
                    val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, hostView) }
                    val previous = controller?.isAppearanceLightStatusBars
                    controller?.isAppearanceLightStatusBars = !isDarkTheme
                    onDispose {
                        com.example.utils.PerformanceMonitor.stopScreenRenderTrace(
                            screenName = "home_$currentView",
                            activity = activity
                        )
                        if (controller != null && previous != null) controller.isAppearanceLightStatusBars = previous
                    }
                }
            }

            val showDock = currentView in listOf("today", "sadhak", "dreams", "remedy", "pooja")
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

            // Main Scaffold in Warm Editorial Ivory & Deep Saffron design system
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                ) {
                    val saveableStateHolder = rememberSaveableStateHolder()
                    Crossfade(
                        targetState = currentView,
                        animationSpec = tween(durationMillis = 180),
                        label = "bento_view_animation",
                        modifier = Modifier.fillMaxSize()
                    ) { view ->
                        saveableStateHolder.SaveableStateProvider(key = view) {
                        when (view) {
                            "today" -> {
                                val remoteConfig by com.example.utils.RemoteConfigManager.configState.collectAsStateWithLifecycle()
                                val activeAnnouncement = appConfig?.announcement?.takeIf { it.isNotBlank() }
                                    ?: remoteConfig.announcementBannerText.takeIf { it.isNotBlank() }
                                val trimmedQuery = searchQuery.trim()
                                val matchedTopics = remember(trimmedQuery, isHindi) {
                                    if (trimmedQuery.isBlank()) emptyList()
                                    else HomeLifeTopics.filter { topic ->
                                        topic.labelEn.contains(trimmedQuery, ignoreCase = true) ||
                                            topic.labelHi.contains(trimmedQuery, ignoreCase = true) ||
                                            topic.id.contains(trimmedQuery, ignoreCase = true)
                                    }
                                }
                                val matchedSadhaks = remember(trimmedQuery, saadhakList) {
                                    if (trimmedQuery.isBlank()) emptyList()
                                    else saadhakList.filter { sadhak ->
                                        sadhak.nameEn.contains(trimmedQuery, ignoreCase = true) ||
                                            sadhak.nameHi.contains(trimmedQuery, ignoreCase = true) ||
                                            sadhak.titleEn.contains(trimmedQuery, ignoreCase = true) ||
                                            sadhak.titleHi.contains(trimmedQuery, ignoreCase = true)
                                    }
                                }
                                val hasSearchMatches = matchedTopics.isNotEmpty() || matchedSadhaks.isNotEmpty()

                                LaunchedEffect(currentView, selectedCardId) {
                                    if (currentView in setOf("remedy", "panchang", "pooja", "japa", "topic_faq", "firestore_card", "guidance", "family", "tarot", "health", "guidance_milan", "match", "negativity", "pitr")) {
                                        com.example.utils.AnalyticsHelper.logScriptureExploration(
                                            featureName = currentView,
                                            topicOrId = selectedCardId ?: currentView
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                ) {
                                    // 1. Pinned Editorial Header with solid background & statusBarsPadding
                                    // so scrolling content never overlaps status bar icons or clock.
                                    EditorialHomeHeader(
                                        userName = userDisplayName,
                                        balanceAmount = walletBalance,
                                        isHindi = isHindi,
                                        onWalletClick = openWalletSheetOrAuth,
                                        onNotificationClick = {
                                            HapticFeedbackHelper.playClick(haptic)
                                            showNotificationsDialog = true
                                        },
                                        onProfileClick = {
                                            HapticFeedbackHelper.playClick(haptic)
                                            showProfileSheet = true
                                        },
                                        hasUnreadNotifications = !activeAnnouncement.isNullOrBlank()
                                    )

                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .testTag("home_lazy_column"),
                                        contentPadding = PaddingValues(top = 4.dp, bottom = 128.dp)
                                    ) {
                                        // 2. Search Pill
                                        item(key = "home_search_pill") {
                                            EditorialSearchPill(
                                                query = searchQuery,
                                                onQueryChange = { searchQuery = it },
                                                isHindi = isHindi
                                            )
                                        }

                                    // Inline search results or empty-match card with Clear button
                                    if (trimmedQuery.isNotBlank()) {
                                        item(key = "home_search_results") {
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = if (LocalDarkTheme.current) MaterialTheme.colorScheme.surfaceContainerLow else CardSurface,
                                                border = BorderStroke(1.dp, if (LocalDarkTheme.current) MaterialTheme.colorScheme.outlineVariant else HairlineBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 20.dp, vertical = 12.dp)
                                                    .testTag("home_search_results_card")
                                            ) {
                                                if (!hasSearchMatches) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = if (isHindi) "\"$trimmedQuery\" के लिए कोई परिणाम नहीं।" else "No matches for \"$trimmedQuery\".",
                                                            fontFamily = ManropeHindFontFamily,
                                                            fontSize = 13.5.sp,
                                                            color = if (LocalDarkTheme.current) MaterialTheme.colorScheme.onSurfaceVariant else MutedInk,
                                                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                                                        )
                                                        TextButton(
                                                            onClick = { searchQuery = "" },
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .testTag("home_search_empty_clear")
                                                        ) {
                                                            Text(
                                                                text = if (isHindi) "साफ़ करें" else "Clear",
                                                                fontFamily = ManropeHindFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(14.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        if (matchedTopics.isNotEmpty()) {
                                                            Text(
                                                                text = if (isHindi) "विषय" else "Topics",
                                                                fontFamily = ManropeHindFontFamily,
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            matchedTopics.forEach { topic ->
                                                                Surface(
                                                                    shape = RoundedCornerShape(12.dp),
                                                                    color = if (LocalDarkTheme.current) MaterialTheme.colorScheme.surfaceVariant else SoftContainer,
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .heightIn(min = 48.dp)
                                                                        .clip(RoundedCornerShape(12.dp))
                                                                        .clickable {
                                                                            userSession.addRecentSearch(trimmedQuery)
                                                                            searchQuery = ""
                                                                            selectedCardId = topic.id
                                                                            currentView = if (topic.id in com.example.utils.TopicFaqContent.topicIds) "topic_faq" else "firestore_card"
                                                                        }
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = topic.icon,
                                                                            contentDescription = null,
                                                                            tint = MaterialTheme.colorScheme.primary,
                                                                            modifier = Modifier.size(18.dp)
                                                                        )
                                                                        Text(
                                                                            text = if (isHindi) topic.labelHi else topic.labelEn,
                                                                            fontFamily = ManropeHindFontFamily,
                                                                            fontSize = 14.sp,
                                                                            fontWeight = FontWeight.SemiBold,
                                                                            color = MaterialTheme.colorScheme.onSurface
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        if (matchedSadhaks.isNotEmpty()) {
                                                            Text(
                                                                text = if (isHindi) "सत्यापित साधक" else "Verified Sadhaks",
                                                                fontFamily = ManropeHindFontFamily,
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            matchedSadhaks.take(4).forEach { sadhak ->
                                                                val sName = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
                                                                Surface(
                                                                    shape = RoundedCornerShape(12.dp),
                                                                    color = if (LocalDarkTheme.current) MaterialTheme.colorScheme.surfaceVariant else SoftContainer,
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .heightIn(min = 48.dp)
                                                                        .clip(RoundedCornerShape(12.dp))
                                                                        .clickable {
                                                                            userSession.addRecentSearch(trimmedQuery)
                                                                            searchQuery = ""
                                                                            handleStartConsultation(sadhak, "chat")
                                                                        }
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                                    ) {
                                                                        Text(
                                                                            text = sName,
                                                                            fontFamily = ManropeHindFontFamily,
                                                                            fontSize = 14.sp,
                                                                            fontWeight = FontWeight.SemiBold,
                                                                            color = MaterialTheme.colorScheme.onSurface,
                                                                            modifier = Modifier.weight(1f)
                                                                        )
                                                                        Text(
                                                                            text = if (sadhak.isOnline) {
                                                                                if (isHindi) "ऑनलाइन" else "Online"
                                                                            } else {
                                                                                if (isHindi) "बुक करें" else "Book"
                                                                            },
                                                                            fontFamily = ManropeHindFontFamily,
                                                                            fontSize = 12.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = if (sadhak.isOnline) StatusGreenText else MaterialTheme.colorScheme.primary
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                        // 3. Five Topic Circles (directly below Search — NO section header)
                                        item(key = "home_life_topics") {
                                            Spacer(modifier = Modifier.height(18.dp))
                                            EditorialLifeTopicsSection(
                                                topics = HomeLifeTopics,
                                                selectedTopicId = homeInlineTopicId,
                                                isHindi = isHindi,
                                                onSelectTopic = { topicId ->
                                                    HapticFeedbackHelper.playClick(haptic)
                                                    homeInlineTopicId = topicId
                                                },
                                                onOpenFullTopic = { topicId ->
                                                    HapticFeedbackHelper.playClick(haptic)
                                                    selectedCardId = topicId
                                                    com.example.utils.AnalyticsHelper.logScriptureExploration(
                                                        featureName = "scripture_topic_selected",
                                                        topicOrId = topicId
                                                    )
                                                    currentView = if (topicId in com.example.utils.TopicFaqContent.topicIds) "topic_faq" else "firestore_card"
                                                }
                                            )
                                        }

                                        // 4. Prominent First Recharge Offer Banner (only when eligible)
                                        if (isFirstRechargeEligible) {
                                            item(key = "home_featured_offer") {
                                                Spacer(modifier = Modifier.height(20.dp))
                                                FeaturedOfferAndAdSlot(
                                                    isHindi = isHindi,
                                                    onClaimClick = openWalletSheetOrAuth,
                                                    adState = NativeAdSlotState.Collapsed
                                                )
                                            }
                                        }

                                        // Optional Remote Config Announcement Banner
                                        if (!activeAnnouncement.isNullOrBlank()) {
                                            item(key = "home_announcement_strip") {
                                                Spacer(modifier = Modifier.height(14.dp))
                                                AnnouncementStrip(activeAnnouncement)
                                            }
                                        }

                                        // 5. Verified Sadhaks Horizontal Carousel
                                        item(key = "home_verified_sadhaks") {
                                            Spacer(modifier = Modifier.height(22.dp))
                                            EditorialOnlineSadhaksSection(
                                                sadhaks = saadhakList,
                                                isHindi = isHindi,
                                                onChatClick = { sadhak -> handleStartConsultation(sadhak, "chat") },
                                                onCallClick = { sadhak -> handleStartConsultation(sadhak, "call") },
                                                onSeeAllClick = {
                                                    HapticFeedbackHelper.playClick(haptic)
                                                    currentView = "sadhak"
                                                }
                                            )
                                        }

                                        // 6. Compact Two-Column Bento Pillars (below the fold)
                                        item(key = "home_bento_pillars") {
                                            Spacer(modifier = Modifier.height(22.dp))
                                            EditorialBentoPillars(
                                                dreamCount = homeDreamState.dreams.size,
                                                remedyDoneCount = SaralUpayCatalog.items.count { it.id in completedRemedyIds },
                                                remedyTotalCount = SaralUpayCatalog.items.size,
                                                isHindi = isHindi,
                                                onDreamsClick = {
                                                    HapticFeedbackHelper.playClick(haptic)
                                                    currentView = "dreams"
                                                },
                                                onRemediesClick = {
                                                    HapticFeedbackHelper.playClick(haptic)
                                                    currentView = "remedy"
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            "sadhak" -> {
                                SadhakScreen(
                                    sadhakList = saadhakList,
                                    onChatClick = { sadhak -> handleStartConsultation(sadhak, "chat") },
                                    onCallClick = { sadhak -> handleStartConsultation(sadhak, "call") },
                                    onSessionClick = { sadhak -> handleStartConsultation(sadhak, "session") },
                                    onSadhakClick = { sadhak -> handleStartConsultation(sadhak, "chat") },
                                    onRetry = { sadhakRefreshTrigger++ },
                                    walletBalance = walletBalance,
                                    onAddBalance = openWalletSheetOrAuth,
                                    isHindi = isHindi,
                                    isLoading = isSadhaksLoading,
                                    loadError = sadhaksLoadError,
                                    modifier = Modifier.statusBarsPadding()
                                )
                            }

                            "remedy" -> {
                                BentoEditorialRemedyScreen(
                                    isHindi = isHindi,
                                    language = language,
                                    modifier = Modifier.statusBarsPadding()
                                )
                            }

                            "dreams" -> {
                                DreamFeedScreen(
                                    userId = targetUserDocId,
                                    userName = userDisplayName,
                                    onBackClick = { currentView = "today" },
                                    onAskSadhakPrivate = { dreamText ->
                                        val firstSadhak = saadhakList.firstOrNull { it.isOnline } ?: saadhakList.firstOrNull()
                                        if (firstSadhak != null) {
                                            if (dreamText.isNotBlank()) chatPrefill = dreamText
                                            handleStartConsultation(firstSadhak, "chat")
                                        } else {
                                            currentView = "sadhak"
                                            showToast(
                                                if (isHindi) "व्याख्या के लिए एक साधक चुनें"
                                                else "Select an online Sadhak for interpretation"
                                            )
                                        }
                                    },
                                    onRequestLogin = {
                                        guestAuthFeatureContext = "consultation"
                                        showGuestAuthSheet = true
                                    },
                                    showTopAppBar = false,
                                    openComposerOnLaunch = openDreamComposerOnLaunch,
                                    onComposerOpened = { openDreamComposerOnLaunch = false },
                                    isHindiOverride = isHindi,
                                    modifier = Modifier.statusBarsPadding()
                                )
                            }

                    "wallet" -> {
                        BentoEditorialWalletScreen(
                            balanceAmount = walletBalance,
                            onBackClick = { currentView = "today" },
                            onAddMoneyClick = {
                                val isGuest = targetUserDocId.isBlank() ||
                                    targetUserDocId == "guest_explorer" ||
                                    com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
                                if (isGuest) {
                                    guestAuthFeatureContext = "wallet"
                                    showGuestAuthSheet = true
                                } else {
                                    showRechargeSheet = true
                                }
                            },
                            onGiftClick = null,
                            isHindi = isHindi,
                            language = language,
                            transactions = walletTransactions,
                            onRechargeWithAmount = { addedAmt ->
                                val isGuest = targetUserDocId.isBlank() ||
                                    targetUserDocId == "guest_explorer" ||
                                    com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
                                if (isGuest) {
                                    guestAuthFeatureContext = "wallet"
                                    showGuestAuthSheet = true
                                } else {
                                    val activity = context as? android.app.Activity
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
                                            expectedBonusRupees = expectedBonus
                                        )
                                    } else {
                                        showRechargeSheet = true
                                    }
                                }
                            }
                        )
                    }

                    "guidance", "family", "tarot", "health", "health_issues", "guidance_milan", "guidance_match", "milan", "match", "money", "money_problem", "pooja", "japa", "panchang", "habits", "negativity", "timer", "pitr", "pitr_dosh" -> {
                        BentoEditorialRemedyScreen(
                            isHindi = isHindi,
                            language = language,
                            modifier = Modifier.statusBarsPadding()
                        )
                    }

                    "topic_faq" -> {
                        TopicFaqScreen(
                            topicId = selectedCardId ?: "family",
                            userId = targetUserDocId,
                            onBackClick = { currentView = "today" },
                            onRequestLogin = {
                                guestAuthFeatureContext = "consultation"
                                showGuestAuthSheet = true
                            },
                            onChatWithSadhak = { sadhak, prefill ->
                                chatPrefill = prefill
                                handleStartConsultation(sadhak, "chat")
                            }
                        )
                    }

                    "firestore_card" -> {
                        FirestoreCardDetailScreen(
                            cardId = selectedCardId ?: "family",
                            onBackClick = { currentView = "today" },
                            onStartChat = { sadhak -> handleStartConsultation(sadhak, "chat") },
                            onStartCall = { sadhak -> handleStartConsultation(sadhak, "call") },
                            sadhaks = saadhakList,
                            isHindi = isHindi,
                            language = language
                        )
                    }

                    "profile" -> {
                        UserProfileScreen(
                            userId = targetUserDocId,
                            userNameInitial = userDisplayName,
                            onBackClick = { currentView = "today" },
                            onLogoutClick = onLogoutClick,
                            onOpenWallet = { currentView = "wallet" },
                            onOpenConsultationHistory = { currentView = "consultation_history" },
                            onOpenHelpSupport = { showHelpSupportScreen = true },
                            onOpenSettings = { currentView = "settings" }
                        )
                    }

                    "settings" -> {
                        SettingsScreen(
                            userId = targetUserDocId,
                            userNameInitial = userDisplayName,
                            onBackClick = { currentView = "profile" },
                            onLogoutClick = onLogoutClick,
                            onOpenHelpSupport = { showHelpSupportScreen = true },
                            isDarkTheme = LocalDarkTheme.current,
                            onThemeToggle = { enabled ->
                                if (onThemeToggle != null) {
                                    onThemeToggle(enabled)
                                } else {
                                    coroutineScope.launch {
                                        com.example.utils.ThemePreferencesManager
                                            .getInstance(context)
                                            .setDarkMode(enabled)
                                    }
                                }
                            }
                        )
                    }

                    "consultation_history" -> {
                        ConsultationHistoryScreen(
                            userId = targetUserDocId,
                            onBackClick = { currentView = "profile" },
                            sadhaks = saadhakList,
                            isHindi = isHindi
                        )
                    }
                }
                }
            }

            // 5-Tab Floating Bottom Navigation Bar with elevated center Poocha action
            if (showDock) {
                BentoEditorialDock(
                    currentTab = when {
                        showPoochhoSheet -> "poocha"
                        currentView == "pooja" -> "remedy"
                        else -> currentView
                    },
                    onTabSelect = { tab ->
                        HapticFeedbackHelper.playClick(haptic)
                        if (tab == "poocha") {
                            showPoochhoSheet = true
                        } else {
                            currentView = tab
                        }
                    },
                    onlineSadhakCount = onlineSadhakCount,
                    isHindi = isHindi,
                    language = language,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Floating Toast Message
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn() + slideInVertically(initialOffsetY = { 20 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { 20 }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showDock) 96.dp else 20.dp, start = 24.dp, end = 24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = toastMessage ?: "",
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                    )
                }
            }
        }
    }
        }
    }

    // Pre-Consultation Disclaimer Bottom Sheet
    if (showPreConsultationWarningSheet && pendingConsultationSadhak != null) {
        PreConsultationDisclaimerBottomSheet(
            isHindi = isHindi,
            onConfirm = { dontShowAgain ->
                if (dontShowAgain) {
                    userSession.setConsultationDisclaimerDismissed(true)
                }
                val s = pendingConsultationSadhak
                val t = pendingConsultationType
                showPreConsultationWarningSheet = false
                pendingConsultationSadhak = null
                if (s != null) {
                    when (t) {
                        "chat" -> activeChatSadhak = s
                        "session" -> {
                            activeCallingSessionType = SessionType.SESSION_30
                            activeCallingSadhak = s
                        }
                        else -> {
                            activeCallingSessionType = SessionType.CALL_PER_MIN
                            activeCallingSadhak = s
                        }
                    }
                }
            },
            onDismiss = {
                showPreConsultationWarningSheet = false
                pendingConsultationSadhak = null
                chatPrefill = ""
            }
        )
    }

    // Contextual Guest Auth Prompt Bottom Sheet
    if (showGuestAuthSheet) {
        GuestAuthPromptBottomSheet(
            featureContext = guestAuthFeatureContext,
            isHindi = isHindi,
            onSignInClick = {
                showGuestAuthSheet = false
                onLogoutClick()
            },
            onDismiss = {
                showGuestAuthSheet = false
            }
        )
    }

    // Bottom Sheet: Recharge Sheet
    if (showRechargeSheet) {
        BentoEditorialRechargeSheet(
            currentBalance = walletBalance,
            language = language,
            isFirstRechargeEligible = isFirstRechargeEligible,
            isSyncingBalance = isSyncingBalance,
            syncStatusMessage = walletSyncMessage,
            onDismiss = { showRechargeSheet = false },
            onConfirmRecharge = { addedAmt ->
                val activity = context as? android.app.Activity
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
                        preferredMethod = com.example.utils.PreferredPaymentMethod.UPI_INTENT
                    )
                } else {
                    showToast("Payment system error")
                }
                showRechargeSheet = false
            },
            onConfirmRechargeWithMethod = { addedAmt, method ->
                val activity = context as? android.app.Activity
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
                        preferredMethod = method
                    )
                } else {
                    showToast("Payment system error")
                }
                showRechargeSheet = false
            }
        )
    }

    // Bottom Sheet: Poochho Problem & Consult Sheet (Tile 01)
    if (showPoochhoSheet) {
        val categoryMap = mapOf(
            "family" to "Family Harmony",
            "career" to "Career & Business",
            "marriage" to "Marriage & Relationships",
            "health" to "Health & Peace"
        )
        PoochhoProblemConsultSheet(
            sadhaks = saadhakList,
            onStartChat = { sadhak, problemText ->
                if (problemText.isNotBlank()) {
                    chatPrefill = problemText
                }
                handleStartConsultation(sadhak, "chat")
            },
            onStartCall = { sadhak, problemText ->
                handleStartConsultation(sadhak, "call")
            },
            onDismiss = {
                showPoochhoSheet = false
                selectedCategoryId = null
            },
            initialCategory = selectedCategoryId?.let { categoryMap[it] },
            isHindi = isHindi,
            language = language
        )
    }

    // Bottom Sheet: Dream Quick Recorder & Interpret Sheet (Tile 02)
    if (showDreamsModalSheet) {
        DreamQuickRecorderSheet(
            userId = targetUserDocId,
            userName = userDisplayName,
            onSaveDream = { text, tag ->
                com.example.utils.AnalyticsHelper.logDreamRecorded(
                    source = "quick_recorder_sheet",
                    isAnonymous = false,
                    categoryTag = tag
                )
                showToast("Dream saved successfully")
            },
            onAskSadhak = { text ->
                val firstSadhak = saadhakList.firstOrNull()
                if (firstSadhak != null) {
                    if (text.isNotBlank()) chatPrefill = text
                    handleStartConsultation(firstSadhak, "chat")
                } else {
                    currentView = "sadhak"
                }
            },
            onOpenJournal = {
                currentView = "dreams"
            },
            onDismiss = { showDreamsModalSheet = false },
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
            onDismiss = { showProfileSheet = false },
            onEditProfile = {
                showProfileSheet = false
                currentView = "profile"
            },
            onLanguageChange = { newLang ->
                val normalizedLang = if (newLang == "hi") "hi" else "en"
                language = normalizedLang
                isHindi = (normalizedLang == "hi")
                userSession.setLanguage(normalizedLang)
                UserManager.updateLanguagePreference(targetUserDocId, normalizedLang)
                val langStr = if (normalizedLang == "hi") {
                    context.getString(com.example.R.string.language_name_hi)
                } else {
                    context.getString(com.example.R.string.language_name_en)
                }
                showToast(context.getString(com.example.R.string.language_changed_toast, langStr))
                showProfileSheet = false
            },
            onHelpClick = {
                showHelpSupportScreen = true
                showProfileSheet = false
            },
            onLogoutClick = {
                showProfileSheet = false
                onLogoutClick()
            },
            onBalanceClick = {
                showProfileSheet = false
                val isGuest = targetUserDocId.isBlank() ||
                    targetUserDocId == "guest_explorer" ||
                    com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
                if (isGuest) {
                    guestAuthFeatureContext = "wallet"
                    showGuestAuthSheet = true
                } else {
                    showRechargeSheet = true
                }
            }
        )
    }

    // Bottom Sheet: Book a Pro Sheet
    if (showBookingSheet) {
        BentoEditorialBookingSheet(
            sadhaks = saadhakList,
            onDismiss = { showBookingSheet = false },
            onRequestBooking = { sadhak ->
                showBookingSheet = false
                handleStartConsultation(sadhak, "session")
            }
        )
    }

    // Notifications Dialog (shows active announcement or notification management action)
    if (showNotificationsDialog) {
        val remoteCfg by com.example.utils.RemoteConfigManager.configState.collectAsStateWithLifecycle()
        val liveNotice = appConfig?.announcement?.takeIf { it.isNotBlank() }
            ?: remoteCfg.announcementBannerText.takeIf { it.isNotBlank() }
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = {
                Text(
                    text = if (isHindi) "सूचनाएं" else "Notifications",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = liveNotice ?: if (isHindi) {
                        "अभी कोई नई सूचना नहीं है। आप सेटिंग्स से दैनिक पंचांग और सत्र अलर्ट प्रबंधित कर सकते हैं।"
                    } else {
                        "You are all caught up. Manage daily Panchang and session alerts from Settings."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNotificationsDialog = false
                        currentView = "settings"
                    }
                ) {
                    Text(if (isHindi) "सेटिंग्स खोलें" else "Manage Alerts")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text(if (isHindi) "बंद करें" else "Close")
                }
            }
        )
    }

}

@Composable
fun AnnouncementStrip(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Campaign,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

