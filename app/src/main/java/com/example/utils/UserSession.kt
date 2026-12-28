package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.annotation.StringRes
import com.example.security.EncryptedSessionStorage
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UserSession(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("devbhasha_user_prefs", Context.MODE_PRIVATE)
    private val secureVault: EncryptedSessionStorage =
        EncryptedSessionStorage.getInstance(context)

    companion object {
        private val cacheScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val warmUpStarted = AtomicBoolean(false)

        @Volatile
        private var cachedUserId: String? = null

        @Volatile
        private var cachedUserName: String? = null

        @Volatile
        private var cachedPhoneNumber: String? = null

        @Volatile
        private var cachedUserRole: String? = null

        @Volatile
        private var cachedIsLoggedIn: Boolean? = null

        @Volatile
        private var cachedWalletBalance: Double? = null

        private val cachedSensitiveFields = ConcurrentHashMap<String, String>()

        private val AUTH_SESSION_KEYS = listOf(
            "user_id",
            "phone_number",
            "user_name",
            "is_logged_in",
            "user_role",
            "cached_wallet_balance",
            "birth_date",
            "birth_time",
            "birth_place",
            "gotra",
            "fcm_token",
            "biometric_enabled"
        )
    }

    fun saveUserSession(userName: String, isLoggedIn: Boolean, userId: String, phoneNumber: String = "") {
        saveUserSessionWithRole(userName, isLoggedIn, userId, phoneNumber, "user")
    }

    fun saveUserSessionWithRole(userName: String, isLoggedIn: Boolean, userId: String, phoneNumber: String = "", role: String = "user") {
        // Save sensitive PII and auth state exclusively in hardware-backed encrypted vault
        secureVault.putSecureString("user_id", userId)
        secureVault.putSecureString("phone_number", phoneNumber)
        secureVault.putSecureString("user_name", userName)
        secureVault.putSecureBoolean("is_logged_in", isLoggedIn)
        secureVault.putSecureString("user_role", role)

        // Update in-memory session cache immediately
        cachedUserId = userId
        cachedPhoneNumber = phoneNumber
        cachedUserName = userName
        cachedIsLoggedIn = isLoggedIn
        cachedUserRole = role

        // Scrub any legacy plaintext PII and auth state keys from unencrypted SharedPreferences
        prefs.edit()
            .remove("user_name")
            .remove("is_logged_in")
            .remove("user_role")
            .remove("user_id")
            .remove("phone_number")
            .apply()
        UserSessionViewModel.globalAvatarIdFlow.value = getAvatarId()
    }

    fun getUserRole(): String {
        cachedUserRole?.takeIf { it.isNotBlank() }?.let { return it }
        val secureRole = secureVault.getSecureString("user_role", "")
        if (secureRole.isNotBlank()) {
            cachedUserRole = secureRole
            return secureRole
        }
        val legacyRole = prefs.getString("user_role", "") ?: ""
        if (legacyRole.isNotBlank()) {
            secureVault.putSecureString("user_role", legacyRole)
            prefs.edit().remove("user_role").apply()
            cachedUserRole = legacyRole
            return legacyRole
        }
        return "user"
    }

    fun setUserRole(role: String) {
        cachedUserRole = role
        secureVault.putSecureString("user_role", role)
        prefs.edit().remove("user_role").apply()
    }

    fun isProvider(): Boolean {
        return getUserRole().equals("provider", ignoreCase = true)
    }

    fun getUserName(): String {
        val cached = cachedUserName?.trim()
        val saved = if (!cached.isNullOrBlank()) {
            cached
        } else {
            val secureName = secureVault.getSecureString("user_name", "").trim()
            if (secureName.isNotBlank()) {
                cachedUserName = secureName
                secureName
            } else {
                val legacy = prefs.getString("user_name", "")?.trim() ?: ""
                if (legacy.isNotBlank()) {
                    secureVault.putSecureString("user_name", legacy)
                    prefs.edit().remove("user_name").apply()
                    cachedUserName = legacy
                }
                legacy
            }
        }
        if (saved.isNotBlank() &&
            !saved.equals("null", ignoreCase = true) &&
            !saved.contains("Facebook", ignoreCase = true) &&
            saved != "Sadhak") {
            return saved
        }
        return "Devotee"
    }

    fun getUserId(): String {
        cachedUserId?.let { return it }
        val secureId = secureVault.getSecureString("user_id", "")
        if (secureId.isNotBlank()) {
            cachedUserId = secureId
            return secureId
        }
        val saved = prefs.getString("user_id", "") ?: ""
        if (saved.isNotBlank()) {
            secureVault.putSecureString("user_id", saved)
            prefs.edit().remove("user_id").apply()
            cachedUserId = saved
            return saved
        }
        return ""
    }

    fun getPhoneNumber(): String {
        cachedPhoneNumber?.takeIf { it.isNotBlank() }?.let { return it }
        val securePhone = secureVault.getSecureString("phone_number", "")
        if (securePhone.isNotBlank()) {
            cachedPhoneNumber = securePhone
            return securePhone
        }
        val saved = prefs.getString("phone_number", "") ?: ""
        if (saved.isNotBlank()) {
            prefs.edit().remove("phone_number").apply()
            secureVault.putSecureString("phone_number", saved)
            cachedPhoneNumber = saved
            return saved
        }
        return ""
    }

    fun isLoggedIn(): Boolean {
        cachedIsLoggedIn?.let { return it }
        val secureLoggedIn = secureVault.getSecureBooleanOrNull("is_logged_in")
        if (secureLoggedIn != null) {
            cachedIsLoggedIn = secureLoggedIn
            return secureLoggedIn
        }
        if (prefs.contains("is_logged_in")) {
            val legacyLoggedIn = prefs.getBoolean("is_logged_in", false)
            secureVault.putSecureBoolean("is_logged_in", legacyLoggedIn)
            prefs.edit().remove("is_logged_in").apply()
            cachedIsLoggedIn = legacyLoggedIn
            return legacyLoggedIn
        }
        return false
    }

    // Supported languages: "en" (English), "hi" (Devanagari Hindi), "hi-Latn" (Hinglish)
    fun getLanguage(): String {
        val raw = prefs.getString("user_language", AppLocaleManager.LANG_EN) ?: AppLocaleManager.LANG_EN
        return AppLocaleManager.normalize(raw)
    }

    fun setLanguage(lang: String) {
        val normalized = AppLocaleManager.normalize(lang)
        prefs.edit().putString("user_language", normalized).apply()
        val uid = getUserId()
        if (uid.isNotBlank()) {
            UserManager.updateLanguagePreference(uid, normalized)
        }
    }

    fun syncLanguage(uid: String, onComplete: (() -> Unit)? = null) {
        onComplete?.invoke()
    }

    fun isHindi(): Boolean {
        return getLanguage() == "hi"
    }

    // DEPRECATED — the wallet is server-authoritative now (see WalletRepository
    // and functions/index.js). The balance lives in Firestore
    // (`users/{uid}.walletBalance`, in paise) and is written only by Cloud
    // Functions. The device must never own or mutate real money.
    @Deprecated("Balance is server-owned; use WalletRepository.observeBalance()")
    fun getWalletBalance(): Double = getCachedWalletBalance() ?: 0.0

    @Deprecated("Balance is server-owned; the app must never set it.")
    @Suppress("UNUSED_PARAMETER")
    fun setWalletBalance(balance: Double) {
        // no-op by design — money is never mutated on the device
    }

    fun getCachedWalletBalance(): Double? {
        cachedWalletBalance?.let { return it }
        val secureCached = secureVault.getSecureString("cached_wallet_balance", "")
        if (secureCached.isNotBlank()) {
            val parsed = secureCached.toDoubleOrNull()
            if (parsed != null && parsed.isFinite() && parsed >= 0.0) {
                cachedWalletBalance = parsed
                return parsed
            }
        }
        if (prefs.contains("cached_wallet_balance")) {
            val legacy = prefs.getFloat("cached_wallet_balance", -1f)
            prefs.edit().remove("cached_wallet_balance").apply()
            if (legacy.isFinite() && legacy >= 0f) {
                val doubleVal = legacy.toDouble()
                secureVault.putSecureString("cached_wallet_balance", doubleVal.toString())
                cachedWalletBalance = doubleVal
                return doubleVal
            }
        }
        return null
    }

    fun setCachedWalletBalance(balance: Double) {
        if (!balance.isFinite() || balance < 0.0) return
        cachedWalletBalance = balance
        secureVault.putSecureString("cached_wallet_balance", balance.toString())
        prefs.edit().remove("cached_wallet_balance").apply()
    }

    init {
        if (warmUpStarted.compareAndSet(false, true)) {
            cacheScope.launch {
                runCatching { warmUpSessionCache() }
            }
        }
    }

    /**
     * Populates the in-memory session cache on [Dispatchers.IO] so subsequent Main-thread
     * reads (including [isAuthenticatedUser], [getAvatarId], and [getUserId]) do not block on AndroidKeyStore.
     */
    suspend fun warmUpSessionCache() = withContext(Dispatchers.IO) {
        secureVault.awaitMasterKeyReady()
        getUserId()
        getUserName()
        getPhoneNumber()
        getUserRole()
        isLoggedIn()
        getCachedWalletBalance()
        getFcmToken()
        UserSessionViewModel.globalAvatarIdFlow.value = runCatching { getAvatarId() }.getOrDefault("")
    }

    fun isAuthenticatedUser(): Boolean {
        val authUser = runCatching {
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        }.getOrNull()
        val uid = authUser?.uid ?: getUserId()
        return authUser != null && !authUser.isAnonymous && isLoggedIn() && uid.isNotBlank() && uid != "guest_explorer"
    }

    fun getAvatarId(): String {
        if (!isAuthenticatedUser()) return ""
        val uid = runCatching {
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        }.getOrNull() ?: getUserId()
        val saved = prefs.getString("user_avatar_id_$uid", "") ?: ""
        return if (saved.startsWith("avatar_")) saved else ""
    }

    fun setAvatarId(avatarId: String): Boolean {
        if (!isAuthenticatedUser()) {
            UserSessionViewModel.globalAvatarIdFlow.value = ""
            return false
        }
        val normalized = avatarId.trim()
        val validAvatarId = when {
            normalized.isBlank() || normalized == "monogram" || normalized == "initials" -> ""
            normalized.startsWith("avatar_") -> normalized
            else -> return false
        }
        val uid = runCatching {
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        }.getOrNull() ?: getUserId()
        prefs.edit().putString("user_avatar_id_$uid", validAvatarId).apply()
        UserSessionViewModel.globalAvatarIdFlow.value = validAvatarId
        if (uid.isNotBlank()) {
            UserManager.updateAvatarPreference(uid, validAvatarId)
        }
        return true
    }

    // DPDP Consent Methods
    fun hasGivenConsent(uid: String = getUserId()): Boolean {
        return if (uid.isNotBlank()) {
            prefs.getBoolean("has_given_consent_$uid", false)
        } else {
            prefs.getBoolean("has_given_consent", false)
        }
    }

    fun setGivenConsent(uid: String = getUserId(), hasGiven: Boolean = true) {
        val editor = prefs.edit()
        if (uid.isNotBlank()) {
            editor.putBoolean("has_given_consent_$uid", hasGiven)
                .remove("has_given_consent")
        } else {
            editor.putBoolean("has_given_consent", hasGiven)
        }
        editor.apply()
    }

    // Disclaimer Methods
    fun hasAcceptedDisclaimer(uid: String = getUserId(), version: String = Constants.DISCLAIMER_VERSION): Boolean {
        val acceptedVersion = if (uid.isNotBlank()) {
            prefs.getString("disclaimer_version_$uid", null)
        } else {
            prefs.getString("disclaimer_version", null)
        }
        val isAccepted = if (uid.isNotBlank()) {
            prefs.getBoolean("has_accepted_disclaimer_$uid", false)
        } else {
            prefs.getBoolean("has_accepted_disclaimer", false)
        }
        return isAccepted && acceptedVersion == version
    }

    fun setAcceptedDisclaimer(uid: String = getUserId(), version: String = Constants.DISCLAIMER_VERSION, accepted: Boolean = true) {
        val editor = prefs.edit()
        if (uid.isNotBlank()) {
            editor.putBoolean("has_accepted_disclaimer_$uid", accepted)
                .putString("disclaimer_version_$uid", version)
                .remove("has_accepted_disclaimer")
                .remove("disclaimer_version")
        } else {
            editor.putBoolean("has_accepted_disclaimer", accepted)
                .putString("disclaimer_version", version)
        }
        editor.apply()
    }

    // Pre-consultation warning dismissal preference ("Dobara na dikhayein")
    fun isConsultationDisclaimerDismissed(): Boolean {
        return prefs.getBoolean("consultation_disclaimer_dismissed", false)
    }

    fun setConsultationDisclaimerDismissed(dismissed: Boolean) {
        prefs.edit().putBoolean("consultation_disclaimer_dismissed", dismissed).apply()
    }

    // Optional DPDP consent toggles
    fun hasStoredAnalyticsConsent(): Boolean = prefs.contains("consent_analytics_enabled")

    fun isAnalyticsConsentEnabled(): Boolean = prefs.getBoolean("consent_analytics_enabled", false)

    fun setAnalyticsConsentEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("consent_analytics_enabled", enabled).apply()
    }

    fun isNotificationsConsentEnabled(): Boolean = prefs.getBoolean("consent_notifications_enabled", false)

    fun setNotificationsConsentEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("consent_notifications_enabled", enabled).apply()
    }

    // First-launch splash overlay tracking
    fun hasSeenSplashOverlay(): Boolean = prefs.getBoolean("has_seen_splash_overlay", false)

    fun setSeenSplashOverlay(seen: Boolean = true) {
        prefs.edit().putBoolean("has_seen_splash_overlay", seen).apply()
    }

    private fun readAndMigrateSensitiveField(key: String): String {
        cachedSensitiveFields[key]?.let { return it }
        val secureVal = secureVault.getSecureString(key, "")
        if (secureVal.isNotBlank()) {
            cachedSensitiveFields[key] = secureVal
            return secureVal
        }
        val legacyVal = prefs.getString(key, "") ?: ""
        if (legacyVal.isNotBlank()) {
            secureVault.putSecureString(key, legacyVal)
            prefs.edit().remove(key).apply()
            cachedSensitiveFields[key] = legacyVal
            return legacyVal
        }
        return ""
    }

    private fun writeSensitiveField(key: String, value: String) {
        if (value.isEmpty()) {
            cachedSensitiveFields.remove(key)
        } else {
            cachedSensitiveFields[key] = value
        }
        secureVault.putSecureString(key, value)
        prefs.edit().remove(key).apply()
    }

    fun getBirthDate(): String = readAndMigrateSensitiveField("birth_date")
    fun setBirthDate(dob: String) = writeSensitiveField("birth_date", dob)

    fun getBirthTime(): String = readAndMigrateSensitiveField("birth_time")
    fun setBirthTime(time: String) = writeSensitiveField("birth_time", time)

    fun getBirthPlace(): String = readAndMigrateSensitiveField("birth_place")
    fun setBirthPlace(place: String) = writeSensitiveField("birth_place", place)

    fun getGotra(): String = readAndMigrateSensitiveField("gotra")
    fun setGotra(gotra: String) = writeSensitiveField("gotra", gotra)

