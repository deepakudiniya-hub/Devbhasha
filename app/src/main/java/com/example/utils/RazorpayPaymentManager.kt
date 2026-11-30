package com.example.utils

import android.app.Activity
import android.content.Context
import android.util.Log
import android.widget.Toast
import com.razorpay.Checkout
import com.razorpay.PaymentData
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONObject

sealed class PaymentResultEvent {
    data class Success(
        val amount: Double,
        val transactionId: String,
        val message: String,
        val purpose: String = "wallet_recharge",
        val dreamText: String = ""
    ) : PaymentResultEvent()

    data class Error(
        val amount: Double,
        val errorCode: Int,
        val errorMessage: String
    ) : PaymentResultEvent()
}

/**
 * Razorpay checkout, tied to a **server-created order**.
 *
 * SECURITY: the wallet balance is never touched here. On success we ask the
 * server to verify the payment signature and credit the wallet
 * ([WalletRepository.verifyAndCredit]); the balance is only updated once the
 * server confirms it. The Razorpay key SECRET never reaches the app.
 */
object RazorpayPaymentManager {
    private const val TAG = "RazorpayPaymentManager"
    private const val PREFS_NAME = "razorpay_pending_orders"
    private const val KEY_LAST_ORDER_ID = "last_order_id"
    private const val ORDER_PREFIX = "order_"

    private data class PendingOrderState(
        val amount: Double,
        val purpose: String,
        val dreamText: String,
        val userId: String,
        val userName: String,
        val userPhone: String
    )

    // Session states for an ongoing checkout (backed by SharedPreferences per orderId)
    var pendingAmount: Double = 0.0
    var pendingUserId: String = ""
    var pendingUserName: String = ""
    var pendingUserPhone: String = ""
    var pendingPurpose: String = "wallet_recharge"
    var pendingDreamText: String = ""

    private val _paymentEvents = MutableSharedFlow<PaymentResultEvent>(extraBufferCapacity = 5)
    val paymentEvents = _paymentEvents.asSharedFlow()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun savePendingOrder(
        context: Context,
        orderId: String,
        amount: Double,
        purpose: String,
        dreamText: String,
        userId: String,
        userName: String,
        userPhone: String
    ) {
        if (orderId.isBlank()) return
        val json = JSONObject().apply {
            put("amount", amount)
            put("purpose", purpose)
            put("dreamText", dreamText)
            put("userId", userId)
            put("userName", userName)
            put("userPhone", userPhone)
            put("createdAt", System.currentTimeMillis())
        }
        prefs(context).edit()
            .putString("$ORDER_PREFIX$orderId", json.toString())
            .putString(KEY_LAST_ORDER_ID, orderId)
            .apply()
    }

    private fun loadPendingOrder(context: Context, orderId: String?): PendingOrderState? {
        val sp = prefs(context)
        val resolvedOrderId = orderId?.takeIf { it.isNotBlank() }
            ?: sp.getString(KEY_LAST_ORDER_ID, null)?.takeIf { it.isNotBlank() }
            ?: return null
        val raw = sp.getString("$ORDER_PREFIX$resolvedOrderId", null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            PendingOrderState(
                amount = json.optDouble("amount", 0.0),
                purpose = json.optString("purpose", "wallet_recharge").ifBlank { "wallet_recharge" },
                dreamText = json.optString("dreamText", ""),
                userId = json.optString("userId", ""),
                userName = json.optString("userName", ""),
                userPhone = json.optString("userPhone", "")
            )
        }.getOrNull()
    }

    private fun clearPendingOrder(context: Context, orderId: String?) {
        val sp = prefs(context)
        val editor = sp.edit()
        val resolvedOrderId = orderId?.takeIf { it.isNotBlank() }
            ?: sp.getString(KEY_LAST_ORDER_ID, null)
        if (!resolvedOrderId.isNullOrBlank()) {
            editor.remove("$ORDER_PREFIX$resolvedOrderId")
            if (sp.getString(KEY_LAST_ORDER_ID, null) == resolvedOrderId) {
                editor.remove(KEY_LAST_ORDER_ID)
            }
        }
        editor.apply()
    }

