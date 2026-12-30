package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.PostConsultationReviewDialog
import com.example.ui.components.SessionStatusBar
import com.example.ui.components.ThankYouModalCard
import com.example.ui.components.rememberSessionController
import com.example.ui.components.sessionErrorText
import com.example.ui.models.SadhakItem
import com.example.utils.AnalyticsHelper
import com.example.utils.SessionType
import com.example.utils.UserSession
import com.example.utils.localizedString
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@IgnoreExtraProperties
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val isFromUser: Boolean = false,
    val fromUser: Boolean = isFromUser,
    val isSpecialCard: Boolean = false,
    val cardTitle: String? = null,
    val timestamp: Long = System.currentTimeMillis()
) {
    val formattedTime: String = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestamp))
}

/**
 * Full-screen Interactive Live Chat Conversation Room with Sadhak
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveChatRoomScreen(
    sadhak: SadhakItem,
    isHindi: Boolean,
    userId: String,
    userName: String,
    walletBalance: Double,
    onCloseChat: () -> Unit,
    onStartCall: () -> Unit,
    onLowBalance: () -> Unit,
    onAddBalance: () -> Unit,
    sessionType: SessionType = SessionType.CHAT_PER_MIN,
    sessionId: String? = null,
    initialMessage: String = ""
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    fun showSnack(message: String) {
        coroutineScope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }
    val focusManager = LocalFocusManager.current
    val db = remember { com.example.utils.FirestoreProvider.get(context) }

    val authUid = FirebaseAuth.getInstance().currentUser?.uid
    val effectiveUserId = remember(authUid, userId) {
        authUid ?: userId.ifBlank { "user_${System.currentTimeMillis()}" }
    }

    com.example.security.SecureScreenEffect(enabled = true)

    var currentSessionId by remember(sadhak.id, sessionId) { mutableStateOf(sessionId) }
    var showPostSessionThankYou by remember { mutableStateOf(false) }
    var showChatReviewDialog by remember { mutableStateOf(false) }
    var showEndChatConfirmDialog by remember { mutableStateOf(false) }
    var showSwitchToCallConfirmDialog by remember { mutableStateOf(false) }

    val sessionController = rememberSessionController(
        type = sessionType,
        providerId = sadhak.id,
        onExpired = {
            AnalyticsHelper.logSessionEnd()
            showSnack(context.localizedString(R.string.chat_session_ended_time_over, isHindi))
            showPostSessionThankYou = true
        }
    )

    val latestIsHindi by rememberUpdatedState(isHindi)
    val latestUserName by rememberUpdatedState(userName)
    val latestEffectiveUserId by rememberUpdatedState(effectiveUserId)
    val latestSadhak by rememberUpdatedState(sadhak)

    fun requestEndChat() {
        if (sessionController.session != null && !sessionController.isEnded) {
            showEndChatConfirmDialog = true
        } else {
            sessionController.end()
            if (sessionController.session != null) {
                showPostSessionThankYou = true
            } else {
                onCloseChat()
            }
        }
    }

    BackHandler { requestEndChat() }

    if (showEndChatConfirmDialog) {
        ChatEndConfirmDialog(
            isHindi = isHindi,
            onConfirm = {
                showEndChatConfirmDialog = false
                sessionController.end()
                if (sessionController.session != null) {
                    showPostSessionThankYou = true
                } else {
                    onCloseChat()
                }
            },
            onDismiss = { showEndChatConfirmDialog = false }
        )
    }

    if (showSwitchToCallConfirmDialog) {
        val callRate = com.example.utils.Pricing.displayCallRate(sadhak)
        ChatSwitchToCallDialog(
            callRate = callRate,
            isHindi = isHindi,
            onConfirm = {
                showSwitchToCallConfirmDialog = false
                sessionController.end()
                onStartCall()
            },
            onDismiss = { showSwitchToCallConfirmDialog = false }
        )
    }

    if (showPostSessionThankYou) {
        val finishToHome = {
            showPostSessionThankYou = false
            sessionController.end()
            onCloseChat()
        }
        ThankYouModalCard(
            title = context.localizedString(R.string.thank_you_session_title, isHindi),
            body = context.localizedString(R.string.thank_you_session_body, isHindi),
            primaryLabel = context.localizedString(R.string.thank_you_session_primary, isHindi),
            onPrimaryClick = finishToHome,
            onDismiss = finishToHome,
            secondaryLabel = context.localizedString(R.string.thank_you_session_secondary, isHindi),
            onSecondaryClick = {
                showPostSessionThankYou = false
                showChatReviewDialog = true
            },
            isHindi = isHindi,
            cardTestTag = "post_session_thank_you_card"
        )
    }

    if (showChatReviewDialog) {
        PostConsultationReviewDialog(
            sadhak = sadhak,
            consultationId = currentSessionId ?: "",
            sessionType = "chat",
            durationSeconds = sessionController.elapsedSeconds.toInt(),
            isHindi = isHindi,
            userId = effectiveUserId,
            userName = userName,
            onDismiss = {
                sessionController.end()
                showChatReviewDialog = false
                onCloseChat()
            },
            onSubmitSuccess = {
                sessionController.end()
                showChatReviewDialog = false
                onCloseChat()
            }
        )
    }

    LaunchedEffect(sessionController.sessionId) {
        sessionController.sessionId.takeIf { it.isNotBlank() }?.let { currentSessionId = it }
    }

    LaunchedEffect(sessionController.sessionId, sessionController.isActive) {
        val activeSid = sessionController.sessionId
        if (activeSid.isBlank() || !sessionController.isActive) return@LaunchedEffect
        while (true) {
            com.example.utils.SessionBilling.sendHeartbeat(activeSid)
            delay(15_000L)
        }
    }

    LaunchedEffect(sessionController.error, sessionController.session) {
        val err = sessionController.error
        if (err != null && sessionController.session == null) {
            showSnack(sessionErrorText(err, isHindi))
            val minRate = com.example.utils.Pricing.displayChatRate(sadhak).toDouble()
            if (err.isInsufficientBalance || walletBalance < minRate) {
                onLowBalance()
            }
        }
    }

    var inputMessage by rememberSaveable(sadhak.id, initialMessage) { mutableStateOf(initialMessage) }
    var isSending by remember { mutableStateOf(false) }
    var isSadhakTyping by remember { mutableStateOf(false) }

    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var messagesLoadError by remember { mutableStateOf(false) }
    var messagesRetryTrigger by remember { mutableIntStateOf(0) }
    var showSessionInfoSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    if (showSessionInfoSheet) {
        ChatSessionDetailsSheet(
            walletBalance = walletBalance,
            activeChatRate = com.example.utils.Pricing.displayChatRate(sadhak),
            isHindi = isHindi,
            onDismiss = { showSessionInfoSheet = false },
            onAddBalance = onAddBalance
        )
    }

    // Chat messages live in chats/{sessionId}/messages; listen limitToLast(50).
    DisposableEffect(currentSessionId, messagesRetryTrigger) {
        val sid = currentSessionId
        if (sid == null) return@DisposableEffect onDispose { }
        messagesLoadError = false
        val messagesRef = db.collection("chats")
            .document(sid)
            .collection("messages")

        val registration = messagesRef.orderBy("timestamp", Query.Direction.ASCENDING)
            .limitToLast(50)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    android.util.Log.w("ChatConsultation", "Messages listener failed", e)
                    messagesLoadError = true
                    return@addSnapshotListener
                }
                messagesLoadError = false
                if (snapshot != null) {
                    val uid = latestEffectiveUserId
                    val uName = latestUserName
                    val hi = latestIsHindi
                    val s = latestSadhak
                    messages = snapshot.documents.mapNotNull { doc ->
                        val id = doc.getString("id")?.takeIf { it.isNotBlank() } ?: doc.id
                        val senderId = doc.getString("senderId") ?: ""
                        val senderName = doc.getString("senderName") ?: ""
                        val text = doc.getString("text") ?: ""
                        val isFromUser = if (senderId.isNotBlank()) {
                            senderId == uid
                        } else {
                            doc.getBoolean("isFromUser")
                                ?: doc.getBoolean("fromUser")
                                ?: false
                        }
                        val timestamp = doc.getLong("timestamp")
                            ?: doc.getTimestamp("timestamp")?.toDate()?.time
                            ?: System.currentTimeMillis()
                        ChatMessage(
                            id = id,
                            senderId = senderId,
                            senderName = senderName.ifBlank {
                                if (isFromUser) uName.ifBlank { context.localizedString(R.string.chat_sender_you, hi) }
                                else if (hi) s.nameHi.ifBlank { s.nameEn } else s.nameEn.ifBlank { s.nameHi }
                            },
                            text = text,
                            isFromUser = isFromUser,
                            fromUser = isFromUser,
                            timestamp = timestamp
                        )
                    }.distinctBy { it.id }
                }
            }
        onDispose { registration.remove() }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }

    val quickQuestions = remember(isHindi) {
        listOf(
            context.localizedString(R.string.chat_quick_q1, isHindi),
            context.localizedString(R.string.chat_quick_q2, isHindi),
            context.localizedString(R.string.chat_quick_q3, isHindi),
            context.localizedString(R.string.chat_quick_q4, isHindi),
            context.localizedString(R.string.chat_quick_q5, isHindi)
        )
    }

    var pendingCrisisMessage by remember { mutableStateOf<String?>(null) }

    fun executeSend(textToSend: String) {
        val trimmed = textToSend.trim()
        if (trimmed.isBlank() || isSending) return
        val sid = currentSessionId ?: run {
            val err = sessionController.error
            if (!sessionController.isStarting && err != null) {
                showSnack(sessionErrorText(err, isHindi))
                if (err.isInsufficientBalance) {
                    onLowBalance()
                } else {
                    sessionController.retry()
                }
            } else {
                showSnack(context.localizedString(R.string.chat_connecting_wait, isHindi))
            }
            return
        }
        if (sessionController.isEnded) {
            showSnack(context.localizedString(R.string.chat_session_has_ended, isHindi))
            return
        }

        val contactCheck = com.example.utils.SafetyAndCrisisManager.sanitizeContactSharing(trimmed)
        if (contactCheck.hasContactInfo) {
            contactCheck.warningMessage?.takeIf { it.isNotBlank() }?.let { showSnack(it) }
        }
        val finalText = contactCheck.sanitizedText

        val verifiedSenderId = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() ?: effectiveUserId
        val isPendingSession = !sessionController.isActive && sessionController.serverStatus == "pending"
        if (isPendingSession && messages.any { it.isFromUser || it.senderId == verifiedSenderId }) {
            showSnack(context.localizedString(R.string.chat_initial_msg_sent_wait, isHindi))
            return
        }

        if (isPendingSession) {
            isSending = true
            coroutineScope.launch {
                try {
                    val res = com.example.utils.SessionBilling.sendInitialMessage(
                        sessionId = sid,
                        text = finalText,
                        senderName = userName.ifBlank { "User" }
                    )
                    if (res.isSuccess) {
                        if (inputMessage.trim() == trimmed) inputMessage = ""
                        focusManager.clearFocus()
                        com.example.utils.SessionBilling.confirmConnection(sid)
                    } else {
                        android.util.Log.w("ChatConsultation", "Initial message send failed", res.exceptionOrNull())
                        showSnack(context.localizedString(R.string.chat_initial_msg_failed, isHindi))
                    }
                } finally {
                    isSending = false
                }
            }
            return
        }

        val msgId = UUID.randomUUID().toString()
        isSending = true
        coroutineScope.launch {
            try {
                val res = com.example.utils.SessionBilling.sendChatMessage(
                    sessionId = sid,
                    msgId = msgId,
                    text = finalText,
                    senderName = userName.ifBlank { "User" }
                )
                if (res.isSuccess) {
                    if (inputMessage.trim() == trimmed) inputMessage = ""
                    focusManager.clearFocus()
                    com.example.utils.SessionBilling.confirmConnection(sid)
                } else {
                    android.util.Log.w("ChatConsultation", "Chat message send failed", res.exceptionOrNull())
                    showSnack(context.localizedString(R.string.chat_msg_send_failed, isHindi))
                }
            } finally {
                isSending = false
            }
        }
    }

    fun sendMessage(textToSend: String) {
        val trimmed = textToSend.trim()
        if (trimmed.isBlank()) return
        if (com.example.utils.SafetyAndCrisisManager.containsSelfHarmRisk(trimmed)) {
            pendingCrisisMessage = trimmed
            return
        }
        executeSend(trimmed)
    }

    val todayFormatted = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
    }
    val sadhakDisplayName = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }

    fun shareBirthDetails() {
        val sessionPrefs = UserSession(context)
        val dob = sessionPrefs.getBirthDate().trim()
        val tob = sessionPrefs.getBirthTime().trim()
        val pob = sessionPrefs.getBirthPlace().trim()
        val parts = buildList {
            if (dob.isNotBlank()) add(context.localizedString(R.string.chat_birth_dob_part, isHindi, dob))
            if (tob.isNotBlank()) add(context.localizedString(R.string.chat_birth_time_part, isHindi, tob))
            if (pob.isNotBlank()) add(context.localizedString(R.string.chat_birth_place_part, isHindi, pob))
        }
        if (parts.isEmpty()) {
            showSnack(context.localizedString(R.string.chat_birth_details_missing, isHindi))
        } else {
            sendMessage(context.localizedString(R.string.chat_birth_details_tag, isHindi, parts.joinToString(" | ")))
        }
    }

    val activeChatRate = remember(sadhak) { com.example.utils.Pricing.displayChatRate(sadhak) }

    Scaffold(
        modifier = Modifier.testTag("chat_room_screen"),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ChatRoomTopBar(
                sadhak = sadhak,
                isHindi = isHindi,
                isSadhakTyping = isSadhakTyping,
                isSessionActive = sessionController.isActive,
                hasConnectionError = sessionController.error != null && sessionController.session == null,
                ratePerMin = activeChatRate,
                onBackClick = { requestEndChat() },
                onCallClick = { showSwitchToCallConfirmDialog = true },
                onMenuClick = { showSessionInfoSheet = true }
            )
        },
        bottomBar = {
            ChatComposerBar(
                inputMessage = inputMessage,
                isSending = isSending,
                isHindi = isHindi,
                quickQuestions = quickQuestions,
                onInputChange = { inputMessage = it },
                onQuickQuestionClick = { sendMessage(it) },
                onShareBirthDetails = { shareBirthDetails() },
                onSendClick = { sendMessage(inputMessage) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            SessionStatusBar(
                controller = sessionController,
                isHindi = isHindi,
                darkBackground = false,
                onAddBalance = onAddBalance,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("chat_session_status_bar")
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .testTag("chat_messages_list"),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "chat_date_chip") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.testTag("chat_date_chip")
                        ) {
                            Text(
                                text = todayFormatted,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (messagesLoadError) {
                    item(key = "messages_load_error") {
                        ChatMessagesErrorCard(
                            isHindi = isHindi,
                            onRetry = { messagesRetryTrigger++ }
                        )
                    }
                }

                if (messages.isEmpty() && !messagesLoadError) {
                    if (sessionController.isStarting) {
                        item(key = "chat_shimmer_loading") {
                            ChatMessageSkeletonList(isHindi = isHindi)
                        }
                    } else {
                        item(key = "chat_empty_notice") {
                            ChatEmptyNoticeCard(
                                sadhakName = sadhakDisplayName,
                                isActive = sessionController.isActive,
                                isHindi = isHindi,
                                quickQuestions = quickQuestions,
                                onQuickQuestionClick = { sendMessage(it) },
                                onShareBirthDetails = { shareBirthDetails() }
                            )
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatMessageBubble(msg = msg, isHindi = isHindi)
                }

                if (isSadhakTyping) {
                    item(key = "chat_typing_indicator") {
                        ChatTypingBubble(sadhakName = sadhakDisplayName, isHindi = isHindi)
                    }
                }
            }
        }
    }

    pendingCrisisMessage?.let { msg ->
        val colorScheme = MaterialTheme.colorScheme
        val crisisShape = RoundedCornerShape(20.dp)
        AlertDialog(
            onDismissRequest = { pendingCrisisMessage = null },
            shape = crisisShape,
            containerColor = colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier
                .border(1.dp, colorScheme.outline, crisisShape)
                .testTag("chat_crisis_dialog"),
            title = {
                Text(
                    text = context.localizedString(R.string.crisis_dialog_title, isHindi),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.primary
                )
            },
            text = {
                Text(
                    text = context.localizedString(R.string.crisis_dialog_body, isHindi),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = { com.example.utils.SafetyAndCrisisManager.callTeleManas(context) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("chat_crisis_call_button")
                ) {
                    Text(
                        text = context.localizedString(R.string.crisis_call_tele_manas, isHindi),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingCrisisMessage = null
                        executeSend(msg)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("chat_crisis_send_anyway_button")
                ) {
                    Text(
                        text = context.localizedString(R.string.crisis_send_anyway, isHindi),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }
}
