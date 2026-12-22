package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.utils.PriceLabels
import com.example.utils.SessionBilling
import com.example.utils.SessionBillingException
import com.example.utils.SessionType
import com.example.utils.StartedSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import com.example.ui.theme.*

/**
 * Holds the state of one server-billed session. All timing comes from the
 * server's `endsAt`; the client only counts down for display.
 */
@Stable
class SessionController internal constructor(
    val type: SessionType,
    val providerId: String,
    private val scope: CoroutineScope
) {
    var session by mutableStateOf<StartedSession?>(null)
        private set
    var endsAtMillis by mutableLongStateOf(0L)
        private set
    var startedAtMillis by mutableLongStateOf(0L)
        private set
    var remainingSeconds by mutableLongStateOf(0L)
        internal set
    var isStarting by mutableStateOf(false)
        private set
    var error by mutableStateOf<SessionBillingException?>(null)
        private set
    var isEnded by mutableStateOf(false)
        private set
    /** Last amount the server reported (display only). */
    var lastAmountPaise by mutableLongStateOf(0L)
        private set

    val sessionId: String get() = session?.sessionId ?: ""
    var serverStatus by mutableStateOf("pending")
        private set
    var providerAccepted by mutableStateOf(false)
        private set
    var seekerConnected by mutableStateOf(false)
        private set
    val isActive: Boolean get() = session != null && (serverStatus == "active" || serverStatus == "accepted" || providerAccepted) && !isEnded
    private val requestKey = java.util.UUID.randomUUID().toString()
    private var confirmInFlight = false
    private var hasStarted = false

    internal fun applySnapshot(snapshot: com.google.firebase.firestore.DocumentSnapshot) {
        val newStatus = snapshot.getString("status") ?: "pending"
        serverStatus = newStatus
        providerAccepted = snapshot.getBoolean("providerAccepted") == true
        seekerConnected = snapshot.getBoolean("seekerJoined") == true || snapshot.getBoolean("seekerConnected") == true
        endsAtMillis = snapshot.getTimestamp("endsAt")?.toDate()?.time ?: endsAtMillis
        val remoteStarted = snapshot.getTimestamp("startedAt")?.toDate()?.time
            ?: snapshot.getTimestamp("acceptedAt")?.toDate()?.time
            ?: 0L
        if (remoteStarted > 0L) {
            startedAtMillis = remoteStarted
        }
        if (snapshot.getBoolean("settled") == true ||
            newStatus in setOf("ended", "rejected", "cancelled", "cancelled_noshow", "expired", "completed")
        ) {
            isEnded = true
        } else if (!isEnded && sessionId.isNotBlank() && !confirmInFlight) {
            val needsConfirm = !seekerConnected || ((newStatus == "accepted" || providerAccepted) && newStatus != "active")
            if (needsConfirm) {
                confirmInFlight = true
                scope.launch {
                    try {
                        SessionBilling.confirmConnection(sessionId)
                    } finally {
                        confirmInFlight = false
                    }
                }
            }
        }
    }

    val elapsedSeconds: Long
        get() = if (startedAtMillis > 0L) {
            ((System.currentTimeMillis() - startedAtMillis) / 1000L).coerceAtLeast(0L)
        } else 0L

    internal suspend fun start() {
        if (hasStarted || isStarting || isEnded) return
        hasStarted = true
        isStarting = true
        error = null
        SessionBilling.startSession(type, providerId, requestKey)
            .onSuccess {
                session = it
                endsAtMillis = it.endsAtMillis
                startedAtMillis = 0L
                lastAmountPaise = it.amountPaise
                remainingSeconds = secondsLeft()
                if (isEnded) {
                    SessionBilling.endSessionAsync(it.sessionId)
                } else {
                    // Immediately mark seekerConnected = true so when Sadhak accepts in DevSadhak,
                    // the session transitions straight to "active".
                    SessionBilling.confirmConnection(it.sessionId)
                }
            }
            .onFailure {
                hasStarted = false
                error = it as? SessionBillingException ?: SessionBillingException(it.message ?: "")
            }
        isStarting = false
    }

    fun retry() {
        if (isStarting || isEnded) return
        scope.launch { start() }
    }

    fun end() {
        if (isEnded) return
        isEnded = true
        SessionBilling.endSessionAsync(sessionId)
    }

    internal fun secondsLeft(): Long =
        ((endsAtMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
}

/**
 * Starts a server session for [providerId] when [autoStart] is true (default: on first composition),
 * counts down to the server's `endsAt`, and ends the session when it expires or leaves composition.
 */
@Composable
fun rememberSessionController(
    type: SessionType,
    providerId: String,
    autoStart: Boolean = true,
    onExpired: () -> Unit = {}
): SessionController {
    val scope = rememberCoroutineScope()
    val controller = remember(type, providerId) { SessionController(type, providerId, scope) }
    val currentOnExpired by rememberUpdatedState(onExpired)

    LaunchedEffect(controller, autoStart) {
        if (autoStart) controller.start()
    }

    LaunchedEffect(controller.endsAtMillis, controller.isEnded, controller.isActive) {
        if (controller.endsAtMillis <= 0L || controller.isEnded) return@LaunchedEffect
        while (true) {
            val left = controller.secondsLeft()
            controller.remainingSeconds = left
            if (left <= 0L && controller.isActive) {
                controller.end()
                currentOnExpired()
                break
            }
            delay(1000L)
        }
    }

    DisposableEffect(controller.sessionId) {
        val listener = controller.sessionId.takeIf { it.isNotBlank() }?.let { id ->
            runCatching {
                com.example.utils.FirestoreProvider.get().collection("sessions").document(id)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            android.util.Log.w("SessionBillingUi", "Session snapshot error for $id: ${error.message}")
                            return@addSnapshotListener
                        }
                        if (snapshot != null && snapshot.exists()) controller.applySnapshot(snapshot)
                    }
            }.onFailure {
                android.util.Log.e("SessionBillingUi", "Failed to attach session listener for $id", it)
            }.getOrNull()
        }
        onDispose { listener?.remove() }
    }
    DisposableEffect(controller) {
        onDispose { controller.end() }
    }
    return controller
}

