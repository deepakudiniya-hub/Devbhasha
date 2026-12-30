package com.example.utils

import android.util.Log
import com.example.ui.models.WalletTransaction
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Server-authoritative wallet with cache-first StateFlow display state.
 *
 * SECURITY: The true balance lives in Firestore at `users/{uid}.walletBalance`
 * (integer **paise**) and is written ONLY by Cloud Functions (us-central1).
 * Any optimistic credit applied after Razorpay's success callback is strictly an
 * in-memory UI overlay (`pendingCreditsByOrder`) that is cleared once
 * `verifyRazorpayAndCredit` confirms, the Razorpay webhook updates Firestore,
 * or explicit verification failure / payment cancellation triggers rollback.
 */
object WalletRepository {
    private const val TAG = "WalletRepository"

    const val FIRST_RECHARGE_MIN_RUPEES: Int = 100
    const val FIRST_RECHARGE_BONUS_RUPEES: Int = 100

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val db: FirebaseFirestore get() = FirestoreProvider.get()
    private val functions: FirebaseFunctions by lazy { FirebaseFunctions.getInstance("us-central1") }

    @Volatile
    private var activeUid: String = ""

    private const val LEGACY_ORDER_KEY = "__legacy__"

    private data class PendingCredit(
        val baseServerBalanceRupees: Double,
        val creditRupees: Double,
        val minExpectedDeltaRupees: Double
    )

    @Volatile
    private var lastServerBalanceRupees: Double? = null

    private val pendingCreditsByOrder = LinkedHashMap<String, PendingCredit>()
    private val pendingSyncOrderIds = LinkedHashSet<String>()

    @Volatile
    private var firstRechargeBonusClaimed: Boolean = false

    @Volatile
    private var firstRechargeCompleted: Boolean = false

    @Volatile
    private var hasLoadedUserDoc: Boolean = false

    @Volatile
    private var hasLoadedTransactions: Boolean = false

    private val _balanceFlow = MutableStateFlow<Double?>(null)
    val balanceFlow: StateFlow<Double?> = _balanceFlow.asStateFlow()

    private val _isSyncingFlow = MutableStateFlow(false)
    val isSyncingFlow: StateFlow<Boolean> = _isSyncingFlow.asStateFlow()

    private val _syncMessageFlow = MutableStateFlow<String?>(null)
    val syncMessageFlow: StateFlow<String?> = _syncMessageFlow.asStateFlow()

    private val _transactionsFlow = MutableStateFlow<List<WalletTransaction>>(emptyList())
    val transactionsFlow: StateFlow<List<WalletTransaction>> = _transactionsFlow.asStateFlow()

    private val _isFirstRechargeEligibleFlow = MutableStateFlow(false)
    val isFirstRechargeEligibleFlow: StateFlow<Boolean> = _isFirstRechargeEligibleFlow.asStateFlow()

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun paiseToRupees(paise: Long): Double = paise / 100.0
    private fun rupeesToPaise(rupees: Double): Long = Math.round(rupees * 100.0)

    /**
     * Exact parity with `creditCapturedPayment` in `functions/index.js`:
     * a user is eligible if they have NOT claimed the first-recharge bonus,
     * have NOT completed a prior paid recharge, and have NO `walletLedger`
     * entry with `purpose == "recharge"` or `purpose == "first_recharge_cashback"`.
     * Signup/welcome/referral bonuses do NOT disqualify first-recharge eligibility.
     */
    fun isFirstRechargeEligibleFromLedger(
        transactions: List<WalletTransaction>,
        bonusClaimed: Boolean,
        rechargeCompleted: Boolean
    ): Boolean {
        if (bonusClaimed || rechargeCompleted) return false
        return transactions.none { tx ->
            tx.isCredit && (
                tx.purpose == "recharge" ||
                    tx.purpose == "first_recharge_cashback"
                )
        }
    }

    private fun recomputeFirstRechargeEligibilityLocked() {
        val eligible = if (!hasLoadedUserDoc || !hasLoadedTransactions) {
            false
        } else {
            isFirstRechargeEligibleFromLedger(
                transactions = _transactionsFlow.value,
                bonusClaimed = firstRechargeBonusClaimed,
                rechargeCompleted = firstRechargeCompleted
            )
        }
        _isFirstRechargeEligibleFlow.value = eligible
    }

