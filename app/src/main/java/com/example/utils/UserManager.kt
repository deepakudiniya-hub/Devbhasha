package com.example.utils

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

object UserManager {
    private const val TAG = "UserManager"
    private val db get() = FirestoreProvider.get()

    fun initializeOrSyncUser(
        uid: String,
        userName: String,
        phoneNumber: String = "",
        email: String = "",
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val currentAuthUser = FirebaseAuth.getInstance().currentUser
        if (currentAuthUser == null || currentAuthUser.isAnonymous || currentAuthUser.uid != uid) {
            // Local guest or demo session; skip remote Firestore sync to respect security rules
            Log.d(TAG, "Local/guest session (uid=$uid), skipping Firestore remote sync")
            onComplete?.invoke(true)
            return
        }

        val trimmedName = userName.trim()
        val isPlaceholderName = trimmedName.isBlank() ||
            trimmedName.equals("Devotee", ignoreCase = true) ||
            trimmedName.equals("Sadhak", ignoreCase = true) ||
            trimmedName.equals("Guest", ignoreCase = true) ||
            trimmedName == "अतिथि"

        val userMap = mutableMapOf<String, Any>(
            "uid" to uid,
            "lastUpdated" to com.google.firebase.Timestamp.now()
        ).apply {
            if (!isPlaceholderName) {
                put("userName", trimmedName)
            }
            if (phoneNumber.isNotBlank()) {
                put("phoneNumber", phoneNumber)
            }
            if (email.isNotBlank()) {
                put("email", email)
            }
        }

        db.collection("users").document(uid)
            .set(userMap, SetOptions.merge())
            .addOnSuccessListener {
                Log.d(TAG, "User synchronized with Firestore: uid=$uid")
                onComplete?.invoke(true)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Failed to sync user with Firestore: ${e.message}")
                onComplete?.invoke(false)
            }
    }

    fun updateLanguagePreference(uid: String, language: String) {
        val currentAuthUser = FirebaseAuth.getInstance().currentUser
        if (currentAuthUser == null || currentAuthUser.isAnonymous || currentAuthUser.uid != uid) {
            Log.d(TAG, "Local/guest session (uid=$uid), skipping Firestore language update")
            return
        }

        db.collection("users").document(uid)
            .update("language", language)
            .addOnSuccessListener { Log.d(TAG, "Language updated in Firestore") }
            .addOnFailureListener { e -> Log.w(TAG, "Failed to update language: ${e.message}") }
    }

    fun updateAvatarPreference(uid: String, avatarId: String) {
        val currentAuthUser = FirebaseAuth.getInstance().currentUser
        if (currentAuthUser == null || currentAuthUser.isAnonymous || currentAuthUser.uid != uid) {
            Log.d(TAG, "Local/mismatched session, skipping Firestore avatar update")
            return
        }
        val targetUid = currentAuthUser.uid
        db.collection("users").document(targetUid)
            .update("avatarId", avatarId)
            .addOnSuccessListener { Log.d(TAG, "Avatar updated in Firestore: $avatarId") }
            .addOnFailureListener {
                // Fallback to set with merge if document doesn't exist yet
                db.collection("users").document(targetUid)
                    .set(mapOf("avatarId" to avatarId), SetOptions.merge())
            }
    }

    fun updateFullProfile(uid: String, profileData: Map<String, Any>, onComplete: ((Boolean) -> Unit)? = null) {
        val currentAuthUser = FirebaseAuth.getInstance().currentUser
        if (uid.isBlank() || uid == "guest_explorer" || currentAuthUser == null || currentAuthUser.isAnonymous) {
            Log.d(TAG, "Local/guest session, skipping Firestore full profile update")
            onComplete?.invoke(true)
            return
        }
        if (currentAuthUser.uid != uid) {
            Log.w(TAG, "Refusing cross-account profile update for mismatched uid")
            onComplete?.invoke(false)
            return
        }

        db.collection("users").document(uid)
            .set(profileData + ("lastUpdated" to com.google.firebase.Timestamp.now()), SetOptions.merge())
            .addOnSuccessListener {
                Log.d(TAG, "Full profile synchronized with Firestore")
                onComplete?.invoke(true)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Failed to sync full profile: ${e.message}")
                onComplete?.invoke(false)
            }
    }

    fun recordConsent(
        uid: String,
        consentVersion: String = Constants.CONSENT_VERSION,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val currentAuthUser = FirebaseAuth.getInstance().currentUser
        if (currentAuthUser == null || currentAuthUser.isAnonymous || currentAuthUser.uid != uid) {
            Log.d(TAG, "Local/guest session (uid=$uid), skipping Firestore consent record")
            onComplete?.invoke(true)
            return
        }

        val consentData = mapOf(
            "consentVersion" to consentVersion,
            "consentAt" to com.google.firebase.Timestamp.now()
        )

        db.collection("users").document(uid)
            .set(consentData, SetOptions.merge())
            .addOnSuccessListener {
                Log.d(TAG, "Consent recorded in Firestore for uid=$uid")
                onComplete?.invoke(true)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Failed to record consent in Firestore: ${e.message}")
                onComplete?.invoke(false)
            }
    }

