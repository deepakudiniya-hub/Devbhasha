package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.security.EncryptedSessionStorage

class UserSession(context: Context) {
    private val prefs: SharedPreferences = 
        context.getSharedPreferences("devbhasha_user_prefs", Context.MODE_PRIVATE)
    private val secureVault: EncryptedSessionStorage =
        EncryptedSessionStorage.getInstance(context)

    fun saveUserSession(userName: String, isLoggedIn: Boolean, userId: String, phoneNumber: String = "") {
        saveUserSessionWithRole(userName, isLoggedIn, userId, phoneNumber, "user")
    }

    fun saveUserSessionWithRole(userName: String, isLoggedIn: Boolean, userId: String, phoneNumber: String = "", role: String = "user") {
        // Save sensitive PII and auth state in hardware-backed encrypted vault
        secureVault.putSecureString("user_id", userId)
        secureVault.putSecureString("phone_number", phoneNumber)
        secureVault.putSecureString("user_name", userName)
        secureVault.putSecureBoolean("is_logged_in", isLoggedIn)
        secureVault.putSecureString("user_role", role)

        // Keep only non-sensitive UI preferences in prefs; scrub any legacy plaintext PII keys
        prefs.edit()
            .putString("user_name", userName)
            .putBoolean("is_logged_in", isLoggedIn)
            .putString("user_role", role)
            .remove("user_id")
            .remove("phone_number")
            .apply()
        UserSessionViewModel.globalAvatarIdFlow.value = getAvatarId()
    }

    fun getUserRole(): String {
        val secureRole = secureVault.getSecureString("user_role", "")
        if (secureRole.isNotBlank()) return secureRole
        return prefs.getString("user_role", "user") ?: "user"
    }

    fun setUserRole(role: String) {
        secureVault.putSecureString("user_role", role)
        prefs.edit().putString("user_role", role).apply()
    }

    fun isProvider(): Boolean {
        return getUserRole().equals("provider", ignoreCase = true)
    }

// English comment placeholder
    fun getUserName(): String {
        val saved = prefs.getString("user_name", "")?.trim() ?: ""
        if (saved.isNotBlank() && 
            !saved.equals("null", ignoreCase = true) && 
            !saved.contains("Facebook", ignoreCase = true) && 
            saved != "Sadhak") {
            return saved
        }
        return "Devotee"
    }

    fun getUserId(): String {
        val secureId = secureVault.getSecureString("user_id", "")
        if (secureId.isNotBlank()) return secureId
        val saved = prefs.getString("user_id", "") ?: ""
        if (saved.isNotBlank()) {
            secureVault.putSecureString("user_id", saved)
            prefs.edit().remove("user_id").apply()
            return saved
        }
        return ""
    }

    fun getPhoneNumber(): String {
        val securePhone = secureVault.getSecureString("phone_number", "")
        if (securePhone.isNotBlank() && securePhone != "9876543210") return securePhone
        val saved = prefs.getString("phone_number", "") ?: ""
        if (saved.isNotBlank()) {
            prefs.edit().remove("phone_number").apply()
            if (saved != "9876543210") {
                secureVault.putSecureString("phone_number", saved)
                return saved
            }
        }
        return ""
    }

    fun isLoggedIn(): Boolean {
        return secureVault.getSecureBoolean("is_logged_in", false) || prefs.getBoolean("is_logged_in", false)
    }

    // Supported languages: "en" (default), "hi" (Devanagari Hindi)
    fun getLanguage(): String {
        val raw = prefs.getString("user_language", "en") ?: "en"
        return if (raw.equals("hi", ignoreCase = true)) "hi" else "en"
    }

    fun setLanguage(lang: String) {
        val normalized = if (lang.equals("hi", ignoreCase = true)) "hi" else "en"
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
        val cached = prefs.getFloat("cached_wallet_balance", -1f)
        if (cached < 0f) return null
        return cached.toDouble()
    }

