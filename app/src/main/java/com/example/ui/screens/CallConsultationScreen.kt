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
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.delay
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
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val db = remember { FirestoreProvider.get(context) }
    val authUid = FirebaseAuth.getInstance().currentUser?.uid
    val effectiveUserId = authUid ?: userId.ifBlank { "user_${System.currentTimeMillis()}" }

    var currentCallDocId by remember(sadhak.id, callDocId) { mutableStateOf<String?>(callDocId) }
    var callStatus by remember { mutableStateOf("CALLING") }

    var isCallConnected by remember { mutableStateOf(false) }
    var callDurationSeconds by remember { mutableIntStateOf(0) }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeakerOn by remember { mutableStateOf(true) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var callError by remember { mutableStateOf<String?>(null) }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (!granted) {
            Toast.makeText(
                context,
                if (isHindi) "वॉइस कॉल के लिए माइक्रोफ़ोन अनुमति आवश्यक है" else "Microphone permission is required for voice calls",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasMicPermission) {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Server-billed session: price, duration and debit are decided by Cloud Functions.
    val sessionController = rememberSessionController(
        type = sessionType,
        providerId = sadhak.id,
        onExpired = {
            AgoraVoiceManager.leave()
            CallForegroundService.stop(context)
            currentCallDocId?.let { cid ->
                db.collection("active_calls").document(cid).update("status", "ENDED")
            }
            showReviewDialog = true
        }
    )

    // Intercept back button to cleanly hang up and release Agora voice resources
    BackHandler {
        sessionController.end()
        AgoraVoiceManager.leave()
        CallForegroundService.stop(context)
        currentCallDocId?.let { cid ->
            db.collection("active_calls").document(cid).update("status", "ENDED")
        }
        onEndCall()
    }

    // Attach real-time snapshot listener on active_calls doc and react to status transitions:
    // status == "CALLING"  — show outgoing/ringing call state
    // status == "ACCEPTED" / "CONNECTED" — transition to active/connected call state
    // status == "ENDED" — end call screen (tear down call UI)
    // status == "REJECTED" — show rejected state and end call screen
    DisposableEffect(currentCallDocId) {
        val cid = currentCallDocId
        if (cid == null) return@DisposableEffect onDispose { }
        val docRef = db.collection("active_calls").document(cid)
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
                        coroutineScope.launch { SessionBilling.confirmConnection(cid) }
                        if (status == "ACCEPTED") {
                            docRef.update("status", "CONNECTED")
                        }
                    }
                    "ENDED" -> {
                        sessionController.end()
                        AgoraVoiceManager.leave()
                        CallForegroundService.stop(context)
                        onEndCall()
                    }
                    "REJECTED", "MISSED", "FAILED" -> {
                        sessionController.end()
                        AgoraVoiceManager.leave()
                        CallForegroundService.stop(context)
                        Toast.makeText(
                            context,
                            if (isHindi) "Sadhak व्यस्त हैं / कॉल अस्वीकार हुई" else "Call rejected by Sadhak",
                            Toast.LENGTH_LONG
                        ).show()
                        onEndCall()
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
        SessionBilling.getAgoraToken(sessionId)
            .onSuccess { info ->
                val ready = AgoraVoiceManager.initEngine(context, info.appId)
                if (ready) {
                    val joined = AgoraVoiceManager.join(info.channel, info.token, info.uid)
                    if (joined) {
                        val displayName = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
                        CallForegroundService.start(context, displayName, isHindi)
                    } else {
                        callError = if (isHindi) "कॉल कनेक्ट नहीं हो सकी" else "Could not connect the call"
                    }
                }
            }
            .onFailure {
                callError = if (isHindi) "कॉल टोकन प्राप्त नहीं हुआ" else "Could not get call token"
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
            if ((err is com.example.utils.SessionBillingException && err.isInsufficientBalance) || (walletBalance ?: 0.0) < minRate) {
                onLowBalance()
            } else {
                onEndCall()
            }
        }
    }

    LaunchedEffect(sessionController.sessionId, sessionController.isEnded) {
        val sid = sessionController.sessionId
        if (sid.isBlank() || sessionController.isEnded) return@LaunchedEffect
        while (!sessionController.isEnded) {
            delay(60_000L)
            if (sessionController.isEnded) break
            var attempts = 0
            while (attempts < 3 && !sessionController.isEnded) {
                val res = SessionBilling.getAgoraToken(sid)
                if (res.isSuccess) {
                    res.getOrNull()?.let { AgoraVoiceManager.renewToken(it.token) }
                    break
                }
                attempts++
                if (attempts < 3 && !sessionController.isEnded) {
                    delay(5_000L)
                }
            }
        }
    }

    LaunchedEffect(callError) {
        callError?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }

    LaunchedEffect(sessionController.sessionId, currentCallDocId) {
        AgoraVoiceManager.onRemoteJoined = {
            val activeId = currentCallDocId ?: sessionController.sessionId.takeIf { it.isNotBlank() }
            if (!activeId.isNullOrBlank()) {
                coroutineScope.launch { SessionBilling.confirmConnection(activeId) }
                db.collection("active_calls").document(activeId).update("status", "CONNECTED")
            }
            isCallConnected = true
        }
        AgoraVoiceManager.onRemoteLeft = {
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

    DisposableEffect(Unit) {
        onDispose {
            AgoraVoiceManager.leave()
            CallForegroundService.stop(context)
            AgoraVoiceManager.onRemoteJoined = null
            AgoraVoiceManager.onRemoteLeft = null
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
                currentCallDocId?.let { cid ->
                    db.collection("active_calls").document(cid).update("status", "ENDED")
                }
                onEndCall()
            },
            onSubmitSuccess = {
                showReviewDialog = false
                currentCallDocId?.let { cid ->
                    db.collection("active_calls").document(cid).update("status", "ENDED")
                }
                onEndCall()
            }
        )
    }

    Scaffold(
        containerColor = Color(0xFF0F172A) // Rich Deep Vedic Navy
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
                    color = Color.White.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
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
                        val dotColor = if (isCallConnected) Color(0xFF10B981) else Saffron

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
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "100% End-to-End Encrypted Vedic Audio",
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8)
                )

                Spacer(modifier = Modifier.height(10.dp))

                SessionStatusBar(
                    controller = sessionController,
                    isHindi = isHindi,
                    darkBackground = true
                )
            }

            // Center Sadhak Avatar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                com.example.ui.components.SadhakAvatar(
                    sadhak = sadhak,
                    isHindi = isHindi,
                    size = 118.dp,
                    borderColor = Saffron,
                    borderWidth = 3.dp,
                    backgroundColor = Color(0xFF1E293B),
                    initialTextColor = Color.White,
                    initialFontSize = 44.sp,
                    showOnlineBadge = false
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = if (isHindi) sadhak.nameHi else sadhak.nameEn,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (isHindi) sadhak.titleHi else sadhak.titleEn,
                    fontSize = 13.5.sp,
                    color = Color(0xFFD0BF75),
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    color = Color.White.copy(alpha = 0.08f),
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
                        color = Color(0xFFE2E8F0),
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
                                .background(if (isMuted) Color(0xFFEF4444) else Color.White.copy(alpha = 0.15f))
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                contentDescription = "Mute",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isMuted) (if (isHindi) "म्यूट" else "Muted") else (if (isHindi) "माइक" else "Mic"),
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp
                        )
                    }

                    // End Call Big Red Button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = {
                                AgoraVoiceManager.leave()
                                CallForegroundService.stop(context)
                                currentCallDocId?.let { cid ->
                                    db.collection("active_calls").document(cid).update("status", "ENDED")
                                }
                                sessionController.end()
                                showReviewDialog = true
                            },
                            modifier = Modifier
                                .size(68.dp)
                                .shadow(8.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color(0xFFDC2626))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CallEnd,
                                contentDescription = "End Call",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isHindi) "समाप्त करें" else "End Call",
                            color = Color(0xFFFCA5A5),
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
                                .background(if (isSpeakerOn) SaffronPrimary else Color.White.copy(alpha = 0.15f))
                        ) {
                            Icon(
                                imageVector = if (isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Speaker",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isSpeakerOn) (if (isHindi) "स्पीकर ON" else "Speaker ON") else (if (isHindi) "स्पीकर" else "Speaker"),
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