    fun recordDisclaimerAcceptance(
        uid: String,
        disclaimerVersion: String = Constants.DISCLAIMER_VERSION,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val currentAuthUser = FirebaseAuth.getInstance().currentUser
        if (currentAuthUser == null || currentAuthUser.isAnonymous || currentAuthUser.uid != uid) {
            Log.d(TAG, "Local/guest session (uid=$uid), skipping Firestore disclaimer record")
            onComplete?.invoke(true)
            return
        }

        val disclaimerData = mapOf(
            "userId" to uid,
            "disclaimerAccepted" to true,
            "disclaimerVersion" to disclaimerVersion,
            "acceptedAt" to com.google.firebase.Timestamp.now()
        )

        db.collection("users").document(uid)
            .set(disclaimerData, SetOptions.merge())
            .addOnSuccessListener {
                Log.d(TAG, "Disclaimer acceptance recorded in Firestore for uid=$uid")
                onComplete?.invoke(true)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Failed to record disclaimer acceptance in Firestore: ${e.message}")
                onComplete?.invoke(false)
            }
    }

    fun withdrawConsent(uid: String, onComplete: ((Boolean) -> Unit)? = null) {
        val currentAuthUser = FirebaseAuth.getInstance().currentUser
        if (currentAuthUser == null || currentAuthUser.isAnonymous || currentAuthUser.uid != uid) {
            Log.d(TAG, "Local/guest session, skipping Firestore consent withdrawal")
            onComplete?.invoke(true)
            return
        }

        val withdrawData = mapOf(
            "consentWithdrawnAt" to com.google.firebase.Timestamp.now()
        )

        db.collection("users").document(uid)
            .set(withdrawData, SetOptions.merge())
            .addOnSuccessListener {
                Log.d(TAG, "Consent withdrawal recorded in Firestore")
                onComplete?.invoke(true)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Failed to record consent withdrawal: ${e.message}")
                onComplete?.invoke(false)
            }
    }

    fun deleteAccountAndData(
        uid: String,
        acknowledgeRefund: Boolean = false,
        onResult: (Boolean, String?, Boolean) -> Unit
    ) {
        // onResult(success, errorMessage, requiresReauth)
        val currentAuthUser = FirebaseAuth.getInstance().currentUser
        if (currentAuthUser == null || currentAuthUser.uid != uid) {
            Log.d(TAG, "Guest or local account deletion")
            onResult(true, null, false)
            return
        }

        val functions = com.google.firebase.functions.FirebaseFunctions.getInstance("us-central1")
        functions.getHttpsCallable("secureRequestAccountDeletion")
            .call(
                mapOf(
                    "confirm" to "DELETE",
                    "reason" to "User requested deletion from app",
                    "acknowledgeRefund" to acknowledgeRefund
                )
            )
            .addOnSuccessListener {
                Log.d(TAG, "Server account deletion queued; signing out.")
                FirebaseAuth.getInstance().signOut()
                onResult(true, null, false)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to request server account deletion: ${e.message}")
                val ffe = e as? com.google.firebase.functions.FirebaseFunctionsException
                val msg = e.message.orEmpty()
                val isReauthNeeded = (ffe?.code == com.google.firebase.functions.FirebaseFunctionsException.Code.FAILED_PRECONDITION &&
                        msg.contains("Verify your phone again", ignoreCase = true)) ||
                        e is com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException ||
                        msg.contains("CREDENTIAL_TOO_OLD", ignoreCase = true) ||
                        msg.contains("recent login", ignoreCase = true)
                onResult(false, "Account deletion failed. Please try again.", isReauthNeeded)
            }
    }

    fun updateFcmToken(uid: String, token: String) {
        val currentAuthUser = FirebaseAuth.getInstance().currentUser
        if (currentAuthUser == null || currentAuthUser.isAnonymous || currentAuthUser.uid != uid) {
            Log.d(TAG, "Local/guest session (uid=$uid), skipping Firestore FCM token update")
            return
        }

        val fcmData = mapOf(
            "fcmToken" to token,
            "fcmTokenUpdatedAt" to com.google.firebase.Timestamp.now()
        )

        db.collection("users").document(uid)
            .set(fcmData, SetOptions.merge())
            .addOnSuccessListener { Log.d(TAG, "FCM token updated in Firestore for uid=$uid") }
            .addOnFailureListener { e -> Log.w(TAG, "Failed to update FCM token: ${e.message}") }
    }
}