    private fun totalPendingOptimisticLocked(): Double =
        pendingCreditsByOrder.values.sumOf { it.creditRupees }

    private fun updateSyncStatusLocked(messageOverride: String? = null) {
        val active = pendingCreditsByOrder.isNotEmpty() || pendingSyncOrderIds.isNotEmpty()
        _isSyncingFlow.value = active
        _syncMessageFlow.value = if (active) {
            messageOverride ?: _syncMessageFlow.value ?: "Syncing balance..."
        } else {
            null
        }
    }

    private fun emitCurrentDisplayBalanceLocked() {
        val base = lastServerBalanceRupees
        val optimistic = totalPendingOptimisticLocked()
        _balanceFlow.value = when {
            base != null -> base + optimistic
            optimistic > 0.0 -> optimistic
            else -> null
        }
    }

    /**
     * Reconcile a newly observed server balance against active per-order optimistic overlays.
     * Uses each order's minimum expected base recharge delta (excluding client-assumed bonus)
     * so webhook credits without bonus still clear the overlay instead of sticking at 2x.
     */
    private fun toPaise(rupees: Double): Long = kotlin.math.round(rupees * 100.0).toLong()

    private fun applyServerBalanceLocked(serverBal: Double) {
        lastServerBalanceRupees = serverBal
        if (pendingCreditsByOrder.isNotEmpty()) {
            val serverPaise = toPaise(serverBal)
            val minBasePaise = pendingCreditsByOrder.values.minOf { toPaise(it.baseServerBalanceRupees) }
            var remainingDeltaPaise = (serverPaise - minBasePaise).coerceAtLeast(0L)
            val clearedKeys = mutableListOf<String>()
            val exactMatch = pendingCreditsByOrder.entries.firstOrNull { (_, entry) ->
                val neededPaise = toPaise(entry.minExpectedDeltaRupees)
                val basePaise = toPaise(entry.baseServerBalanceRupees)
                neededPaise > 0L &&
                    serverPaise >= basePaise + neededPaise &&
                    remainingDeltaPaise == neededPaise
            }
            if (exactMatch != null) {
                clearedKeys.add(exactMatch.key)
                remainingDeltaPaise = (remainingDeltaPaise - toPaise(exactMatch.value.minExpectedDeltaRupees)).coerceAtLeast(0L)
            } else {
                for ((orderId, entry) in pendingCreditsByOrder) {
                    val neededPaise = toPaise(entry.minExpectedDeltaRupees)
                    val basePaise = toPaise(entry.baseServerBalanceRupees)
                    if (neededPaise <= 0L) continue
                    if (serverPaise >= basePaise + neededPaise && remainingDeltaPaise >= neededPaise) {
                        clearedKeys.add(orderId)
                        remainingDeltaPaise = (remainingDeltaPaise - neededPaise).coerceAtLeast(0L)
                    }
                }
            }
            for (key in clearedKeys) {
                pendingCreditsByOrder.remove(key)
                pendingSyncOrderIds.remove(key)
            }
            updateSyncStatusLocked()
        }
        emitCurrentDisplayBalanceLocked()
    }

    /** Returns true while [orderId] is still awaiting verification/sync reconciliation. */
    @Synchronized
    fun isOrderPendingSync(orderId: String): Boolean =
        orderId.isNotBlank() && (pendingCreditsByOrder.containsKey(orderId) || pendingSyncOrderIds.contains(orderId))

    private fun resetForUidChangeLocked(uid: String, cachedBalanceRupees: Double?) {
        activeUid = uid
        lastServerBalanceRupees = cachedBalanceRupees
        pendingCreditsByOrder.clear()
        pendingSyncOrderIds.clear()
        firstRechargeBonusClaimed = false
        firstRechargeCompleted = false
        hasLoadedUserDoc = false
        hasLoadedTransactions = false
        _isSyncingFlow.value = false
        _syncMessageFlow.value = null
        _transactionsFlow.value = emptyList()
        _isFirstRechargeEligibleFlow.value = false
    }

