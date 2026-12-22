package com.example.ui.screens

import com.example.utils.AgoraVoiceManager
import com.example.utils.AnalyticsHelper
import com.example.utils.CallForegroundService
import com.example.utils.SessionBilling
import com.example.utils.SessionType
import com.example.utils.PriceLabels
import com.example.utils.Pricing
import com.example.ui.components.rememberSessionController
import com.example.ui.components.PostConsultationReviewDialog
import com.example.ui.components.SessionStatusBar
import com.example.ui.components.sessionErrorText
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.launch
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.models.SadhakItem
import com.example.ui.theme.*
import com.example.utils.FirestoreProvider
import android.Manifest
import android.app.Activity
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.testTag
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import java.util.Locale

/**
 * Full-screen Interactive Audio Call Screen with Ringing, Live Timer, Mute, Speaker, and End Call
 */
@Composable
fun LiveAudioCallScreen(
    sadhak: SadhakItem,
    isHindi: Boolean,
    userId: String,
    userName: String,
    walletBalance: Double?,
    onEndCall: () -> Unit,
    onLowBalance: () -> Unit = onEndCall,
    sessionType: SessionType = SessionType.CALL_PER_MIN,
    callDocId: String? = null
) {
    com.example.security.SecureScreenEffect(enabled = true)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val db = remember { FirestoreProvider.get(context) }
    val authUid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
    val effectiveUserId = remember(authUid, userId) {
        authUid ?: userId.ifBlank { "user_${System.currentTimeMillis()}" }
    }

    var currentCallDocId by remember(sadhak.id, callDocId) { mutableStateOf<String?>(callDocId) }
    var callStatus by remember { mutableStateOf("CALLING") }

    var isCallConnected by remember { mutableStateOf(false) }
    var callDurationSeconds by remember { mutableIntStateOf(0) }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeakerOn by remember { mutableStateOf(true) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var isLocalEndInitiated by remember { mutableStateOf(false) }
    var callError by remember { mutableStateOf<String?>(null) }
    var activeJoinJob by remember { mutableStateOf<Job?>(null) }
    val latestIsHindi by rememberUpdatedState(isHindi)
    val latestOnEndCall by rememberUpdatedState(onEndCall)
    val lifecycleOwner = LocalLifecycleOwner.current
    val hostActivity = remember(context) {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return@remember ctx
            ctx = ctx.baseContext
        }
        null
    }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showMicRationaleDialog by remember { mutableStateOf(false) }
    var showMicSettingsDialog by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            showMicRationaleDialog = false
            showMicSettingsDialog = false
        } else {
            val shouldShowRationale = hostActivity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    hostActivity,
                    Manifest.permission.RECORD_AUDIO
                )
            if (shouldShowRationale) {
                showMicRationaleDialog = true
            } else {
                showMicSettingsDialog = true
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                hasMicPermission = granted
                if (granted) {
                    showMicRationaleDialog = false
                    showMicSettingsDialog = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!hasMicPermission) {
            val shouldShowRationale = hostActivity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    hostActivity,
                    Manifest.permission.RECORD_AUDIO
                )
            if (shouldShowRationale) {
                showMicRationaleDialog = true
            } else {
                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    // Server-billed session: price, duration and debit are decided by Cloud Functions.
    // Wait until microphone permission is granted before creating the billed session.
    val sessionController = rememberSessionController(
        type = sessionType,
        providerId = sadhak.id,
        autoStart = hasMicPermission,
        onExpired = {
            if (!isLocalEndInitiated) {
                isLocalEndInitiated = true
                activeJoinJob?.cancel()
                activeJoinJob = null
                AgoraVoiceManager.leave()
                CallForegroundService.stop(context)
                currentCallDocId?.let { cid ->
                    db.collection("active_calls").document(cid).update("status", "ENDED")
                        .addOnFailureListener {}
                }
                showReviewDialog = true
            }
        }
    )

    fun endCallWithReview() {
        if (isLocalEndInitiated) return
        isLocalEndInitiated = true
        activeJoinJob?.cancel()
        activeJoinJob = null
        sessionController.end()
        AgoraVoiceManager.leave()
        CallForegroundService.stop(context)
        val activeId = currentCallDocId ?: sessionController.sessionId.takeIf { it.isNotBlank() }
        if (!activeId.isNullOrBlank()) {
            db.collection("active_calls").document(activeId).update("status", "ENDED")
                .addOnFailureListener {}
        }
        showReviewDialog = true
    }

    // Intercept back button to cleanly hang up and release Agora voice resources
    BackHandler {
        isLocalEndInitiated = true
        activeJoinJob?.cancel()
        activeJoinJob = null
        sessionController.end()
        AgoraVoiceManager.leave()
        CallForegroundService.stop(context)
        currentCallDocId?.let { cid ->
            db.collection("active_calls").document(cid).update("status", "ENDED")
                .addOnFailureListener {}
        }
        latestOnEndCall()
    }

    // Attach real-time snapshot listener on active_calls doc and react to status transitions:
    // status == "CALLING"  — show outgoing/ringing call state
    // status == "ACCEPTED" / "CONNECTED" — transition to active/connected call state
    // status == "ENDED" — end call screen (tear down call UI unless local end opened review)
    // status == "REJECTED" — show rejected state and end call screen
    DisposableEffect(currentCallDocId) {
        val cid = currentCallDocId
        if (cid == null) return@DisposableEffect onDispose { }
        val docRef = db.collection("active_calls").document(cid)
        var confirmSent = false
        var connectedUpdateSent = false
        val registration = docRef.addSnapshotListener { snapshot, e ->
            if (e != null) return@addSnapshotListener
            if (snapshot != null && snapshot.exists()) {
                val status = snapshot.getString("status")?.uppercase(Locale.getDefault()) ?: "CALLING"
                callStatus = status
                when (status) {
                    "CALLING", "RINGING", "WAITING" -> {
                        isCallConnected = false
                    }
                    "ACCEPTED", "CONNECTED" -> {
                        isCallConnected = true
                        if (!confirmSent) {
                            confirmSent = true
                            coroutineScope.launch { SessionBilling.confirmConnection(cid) }
                        }
                        if (status == "ACCEPTED" && !connectedUpdateSent) {
                            connectedUpdateSent = true
                            docRef.update("status", "CONNECTED").addOnFailureListener {
                                connectedUpdateSent = false
                            }
                        }
                    }
                    "ENDED" -> {
                        if (!isLocalEndInitiated && !showReviewDialog) {
                            sessionController.end()
                            AgoraVoiceManager.leave()
                            CallForegroundService.stop(context)
                            latestOnEndCall()
                        }
                    }
                    "REJECTED", "MISSED", "FAILED" -> {
                        if (!isLocalEndInitiated) {
                            isLocalEndInitiated = true
                            sessionController.end()
                            AgoraVoiceManager.leave()
                            CallForegroundService.stop(context)
                            Toast.makeText(
                                context,
                                if (latestIsHindi) "Sadhak व्यस्त हैं / कॉल अस्वीकार हुई" else "Call rejected by Sadhak",
                                Toast.LENGTH_LONG
                            ).show()
                            latestOnEndCall()
                        }
                    }
                }
            }
        }
        onDispose { registration.remove() }
    }

    LaunchedEffect(sessionController.isActive) {
        if (sessionController.isActive) {
            isCallConnected = true
        }
    }

    // Once the server has started the session and mic permission is granted, fetch an RTC token and join.
    LaunchedEffect(sessionController.sessionId, hasMicPermission) {
        val sessionId = sessionController.sessionId
        if (sessionId.isBlank()) return@LaunchedEffect
        currentCallDocId = sessionId
        if (!hasMicPermission) return@LaunchedEffect
        val displayName = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
        val generation = AgoraVoiceManager.prepareNewCall()
        activeJoinJob = coroutineContext[Job]
        CallForegroundService.start(context, displayName, isHindi, sessionId)
        try {
            var tokenResult: Result<com.example.utils.AgoraJoinInfo> = Result.failure(IllegalStateException("Token not fetched"))
            val maxAttempts = 3
            for (attempt in 1..maxAttempts) {
                tokenResult = SessionBilling.getAgoraToken(sessionId)
                ensureActive()
                val err = tokenResult.exceptionOrNull()
                if (tokenResult.isSuccess || err == null) break
                if (err is CancellationException) throw err
                val code = (err as? com.google.firebase.functions.FirebaseFunctionsException)?.code
                val isNonTransient = code == com.google.firebase.functions.FirebaseFunctionsException.Code.PERMISSION_DENIED ||
                    code == com.google.firebase.functions.FirebaseFunctionsException.Code.UNAUTHENTICATED ||
                    code == com.google.firebase.functions.FirebaseFunctionsException.Code.INVALID_ARGUMENT ||
                    code == com.google.firebase.functions.FirebaseFunctionsException.Code.FAILED_PRECONDITION
                if (isNonTransient || attempt >= maxAttempts) break
                delay(1000L)
                ensureActive()
            }
            tokenResult
                .onSuccess { info ->
                    val ready = AgoraVoiceManager.initEngineAsync(
                        context = context,
                        serverAppId = info.appId,
                        expectedGeneration = generation
                    )
                    ensureActive()
                    if (ready) {
                        val joined = AgoraVoiceManager.joinAsync(
                            channelName = info.channel,
                            token = info.token,
                            uid = info.uid,
                            expectedGeneration = generation
                        )
                        ensureActive()
                        if (!joined) {
                            CallForegroundService.stop(context)
                            callError = if (isHindi) "कॉल कनेक्ट नहीं हो सकी" else "Could not connect the call"
                        }
                    } else {
                        CallForegroundService.stop(context)
                        callError = if (isHindi) "ऑडियो इंजन प्रारंभ नहीं हो सका" else "Could not initialize voice engine"
                    }
                }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    ensureActive()
                    CallForegroundService.stop(context)
                    callError = if (isHindi) "कॉल टोकन प्राप्त नहीं हुआ" else "Could not get call token"
                }
        } catch (ce: CancellationException) {
            AgoraVoiceManager.leave()
            CallForegroundService.stop(context)
            throw ce
        } finally {
            if (activeJoinJob === coroutineContext[Job]) {
                activeJoinJob = null
            }
        }
    }

    // Session failed to start (e.g. low balance): leave the screen.
    LaunchedEffect(sessionController.error, sessionController.session) {
        val err = sessionController.error
        if (err != null && sessionController.session == null) {
            CallForegroundService.stop(context)
            Toast.makeText(context, sessionErrorText(err, isHindi), Toast.LENGTH_LONG).show()
            currentCallDocId?.let { cid ->
                db.collection("active_calls").document(cid).update("status", "ENDED")
            }
            val minRate = if (sessionType == SessionType.SESSION_30) {
                (if (sadhak.sessionPrice30Min <= 0) Pricing.MIN_SESSION_30_RUPEES else Pricing.clampSession30Price(sadhak.sessionPrice30Min)).toDouble()
            } else {
                Pricing.clampPerMinRate(sadhak.callPricePerMin).toDouble()
            }
            if (err.isInsufficientBalance || (walletBalance ?: 0.0) < minRate) {
                onLowBalance()
            } else {
                onEndCall()
            }
        }
    }

    val latestIsSpeakerOn by rememberUpdatedState(isSpeakerOn)

    LaunchedEffect(callError) {
        callError?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }

    LaunchedEffect(sessionController.sessionId, currentCallDocId) {
        AgoraVoiceManager.onJoined = {
            AgoraVoiceManager.setSpeaker(latestIsSpeakerOn)
        }
        AgoraVoiceManager.onRemoteJoined = {
            val activeId = currentCallDocId ?: sessionController.sessionId.takeIf { it.isNotBlank() }
            if (!activeId.isNullOrBlank()) {
                coroutineScope.launch { SessionBilling.confirmConnection(activeId) }
                db.collection("active_calls").document(activeId).update("status", "CONNECTED")
            }
            isCallConnected = true
        }
        AgoraVoiceManager.onRemoteLeft = {
            if (!isLocalEndInitiated) {
                isLocalEndInitiated = true
                activeJoinJob?.cancel()
                activeJoinJob = null
                coroutineScope.launch {
                    sessionController.end()
                    AgoraVoiceManager.leave()
                    CallForegroundService.stop(context)
                    val activeId = currentCallDocId ?: sessionController.sessionId.takeIf { it.isNotBlank() }
                    if (!activeId.isNullOrBlank()) {
                        db.collection("active_calls").document(activeId).update("status", "ENDED")
                    }
                    showReviewDialog = true
                }
            }
        }
        AgoraVoiceManager.onTokenPrivilegeWillExpire = {
            val activeId = currentCallDocId ?: sessionController.sessionId.takeIf { it.isNotBlank() }
            if (!activeId.isNullOrBlank() && !sessionController.isEnded) {
                coroutineScope.launch {
                    var renewed = false
                    for (attempt in 0 until 3) {
                        if (sessionController.isEnded) break
                        val res = SessionBilling.getAgoraToken(activeId)
                        if (res.isSuccess) {
                            res.getOrNull()?.let { AgoraVoiceManager.renewToken(it.token) }
                            renewed = true
                            break
                        }
                        if (attempt < 2) delay(3_000L)
                    }
                    if (!renewed && !sessionController.isEnded) {
                        callError = if (isHindi) "कॉल टोकन नवीनीकरण विफल रहा" else "Could not refresh call token"
                    }
                }
            }
        }
        AgoraVoiceManager.onConnectionLost = {
            coroutineScope.launch {
                callError = if (isHindi) "नेटवर्क कनेक्शन बाधित हुआ, पुनः जुड़ने का प्रयास..." else "Connection lost. Attempting to reconnect..."
            }
        }
        AgoraVoiceManager.onError = { code ->
            android.util.Log.e("CallConsultation", "Agora voice error code=$code")
            coroutineScope.launch {
                callError = if (isHindi) "ऑडियो कनेक्शन में समस्या आई। कृपया पुनः प्रयास करें।" else "Audio connection ran into a problem. Please try again."
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeJoinJob?.cancel()
            activeJoinJob = null
            sessionController.end()
            AgoraVoiceManager.leave()
            CallForegroundService.stop(context)
            AgoraVoiceManager.onJoined = null
            AgoraVoiceManager.onRemoteJoined = null
            AgoraVoiceManager.onRemoteLeft = null
            AgoraVoiceManager.onTokenPrivilegeWillExpire = null
            AgoraVoiceManager.onConnectionLost = null
            AgoraVoiceManager.onError = null
        }
    }

    // Call Duration Timer (display only; billing is server-side)
    LaunchedEffect(isCallConnected) {
        if (isCallConnected) {
            while (true) {
                delay(1000)
                callDurationSeconds++
            }
        }
    }

    val formattedDuration = remember(callDurationSeconds) {
        val minutes = callDurationSeconds / 60
        val seconds = callDurationSeconds % 60
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    if (showReviewDialog) {
        PostConsultationReviewDialog(
            sadhak = sadhak,
            consultationId = currentCallDocId ?: "",
            sessionType = "call",
            durationSeconds = callDurationSeconds,
            isHindi = isHindi,
            userId = effectiveUserId,
            userName = userName,
            onDismiss = {
                showReviewDialog = false
                sessionController.end()
                currentCallDocId?.let { cid ->
                    db.collection("active_calls").document(cid).update("status", "ENDED")
                }
                onEndCall()
            },
            onSubmitSuccess = {
                showReviewDialog = false
                sessionController.end()
                currentCallDocId?.let { cid ->
                    db.collection("active_calls").document(cid).update("status", "ENDED")
                }
                onEndCall()
            }
        )
    }

    if (showMicRationaleDialog && !hasMicPermission) {
        AlertDialog(
            onDismissRequest = { showMicRationaleDialog = false },
            title = {
                Text(
                    text = if (isHindi) "माइक्रोफ़ोन अनुमति आवश्यक है" else "Microphone Permission Required",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isHindi) {
                        "साधक के साथ लाइव ऑडियो परामर्श के लिए माइक्रोफ़ोन की अनुमति देना आवश्यक है।"
                    } else {
                        "Microphone access is required so you can speak with your Sadhak during a live voice consultation."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMicRationaleDialog = false
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    modifier = Modifier.testTag("mic_rationale_allow_button")
                ) {
                    Text(if (isHindi) "अनुमति दें" else "Allow")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showMicRationaleDialog = false
                        sessionController.end()
                        AgoraVoiceManager.leave()
                        CallForegroundService.stop(context)
                        currentCallDocId?.let { cid ->
                            db.collection("active_calls").document(cid).update("status", "ENDED")
                        }
                        onEndCall()
                    },
                    modifier = Modifier.testTag("mic_rationale_cancel_button")
                ) {
                    Text(if (isHindi) "कॉल समाप्त करें" else "End Call")
                }
            }
        )
    }

    if (showMicSettingsDialog && !hasMicPermission) {
        AlertDialog(
            onDismissRequest = { showMicSettingsDialog = false },
            title = {
                Text(
                    text = if (isHindi) "सेटिंग्स से माइक्रोफ़ोन चालू करें" else "Enable Microphone in Settings",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isHindi) {
                        "माइक्रोफ़ोन अनुमति स्थायी रूप से अस्वीकार की गई है। ऑडियो कॉल के लिए ऐप सेटिंग्स में जाकर माइक्रोफ़ोन अनुमति दें।"
                    } else {
                        "Microphone permission was permanently denied. Please open App Settings and enable Microphone access to join the voice call."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMicSettingsDialog = false
                        val settingsIntent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        runCatching { context.startActivity(settingsIntent) }
                    },
                    modifier = Modifier.testTag("mic_open_settings_button")
                ) {
                    Text(if (isHindi) "सेटिंग्स खोलें" else "Open Settings")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showMicSettingsDialog = false
                        sessionController.end()
                        AgoraVoiceManager.leave()
                        CallForegroundService.stop(context)
                        currentCallDocId?.let { cid ->
                            db.collection("active_calls").document(cid).update("status", "ENDED")
                        }
                        onEndCall()
                    },
                    modifier = Modifier.testTag("mic_settings_cancel_button")
                ) {
                    Text(if (isHindi) "कॉल समाप्त करें" else "End Call")
                }
            }
        )
    }

    DevbhashaTheme(darkTheme = true) {
        val colorScheme = MaterialTheme.colorScheme
        Scaffold(
            containerColor = colorScheme.background
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Status Bar
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 20.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.onBackground.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, colorScheme.onBackground.copy(alpha = 0.15f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                            val pulseAlpha by infiniteTransition.animateFloat(
                                initialValue = 0.3f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(800, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "pulseAlpha"
                            )
                            val dotColor = if (isCallConnected) colorScheme.online else colorScheme.primary

                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (!isCallConnected) dotColor.copy(alpha = pulseAlpha) else dotColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isCallConnected) {
                                    if (isHindi) "सक्रिय ऑडियो परामर्श • $formattedDuration" else "Active Call • $formattedDuration"
                                } else if (callStatus == "REJECTED") {
                                    if (isHindi) "कॉल अस्वीकार हुई" else "Call Rejected"
                                } else {
                                    if (isHindi) "Sadhak को कॉल हो रही है (Ringing)..." else "Calling Sadhak (Ringing)..."
                                },
                                color = colorScheme.onBackground,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "100% End-to-End Encrypted Vedic Audio",
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    SessionStatusBar(
                        controller = sessionController,
                        isHindi = isHindi,
                        darkBackground = true
                    )

                    callError?.let { errorMsg ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("call_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = errorMsg,
                                    color = colorScheme.onErrorContainer,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Center Sadhak Avatar
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    com.example.ui.components.SadhakAvatar(
                        sadhak = sadhak,
                        isHindi = isHindi,
                        size = 118.dp,
                        borderColor = colorScheme.primary,
                        borderWidth = 3.dp,
                        backgroundColor = colorScheme.surfaceContainerHigh,
                        initialTextColor = colorScheme.onSurface,
                        initialFontSize = 44.sp,
                        showOnlineBadge = false
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = if (isHindi) sadhak.nameHi else sadhak.nameEn,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (isHindi) sadhak.titleHi else sadhak.titleEn,
                        fontSize = 13.5.sp,
                        color = colorScheme.secondary,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        color = colorScheme.onBackground.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (isCallConnected) {
                                if (isHindi) "सात्विक वैदिक परामर्श चालू है" else "Sacred Vedic Session Live"
                            } else if (callStatus == "REJECTED") {
                                if (isHindi) "Sadhak इस समय व्यस्त हैं" else "Sadhak is currently busy"
                            } else {
                                if (isHindi) "रिंग हो रहा है • कृपया प्रतीक्षा करें" else "Ringing • Please wait for answer"
                            },
                            color = colorScheme.onSurface,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                // Bottom In-Call Controls
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Mute Button
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    isMuted = !isMuted
                                    AgoraVoiceManager.setMuted(isMuted)
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(if (isMuted) colorScheme.errorContainer else colorScheme.onBackground.copy(alpha = 0.15f))
                                    .testTag("call_mute_button")
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                    contentDescription = "Mute",
                                    tint = if (isMuted) colorScheme.onErrorContainer else colorScheme.onBackground,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isMuted) (if (isHindi) "म्यूट" else "Muted") else (if (isHindi) "माइक" else "Mic"),
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }

                        // End Call Big Red Button
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    sessionController.end()
                                    AgoraVoiceManager.leave()
                                    CallForegroundService.stop(context)
                                    currentCallDocId?.let { cid ->
                                        db.collection("active_calls").document(cid).update("status", "ENDED")
                                    }
                                    showReviewDialog = true
                                },
                                modifier = Modifier
                                    .size(68.dp)
                                    .shadow(8.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(colorScheme.errorContainer)
                                    .testTag("call_end_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CallEnd,
                                    contentDescription = "End Call",
                                    tint = colorScheme.onErrorContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isHindi) "समाप्त करें" else "End Call",
                                color = colorScheme.error,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        // Speaker Button
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    isSpeakerOn = !isSpeakerOn
                                    AgoraVoiceManager.setSpeaker(isSpeakerOn)
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(if (isSpeakerOn) colorScheme.primaryContainer else colorScheme.onBackground.copy(alpha = 0.15f))
                                    .testTag("call_speaker_button")
                            ) {
                                Icon(
                                    imageVector = if (isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDescription = "Speaker",
                                    tint = if (isSpeakerOn) colorScheme.onPrimaryContainer else colorScheme.onBackground,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isSpeakerOn) (if (isHindi) "स्पीकर ON" else "Speaker ON") else (if (isHindi) "स्पीकर" else "Speaker"),
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
