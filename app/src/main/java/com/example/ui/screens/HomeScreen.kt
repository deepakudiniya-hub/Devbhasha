package com.example.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
    // Server-authoritative wallet — this is a display mirror only (null until loaded).
    var walletBalance by remember { mutableStateOf<Double?>(userSession.getCachedWalletBalance()) }
    var walletTransactions by remember { mutableStateOf<List<WalletTransaction>>(emptyList()) }
    DisposableEffect(targetUserDocId) {
        val reg = WalletRepository.observeBalance(targetUserDocId) {
            walletBalance = it
            userSession.setCachedWalletBalance(it)
        }
        val txReg = WalletRepository.observeTransactions(targetUserDocId) {
            walletTransactions = it
        }
        val authUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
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
            com.example.utils.FirestoreProvider.get().collection("users").document(authUid)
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
        } else null
        onDispose {
            reg.remove()
            txReg.remove()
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
    var dreamList by remember { mutableStateOf(initialDreams) }

    // Live listener for sadhaks across sadhaks and providers collections
    DisposableEffect(context, targetUserDocId) {
        val listener = com.example.utils.SadhakRepository.observeOnlineSadhaks(
            context = context,
            onUpdate = { onlineList ->
                saadhakList = onlineList
            },
            onError = { err ->
                android.util.Log.e("HomeScreen", "Error observing online sadhaks", err)
            }
        )
        onDispose { listener.remove() }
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
                is PaymentResultEvent.Error -> {
                    showToast("Payment Error: ${event.errorMessage}")
                }
            }
        }
    }

    // Call / Chat Session Starter. Price, balance check and debit happen on the
    // server in startSession (see SessionBilling); the client sends no amounts.
    val handleStartConsultation: (SadhakItem, String) -> Unit = { sadhak, type ->
        HapticFeedbackHelper.playClick(haptic)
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
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Log Dream",
                    fontFamily = com.example.ui.theme.ManropeHindFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
            },
            text = {
                Column {
                    Text(
                        text = "Describe the scenes, symbols, and emotions in your dream:",
                        fontSize = 12.5.sp,
                        color = Color(0xFF64748B)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newDreamText,
                        onValueChange = { newDreamText = it },
                        placeholder = { Text("Write your dream details...", fontSize = 13.sp, color = Color(0xFF94A3B8)) },
                        modifier = Modifier.fillMaxWidth().height(115.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SaffronPrimary,
                            unfocusedBorderColor = Color(0xFFE2E8F0),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color(0xFFF8FAFC)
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
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Save",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Dream", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogDreamDialog = false }) {
                    Text("Cancel", color = Color(0xFF64748B))
                }
            }
        )
    }

    // Edit Name Dialog
    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = PaperBg,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Edit Profile Name",
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp,
                    color = Ink
                )
            },
            text = {
                Column {
                    Text(
                        text = "Enter your sacred name or preferred name for consultations:",
                        fontSize = 12.sp,
                        color = InkSoft
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = editedNameInput,
                        onValueChange = { editedNameInput = it },
                        placeholder = { Text("e.g. Rahul Sharma", fontSize = 13.sp, color = InkFaint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Terra,
                            unfocusedBorderColor = EditorialLineStrong,
                            focusedContainerColor = PaperCard,
                            unfocusedContainerColor = PaperCard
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
                    colors = ButtonDefaults.buttonColors(containerColor = Terra),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Name")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancel", color = InkSoft)
                }
            }
        )
    }

    // Full screen overlays vs main Home Scaffold.
    // Using when/else instead of early return keeps modals (such as showRechargeSheet)
    // functional as overlays while activeChatSadhak remains mounted underneath.
    when {
        showHelpSupportScreen -> {
            HelpSupportScreen(
                onBack = { showHelpSupportScreen = false },
                appConfig = appConfig
            )
        }

        activeChatSadhak != null -> {
            LiveChatRoomScreen(
                sadhak = activeChatSadhak!!,
                isHindi = isHindi,
                userId = targetUserDocId,
                userName = userDisplayName,
                walletBalance = walletBalance ?: 0.0,
                onCloseChat = {
                    activeChatSadhak = null
                    chatPrefill = ""
                },
                onStartCall = {
                    val s = activeChatSadhak!!
                    activeChatSadhak = null
                    chatPrefill = ""
                    activeCallingSadhak = s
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

        activeCallingSadhak != null -> {
            LiveAudioCallScreen(
                sadhak = activeCallingSadhak!!,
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

            // Main Scaffold in Bento Editorial Design
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                // Top bar removed from secondary tabs per user request
                bottomBar = {
            if (currentView in listOf("today", "sadhak", "dreams", "remedy")) {
                BentoEditorialDock(
                    currentTab = currentView,
                    onTabSelect = { tab ->
                        HapticFeedbackHelper.playClick(haptic)
                        currentView = tab
                    },
                    hasUnreadSadhak = !isOfferClaimed || freeMins == 0,
                    isHindi = isHindi,
                    language = language
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (currentView == "today") {
                        // Saffron header extends behind the status bar; it pads itself.
                        Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                    } else {
                        Modifier.padding(innerPadding)
                    }
                )
        ) {
            AnimatedContent(
                // ... (existing content)
                targetState = currentView,
                transitionSpec = {
                    (fadeIn() + slideInVertically(initialOffsetY = { 50 }))
                        .togetherWith(fadeOut() + slideOutVertically(targetOffsetY = { -50 }))
                },
                label = "bento_view_animation",
                modifier = Modifier.fillMaxSize()
            ) { view ->
                when (view) {
                    "today" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 36.dp)
                        ) {
                            // 1. Saffron hero header: brand, wallet, avatar, greeting, search bar, today Panchang & Puja card banner
                            HomeV2Header(
                                userName = userDisplayName,
                                balanceAmount = walletBalance,
                                language = language,
                                isHindi = isHindi,
                                onBalanceClick = { currentView = "wallet" },
                                onAddMoneyClick = {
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
                                },
                                onProfileClick = {
                                    HapticFeedbackHelper.playClick(haptic)
                                    showProfileSheet = true
                                },
                                onTodayClick = {
                                    HapticFeedbackHelper.playClick(haptic)
                                    currentView = "pooja"
                                },
                                searchBar = {
                                    VedicAnimatedSearchBar(
                                        searchQuery = searchQuery,
                                        onSearchQueryChange = { searchQuery = it },
                                        isFocused = isSearchFocused,
                                        onFocusChange = { 
                                            isSearchFocused = it
                                            if (it) { recentSearches = userSession.getRecentSearches() }
                                        },
                                        sadhakList = saadhakList,
                                        onSadhakClick = { sadhak ->
                                            isSearchFocused = false
                                            userSession.addRecentSearch(searchQuery)
                                            handleStartConsultation(sadhak, "chat")
                                        },
                                        onCategoryClick = { target ->
                                            isSearchFocused = false
                                            userSession.addRecentSearch(target)
                                            currentView = target
                                        },
                                        isHindi = isHindi
                                    )
                                    
                                    if (isSearchFocused && searchQuery.isEmpty() && recentSearches.isNotEmpty()) {
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp),
                                            shape = RoundedCornerShape(18.dp),
                                            border = BorderStroke(1.dp, EditorialLine),
                                            colors = CardDefaults.cardColors(containerColor = Color.White)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                                Text("Recent Searches", style = MaterialTheme.typography.labelMedium, color = InkSoft)
                                                Spacer(modifier = Modifier.height(6.dp))
                                                recentSearches.forEach { query ->
                                                    TextButton(
                                                        onClick = { searchQuery = query },
                                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(query, color = Ink)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            )

                            // 2. Quick Question ("Poochho") CTA Card directly below header & search area (controlled by Remote Config feature flag)
                            val remoteConfig by com.example.utils.RemoteConfigManager.configState.collectAsState()
                            if (remoteConfig.isPoochhoQuickCardEnabled) {
                                Spacer(modifier = Modifier.height(16.dp))
                                HomeV2AskCard(
                                    onAskClick = {
                                        HapticFeedbackHelper.playClick(haptic)
                                        showPoochhoSheet = true
                                    },
                                    language = language,
                                    isHindi = isHindi
                                )
                            }

                            // 3. "What about?" (किस बारे में?) Categories
                            Spacer(modifier = Modifier.height(24.dp))
                            LaunchedEffect(currentView, selectedCardId) {
                                if (currentView in setOf("remedy", "panchang", "pooja", "japa", "topic_faq", "firestore_card", "guidance", "family", "tarot", "health", "guidance_milan", "match", "negativity", "pitr")) {
                                    com.example.utils.AnalyticsHelper.logScriptureExploration(
                                        featureName = currentView,
                                        topicOrId = selectedCardId ?: currentView
                                    )
                                }
                            }
                            HomeV2CategoryRow(
                                onCategoryClick = { category ->
                                    HapticFeedbackHelper.playClick(haptic)
                                    selectedCardId = category
                                    com.example.utils.AnalyticsHelper.logScriptureExploration(
                                        featureName = "scripture_topic_selected",
                                        topicOrId = category
                                    )
                                    currentView = if (category in com.example.utils.TopicFaqContent.topicIds) "topic_faq" else "firestore_card"
                                },
                                language = language,
                                isHindi = isHindi
                            )

                            // 4. Config-based Announcement Strip
                            
                            val activeAnnouncement = appConfig?.announcement?.takeIf { it.isNotBlank() }
                                ?: remoteConfig.announcementBannerText.takeIf { it.isNotBlank() }
                            if (!activeAnnouncement.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                AnnouncementStrip(activeAnnouncement)
                            }

                            // 5. Online Sadhaks
                            Spacer(modifier = Modifier.height(24.dp))
                            HomeV2OnlineSadhaks(
                                sadhaks = saadhakList,
                                onChatClick = { sadhak -> handleStartConsultation(sadhak, "chat") },
                                onCallClick = { sadhak -> handleStartConsultation(sadhak, "call") },
                                onSeeAllClick = { currentView = "sadhak" },
                                language = language,
                                isHindi = isHindi
                            )
                        }
                    }

                    "sadhak" -> {
                        Column(modifier = Modifier.statusBarsPadding()) {
                            SadhakScreen(
                                sadhakList = saadhakList,
                                onChatClick = { sadhak -> handleStartConsultation(sadhak, "chat") },
                                onCallClick = { sadhak -> handleStartConsultation(sadhak, "call") },
                                onSessionClick = { sadhak -> handleStartConsultation(sadhak, "session") },
                                onSadhakClick = { sadhak -> handleStartConsultation(sadhak, "chat") }
                            )
                        }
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
                                val firstSadhak = saadhakList.firstOrNull()
                                if (firstSadhak != null) {
                                    if (dreamText.isNotBlank()) chatPrefill = dreamText
                                    handleStartConsultation(firstSadhak, "chat")
                                } else {
                                    currentView = "sadhak"
                                    showToast("Select an online Sadhak for interpretation")
                                }
                            },
                            onRequestLogin = {
                                guestAuthFeatureContext = "consultation"
                                showGuestAuthSheet = true
                            },
                            showTopAppBar = false,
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
                                        RazorpayPaymentManager.startRechargePayment(
                                            activity = activity,
                                            amount = addedAmt.toDouble(),
                                            userId = targetUserDocId,
                                            userName = userDisplayName,
                                            userEmail = userEmail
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

            // Floating Toast Message
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn() + slideInVertically(initialOffsetY = { 20 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { 20 }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp, start = 24.dp, end = 24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Ink,
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = toastMessage ?: "",
                        color = Color.White,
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
            onDismiss = { showRechargeSheet = false },
            onConfirmRecharge = { addedAmt ->
                val activity = context as? android.app.Activity
                if (activity != null) {
                    RazorpayPaymentManager.startRechargePayment(
                        activity = activity,
                        amount = addedAmt.toDouble(),
                        userId = targetUserDocId,
                        userName = userDisplayName,
                        userEmail = userEmail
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
                val langStr = if (normalizedLang == "hi") "हिंदी (Hindi)" else "English"
                showToast("Language changed to $langStr")
                showProfileSheet = false
            },
            onHelpClick = {
                showHelpSupportScreen = true
                showProfileSheet = false
            },
            onLogoutClick = {
                showProfileSheet = false
                onLogoutClick()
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


}

@Composable
fun AnnouncementStrip(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFFFEF3C7)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Campaign,
                contentDescription = null,
                tint = Color(0xFFD97706),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF92400E)
            )
        }
    }
}