    /**
     * Immediately hydrate in-memory balance state from the last known cached value
     * (0ms UI delay) before the live Firestore snapshot returns.
     */
    @Synchronized
    fun primeFromCache(uid: String, cachedBalanceRupees: Double?) {
        if (uid != activeUid) {
            resetForUidChangeLocked(uid, cachedBalanceRupees)
        } else if (lastServerBalanceRupees == null && cachedBalanceRupees != null) {
            lastServerBalanceRupees = cachedBalanceRupees
        }
        emitCurrentDisplayBalanceLocked()
    }

    /**
     * Apply a strictly temporary in-memory UI credit immediately after Razorpay
     * returns payment success while server verification runs in the background.
     * Never written to disk or Firestore.
     */
    @Synchronized
    fun applyOptimisticCredit(
        uid: String,
        creditRupees: Double,
        orderId: String = LEGACY_ORDER_KEY,
        baseCreditRupees: Double = creditRupees
    ) {
        if (creditRupees <= 0.0 || !creditRupees.isFinite() || uid.isBlank()) return
        val authUid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
        if (authUid != null && authUid != uid) return
        val key = orderId.ifBlank { LEGACY_ORDER_KEY }
        if (uid != activeUid) {
            resetForUidChangeLocked(uid, null)
        }
        val base = pendingCreditsByOrder[key]?.baseServerBalanceRupees ?: (lastServerBalanceRupees ?: 0.0)
        pendingCreditsByOrder[key] = PendingCredit(
            baseServerBalanceRupees = base,
            creditRupees = creditRupees,
            minExpectedDeltaRupees = baseCreditRupees.coerceAtLeast(0.0).coerceAtMost(creditRupees)
        )
        pendingSyncOrderIds.add(key)
        updateSyncStatusLocked("Syncing balance...")
        emitCurrentDisplayBalanceLocked()
    }

    /**
     * Keep a calm syncing status after Razorpay payment succeeds locally when
     * `verifyRazorpayAndCredit` hits a transient network timeout.
     */
    @Synchronized
    fun markPendingSync(
        uid: String,
        message: String = "Payment received, syncing balance...",
        orderId: String = LEGACY_ORDER_KEY
    ) {
        if (uid.isBlank()) return
        if (activeUid.isNotBlank() && uid != activeUid) return
        val authUid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
        if (authUid != null && authUid != uid) return
        if (activeUid.isBlank()) {
            activeUid = uid
        }
        pendingSyncOrderIds.add(orderId.ifBlank { LEGACY_ORDER_KEY })
        updateSyncStatusLocked(message)
    }

    /**
     * Reconcile UI state with the exact server-authoritative balance returned by
     * `verifyRazorpayAndCredit`.
     */
    @Synchronized
    fun confirmServerBalance(
        uid: String,
        serverBalanceRupees: Double,
        orderId: String? = null
    ) {
        if (uid.isNotBlank() && activeUid.isNotBlank() && uid != activeUid) return
        val authUid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
        if (uid.isNotBlank() && authUid != null && authUid != uid) return
        if (uid.isNotBlank() && activeUid.isBlank()) {
            activeUid = uid
        }
        if (!orderId.isNullOrBlank()) {
            pendingCreditsByOrder.remove(orderId)
            pendingSyncOrderIds.remove(orderId)
        } else {
            pendingCreditsByOrder.clear()
            pendingSyncOrderIds.clear()
        }
        lastServerBalanceRupees = serverBalanceRupees
        updateSyncStatusLocked()
        emitCurrentDisplayBalanceLocked()
    }

    /**
     * Roll back any unverified optimistic credit and trigger a fresh background
     * Firestore sync so the UI reflects only the confirmed server balance.
     */
    @Synchronized
    fun rollbackOptimisticCredit(
        uid: String = activeUid,
        orderId: String? = null
    ) {
        if (uid.isNotBlank() && activeUid.isNotBlank() && uid != activeUid) return
        if (!orderId.isNullOrBlank()) {
            pendingCreditsByOrder.remove(orderId)
            pendingSyncOrderIds.remove(orderId)
        } else {
            pendingCreditsByOrder.clear()
            pendingSyncOrderIds.clear()
        }
        updateSyncStatusLocked()
        emitCurrentDisplayBalanceLocked()
        if (uid.isNotBlank() && uid != "guest_explorer") {
            refreshBalanceInBackground(uid)
        }
    }

