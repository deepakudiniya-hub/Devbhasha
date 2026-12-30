package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.PostConsultationReviewDialog
import com.example.ui.components.ThankYouModalCard
import com.example.ui.components.rememberSessionController
import com.example.ui.components.sessionErrorText
import com.example.ui.models.SadhakItem
import com.example.utils.AgoraVoiceManager
import com.example.utils.CallForegroundService
import com.example.utils.FirestoreProvider
import com.example.utils.Pricing
import com.example.utils.SessionBilling
import com.example.utils.SessionType
import com.example.utils.localizedString
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Full-screen Interactive Audio Call Screen with Ringing, Live Timer, Mute, Speaker, and End Call.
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
    onAddBalance: () -> Unit = {},
    sessionType: SessionType = SessionType.CALL_PER_MIN,
    callDocId: String? = null,
    initialQuestion: String = ""
) {
    com.example.security.SecureScreenEffect(enabled = true)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val db = remember { FirestoreProvider.get(context) }
    val authUid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
    val effectiveUserId = remember(authUid, userId) {
        authUid ?: userId.ifBlank { "user_${System.currentTimeMillis()}" }
    }

    var currentCallDocId by rememberSaveable(sadhak.id, callDocId) { mutableStateOf<String?>(callDocId) }
    var callStatus by rememberSaveable(sadhak.id) { mutableStateOf("CALLING") }

    var isCallConnected by rememberSaveable(sadhak.id) { mutableStateOf(false) }
    var callDurationSeconds by rememberSaveable(sadhak.id) { mutableIntStateOf(0) }
    var isMuted by rememberSaveable(sadhak.id) { mutableStateOf(false) }
    var isSpeakerOn by rememberSaveable(sadhak.id) { mutableStateOf(true) }
    var showPostSessionThankYou by rememberSaveable(sadhak.id) { mutableStateOf(false) }
    var showReviewDialog by rememberSaveable(sadhak.id) { mutableStateOf(false) }
    var isLocalEndInitiated by rememberSaveable(sadhak.id) { mutableStateOf(false) }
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
                showPostSessionThankYou = true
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
        showPostSessionThankYou = true
    }

    fun abortCallWithoutReview() {
        sessionController.end()
        AgoraVoiceManager.leave()
        CallForegroundService.stop(context)
        currentCallDocId?.let { cid ->
            db.collection("active_calls").document(cid).update("status", "ENDED")
        }
        onEndCall()
    }

    var showEndCallConfirmDialog by remember { mutableStateOf(false) }

    BackHandler {
        showEndCallConfirmDialog = true
    }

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
                        if (!isLocalEndInitiated && !showReviewDialog && !showPostSessionThankYou) {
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
                                context.localizedString(R.string.call_rejected_toast, latestIsHindi),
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

    LaunchedEffect(sessionController.sessionId, sessionController.isActive) {
        val activeSid = sessionController.sessionId
        if (activeSid.isBlank() || !sessionController.isActive) return@LaunchedEffect
        while (true) {
            SessionBilling.sendHeartbeat(activeSid)
            delay(15_000L)
        }
    }

    LaunchedEffect(sessionController.sessionId, hasMicPermission) {
        val sessionId = sessionController.sessionId
        if (sessionId.isBlank()) return@LaunchedEffect
        currentCallDocId = sessionId
        if (!hasMicPermission) return@LaunchedEffect
        if (AgoraVoiceManager.isJoinedForSession(sessionId)) {
            AgoraVoiceManager.setMuted(isMuted)
            AgoraVoiceManager.setSpeaker(isSpeakerOn)
            return@LaunchedEffect
        }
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
                        if (joined) {
                            AgoraVoiceManager.markActiveSession(sessionId)
                        } else {
                            CallForegroundService.stop(context)
                            callError = context.localizedString(R.string.call_err_connect_failed, isHindi)
                        }
                    } else {
                        CallForegroundService.stop(context)
                        callError = context.localizedString(R.string.call_err_engine_init_failed, isHindi)
                    }
                }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    ensureActive()
                    CallForegroundService.stop(context)
                    callError = context.localizedString(R.string.call_err_token_failed, isHindi)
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
                Pricing.displayCallRate(sadhak).toDouble()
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
                        callError = context.localizedString(R.string.call_err_token_refresh_failed, latestIsHindi)
                    }
                }
            }
        }
        AgoraVoiceManager.onConnectionLost = {
            coroutineScope.launch {
                callError = context.localizedString(R.string.call_err_reconnecting, latestIsHindi)
            }
        }
        AgoraVoiceManager.onError = { code ->
            android.util.Log.e("CallConsultation", "Agora voice error code=$code")
            coroutineScope.launch {
                callError = context.localizedString(R.string.call_err_audio_problem, latestIsHindi)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val isConfigChange = hostActivity?.isChangingConfigurations == true
            if (isConfigChange) {
                AgoraVoiceManager.clearCallbacks()
                return@onDispose
            }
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

    if (showPostSessionThankYou) {
        val finishToHome = {
            showPostSessionThankYou = false
            sessionController.end()
            currentCallDocId?.let { cid ->
                db.collection("active_calls").document(cid).update("status", "ENDED")
            }
            onEndCall()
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
                showReviewDialog = true
            },
            isHindi = isHindi,
            cardTestTag = "post_session_thank_you_card"
        )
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

    CallConsultationDialogs(
        isHindi = isHindi,
        hasMicPermission = hasMicPermission,
        showMicRationaleDialog = showMicRationaleDialog,
        showMicSettingsDialog = showMicSettingsDialog,
        showEndCallConfirmDialog = showEndCallConfirmDialog,
        onAllowMicPermission = {
            showMicRationaleDialog = false
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        onOpenMicSettings = {
            showMicSettingsDialog = false
            val settingsIntent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
            runCatching { context.startActivity(settingsIntent) }
        },
        onCancelCall = {
            showMicRationaleDialog = false
            showMicSettingsDialog = false
            abortCallWithoutReview()
        },
        onDismissRationale = { showMicRationaleDialog = false },
        onDismissSettings = { showMicSettingsDialog = false },
        onConfirmEndCall = {
            showEndCallConfirmDialog = false
            endCallWithReview()
        },
        onDismissEndCall = { showEndCallConfirmDialog = false }
    )

    LiveCallContent(
        sadhak = sadhak,
        isCallConnected = isCallConnected,
        callStatus = callStatus,
        formattedDuration = formattedDuration,
        initialQuestion = initialQuestion,
        callError = callError,
        sessionController = sessionController,
        isMuted = isMuted,
        isSpeakerOn = isSpeakerOn,
        isHindi = isHindi,
        onAddBalance = onAddBalance,
        onToggleMute = {
            isMuted = !isMuted
            AgoraVoiceManager.setMuted(isMuted)
        },
        onEndCallClick = { showEndCallConfirmDialog = true },
        onToggleSpeaker = {
            isSpeakerOn = !isSpeakerOn
            AgoraVoiceManager.setSpeaker(isSpeakerOn)
        }
    )
}
