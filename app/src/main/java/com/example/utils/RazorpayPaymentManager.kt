package com.example.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.example.R
import com.example.security.EncryptedSessionStorage
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctionsException
import com.razorpay.Checkout
import com.razorpay.PaymentData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

enum class PreferredPaymentMethod {
    AUTO,
    UPI_INTENT,
    UPI_GPAY,
    UPI_PHONEPE,
    OTHER
}

sealed class PaymentResultEvent {
    data class Success(
        val amount: Double,
        val transactionId: String,
        val message: String,
        val purpose: String = "wallet_recharge",
        val dreamText: String = ""
    ) : PaymentResultEvent()

    data class PendingSync(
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
 * SECURITY: the wallet balance is never permanently mutated here. On Razorpay
 * success we show a temporary optimistic in-memory credit (marked syncing) while
 * calling [WalletRepository.verifyAndCredit]; on confirmation we commit the exact
 * server balance. Transient network/timeout errors keep a calm syncing state and
 * retry in the background (so the Razorpay webhook or retry reconciles smoothly);
 * explicit server rejections and cancellations roll back immediately.
 */
object RazorpayPaymentManager {
    private const val TAG = "RazorpayPaymentManager"
    private const val LEGACY_PREFS_NAME = "razorpay_pending_orders"
    private const val KEY_LAST_ORDER_ID = "razorpay_last_order_id"
    private const val ORDER_PREFIX = "razorpay_order_"
    private const val DEVBHASHA_THEME_HEX = "#C2410C"
    private const val PKG_GPAY = "com.google.android.apps.nbu.paisa.user"
    private const val PKG_PHONEPE = "com.phonepe.app"
    private const val PENDING_SYNC_MESSAGE = "Payment received, syncing balance..."
    private val RETRY_DELAYS_MS = longArrayOf(3_000L, 8_000L, 15_000L)

    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val retryJobs = ConcurrentHashMap<String, Job>()

    private data class PendingOrderState(
        val orderId: String,
        val amount: Double,
        val expectedBonus: Double,
        val purpose: String,
        val dreamText: String,
        val userId: String,
        val userName: String,
        val userPhone: String,
        val paymentId: String = "",
        val signature: String = "",
        val pendingVerification: Boolean = false
    )

    // Session states for an ongoing checkout (backed by EncryptedSessionStorage per orderId)
    @Volatile var pendingAmount: Double = 0.0
    @Volatile var pendingExpectedBonus: Double = 0.0
    @Volatile var pendingUserId: String = ""
    @Volatile var pendingUserName: String = ""
    @Volatile var pendingUserPhone: String = ""
    @Volatile var pendingPurpose: String = "wallet_recharge"
    @Volatile var pendingDreamText: String = ""

    private val isPreloaded = AtomicBoolean(false)
    private val isCreatingOrder = AtomicBoolean(false)
    private val _isCreatingOrderFlow = MutableStateFlow(false)
    val isCreatingOrderFlow: StateFlow<Boolean> = _isCreatingOrderFlow.asStateFlow()

    private val _paymentEvents = MutableSharedFlow<PaymentResultEvent>(extraBufferCapacity = 5)
    val paymentEvents = _paymentEvents.asSharedFlow()

    fun clearOnLogout() {
        retryJobs.values.forEach { it.cancel() }
        retryJobs.clear()
        isCreatingOrder.set(false)
        _isCreatingOrderFlow.value = false
        pendingAmount = 0.0
        pendingExpectedBonus = 0.0
        pendingUserId = ""
        pendingUserName = ""
        pendingUserPhone = ""
        pendingPurpose = "wallet_recharge"
        pendingDreamText = ""
    }

    private fun secureStorage(context: Context): EncryptedSessionStorage =
        EncryptedSessionStorage.getInstance(context.applicationContext)

    private fun isHindi(context: Context): Boolean =
        runCatching { UserSession(context.applicationContext).isHindi() }.getOrDefault(false)

    internal fun friendlyOrderErrorMessage(rawMessage: String?, isHindi: Boolean): String {
        val raw = rawMessage.orEmpty()
        return when {
            raw.contains("UNAUTHENTICATED", ignoreCase = true) ||
                raw.contains("Sign-in required", ignoreCase = true) ->
                if (isHindi) "वॉलेट रिचार्ज करने के लिए कृपया फिर से लॉगिन करें।"
                else "Please sign in again to recharge your wallet."
            raw.contains("AppCheck", ignoreCase = true) ||
                raw.contains("Too many attempts", ignoreCase = true) ->
                if (isHindi) "सुरक्षा सत्यापन व्यस्त है। कृपया थोड़ी देर बाद फिर प्रयास करें।"
                else "Security verification busy. Please wait a moment and try again."
            else ->
                if (isHindi) "अभी भुगतान शुरू नहीं हो सका। कृपया पुनः प्रयास करें।"
                else "Could not start payment right now. Please try again."
        }
    }

    internal fun friendlyPaymentErrorMessage(errorCode: Int, response: String?, isHindi: Boolean): String {
        val rawResp = response.orEmpty()
        return when {
            errorCode == Checkout.PAYMENT_CANCELED ||
                rawResp.contains("cancel", ignoreCase = true) ->
                if (isHindi) "भुगतान रद्द किया गया। कोई राशि नहीं काटी गई।"
                else "Payment was cancelled. No amount was deducted."
            errorCode == Checkout.NETWORK_ERROR ||
                rawResp.contains("network", ignoreCase = true) ->
                if (isHindi) "नेटवर्क समस्या के कारण भुगतान बाधित हुआ। कृपया पुनः प्रयास करें।"
                else "Network issue interrupted payment. Please try again."
            else ->
                if (isHindi) "भुगतान पूरा नहीं हो सका। यदि राशि कटी है, तो वह स्वतः वापस हो जाएगी।"
                else "Payment could not be completed. If money was deducted, it will be refunded automatically."
        }
    }

    internal fun friendlyVerificationFailureMessage(isHindi: Boolean): String =
        if (isHindi) "भुगतान सत्यापित नहीं हो सका। यदि राशि कटी है, तो वह स्वतः वापस हो जाएगी।"
        else "Payment could not be verified. If money was deducted, it will be refunded automatically."

    internal fun friendlyGatewayOpenErrorMessage(isHindi: Boolean): String =
        if (isHindi) "पेमेंट गेटवे शुरू नहीं हो सका। कृपया पुनः प्रयास करें।"
        else "Could not open payment gateway. Please try again."

    private fun showToastOnMain(context: Context, message: String, duration: Int = Toast.LENGTH_LONG) {
        val appContext = context.applicationContext
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(appContext, message, duration).show()
        } else {
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(appContext, message, duration).show()
            }
        }
    }