    /** Trigger a one-shot background balance re-sync on [Dispatchers.IO]. */
    fun refreshBalanceInBackground(uid: String) {
        val currentAuth = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        if (currentAuth == null || currentAuth.uid != uid) return
        repoScope.launch {
            runCatching {
                userDoc(uid).get()
                    .addOnSuccessListener { snap ->
                        if (snap != null && snap.exists()) {
                            val serverBal = paiseToRupees((snap.get("walletBalance") as? Number)?.toLong() ?: 0L)
                            val claimed = snap.getBoolean("firstRechargeBonusClaimed") == true
                            val completed = snap.getBoolean("firstRechargeCompleted") == true
                            synchronized(this@WalletRepository) {
                                if (uid == activeUid) {
                                    firstRechargeBonusClaimed = claimed
                                    firstRechargeCompleted = completed
                                    hasLoadedUserDoc = true
                                    recomputeFirstRechargeEligibilityLocked()
                                    applyServerBalanceLocked(serverBal)
                                }
                            }
                        }
                    }
                    .addOnFailureListener { err ->
                        Log.w(TAG, "background balance refresh failed", err)
                    }
            }
        }
    }

    /**
     * Observe the balance (in rupees) and server eligibility flags for display only.
     * Values are owned by the server; this listener mirrors them in real time while
     * keeping cached UI instant on first frame.
     */
    fun observeBalance(uid: String, onChange: (Double) -> Unit): ListenerRegistration {
        val currentAuth = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        if (currentAuth == null || currentAuth.uid != uid) {
            return ListenerRegistration { }
        }
        synchronized(this) {
            if (activeUid != uid) {
                resetForUidChangeLocked(uid, null)
            }
        }
        return userDoc(uid).addSnapshotListener { snap, err ->
            if (err != null) {
                Log.w(TAG, "balance listener error", err)
                return@addSnapshotListener
            }
            val serverBal = paiseToRupees((snap?.get("walletBalance") as? Number)?.toLong() ?: 0L)
            val claimed = snap?.getBoolean("firstRechargeBonusClaimed") == true
            val completed = snap?.getBoolean("firstRechargeCompleted") == true
            var shouldEmit = false
            val displayBal = synchronized(this) {
                if (uid == activeUid) {
                    firstRechargeBonusClaimed = claimed
                    firstRechargeCompleted = completed
                    hasLoadedUserDoc = true
                    recomputeFirstRechargeEligibilityLocked()
                    applyServerBalanceLocked(serverBal)
                    shouldEmit = true
                }
                _balanceFlow.value ?: serverBal
            }
            if (shouldEmit) {
                onChange(displayBal)
            }
        }
    }

    @Volatile
    private var txGeneration: Long = 0L

    /** Clear in-memory wallet balance, optimistic overlays, and ledger state on logout. */
    @Synchronized
    fun clearOnLogout() {
        txGeneration++
        resetForUidChangeLocked("", null)
        _balanceFlow.value = null
    }

