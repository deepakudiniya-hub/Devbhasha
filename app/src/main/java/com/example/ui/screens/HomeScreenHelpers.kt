package com.example.ui.screens

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Looper
import android.os.MessageQueue
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.models.AppConfig
import com.example.ui.models.SadhakItem
import com.example.utils.DreamSubmitResult
import com.example.utils.DreamSubmitter
import com.example.utils.PaymentResultEvent
import com.example.utils.RazorpayPaymentManager
import com.example.utils.SessionType
import com.example.utils.localizedString

@Composable
internal fun rememberIsNetworkOffline(context: Context): Boolean {
    var isNetworkOffline by remember {
        mutableStateOf(
            runCatching {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
                caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }.getOrDefault(false)
        )
    }
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                mainExecutor.execute { isNetworkOffline = false }
            }

            override fun onLost(network: Network) {
                mainExecutor.execute {
                    val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
                    isNetworkOffline = caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }
            }
        }
        val registered = runCatching {
            cm?.registerDefaultNetworkCallback(callback)
            true
        }.getOrDefault(false)
        onDispose {
            if (registered) {
                runCatching { cm?.unregisterNetworkCallback(callback) }
            }
        }
    }
    return isNetworkOffline
}

@Composable
internal fun HomeRazorpayEffects(
    userDisplayName: String,
    isHindi: Boolean,
    showToast: (String) -> Unit
) {
    val context = LocalContext.current

    // Warm up Razorpay on an idle frame after Home renders (skipped on emulators inside preload).
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching {
            val appCtx = context.applicationContext
            val queue = Looper.myQueue()
            val idleHandler = MessageQueue.IdleHandler {
                runCatching { RazorpayPaymentManager.preload(appCtx) }
                    .onFailure { Log.e("HomeScreen", "Razorpay idle preload failed", it) }
                false
            }
            queue.addIdleHandler(idleHandler)
        }.onFailure {
            Log.e("HomeScreen", "Failed to schedule Razorpay idle preload", it)
        }
    }

    LaunchedEffect(Unit) {
        RazorpayPaymentManager.paymentEvents.collect { event ->
            when (event) {
                is PaymentResultEvent.Success -> {
                    if (event.purpose == "dream_matlab") {
                        val text = event.dreamText.trim()
                        if (text.isNotBlank()) {
                            val submitRes = DreamSubmitter.submitDream(
                                userName = userDisplayName,
                                dreamText = text,
                                type = SessionType.DREAM_CHAT
                            )
                            when (submitRes) {
                                is DreamSubmitResult.Success -> {
                                    showToast(context.localizedString(R.string.home_payment_dream_sent, isHindi, submitRes.sadhakName))
                                }
                                is DreamSubmitResult.NoVerifiedSadhak -> {
                                    showToast(context.localizedString(R.string.home_payment_dream_offline, isHindi))
                                }
                                is DreamSubmitResult.InsufficientBalance -> {
                                    showToast(context.localizedString(R.string.home_payment_dream_insufficient, isHindi))
                                }
                                is DreamSubmitResult.Error -> {
                                    showToast(context.localizedString(R.string.home_payment_dream_error, isHindi))
                                }
                            }
                        }
                    } else {
                        showToast(context.localizedString(R.string.home_payment_success_wallet, isHindi))
                    }
                }
                is PaymentResultEvent.PendingSync -> {
                    showToast(context.localizedString(R.string.home_payment_pending_sync, isHindi))
                }
                is PaymentResultEvent.Error -> {
                    showToast(context.localizedString(R.string.home_payment_error, isHindi))
                }
            }
        }
    }
}