fun formatMmSs(totalSeconds: Long): String =
    String.format(Locale.getDefault(), "%02d:%02d", totalSeconds / 60, totalSeconds % 60)

/**
 * Session status indicator:
 * For per-minute sessions (CHAT_PER_MIN, CALL_PER_MIN):
 * - Displays running time (MM:SS) and amount spent so far (based on actual minutes used rounded up).
 * - Shows an alert warning when 1 minute of balance is remaining.
 * For fixed sessions:
 * - Displays time left countdown and free trial badge if applicable.
 */
@Composable
fun SessionStatusBar(
    controller: SessionController,
    isHindi: Boolean,
    darkBackground: Boolean,
    modifier: Modifier = Modifier
) {
    val fg = if (darkBackground) Color.White else MaterialTheme.colorScheme.onSurface
    val startError = controller.error
    val session = controller.session
    val isPerMinute = controller.type != SessionType.SESSION_30

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            controller.isStarting -> Text(
                text = if (isHindi) "सत्र शुरू हो रहा है…" else "Starting session…",
                color = fg, fontSize = 12.sp
            )
            startError != null && session == null -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Text(
                    text = sessionErrorText(startError, isHindi),
                    color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                TextButton(
                    onClick = { controller.retry() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(
                        text = if (isHindi) "पुनः प्रयास" else "Retry",
                        color = SaffronPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            session != null && !controller.isActive && !controller.isEnded -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SaffronContainer,
                    border = BorderStroke(1.dp, SaffronPrimary.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = if (isHindi) "होल्ड पर • कनेक्ट न होने पर ₹0" else "On Hold • ₹0 if unconnected",
                        color = SaffronDeep,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = if (isHindi) "साधक की स्वीकृति का इंतज़ार • कनेक्ट न होने पर ₹0 शुल्क" else "Waiting for Sadhak to accept • On Hold • ₹0 if unconnected",
                    color = fg,
                    fontSize = 11.5.sp
                )
            }
            session != null -> {
                if (isPerMinute) {
                    val elapsedSec = controller.elapsedSeconds
                    val runningTime = formatMmSs(elapsedSec)
                    val minutesBilled = Math.max(1L, (elapsedSec + 59L) / 60L)
                    val pricePerMinRupees = session.pricePerMinPaise / 100L
                    val billableMinutes = if (session.isFreeTrial) Math.max(0L, minutesBilled - 5L) else minutesBilled
                    val spentRupees = billableMinutes * pricePerMinRupees

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SaffronContainer
                        ) {
                            Text(
                                text = (if (isHindi) "समय: " else "Time: ") + runningTime,
                                color = SaffronDeep,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (session.pricePerMinPaise > 0L) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SaffronPrimary
                            ) {
                                Text(
                                    text = (if (isHindi) "खर्च: ₹" else "Spent: ₹") + spentRupees,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (session.isFreeTrial && minutesBilled <= 5L) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.online
                            ) {
                                Text(
                                    text = if (isHindi) PriceLabels.FREE_TRIAL_BADGE else PriceLabels.FREE_TRIAL_BADGE_EN,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Warning when 1 minute of balance/trial is remaining
                    if (controller.remainingSeconds in 1L..60L) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isHindi) "केवल 1 मिनट का बैलेंस शेष है" else "Low balance: only 1 min left",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = (if (isHindi) "शेष समय " else "Time left ") + formatMmSs(controller.remainingSeconds),
                            color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                        )
                        if (session.isFreeTrial) {
                            Spacer(Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.online) {
                                Text(
                                    text = if (isHindi) PriceLabels.FREE_TRIAL_BADGE else PriceLabels.FREE_TRIAL_BADGE_EN,
                                    color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun sessionErrorText(e: Throwable, isHindi: Boolean): String {
    val be = e as? SessionBillingException
    val msg = be?.message ?: e.message ?: ""
    return when {
        be?.isInsufficientBalance == true ->
            if (isHindi) "वॉलेट में पर्याप्त राशि नहीं है। कृपया रिचार्ज करें।" else "Insufficient wallet balance. Please recharge."
        be?.isUnauthenticated == true ->
            if (isHindi) "कृपया पहले लॉगिन करें।" else "Please log in first."
        msg.contains("not approved", ignoreCase = true) ||
            msg.contains("unavailable", ignoreCase = true) ||
            msg.contains("agreement", ignoreCase = true) ->
            if (isHindi) "यह साधक अभी उपलब्ध या सत्यापित नहीं हैं।" else "This sadhak is currently offline or awaiting verification."
        msg.contains("already has a pending", ignoreCase = true) ->
            if (isHindi) "पहले से एक सत्र चल रहा है। कृपया थोड़ी देर बाद प्रयास करें।" else "Another session is already active. Please try again shortly."
        else -> if (isHindi) "सत्र शुरू नहीं हो सका। दोबारा प्रयास करें।" else "Could not start session. Please try again."
    }
}