    private fun purgeLegacyPlaintextPrefs(context: Context) {
        runCatching {
            val legacy = context.applicationContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            if (legacy.all.isNotEmpty()) {
                legacy.edit().clear().apply()
            }
        }
    }

    private fun sanitizePrefillValue(raw: String?): String? {
        val trimmed = raw?.trim() ?: return null
        if (trimmed.isEmpty()) return null
        if (trimmed.equals("null", ignoreCase = true)) return null
        if (trimmed.equals("undefined", ignoreCase = true)) return null
        return trimmed
    }

    internal fun normalizeIndianPhoneForPrefill(raw: String?): String? {
        val cleaned = sanitizePrefillValue(raw) ?: return null
        val digits = cleaned.filter { it.isDigit() }
        return when {
            digits.length == 10 -> digits
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            digits.length > 10 -> digits.take(15)
            else -> null
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (t: Throwable) {
            Log.w(TAG, "Package check failed for $packageName: ${t.message}")
            false
        }
    }

    private fun hasAnyUpiApp(context: Context): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))
            val pm = context.packageManager
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            resolved.isNotEmpty()
        } catch (t: Throwable) {
            Log.w(TAG, "UPI intent check failed: ${t.message}")
            false
        }
    }

    fun isGpayInstalled(context: Context): Boolean = isPackageInstalled(context, PKG_GPAY)

    fun isPhonePeInstalled(context: Context): Boolean = isPackageInstalled(context, PKG_PHONEPE)

    fun hasAnyUpiAppInstalled(context: Context): Boolean = hasAnyUpiApp(context)

    private fun savePendingOrder(
        context: Context,
        orderId: String,
        amount: Double,
        expectedBonus: Double,
        purpose: String,
        dreamText: String,
        userId: String,
        userName: String,
        userPhone: String,
        paymentId: String = "",
        signature: String = "",
        pendingVerification: Boolean = false
    ) {
        if (orderId.isBlank()) return
        purgeLegacyPlaintextPrefs(context)
        val json = JSONObject().apply {
            put("amount", amount)
            put("expectedBonus", expectedBonus)
            put("purpose", purpose)
            put("dreamText", dreamText)
            put("userId", userId)
            put("userName", userName)
            put("userPhone", userPhone)
            if (paymentId.isNotBlank()) put("paymentId", paymentId)
            if (signature.isNotBlank()) put("signature", signature)
            put("pendingVerification", pendingVerification)
            put("createdAt", System.currentTimeMillis())
        }
        val storage = secureStorage(context)
        storage.putSecureString("$ORDER_PREFIX$orderId", json.toString())
        storage.putSecureString(KEY_LAST_ORDER_ID, orderId)
    }

    private fun loadPendingOrder(context: Context, orderId: String?): PendingOrderState? {
        val storage = secureStorage(context)
        val resolvedOrderId = orderId?.takeIf { it.isNotBlank() }
            ?: storage.getSecureString(KEY_LAST_ORDER_ID).takeIf { it.isNotBlank() }
            ?: return null
        val raw = storage.getSecureString("$ORDER_PREFIX$resolvedOrderId").takeIf { it.isNotBlank() }
            ?: return null
        return runCatching {
            val json = JSONObject(raw)
            PendingOrderState(
                orderId = resolvedOrderId,
                amount = json.optDouble("amount", 0.0),
                expectedBonus = json.optDouble("expectedBonus", 0.0),
                purpose = json.optString("purpose", "wallet_recharge").ifBlank { "wallet_recharge" },
                dreamText = json.optString("dreamText", ""),
                userId = json.optString("userId", ""),
                userName = json.optString("userName", ""),
                userPhone = json.optString("userPhone", ""),
                paymentId = json.optString("paymentId", ""),
                signature = json.optString("signature", ""),
                pendingVerification = json.optBoolean("pendingVerification", false)
            )
        }.getOrNull()
    }

    private fun clearPendingOrder(context: Context, orderId: String?) {
        purgeLegacyPlaintextPrefs(context)
        val storage = secureStorage(context)
        val lastOrderId = storage.getSecureString(KEY_LAST_ORDER_ID).takeIf { it.isNotBlank() }
        val resolvedOrderId = orderId?.takeIf { it.isNotBlank() } ?: lastOrderId
        if (!resolvedOrderId.isNullOrBlank()) {
            storage.remove("$ORDER_PREFIX$resolvedOrderId")
            if (lastOrderId == resolvedOrderId) {
                storage.remove(KEY_LAST_ORDER_ID)
            }
        }
    }

    /**
     * Explicit server rejections should roll back immediately. Transient network errors,
     * timeouts, and gateway unavailability keep a calm syncing state and retry.
     */
    private fun isExplicitServerRejection(err: Throwable): Boolean {
        val root = err.cause ?: err
        if (err is FirebaseFunctionsException) {
            return when (err.code) {
                FirebaseFunctionsException.Code.PERMISSION_DENIED,
                FirebaseFunctionsException.Code.INVALID_ARGUMENT,
                FirebaseFunctionsException.Code.NOT_FOUND,
                FirebaseFunctionsException.Code.FAILED_PRECONDITION,
                FirebaseFunctionsException.Code.ALREADY_EXISTS,
                FirebaseFunctionsException.Code.UNAUTHENTICATED -> true
                else -> false
            }
        }
        if (root is FirebaseFunctionsException) {
            return isExplicitServerRejection(root)
        }
        if (err is IOException || root is IOException ||
            err is SocketTimeoutException || root is SocketTimeoutException ||
            err is UnknownHostException || root is UnknownHostException ||
            err is FirebaseNetworkException || root is FirebaseNetworkException
        ) {
            return false
        }
        val msg = err.message.orEmpty()
        return msg.contains("Invalid payment signature", ignoreCase = true) ||
            msg.contains("mismatch", ignoreCase = true) ||
            msg.contains("not captured", ignoreCase = true) ||
            msg.contains("does not belong", ignoreCase = true)
    }

    /**
     * Preload Razorpay Checkout assets once per process when a payment is initiated
     * so Checkout warms up during order creation without spawning a WebView renderer
     * process on cold start.
     */
    fun preload(context: Context) {
        if (DeviceUtils.isEmulator()) {
            Log.d(TAG, "Skipping headless Razorpay preload on emulator to avoid WebView renderer crashes")
            return
        }
        val appContext = context.applicationContext
        val runPreload = {
            if (isPreloaded.compareAndSet(false, true)) {
                try {
                    Checkout.preload(appContext)
                    Log.d(TAG, "Razorpay Checkout preloaded")
                } catch (t: Throwable) {
                    isPreloaded.set(false)
                    Log.w(TAG, "Razorpay preload skipped: ${t.message}")
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runPreload()
        } else {
            Handler(Looper.getMainLooper()).post { runPreload() }
        }
    }

    fun preloadCheckout(context: Context) {
        preload(context)
    }

    fun init(context: Context) {
        // Intentionally no-op at app startup; preload lazily in BentoRechargeSheet / startRechargePayment.
    }

    /**
     * Resume verification after an app restart if Razorpay succeeded on-device before
     * the server verification call completed.
     */
    fun recoverPendingVerification(context: Context, currentUid: String) {
        if (currentUid.isBlank() || currentUid == "guest_explorer") return
        val appContext = context.applicationContext
        val saved = loadPendingOrder(appContext, null) ?: return
        if (!saved.pendingVerification) return
        if (saved.userId != currentUid || saved.paymentId.isBlank() || saved.signature.isBlank()) return
        if (retryJobs[saved.orderId]?.isActive == true) return

        WalletRepository.markPendingSync(currentUid, PENDING_SYNC_MESSAGE, saved.orderId)
        WalletRepository.refreshBalanceInBackground(currentUid)
        scheduleVerificationRetries(
            appContext = appContext,
            orderId = saved.orderId,
            paymentId = saved.paymentId,
            signature = saved.signature,
            userId = saved.userId,
            fallbackAmount = saved.amount,
            expectedBonus = saved.expectedBonus,
            purpose = saved.purpose,
            dreamText = saved.dreamText,
            immediateAttempt = true
        )
    }

    /**
     * Launch Razorpay Checkout for a wallet recharge.
     *
     * Asks the server for an order id first, then opens checkout against it
     * preferring native UPI Intent when selected and installed.
     */
    fun startRechargePayment(
        activity: Activity,
        amount: Double,
        userId: String,
        userName: String,
        userPhone: String = "",
        userEmail: String = "",
        purpose: String = "wallet_recharge",
        dreamText: String = "",
        expectedBonusRupees: Double = 0.0,
        preferredMethod: PreferredPaymentMethod = PreferredPaymentMethod.AUTO,
        onCheckoutOpened: () -> Unit = {}
    ): Boolean {
        val hindi = isHindi(activity)
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null || currentUser.isAnonymous || userId.isBlank() || userId == "guest_explorer") {
            Toast.makeText(
                activity,
                if (hindi) "वॉलेट रिचार्ज करने के लिए कृपया अपने खाते से लॉगिन करें।"
                else "Please sign in with your account to recharge your wallet.",
                Toast.LENGTH_LONG
            ).show()
            return false
        }
        if (amount <= 0) {
            Toast.makeText(
                activity,
                if (hindi) "कृपया एक मान्य रिचार्ज राशि दर्ज करें।"
                else "Please enter a valid recharge amount",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }
        if (!isCreatingOrder.compareAndSet(false, true)) {
            return false
        }
        _isCreatingOrderFlow.value = true

        val sessionPhone = runCatching {
            UserSession(activity.applicationContext).getPhoneNumber()
        }.getOrNull()
        val resolvedPhone = normalizeIndianPhoneForPrefill(userPhone)
            ?: normalizeIndianPhoneForPrefill(currentUser.phoneNumber)
            ?: normalizeIndianPhoneForPrefill(sessionPhone)
            .orEmpty()
        val resolvedEmail = sanitizePrefillValue(userEmail)
            ?: sanitizePrefillValue(currentUser.email)
            .orEmpty()

        val capturedExpectedBonus = expectedBonusRupees.coerceAtLeast(0.0)
        pendingAmount = amount
        pendingExpectedBonus = capturedExpectedBonus
        pendingUserId = userId
        pendingUserName = userName
        pendingUserPhone = resolvedPhone
        pendingPurpose = purpose
        pendingDreamText = dreamText

        preload(activity)

        // Create the order server-side; open checkout only once we have an id.
        WalletRepository.createOrderWithDetails(amount) { result ->
            result.onSuccess { orderResult ->
                val orderId = orderResult.orderId
                val keyId = orderResult.keyId
                if (Constants.GST_ENABLED) {
                    Log.d(
                        TAG,
                        "Order created orderId=$orderId basePaise=${orderResult.amountPaise} gstPaise=${orderResult.gstPaise} payablePaise=${orderResult.payablePaise}"
                    )
                } else {
                    Log.d(
                        TAG,
                        "Order created orderId=$orderId basePaise=${orderResult.amountPaise} payablePaise=${orderResult.amountPaise}"
                    )
                    if (orderResult.gstPaise > 0L || orderResult.payablePaise != orderResult.amountPaise) {
                        Log.w(
                            TAG,
                            "GST is disabled in client (Constants.GST_ENABLED=false), but server order returned gstPaise=${orderResult.gstPaise} payablePaise=${orderResult.payablePaise}"
                        )
                    }
                }
                savePendingOrder(
                    context = activity,
                    orderId = orderId,
                    amount = amount,
                    expectedBonus = capturedExpectedBonus,
                    purpose = purpose,
                    dreamText = dreamText,
                    userId = userId,
                    userName = userName,
                    userPhone = resolvedPhone
                )
                val appContext = activity.applicationContext
                if (activity.isFinishing || activity.isDestroyed) {
                    isCreatingOrder.set(false)
                    _isCreatingOrderFlow.value = false
                    Log.w(TAG, "Activity closed before Razorpay checkout could open for order $orderId")
                    return@onSuccess
                }
                activity.runOnUiThread {
                    try {
                        if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                        val opened = openCheckout(
                            activity = activity,
                            orderId = orderId,
                            keyId = keyId,
                            amount = amount,
                            userPhone = resolvedPhone,
                            userEmail = resolvedEmail,
                            preferredMethod = preferredMethod
                        )
                        if (opened) {
                            onCheckoutOpened()
                        }
                    } finally {
                        isCreatingOrder.set(false)
                        _isCreatingOrderFlow.value = false
                    }
                }
            }.onFailure { e ->
                isCreatingOrder.set(false)
                _isCreatingOrderFlow.value = false
                Log.e(TAG, "Failed to create Razorpay order", e)
                val appContext = activity.applicationContext
                val friendlyMsg = friendlyOrderErrorMessage(e.localizedMessage, isHindi(appContext))
                val emitted = _paymentEvents.tryEmit(
                    PaymentResultEvent.Error(amount, -1, friendlyMsg)
                )
                if (!emitted) {
                    showToastOnMain(appContext, friendlyMsg)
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
        userEmail: String,
        preferredMethod: PreferredPaymentMethod
    ): Boolean {
        if (activity.isFinishing || activity.isDestroyed) {
            Log.w(TAG, "Skipping Razorpay checkout open because activity is finishing or destroyed")
            clearPendingOrder(activity, orderId)
            return false
        }
        val checkout = Checkout()
        checkout.setKeyID(keyId)
        checkout.setImage(R.mipmap.ic_launcher)
        try {
            val options = JSONObject()
            options.put("name", "Devbhasha")
            options.put("description", "Wallet recharge (+₹${amount.toInt()})")
            options.put("currency", "INR")
            // Amount is defined by the server order; do not send it from here.
            options.put("order_id", orderId)
            options.put("theme.color", DEVBHASHA_THEME_HEX)

            val prefill = JSONObject()
            normalizeIndianPhoneForPrefill(userPhone)?.let { prefill.put("contact", it) }
            sanitizePrefillValue(userEmail)?.let { prefill.put("email", it) }

            val effectiveMethod = when (preferredMethod) {
                PreferredPaymentMethod.UPI_GPAY -> {
                    if (isPackageInstalled(activity, PKG_GPAY)) {
                        PreferredPaymentMethod.UPI_GPAY
                    } else {
                        Toast.makeText(
                            activity,
                            if (isHindi(activity)) "Google Pay इंस्टॉल नहीं है। अन्य भुगतान विकल्प खोले जा रहे हैं।"
                            else "Google Pay is not installed. Opening other payment options.",
                            Toast.LENGTH_SHORT
                        ).show()
                        PreferredPaymentMethod.OTHER
                    }
                }
                PreferredPaymentMethod.UPI_PHONEPE -> {
                    if (isPackageInstalled(activity, PKG_PHONEPE)) {
                        PreferredPaymentMethod.UPI_PHONEPE
                    } else {
                        Toast.makeText(
                            activity,
                            if (isHindi(activity)) "PhonePe इंस्टॉल नहीं है। अन्य भुगतान विकल्प खोले जा रहे हैं।"
                            else "PhonePe is not installed. Opening other payment options.",
                            Toast.LENGTH_SHORT
                        ).show()
                        PreferredPaymentMethod.OTHER
                    }
                }
                PreferredPaymentMethod.UPI_INTENT -> {
                    if (hasAnyUpiApp(activity)) {
                        PreferredPaymentMethod.UPI_INTENT
                    } else {
                        PreferredPaymentMethod.OTHER
                    }
                }
                else -> preferredMethod
            }

            when (effectiveMethod) {
                PreferredPaymentMethod.UPI_GPAY -> {
                    options.put("method", "upi")
                    prefill.put("method", "upi")
                    options.put(
                        "upi",
                        JSONObject().apply {
                            put("flow", "intent")
                            put("target_package", PKG_GPAY)
                        }
                    )
                    options.put("config", buildUpiPriorityConfig(preferPackage = PKG_GPAY))
                }
                PreferredPaymentMethod.UPI_PHONEPE -> {
                    options.put("method", "upi")
                    prefill.put("method", "upi")
                    options.put(
                        "upi",
                        JSONObject().apply {
                            put("flow", "intent")
                            put("target_package", PKG_PHONEPE)
                        }
                    )
                    options.put("config", buildUpiPriorityConfig(preferPackage = PKG_PHONEPE))
                }
                PreferredPaymentMethod.UPI_INTENT -> {
                    options.put("method", "upi")
                    prefill.put("method", "upi")
                    options.put(
                        "upi",
                        JSONObject().apply {
                            put("flow", "intent")
                        }
                    )
                    options.put("config", buildUpiPriorityConfig(preferPackage = null))
                }
                PreferredPaymentMethod.AUTO -> {
                    if (hasAnyUpiApp(activity)) {
                        options.put(
                            "upi",
                            JSONObject().apply {
                                put("flow", "intent")
                            }
                        )
                        options.put("config", buildUpiPriorityConfig(preferPackage = null))
                    }
                }
                PreferredPaymentMethod.OTHER -> {
                    // Show standard Razorpay Checkout (Cards, Netbanking, UPI ID, installed UPI apps)
                }
            }

            if (prefill.length() > 0) {
                options.put("prefill", prefill)
            }

            val retryObj = JSONObject()
            retryObj.put("enabled", true)
            retryObj.put("max_count", 4)
            options.put("retry", retryObj)

            checkout.open(activity, options)
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Error opening Razorpay checkout: ${e.message}", e)
            clearPendingOrder(activity, orderId)
            Toast.makeText(
                activity,
                friendlyGatewayOpenErrorMessage(isHindi(activity)),
                Toast.LENGTH_LONG
            ).show()
            return false
        }
    }

    private fun buildUpiPriorityConfig(preferPackage: String?): JSONObject {
        val upiInstrument = JSONObject().apply {
            put("method", "upi")
            put("flows", JSONArray().apply {
                put("intent")
                put("collect")
            })
            if (!preferPackage.isNullOrBlank()) {
                put("apps", JSONArray().apply { put(preferPackage) })
            }
        }
        val blocks = JSONObject().apply {
            put(
                "upi_block",
                JSONObject().apply {
                    put("name", "Pay via UPI App")
                    put("instruments", JSONArray().apply { put(upiInstrument) })
                }
            )
        }
        return JSONObject().apply {
            put(
                "display",
                JSONObject().apply {
                    put("blocks", blocks)
                    put("sequence", JSONArray().apply { put("block.upi_block") })
                    put(
                        "preferences",
                        JSONObject().apply { put("show_default_blocks", true) }
                    )
                }
            )
        }
    }

    private fun handleVerificationSuccess(
        appContext: Context,
        orderId: String,
        paymentId: String,
        resolvedUserId: String,
        fallbackAmount: Double,
        expectedBonus: Double,
        resolvedPurpose: String,
        resolvedDreamText: String,
        verifyResult: WalletRepository.VerifyCreditResult
    ) {
        retryJobs.remove(orderId)?.cancel()
        val creditedAmount = if (verifyResult.creditedRupees > 0.0) {
            verifyResult.creditedRupees
        } else {
            fallbackAmount + expectedBonus
        }
        pendingAmount = creditedAmount
        pendingExpectedBonus = 0.0
        pendingPurpose = resolvedPurpose
        pendingDreamText = resolvedDreamText
        clearPendingOrder(appContext, orderId)

        // Reconcile display balance with the exact server-confirmed balance.
        WalletRepository.confirmServerBalance(resolvedUserId, verifyResult.balanceRupees, orderId)

        Log.d(
            TAG,
            "Payment verified. txn=$paymentId credited=$creditedAmount bonus=${verifyResult.bonusRupees} newBalance=${verifyResult.balanceRupees}"
        )
        AnalyticsHelper.logWalletRechargeSuccess()
        val msg = when {
            verifyResult.bonusRupees > 0.0 && verifyResult.rechargeRupees > 0.0 ->
                "₹${verifyResult.rechargeRupees.toInt()} + ₹${verifyResult.bonusRupees.toInt()} cashback credited! Balance updated."
            creditedAmount > 0.0 ->
                "₹${creditedAmount.toInt()} payment successful! Wallet balance updated."
            else ->
                "Payment successful! Wallet balance updated."
        }
        showToastOnMain(appContext, msg, Toast.LENGTH_LONG)
        _paymentEvents.tryEmit(
            PaymentResultEvent.Success(
                amount = creditedAmount,
                transactionId = paymentId,
                message = msg,
                purpose = resolvedPurpose,
                dreamText = resolvedDreamText
            )
        )
    }

    private fun scheduleVerificationRetries(
        appContext: Context,
        orderId: String,
        paymentId: String,
        signature: String,
        userId: String,
        fallbackAmount: Double,
        expectedBonus: Double,
        purpose: String,
        dreamText: String,
        immediateAttempt: Boolean = false
    ) {
        retryJobs.remove(orderId)?.cancel()
        lateinit var job: Job
        job = managerScope.launch {
            val delays = if (immediateAttempt) {
                longArrayOf(0L) + RETRY_DELAYS_MS
            } else {
                RETRY_DELAYS_MS
            }
            for (waitMs in delays) {
                if (waitMs > 0L) delay(waitMs)
                // If the live Firestore listener already reconciled this specific order, stop retrying.
                if (!WalletRepository.isOrderPendingSync(orderId)) {
                    clearPendingOrder(appContext, orderId)
                    return@launch
                }
                val verified = kotlinx.coroutines.suspendCancellableCoroutine<Result<WalletRepository.VerifyCreditResult>> { cont ->
                    WalletRepository.verifyAndCredit(orderId, paymentId, signature) { res ->
                        if (cont.isActive) cont.resumeWith(Result.success(res))
                    }
                }
                val successVal = verified.getOrNull()
                if (successVal != null) {
                    handleVerificationSuccess(
                        appContext = appContext,
                        orderId = orderId,
                        paymentId = paymentId,
                        resolvedUserId = userId,
                        fallbackAmount = fallbackAmount,
                        expectedBonus = expectedBonus,
                        resolvedPurpose = purpose,
                        resolvedDreamText = dreamText,
                        verifyResult = successVal
                    )
                    return@launch
                }
                val err = verified.exceptionOrNull()
                if (err != null && isExplicitServerRejection(err)) {
                    clearPendingOrder(appContext, orderId)
                    WalletRepository.rollbackOptimisticCredit(userId, orderId)
                    Log.e(TAG, "Explicit server rejection during payment verification", err)
                    val msg = friendlyVerificationFailureMessage(isHindi(appContext))
                    showToastOnMain(appContext, msg, Toast.LENGTH_LONG)
                    _paymentEvents.tryEmit(PaymentResultEvent.Error(fallbackAmount, -3, msg))
                    return@launch
                }
                // Still transient: trigger a Firestore refresh in case the webhook already landed.
                WalletRepository.refreshBalanceInBackground(userId)
            }
        }
        retryJobs[orderId] = job
        job.invokeOnCompletion {
            retryJobs.remove(orderId, job)
        }
    }

    /**
     * Handle the payment success callback from Razorpay.
     * Applies a temporary optimistic UI credit immediately while server verification
     * runs in the background, then reconciles strictly with the server.
     * Transient verification timeouts keep a calm syncing state and retry automatically.
     */
    fun onPaymentSuccess(
        activity: Context,
        paymentId: String?,
        paymentData: PaymentData?
    ) {
        val appContext = activity.applicationContext
        val storage = secureStorage(appContext)
        val orderId = paymentData?.orderId?.takeIf { it.isNotBlank() }
            ?: storage.getSecureString(KEY_LAST_ORDER_ID).takeIf { it.isNotBlank() }
        val savedState = loadPendingOrder(appContext, orderId)
        if (savedState != null) {
            pendingAmount = savedState.amount
            pendingExpectedBonus = savedState.expectedBonus
            pendingPurpose = savedState.purpose
            pendingDreamText = savedState.dreamText
            if (savedState.userId.isNotBlank()) pendingUserId = savedState.userId
            if (savedState.userName.isNotBlank()) pendingUserName = savedState.userName
            if (savedState.userPhone.isNotBlank()) pendingUserPhone = savedState.userPhone
        }

        val fallbackAmount = savedState?.amount ?: pendingAmount
        val expectedBonus = savedState?.expectedBonus ?: pendingExpectedBonus
        val optimisticTotal = fallbackAmount + expectedBonus
        val resolvedUserId = savedState?.userId?.ifBlank { pendingUserId } ?: pendingUserId
        val resolvedPurpose = savedState?.purpose ?: pendingPurpose
        val resolvedDreamText = savedState?.dreamText ?: pendingDreamText
        val pid = paymentId ?: paymentData?.paymentId
        val signature = paymentData?.signature

        if (orderId.isNullOrBlank() || pid.isNullOrBlank() || signature.isNullOrBlank()) {
            // Never credit without a verifiable payment.
            Log.e(TAG, "Missing order/payment/signature — cannot verify")
            _paymentEvents.tryEmit(
                PaymentResultEvent.Error(fallbackAmount, -2, friendlyVerificationFailureMessage(isHindi(appContext)))
            )
            return
        }

        // Persist verifiable identifiers encrypted so app restarts can resume sync safely.
        savePendingOrder(
            context = appContext,
            orderId = orderId,
            amount = fallbackAmount,
            expectedBonus = expectedBonus,
            purpose = resolvedPurpose,
            dreamText = resolvedDreamText,
            userId = resolvedUserId,
            userName = savedState?.userName ?: pendingUserName,
            userPhone = savedState?.userPhone ?: pendingUserPhone,
            paymentId = pid,
            signature = signature,
            pendingVerification = true
        )

        // Immediate optimistic in-memory UI update (syncing indicator turns on; never persisted).
        if (resolvedUserId.isNotBlank() && optimisticTotal > 0.0) {
            WalletRepository.applyOptimisticCredit(
                uid = resolvedUserId,
                creditRupees = optimisticTotal,
                orderId = orderId,
                baseCreditRupees = fallbackAmount
            )
        }

        WalletRepository.verifyAndCredit(orderId, pid, signature) { result ->
            result.onSuccess { verifyResult ->
                handleVerificationSuccess(
                    appContext = appContext,
                    orderId = orderId,
                    paymentId = pid,
                    resolvedUserId = resolvedUserId,
                    fallbackAmount = fallbackAmount,
                    expectedBonus = expectedBonus,
                    resolvedPurpose = resolvedPurpose,
                    resolvedDreamText = resolvedDreamText,
                    verifyResult = verifyResult
                )
            }.onFailure { e ->
                if (isExplicitServerRejection(e)) {
                    Log.e(TAG, "Payment explicitly rejected — rolling back optimistic credit", e)
                    retryJobs.remove(orderId)?.cancel()
                    clearPendingOrder(appContext, orderId)
                    WalletRepository.rollbackOptimisticCredit(resolvedUserId, orderId)
                    val msg = friendlyVerificationFailureMessage(isHindi(appContext))
                    showToastOnMain(appContext, msg, Toast.LENGTH_LONG)
                    _paymentEvents.tryEmit(
                        PaymentResultEvent.Error(fallbackAmount, -3, msg)
                    )
                } else {
                    Log.w(TAG, "Payment verification transient failure — keeping syncing state & retrying", e)
                    WalletRepository.markPendingSync(resolvedUserId, PENDING_SYNC_MESSAGE, orderId)
                    WalletRepository.refreshBalanceInBackground(resolvedUserId)
                    showToastOnMain(appContext, PENDING_SYNC_MESSAGE, Toast.LENGTH_LONG)
                    _paymentEvents.tryEmit(
                        PaymentResultEvent.PendingSync(
                            amount = optimisticTotal,
                            transactionId = pid,
                            message = PENDING_SYNC_MESSAGE,
                            purpose = resolvedPurpose,
                            dreamText = resolvedDreamText
                        )
                    )
                    scheduleVerificationRetries(
                        appContext = appContext,
                        orderId = orderId,
                        paymentId = pid,
                        signature = signature,
                        userId = resolvedUserId,
                        fallbackAmount = fallbackAmount,
                        expectedBonus = expectedBonus,
                        purpose = resolvedPurpose,
                        dreamText = resolvedDreamText,
                        immediateAttempt = false
                    )
                }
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
        val explicitOrderId = paymentData?.orderId?.takeIf { it.isNotBlank() }
        val savedState = if (explicitOrderId != null) loadPendingOrder(activity, explicitOrderId) else null
        val isProtectingPendingVerification = savedState?.pendingVerification == true ||
            (explicitOrderId == null && loadPendingOrder(activity, null)?.pendingVerification == true)

        val amount = savedState?.amount ?: if (isProtectingPendingVerification) 0.0 else pendingAmount
        val resolvedUserId = savedState?.userId?.ifBlank { pendingUserId } ?: pendingUserId

        if (!isProtectingPendingVerification && explicitOrderId != null) {
            retryJobs.remove(explicitOrderId)?.cancel()
            WalletRepository.rollbackOptimisticCredit(resolvedUserId, explicitOrderId)
            clearPendingOrder(activity, explicitOrderId)
        } else if (!isProtectingPendingVerification) {
            // Razorpay omitted orderId (e.g. cancelled before order bind); clear only if not awaiting verification.
            val lastState = loadPendingOrder(activity, null)
            if (lastState != null && !lastState.pendingVerification) {
                WalletRepository.rollbackOptimisticCredit(lastState.userId.ifBlank { pendingUserId }, lastState.orderId)
                clearPendingOrder(activity, lastState.orderId)
            }
        }

        Log.w(TAG, "Razorpay payment error code=$errorCode response=$response")
        val userFriendlyMsg = friendlyPaymentErrorMessage(errorCode, response, isHindi(activity))
        showToastOnMain(activity, userFriendlyMsg, Toast.LENGTH_LONG)
        _paymentEvents.tryEmit(
            PaymentResultEvent.Error(amount, errorCode, userFriendlyMsg)
        )
    }
}