    fun setCachedWalletBalance(balance: Double) {
        prefs.edit().putFloat("cached_wallet_balance", balance.toFloat()).apply()
    }

    init {
        UserSessionViewModel.globalAvatarIdFlow.value = getAvatarId()
    }

    fun isAuthenticatedUser(): Boolean {
        val authUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        val uid = authUser?.uid ?: getUserId()
        return authUser != null && isLoggedIn() && uid.isNotBlank() && uid != "guest_explorer"
    }

    fun getAvatarId(): String {
        if (!isAuthenticatedUser()) return ""
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: getUserId()
        val saved = prefs.getString("user_avatar_id_$uid", "") ?: ""
        return if (saved.startsWith("avatar_")) saved else ""
    }

    fun setAvatarId(avatarId: String): Boolean {
        if (!isAuthenticatedUser()) {
            UserSessionViewModel.globalAvatarIdFlow.value = ""
            return false
        }
        val validAvatarId = if (avatarId.startsWith("avatar_")) avatarId else ""
        if (validAvatarId.isBlank()) return false
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: getUserId()
        prefs.edit().putString("user_avatar_id_$uid", validAvatarId).apply()
        UserSessionViewModel.globalAvatarIdFlow.value = validAvatarId
        if (uid.isNotBlank()) {
            UserManager.updateAvatarPreference(uid, validAvatarId)
        }
        return true
    }

    // DPDP Consent Methods
    fun hasGivenConsent(uid: String = getUserId()): Boolean {
        return prefs.getBoolean("has_given_consent_$uid", false) || prefs.getBoolean("has_given_consent", false)
    }

    fun setGivenConsent(uid: String = getUserId(), hasGiven: Boolean = true) {
        prefs.edit()
            .putBoolean("has_given_consent_$uid", hasGiven)
            .putBoolean("has_given_consent", hasGiven)
            .apply()
    }

    // Disclaimer Methods
    fun hasAcceptedDisclaimer(uid: String = getUserId(), version: String = Constants.DISCLAIMER_VERSION): Boolean {
        val acceptedVersion = prefs.getString("disclaimer_version_$uid", null) 
            ?: prefs.getString("disclaimer_version", null)
        val isAccepted = prefs.getBoolean("has_accepted_disclaimer_$uid", false) 
            || prefs.getBoolean("has_accepted_disclaimer", false)
        return isAccepted && acceptedVersion == version
    }

    fun setAcceptedDisclaimer(uid: String = getUserId(), version: String = Constants.DISCLAIMER_VERSION, accepted: Boolean = true) {
        prefs.edit()
            .putBoolean("has_accepted_disclaimer_$uid", accepted)
            .putBoolean("has_accepted_disclaimer", accepted)
            .putString("disclaimer_version_$uid", version)
            .putString("disclaimer_version", version)
            .apply()
    }

    // Pre-consultation warning dismissal preference ("Dobara na dikhayein")
    fun isConsultationDisclaimerDismissed(): Boolean {
        return prefs.getBoolean("consultation_disclaimer_dismissed", false)
    }

    fun setConsultationDisclaimerDismissed(dismissed: Boolean) {
        prefs.edit().putBoolean("consultation_disclaimer_dismissed", dismissed).apply()
    }

    private fun readAndMigrateSensitiveField(key: String): String {
        val secureVal = secureVault.getSecureString(key, "")
        if (secureVal.isNotBlank()) return secureVal
        val legacyVal = prefs.getString(key, "") ?: ""
        if (legacyVal.isNotBlank()) {
            secureVault.putSecureString(key, legacyVal)
            prefs.edit().remove(key).apply()
            return legacyVal
        }
        return ""
    }

    private fun writeSensitiveField(key: String, value: String) {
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

    fun getFcmToken(): String = readAndMigrateSensitiveField("fcm_token")

    fun setFcmToken(token: String) = writeSensitiveField("fcm_token", token)

    fun clearSession() {
        secureVault.clearAll()
        prefs.edit().clear().apply()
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
}