    /**
     * Observe the authenticated user's wallet ledger transactions in real time.
     * Document parsing and sorting run on [Dispatchers.IO] to keep the UI thread smooth.
     */
    fun observeTransactions(
        uid: String,
        onChange: (List<WalletTransaction>) -> Unit
    ): ListenerRegistration {
        val currentAuth = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        if (currentAuth == null || uid.isBlank() || uid == "guest_explorer" || currentAuth.uid != uid) {
            synchronized(this) {
                txGeneration++
                if (uid.isBlank() || uid == "guest_explorer" || activeUid != currentAuth?.uid) {
                    resetForUidChangeLocked("", null)
                    _balanceFlow.value = null
                } else {
                    _transactionsFlow.value = emptyList()
                    hasLoadedTransactions = false
                    _isFirstRechargeEligibleFlow.value = false
                }
            }
            onChange(emptyList())
            return ListenerRegistration { }
        }
        val listenerGen = synchronized(this) {
            if (activeUid != uid) {
                resetForUidChangeLocked(uid, null)
            }
            ++txGeneration
        }
        return db.collection("walletLedger")
            .whereEqualTo("uid", uid)
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "walletLedger listener error", err)
                    return@addSnapshotListener
                }
                val docs = snap?.documents ?: emptyList()
                val snapshotGen = synchronized(this) { ++txGeneration }
                repoScope.launch {
                    val list = docs.mapNotNull { doc ->
                        val amountPaise = (doc.get("amountPaise") as? Number)?.toLong() ?: 0L
                        if (amountPaise == 0L) return@mapNotNull null
                        val purpose = doc.getString("purpose").orEmpty()
                        val ref = doc.getString("ref").orEmpty()
                        val ts = (doc.get("createdAt") as? com.google.firebase.Timestamp)?.toDate()?.time
                            ?: (doc.get("timestamp") as? Number)?.toLong()
                            ?: 0L
                        val isCredit = amountPaise > 0L
                        val amountRupees = kotlin.math.abs(amountPaise) / 100.0
                        val title = when {
                            purpose == "recharge" -> "Wallet Recharge"
                            purpose == "first_recharge_cashback" -> "First Recharge Cashback"
                            purpose.startsWith("referral") || purpose.contains("cashback") -> "Cashback / Bonus"
                            purpose.contains("refund") || ref.startsWith("refund") -> "Refund Credited"
                            purpose == "session_chat_per_min" -> "Chat Consultation"
                            purpose == "session_call_per_min" -> "Call Consultation"
                            purpose == "session_session_30" -> "30-Min Consultation Session"
                            purpose.contains("dream") -> "Dream Interpretation"
                            purpose.contains("question") -> "Sadhak Question"
                            isCredit -> "Wallet Credit"
                            else -> "Consultation Charge"
                        }
                        val subtitle = ref.ifBlank { purpose.replace('_', ' ') }
                        WalletTransaction(
                            id = doc.id,
                            title = title,
                            subtitle = subtitle,
                            amount = amountRupees,
                            isCredit = isCredit,
                            timestamp = ts,
                            status = "success",
                            purpose = purpose
                        )
                    }.sortedByDescending { it.timestamp }

                    val stillActive = synchronized(this@WalletRepository) {
                        if (uid == activeUid && snapshotGen == txGeneration && snapshotGen >= listenerGen) {
                            _transactionsFlow.value = list
                            hasLoadedTransactions = true
                            recomputeFirstRechargeEligibilityLocked()
                            true
                        } else {
                            false
                        }
                    }
                    if (stillActive) {
                        withContext(Dispatchers.Main) {
                            if (uid == activeUid && snapshotGen == txGeneration) {
                                onChange(list)
                            }
                        }
                    }
                }
            }
    }

    private fun unwrapCallableError(e: Exception): Throwable {
        val cause = e.cause
        return if (e.message?.contains("underlying tasks failed") == true && cause != null) {
            cause
        } else {
            e
        }
    }

    data class CreateOrderResult(
        val orderId: String,
        val keyId: String,
        val amountPaise: Long,
        val gstPaise: Long,
        val payablePaise: Long
    )

    /** Create a server-side Razorpay order. Returns (orderId, publicKeyId). */
    fun createOrder(
        amountRupees: Double,
        onResult: (Result<Pair<String, String>>) -> Unit
    ) {
        createOrderWithDetails(amountRupees) { result ->
            onResult(result.map { it.orderId to it.keyId })
        }
    }

    /** Create a server-side Razorpay order and return authoritative GST and payable totals. */
    fun createOrderWithDetails(
        amountRupees: Double,
        onResult: (Result<CreateOrderResult>) -> Unit
    ) {
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        if (currentUser == null) {
            onResult(Result.failure(IllegalStateException("Please sign in again to recharge your wallet.")))
            return
        }
        val baseAmountPaise = rupeesToPaise(amountRupees)
        val payload = mapOf("amountPaise" to baseAmountPaise)
        fun executeCall(isRetry: Boolean) {
            functions.getHttpsCallable("createRazorpayOrder")
                .call(payload)
                .addOnSuccessListener { res ->
                    @Suppress("UNCHECKED_CAST")
                    val data = res.data as? Map<String, Any>
                    val orderId = data?.get("orderId") as? String
                    val keyId = data?.get("keyId") as? String
                    if (orderId.isNullOrBlank() || keyId.isNullOrBlank()) {
                        onResult(Result.failure(IllegalStateException("Malformed order response")))
                    } else {
                        val serverAmountPaise = (data["amountPaise"] as? Number)?.toLong() ?: baseAmountPaise
                        val gstPaise = (data["gstPaise"] as? Number)?.toLong() ?: 0L
                        val payablePaise = (data["payablePaise"] as? Number)?.toLong() ?: serverAmountPaise
                        onResult(
                            Result.success(
                                CreateOrderResult(
                                    orderId = orderId,
                                    keyId = keyId,
                                    amountPaise = serverAmountPaise,
                                    gstPaise = gstPaise,
                                    payablePaise = payablePaise
                                )
                            )
                        )
                    }
                }
                .addOnFailureListener { err ->
                    if (!isRetry && err.message?.contains("underlying tasks failed") == true) {
                        Log.w(TAG, "Callable context task failed, refreshing auth token and retrying", err)
                        currentUser.getIdToken(true)
                            .addOnSuccessListener { executeCall(true) }
                            .addOnFailureListener { tokenErr ->
                                Log.e(TAG, "Auth token refresh failed", tokenErr)
                                onResult(Result.failure(unwrapCallableError(tokenErr)))
                            }
                    } else {
                        onResult(Result.failure(unwrapCallableError(err)))
                    }
                }
        }
        executeCall(false)
    }

    data class VerifyCreditResult(
        val balanceRupees: Double,
        val creditedRupees: Double,
        val rechargeRupees: Double = 0.0,
        val bonusRupees: Double = 0.0,
        val referralBonusRupees: Double = 0.0,
        val alreadyProcessed: Boolean = false
    )

    /** Verify the payment server-side and credit the wallet exactly once. */
    fun verifyAndCredit(
        orderId: String,
        paymentId: String,
        signature: String,
        onResult: (Result<VerifyCreditResult>) -> Unit
    ) {
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        if (currentUser == null) {
            onResult(Result.failure(IllegalStateException("Please sign in again to verify your payment.")))
            return
        }
        val payload = mapOf(
            "orderId" to orderId,
            "paymentId" to paymentId,
            "signature" to signature
        )
        fun executeVerify(isRetry: Boolean) {
            functions.getHttpsCallable("verifyRazorpayAndCredit")
                .call(payload)
                .addOnSuccessListener { res ->
                    @Suppress("UNCHECKED_CAST")
                    val data = res.data as? Map<String, Any>
                    val bal = (data?.get("balancePaise") as? Number)?.toLong()
                    if (bal == null) {
                        onResult(Result.failure(IllegalStateException("Malformed verify response")))
                    } else {
                        val creditedPaise = (data["creditedPaise"] as? Number)?.toLong() ?: 0L
                        val rechargePaise = (data["rechargePaise"] as? Number)?.toLong() ?: 0L
                        val bonusPaise = (data["bonusPaise"] as? Number)?.toLong() ?: 0L
                        val referralPaise = (data["referralBonusPaise"] as? Number)?.toLong() ?: 0L
                        val alreadyProcessed = data["alreadyProcessed"] as? Boolean ?: false
                        onResult(
                            Result.success(
                                VerifyCreditResult(
                                    balanceRupees = paiseToRupees(bal),
                                    creditedRupees = paiseToRupees(creditedPaise),
                                    rechargeRupees = paiseToRupees(rechargePaise),
                                    bonusRupees = paiseToRupees(bonusPaise),
                                    referralBonusRupees = paiseToRupees(referralPaise),
                                    alreadyProcessed = alreadyProcessed
                                )
                            )
                        )
                    }
                }
                .addOnFailureListener { err ->
                    if (!isRetry && err.message?.contains("underlying tasks failed") == true) {
                        currentUser.getIdToken(true)
                            .addOnSuccessListener { executeVerify(true) }
                            .addOnFailureListener { tokenErr ->
                                onResult(Result.failure(unwrapCallableError(tokenErr)))
                            }
                    } else {
                        onResult(Result.failure(unwrapCallableError(err)))
                    }
                }
        }
        executeVerify(false)
    }

    // NOTE: there is intentionally no client-side spend/refund API. Session
    // billing (amounts, durations, free trial) is decided entirely by the server
    // via the startSession / extendSession / endSession callables — see SessionBilling.
}
