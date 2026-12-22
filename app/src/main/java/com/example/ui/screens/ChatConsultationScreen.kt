package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import com.example.ui.components.PostConsultationReviewDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.models.SadhakItem
import com.example.ui.components.SessionStatusBar
import com.example.ui.components.rememberSessionController
import com.example.ui.components.sessionErrorText
import com.example.utils.AnalyticsHelper
import com.example.utils.PriceLabels
import com.example.utils.SessionBillingException
import com.example.utils.SessionType
import com.example.utils.UserSession
import com.example.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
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
    // Pre-filled (not auto-sent) text for the message box, e.g. a question the
    // user just submitted from a topic FAQ screen. Empty = old behaviour.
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

    var currentSessionId by remember(sadhak.id, sessionId) { mutableStateOf<String?>(sessionId) }

    var showChatReviewDialog by remember { mutableStateOf(false) }

    // Server-billed session: price, duration and debit are decided by Cloud Functions.
    val sessionController = rememberSessionController(
        type = sessionType,
        providerId = sadhak.id,
        onExpired = {
            AnalyticsHelper.logSessionEnd()
            showSnack(if (isHindi) "सत्र का समय समाप्त हो गया" else "Session time is over")
            showChatReviewDialog = true
        }
    )

    val latestIsHindi by rememberUpdatedState(isHindi)
    val latestUserName by rememberUpdatedState(userName)
    val latestEffectiveUserId by rememberUpdatedState(effectiveUserId)
    val latestSadhak by rememberUpdatedState(sadhak)

    BackHandler {
        sessionController.end()
        if (sessionController.session != null) {
            showChatReviewDialog = true
        } else {
            onCloseChat()
        }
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

    LaunchedEffect(sessionController.error, sessionController.session) {
        val err = sessionController.error
        if (err != null && sessionController.session == null) {
            showSnack(sessionErrorText(err, isHindi))
            val minRate = com.example.utils.Pricing.clampPerMinRate(sadhak.chatPricePerMin).toDouble()
            if ((err is SessionBillingException && err.isInsufficientBalance) || walletBalance < minRate) {
                onLowBalance()
            }
        }
    }

    var inputMessage by remember { mutableStateOf(initialMessage) }
    var isSending by remember { mutableStateOf(false) }
    var isSadhakTyping by remember { mutableStateOf(false) }

    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    val listState = rememberLazyListState()

    // Chat messages live in chats/{sessionId}/messages; listen limitToLast(50).
    DisposableEffect(currentSessionId) {
        val sid = currentSessionId
        if (sid == null) return@DisposableEffect onDispose { }
        val messagesRef = db.collection("chats")
            .document(sid)
            .collection("messages")

        val registration = messagesRef.orderBy("timestamp", Query.Direction.ASCENDING)
            .limitToLast(50)
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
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
                                if (isFromUser) uName.ifBlank { "You" } else (if (hi) s.nameHi else s.nameEn)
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

    // Scroll to bottom when new message arrives (header date chip occupies index 0)
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }

    val quickQuestions = listOf(
        if (isHindi) "मेरी मार्गदर्शन में सरकारी नौकरी का योग कब है?" else "Government Job prospects in my guidance?",
        if (isHindi) "विवाह में आ रही बाधा व सटीक समय बताएं" else "Marriage timing & remedies",
        if (isHindi) "व्यापार में वृद्धि हेतु सात्विक उपाय बताएं" else "Remedies for business growth",
        if (isHindi) "स्वास्थ्य एवं मानसिक शांति हेतु मंत्र जप" else "Mantras for health and peace of mind",
        if (isHindi) "आज का शुभ मुहूर्त व राहुकाल का प्रभाव" else "Today's auspicious muhurat & guidance"
    )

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
                showSnack(if (isHindi) "सत्र जुड़ रहा है, कृपया प्रतीक्षा करें..." else "Connecting session, please wait...")
            }
            return
        }
        if (sessionController.isEnded) {
            showSnack(if (isHindi) "सत्र समाप्त हो गया है" else "Session has ended")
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
            showSnack(
                if (isHindi) "प्रारंभिक संदेश भेजा जा चुका है। कृपया साधक के स्वीकार करने की प्रतीक्षा करें।" else "Initial message sent. Please wait for the Sadhak to accept."
            )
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
                        if (inputMessage.trim() == trimmed) {
                            inputMessage = ""
                        }
                        focusManager.clearFocus()
                        com.example.utils.SessionBilling.confirmConnection(sid)
                    } else {
                        val err = res.exceptionOrNull()
                        showSnack(err?.message ?: "Failed to send initial message")
                    }
                } finally {
                    isSending = false
                }
            }
            return
        }

        val msgId = UUID.randomUUID().toString()
        val nowMs = System.currentTimeMillis()
        val expireAtTimestamp = com.google.firebase.Timestamp(java.util.Date(nowMs + 365L * 86_400_000L))

        val userMsg = hashMapOf<String, Any>(
            "id" to msgId,
            "senderId" to verifiedSenderId,
            "senderName" to userName.ifBlank { "User" },
            "text" to finalText,
            "isFromUser" to true,
            "fromUser" to true,
            "timestamp" to nowMs,
            "expireAt" to expireAtTimestamp
        )

        val chatDocRef = db.collection("chats").document(sid)
        val chatMsgRef = chatDocRef.collection("messages").document(msgId)

        isSending = true
        chatMsgRef.set(userMsg)
            .addOnSuccessListener {
                isSending = false
                if (inputMessage.trim() == trimmed) {
                    inputMessage = ""
                }
                focusManager.clearFocus()
                chatDocRef.update(
                    mapOf(
                        "lastMessage" to finalText,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "lastSenderId" to verifiedSenderId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).addOnFailureListener {}
                coroutineScope.launch {
                    com.example.utils.SessionBilling.confirmConnection(sid)
                }
            }
            .addOnFailureListener { e ->
                isSending = false
                showSnack("Failed to send: ${e.message}")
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

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            // 1. Top App Bar - SaffronDark background
            Surface(
                color = SaffronDark,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        sessionController.end()
                        if (sessionController.session != null) {
                            showChatReviewDialog = true
                        } else {
                            onCloseChat()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    // Circular Sadhak uploaded photo with subtle golden ring
                    com.example.ui.components.SadhakAvatar(
                        sadhak = sadhak,
                        isHindi = isHindi,
                        size = 42.dp,
                        borderColor = SaffronPrimary,
                        borderWidth = 1.5.dp,
                        backgroundColor = SaffronPrimary,
                        initialTextColor = Color.White,
                        initialFontSize = 17.sp,
                        showOnlineBadge = false
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isHindi) sadhak.nameHi else sadhak.nameEn,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            sessionController.isActive -> GreenPrimary
                                            sessionController.error != null && sessionController.session == null -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.tertiary
                                        }
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .border(0.5.dp, Color.White, CircleShape)
                                )
                            }
                            Text(
                                text = when {
                                    isSadhakTyping -> if (isHindi) "टाइप कर रहे हैं..." else "Typing..."
                                    sessionController.isActive -> if (isHindi) "लाइव जुड़ाव" else "Connected"
                                    sessionController.error != null && sessionController.session == null ->
                                        if (isHindi) "कनेक्ट नहीं हो सका" else "Not connected"
                                    else -> if (isHindi) "जुड़ रहे हैं..." else "Connecting..."
                                },
                                fontSize = 11.5.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // Direct audio call action icon
                    IconButton(onClick = {
                        sessionController.end()
                        onStartCall()
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.Phone,
                            contentDescription = "Audio Call",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Menu icon in white
                    IconButton(onClick = {
                        showSnack("Wallet: ₹${walletBalance.toInt()} • ${PriceLabels.forType(sessionType)}")
                    }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Menu",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            // 4. Bottom Input Bar - Theme-aware elevated container at bottom with 16.dp padding
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    // Quick Questions Row
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        items(quickQuestions, key = { it }) { q ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { sendMessage(q) }
                            ) {
                                Text(
                                    text = q,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Left: Share saved Birth Details (+) icon
                        IconButton(
                            onClick = {
                                val sessionPrefs = UserSession(context)
                                val dob = sessionPrefs.getBirthDate().trim()
                                val tob = sessionPrefs.getBirthTime().trim()
                                val pob = sessionPrefs.getBirthPlace().trim()
                                val parts = buildList {
                                    if (dob.isNotBlank()) add("DOB: $dob")
                                    if (tob.isNotBlank()) add("Time: $tob")
                                    if (pob.isNotBlank()) add("Place: $pob")
                                }
                                if (parts.isEmpty()) {
                                    showSnack(
                                        if (isHindi) "कृपया पहले प्रोफ़ाइल में अपना जन्म विवरण जोड़ें" else "Please add your birth details in Profile first"
                                    )
                                } else {
                                    sendMessage(
                                        if (isHindi) "[मेरा जन्म विवरण: ${parts.joinToString(" | ")}]"
                                        else "[Birth Details: ${parts.joinToString(" | ")}]"
                                    )
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Share Birth Details",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        OutlinedTextField(
                            value = inputMessage,
                            onValueChange = { inputMessage = it },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(24.dp)),
                            placeholder = {
                                Text(
                                    text = if (isHindi) "अपना संदेश लिखें..." else "Type your message...",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { sendMessage(inputMessage) }),
                            maxLines = 3,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SaffronPrimary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        )

                        // Right: Circular Saffron send button (SaffronPrimary, size 48.dp)
                        IconButton(
                            onClick = { sendMessage(inputMessage) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SaffronPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        // 2. Chat Body & Message Bubbles (Cream Background #F9FBF9)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )

            // Message Bubble List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = todayFormatted,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                if (messages.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (sessionController.isActive) {
                                        if (isHindi) "${sadhak.nameHi} के साथ परामर्श शुरू हो गया है। अपना प्रश्न नीचे भेजें।"
                                        else "Connected with ${sadhak.nameEn}. Send your message below to begin."
                                    } else {
                                        if (isHindi) "${sadhak.nameHi} को अनुरोध भेजा गया है। आप अपना पहला प्रश्न अभी लिखकर भेज सकते हैं।"
                                        else "Request sent to ${sadhak.nameEn}. You can send your first message right away."
                                    },
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    if (msg.isSpecialCard) {
                        // 3. Special spiritual Card Component (Inside Chat)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.tertiary),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f),
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_spiritual_lotus),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = msg.cardTitle ?: "विशेष उपाय: शुक्ल पक्ष",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = msg.text,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    } else {
                        val isUser = msg.isFromUser
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isUser) SaffronPrimary else MaterialTheme.colorScheme.surface,
                                border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 1.dp,
                                modifier = Modifier.widthIn(max = 300.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    if (!isUser) {
                                        Text(
                                            text = msg.senderName,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                    }

                                    Text(
                                        text = msg.text,
                                        fontSize = 14.sp,
                                        color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                                        lineHeight = 20.sp
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = msg.formattedTime,
                                            fontSize = 11.sp,
                                            color = if (isUser) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (isUser) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Filled.DoneAll,
                                                contentDescription = "Read",
                                                tint = Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isSadhakTyping) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${if (isHindi) sadhak.nameHi else sadhak.nameEn} विचार कर रहे हैं...",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingCrisisMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { pendingCrisisMessage = null },
            title = {
                Text(
                    stringResource(R.string.crisis_dialog_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = SaffronPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.crisis_dialog_body),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        com.example.utils.SafetyAndCrisisManager.callTeleManas(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary)
                ) {
                    Text(stringResource(R.string.crisis_call_tele_manas))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingCrisisMessage = null
                        executeSend(msg)
                    }
                ) {
                    Text(stringResource(R.string.crisis_send_anyway))
                }
            }
        )
    }
}