@Composable
internal fun HomeFullScreenOverlay(
    showHelpSupportScreen: Boolean,
    activeChatSadhak: SadhakItem?,
    activeCallingSadhak: SadhakItem?,
    activeCallingSessionType: SessionType,
    appConfig: AppConfig?,
    isHindi: Boolean,
    userId: String,
    userName: String,
    walletBalance: Double?,
    chatPrefill: String,
    onCloseHelpSupport: () -> Unit,
    onCloseChat: () -> Unit,
    onSwitchChatToCall: (SadhakItem) -> Unit,
    onEndCall: () -> Unit,
    onLowBalanceCall: () -> Unit,
    onShowRecharge: () -> Unit
) {
    when {
        showHelpSupportScreen -> {
            HelpSupportScreen(
                onBack = onCloseHelpSupport,
                appConfig = appConfig
            )
        }

        activeChatSadhak != null -> {
            LiveChatRoomScreen(
                sadhak = activeChatSadhak,
                isHindi = isHindi,
                userId = userId,
                userName = userName,
                walletBalance = walletBalance ?: 0.0,
                onCloseChat = onCloseChat,
                onStartCall = { onSwitchChatToCall(activeChatSadhak) },
                onLowBalance = onShowRecharge,
                onAddBalance = onShowRecharge,
                initialMessage = chatPrefill
            )
        }

        activeCallingSadhak != null -> {
            LiveAudioCallScreen(
                sadhak = activeCallingSadhak,
                isHindi = isHindi,
                userId = userId,
                userName = userName,
                walletBalance = walletBalance,
                sessionType = activeCallingSessionType,
                initialQuestion = chatPrefill,
                onEndCall = onEndCall,
                onLowBalance = onLowBalanceCall,
                onAddBalance = onShowRecharge
            )
        }
    }
}

@Composable
internal fun HomeToastBanner(
    toastMessage: String?,
    showDock: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toastMessage != null,
        enter = fadeIn() + slideInVertically(initialOffsetY = { 20 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { 20 }),
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = if (showDock) 96.dp else 20.dp, start = 24.dp, end = 24.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.inverseSurface,
            shadowElevation = 8.dp
        ) {
            Text(
                text = toastMessage ?: "",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.inverseOnSurface
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
            )
        }
    }
}

@Composable
internal fun HomeSessionObservers(
    context: Context,
    targetUserDocId: String,
    userSession: com.example.utils.UserSession,
    userDisplayName: String,
    onBalanceUpdate: (Double?) -> Unit,
    onTransactionsUpdate: (List<com.example.ui.models.WalletTransaction>) -> Unit,
    onUserEmailUpdate: (String) -> Unit,
    onUserDisplayNameUpdate: (String) -> Unit
) {
    DisposableEffect(targetUserDocId) {
        val reg = runCatching {
            com.example.utils.WalletRepository.primeFromCache(targetUserDocId, userSession.getCachedWalletBalance())
            RazorpayPaymentManager.recoverPendingVerification(context, targetUserDocId)
            com.example.utils.WalletRepository.observeBalance(targetUserDocId) {
                onBalanceUpdate(it)
                if (!com.example.utils.WalletRepository.isSyncingFlow.value) {
                    userSession.setCachedWalletBalance(it)
                }
            }
        }.onFailure {
            Log.e("HomeScreen", "Failed to start balance observer", it)
        }.getOrNull()
        val txReg = runCatching {
            com.example.utils.WalletRepository.observeTransactions(targetUserDocId) {
                onTransactionsUpdate(it)
            }
        }.onFailure {
            Log.e("HomeScreen", "Failed to start wallet transaction observer", it)
            onTransactionsUpdate(emptyList())
        }.getOrNull()
        val authUser = runCatching {
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        }.getOrNull()
        val authUid = authUser?.uid ?: ""
        val userDocReg = if (authUser != null && authUid.isNotBlank() && authUid != "guest_explorer") {
            authUser.email?.trim()?.takeIf { it.isNotBlank() }?.let(onUserEmailUpdate)
            if (userDisplayName.isBlank() || userDisplayName in listOf("Devotee", "Sadhak", "Guest", "अतिथि")) {
                val authFallback = authUser.displayName?.trim()?.takeIf { it.isNotBlank() }
                    ?: authUser.email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }
                    ?: authUser.phoneNumber?.trim()?.takeIf { it.isNotBlank() }
                if (!authFallback.isNullOrBlank()) {
                    onUserDisplayNameUpdate(authFallback)
                }
            }
            runCatching {
                com.example.utils.FirestoreProvider.get(context).collection("users").document(authUid)
                    .addSnapshotListener { snap, _ ->
                        if (snap != null && snap.exists()) {
                            val remoteName = (snap.getString("userName") ?: snap.getString("name"))?.trim().orEmpty()
                            if (remoteName.isNotBlank() && remoteName !in listOf("Devotee", "Sadhak", "Guest", "अतिथि")) {
                                onUserDisplayNameUpdate(remoteName)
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
                Log.e("HomeScreen", "Failed to start user profile listener", it)
            }.getOrNull()
        } else null
        onDispose {
            reg?.remove()
            txReg?.remove()
            userDocReg?.remove()
        }
    }
}