// English comment placeholder
    fun getFavorites(): Set<String> {
        return prefs.getStringSet("favorite_sadhaks", emptySet()) ?: emptySet()
    }

    fun toggleFavorite(sadhakId: String): Boolean {
        val set = getFavorites().toMutableSet()
        val isFav = if (set.contains(sadhakId)) {
            set.remove(sadhakId)
            false
        } else {
            set.add(sadhakId)
            true
        }
        prefs.edit().putStringSet("favorite_sadhaks", set).apply()
        return isFav
    }

    fun isFavorite(sadhakId: String): Boolean {
        return getFavorites().contains(sadhakId)
    }

    fun getSelectedRashi(): String {
        return prefs.getString("selected_rashi", "mesh") ?: "mesh"
    }

    fun setSelectedRashi(rashi: String) {
        prefs.edit().putString("selected_rashi", rashi).apply()
    }

    fun getWaitlist(): Set<String> {
        return prefs.getStringSet("waitlist_sadhaks", emptySet()) ?: emptySet()
    }

    fun addToWaitlist(sadhakId: String) {
        val set = getWaitlist().toMutableSet()
        set.add(sadhakId)
        prefs.edit().putStringSet("waitlist_sadhaks", set).apply()
    }

    // FCM Notifications
    fun isFcmRegistrationDisabled(): Boolean {
        return prefs.getBoolean("fcm_registration_disabled", false)
    }

    fun setFcmRegistrationDisabled(disabled: Boolean) {
        prefs.edit().putBoolean("fcm_registration_disabled", disabled).apply()
    }

    fun getDailyNotificationsEnabled(): Boolean {
        return prefs.getBoolean("daily_notifications_enabled", true)
    }

    fun setDailyNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("daily_notifications_enabled", enabled).apply()
    }

    fun getFcmToken(): String = readAndMigrateSensitiveField("fcm_token")

    fun setFcmToken(token: String) = writeSensitiveField("fcm_token", token)

    fun clearSession() {
        // Clear only auth & session keys so user preferences (language, consent, disclaimer,
        // favorites, rashi, recent searches) survive across logouts.
        AUTH_SESSION_KEYS.forEach { key ->
            secureVault.remove(key)
        }
        val editor = prefs.edit()
        AUTH_SESSION_KEYS.forEach { key ->
            editor.remove(key)
        }
        editor.apply()

        cachedUserId = null
        cachedUserName = null
        cachedPhoneNumber = null
        cachedUserRole = null
        cachedIsLoggedIn = false
        cachedWalletBalance = null
        cachedSensitiveFields.clear()
        UserSessionViewModel.globalAvatarIdFlow.value = ""
    }

    fun getRecentSearches(): List<String> {
        return prefs.getStringSet("recent_searches", emptySet())?.toList() ?: emptyList()
    }
    
    fun addRecentSearch(query: String) {
        val list = getRecentSearches().toMutableList()
        if (list.contains(query)) {
            list.remove(query)
        }
        list.add(query)
        val recent = list.takeLast(5).toSet()
        prefs.edit().putStringSet("recent_searches", recent).apply()
    }

    fun clearRecentSearches() {
        prefs.edit().remove("recent_searches").apply()
    }
}

fun Context.localizedString(
    @StringRes resId: Int,
    languageCode: String,
    vararg formatArgs: Any
): String {
    val normalized = AppLocaleManager.normalize(languageCode)
    val config = AppLocaleManager.localizedConfiguration(resources.configuration, normalized)
    val localizedRes = createConfigurationContext(config).resources
    return if (formatArgs.isEmpty()) {
        localizedRes.getString(resId)
    } else {
        localizedRes.getString(resId, *formatArgs)
    }
}

fun Context.localizedString(
    @StringRes resId: Int,
    isHindi: Boolean,
    vararg formatArgs: Any
): String {
    val effectiveLang = when {
        isHindi -> AppLocaleManager.LANG_HI
        AppLocaleManager.currentLocaleFlow.value == AppLocaleManager.LANG_HINGLISH -> AppLocaleManager.LANG_HINGLISH
        else -> AppLocaleManager.LANG_EN
    }
    return localizedString(resId, effectiveLang, *formatArgs)
}