    fun init(context: Context) {
        // Razorpay loads its WebView on demand when checkout opens.
    }

    /**
     * Launch Razorpay Checkout for a wallet recharge.
     *
     * Asks the server for an order id first, then opens checkout against it.
     * Returns true if checkout was started (order created and sheet opened).
     */
    fun startRechargePayment(
        activity: Activity,
        amount: Double,
        userId: String,
        userName: String,
        userPhone: String = "",
        userEmail: String = "user@bhasha.app",
        purpose: String = "wallet_recharge",
        dreamText: String = ""
    ): Boolean {
        val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        if (currentUser == null || userId.isBlank() || userId == "guest_explorer") {
            Toast.makeText(activity, "Please sign in with your account to recharge your wallet.", Toast.LENGTH_LONG).show()
            return false
        }
        if (amount <= 0) {
            Toast.makeText(activity, "Please enter a valid recharge amount", Toast.LENGTH_SHORT).show()
            return false
        }

        pendingAmount = amount
        pendingUserId = userId
        pendingUserName = userName
        pendingUserPhone = userPhone
        pendingPurpose = purpose
        pendingDreamText = dreamText

        // Create the order server-side; open checkout only once we have an id.
        WalletRepository.createOrder(amount) { result ->
            result.onSuccess { (orderId, keyId) ->
                savePendingOrder(
                    context = activity,
                    orderId = orderId,
                    amount = amount,
                    purpose = purpose,
                    dreamText = dreamText,
                    userId = userId,
                    userName = userName,
                    userPhone = userPhone
                )
                activity.runOnUiThread {
                    openCheckout(activity, orderId, keyId, amount, userPhone, userEmail)
                }
            }.onFailure { e ->
                Log.e(TAG, "Failed to create Razorpay order", e)
                activity.runOnUiThread {
                    val rawMsg = e.localizedMessage ?: "Order failed"
                    val friendlyMsg = when {
                        rawMsg.contains("UNAUTHENTICATED", ignoreCase = true) || rawMsg.contains("Sign-in required", ignoreCase = true) ->
                            "Please sign in again to recharge your wallet."
                        rawMsg.contains("AppCheck", ignoreCase = true) || rawMsg.contains("Too many attempts", ignoreCase = true) ->
                            "Security verification busy. Please wait a moment and try again."
                        else -> rawMsg
                    }
                    val emitted = _paymentEvents.tryEmit(
                        PaymentResultEvent.Error(amount, -1, friendlyMsg)
                    )
                    if (!emitted) {
                        Toast.makeText(
                            activity,
                            "Could not start payment: $friendlyMsg",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
        return true
    }

    private fun openCheckout(
        activity: Activity,
        orderId: String,
        keyId: String,
        amount: Double,
        userPhone: String,
        userEmail: String
    ) {
        val checkout = Checkout()
        checkout.setKeyID(keyId)
        try {
            val options = JSONObject()
            options.put("name", "Devbhasha")
            options.put("description", "Wallet recharge (+₹${amount.toInt()})")
            options.put("currency", "INR")
            // Amount is defined by the server order; do not send it from here.
            options.put("order_id", orderId)
            options.put("theme.color", "#E65100")

            val prefill = JSONObject()
            if (userPhone.isNotBlank()) prefill.put("contact", userPhone)
            if (userEmail.isNotBlank()) prefill.put("email", userEmail)
            options.put("prefill", prefill)

            val retryObj = JSONObject()
            retryObj.put("enabled", true)
            retryObj.put("max_count", 4)
            options.put("retry", retryObj)

            checkout.open(activity, options)
        } catch (e: Exception) {
            Log.e(TAG, "Error opening Razorpay checkout: ${e.message}", e)
            clearPendingOrder(activity, orderId)
            Toast.makeText(
                activity,
                "Error starting payment gateway: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    /**
     * Handle the payment success callback from Razorpay.
     * Credits the wallet ONLY after server-side verification.
     */
    fun onPaymentSuccess(
        activity: Context,
        paymentId: String?,
        paymentData: PaymentData?
    ) {
        val sp = prefs(activity)
        val orderId = paymentData?.orderId?.takeIf { it.isNotBlank() }
            ?: sp.getString(KEY_LAST_ORDER_ID, null)
        val savedState = loadPendingOrder(activity, orderId)
        if (savedState != null) {
            pendingAmount = savedState.amount
            pendingPurpose = savedState.purpose
            pendingDreamText = savedState.dreamText
            if (savedState.userId.isNotBlank()) pendingUserId = savedState.userId
            if (savedState.userName.isNotBlank()) pendingUserName = savedState.userName
            if (savedState.userPhone.isNotBlank()) pendingUserPhone = savedState.userPhone
        }

        val fallbackAmount = savedState?.amount ?: pendingAmount
        val resolvedPurpose = savedState?.purpose ?: pendingPurpose
        val resolvedDreamText = savedState?.dreamText ?: pendingDreamText
        val pid = paymentId ?: paymentData?.paymentId
        val signature = paymentData?.signature

        if (orderId.isNullOrBlank() || pid.isNullOrBlank() || signature.isNullOrBlank()) {
            // Never credit without a verifiable payment.
            Log.e(TAG, "Missing order/payment/signature — cannot verify")
            _paymentEvents.tryEmit(
                PaymentResultEvent.Error(fallbackAmount, -2, "Payment could not be verified")
            )
            return
        }

        WalletRepository.verifyAndCredit(orderId, pid, signature) { result ->
            result.onSuccess { verifyResult ->
                val creditedAmount = if (verifyResult.creditedRupees > 0.0) {
                    verifyResult.creditedRupees
                } else {
                    fallbackAmount
                }
                pendingAmount = creditedAmount
                pendingPurpose = resolvedPurpose
                pendingDreamText = resolvedDreamText
                clearPendingOrder(activity, orderId)

                Log.d(
                    TAG,
                    "Payment verified. txn=$pid credited=$creditedAmount newBalance=${verifyResult.balanceRupees}"
                )
                AnalyticsHelper.logWalletRechargeSuccess()
                val msg = if (creditedAmount > 0.0) {
                    "₹${creditedAmount.toInt()} payment successful! Wallet balance updated."
                } else {
                    "Payment successful! Wallet balance updated."
                }
                Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
                _paymentEvents.tryEmit(
                    PaymentResultEvent.Success(
                        amount = creditedAmount,
                        transactionId = pid,
                        message = msg,
                        purpose = resolvedPurpose,
                        dreamText = resolvedDreamText
                    )
                )
            }.onFailure { e ->
                Log.e(TAG, "Payment verification failed", e)
                val msg = "Payment verification failed: ${e.localizedMessage}"
                Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
                _paymentEvents.tryEmit(
                    PaymentResultEvent.Error(fallbackAmount, -3, msg)
                )
            }
        }
    }

    /**
     * Handle payment error/cancellation callback from Razorpay.
     */
    fun onPaymentError(
        activity: Context,
        errorCode: Int,
        response: String?,
        paymentData: PaymentData?
    ) {
        val orderId = paymentData?.orderId?.takeIf { it.isNotBlank() }
        val savedState = loadPendingOrder(activity, orderId)
        val amount = savedState?.amount ?: pendingAmount
        clearPendingOrder(activity, orderId)
        val errorMsg = response ?: "Payment cancelled by user or network issue"
        val userFriendlyMsg = "Payment Failed: $errorMsg"
        Toast.makeText(activity, userFriendlyMsg, Toast.LENGTH_LONG).show()
        _paymentEvents.tryEmit(
            PaymentResultEvent.Error(amount, errorCode, userFriendlyMsg)
        )
    }
}
