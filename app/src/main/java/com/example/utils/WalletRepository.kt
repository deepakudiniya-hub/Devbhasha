package com.example.utils

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.functions.FirebaseFunctions

/**
 * Server-authoritative wallet.
 *
 * The balance lives in Firestore at `users/{uid}.walletBalance` (integer
 * **paise**) and is written ONLY by the Cloud Functions (see functions/index.js).
 * This client never sets a balance — it reads it for display and asks the
 * server to create / verify wallet top-up orders. Debits happen only inside
 * the session callables (see SessionBilling).
 */
object WalletRepository {
    private const val TAG = "WalletRepository"

    private val db: FirebaseFirestore get() = FirestoreProvider.get()
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance("us-central1")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun paiseToRupees(paise: Long): Double = paise / 100.0
    private fun rupeesToPaise(rupees: Double): Long = Math.round(rupees * 100.0)

    /**
     * Observe the balance (in rupees) for display only. The value is owned by
     * the server; this listener just mirrors it.
     */
    fun observeBalance(uid: String, onChange: (Double) -> Unit): ListenerRegistration {
        val currentAuth = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        if (currentAuth == null || currentAuth.uid != uid) {
            return ListenerRegistration { }
        }
        return userDoc(uid).addSnapshotListener { snap, err ->
            if (err != null) {
                Log.w(TAG, "balance listener error", err)
                return@addSnapshotListener
            }
            onChange(paiseToRupees(snap?.getLong("walletBalance") ?: 0L))
        }
    }

    /**
     * Observe the authenticated user's wallet ledger transactions in real time.
     * Sorted client-side by timestamp descending so no extra composite index is needed.
     */
    fun observeTransactions(
        uid: String,
        onChange: (List<com.example.ui.models.WalletTransaction>) -> Unit
    ): ListenerRegistration {
        val currentAuth = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        if (currentAuth == null || uid.isBlank() || uid == "guest_explorer" || currentAuth.uid != uid) {
            onChange(emptyList())
            return ListenerRegistration { }
        }
        return db.collection("walletLedger")
            .whereEqualTo("uid", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "walletLedger listener error", err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    val amountPaise = doc.getLong("amountPaise") ?: 0L
                    if (amountPaise == 0L) return@mapNotNull null
                    val purpose = doc.getString("purpose").orEmpty()
                    val ref = doc.getString("ref").orEmpty()
                    val ts = doc.getTimestamp("createdAt")?.toDate()?.time
                        ?: doc.getLong("timestamp")
                        ?: 0L
                    val isCredit = amountPaise > 0L
                    val amountRupees = kotlin.math.abs(amountPaise) / 100.0
                    val title = when {
                        purpose == "recharge" -> "Wallet Recharge"
                        purpose.startsWith("referral") -> "Referral Bonus"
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
                    com.example.ui.models.WalletTransaction(
                        id = doc.id,
                        title = title,
                        subtitle = subtitle,
                        amount = amountRupees,
                        isCredit = isCredit,
                        timestamp = ts,
                        status = "success"
                    )
                }?.sortedByDescending { it.timestamp } ?: emptyList()
                onChange(list)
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

    /** Create a server-side Razorpay order. Returns (orderId, publicKeyId). */
    fun createOrder(
        amountRupees: Double,
        onResult: (Result<Pair<String, String>>) -> Unit
    ) {
        val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            onResult(Result.failure(IllegalStateException("Please sign in again to recharge your wallet.")))
            return
        }
        val payload = mapOf("amountPaise" to rupeesToPaise(amountRupees))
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
                        onResult(Result.success(orderId to keyId))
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
        val alreadyProcessed: Boolean = false
    )

    /** Verify the payment server-side and credit the wallet exactly once. */
    fun verifyAndCredit(
        orderId: String,
        paymentId: String,
        signature: String,
        onResult: (Result<VerifyCreditResult>) -> Unit
    ) {
        val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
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
                        val alreadyProcessed = data["alreadyProcessed"] as? Boolean ?: false
                        onResult(
                            Result.success(
                                VerifyCreditResult(
                                    balanceRupees = paiseToRupees(bal),
                                    creditedRupees = paiseToRupees(creditedPaise),
                                    alreadyProcessed = alreadyProcessed
                                )
                            )
                        )
                    }
                }
                .addOnFailureListener { err ->
                    if (!isRetry && currentUser != null && err.message?.contains("underlying tasks failed") == true) {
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
