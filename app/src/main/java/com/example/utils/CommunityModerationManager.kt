package com.example.utils

import android.content.Context
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

object CommunityModerationManager {

    private fun isHindi(context: Context): Boolean =
        runCatching { UserSession(context.applicationContext).isHindi() }.getOrDefault(false)

    internal fun messageFor(key: String, isHindi: Boolean): String = when (key) {
        "login_report" -> if (isHindi) "सामग्री की रिपोर्ट करने के लिए कृपया लॉगिन करें।" else "Please log in to report content"
        "already_reported" -> if (isHindi) "आप इस सामग्री की पहले ही रिपोर्ट कर चुके हैं।" else "You have already reported this item"
        "report_submitted" -> if (isHindi) "रिपोर्ट के लिए धन्यवाद। हमारी मॉडरेशन टीम इसकी समीक्षा करेगी।" else "Thank you for reporting. Our moderation team will review this."
        "report_failed" -> if (isHindi) "अभी रिपोर्ट जमा नहीं हो सकी। कृपया पुनः प्रयास करें।" else "Could not submit report right now. Please try again."
        "login_block" -> if (isHindi) "उपयोगकर्ता को ब्लॉक करने के लिए कृपया लॉगिन करें।" else "Please log in to block a user"
        "user_blocked" -> if (isHindi) "उपयोगकर्ता ब्लॉक कर दिया गया है। अब उनकी सामग्री छिपी रहेगी।" else "User blocked. Content from this user is now hidden."
        "block_failed" -> if (isHindi) "अभी उपयोगकर्ता को ब्लॉक नहीं किया जा सका। कृपया पुनः प्रयास करें।" else "Could not block user right now. Please try again."
        "user_unblocked" -> if (isHindi) "उपयोगकर्ता को अनब्लॉक कर दिया गया है।" else "User unblocked."
        "unblock_failed" -> if (isHindi) "अभी उपयोगकर्ता को अनब्लॉक नहीं किया जा सका। कृपया पुनः प्रयास करें।" else "Could not unblock user right now. Please try again."
        else -> if (isHindi) "कृपया पुनः प्रयास करें।" else "Please try again."
    }

    private const val PREFS_NAME = "community_moderation_prefs"
    private const val KEY_REPORTED_ITEMS = "reported_items"

    val REPORT_REASONS = listOf("Spam", "Abusive", "Self-harm", "Other")

    fun isItemReported(context: Context, targetId: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val reported = prefs.getStringSet(KEY_REPORTED_ITEMS, emptySet()) ?: emptySet()
        return reported.contains(targetId)
    }

    private fun markItemReported(context: Context, targetId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_REPORTED_ITEMS, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(targetId)
        prefs.edit().putStringSet(KEY_REPORTED_ITEMS, current).apply()
    }

    fun reportContent(
        context: Context,
        targetType: String,
        targetId: String,
        ownerId: String,
        reason: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
        val hindi = isHindi(context)
        if (currentUid.isNullOrBlank()) {
            Toast.makeText(context, messageFor("login_report", hindi), Toast.LENGTH_SHORT).show()
            onComplete(false)
            return
        }

        if (isItemReported(context, targetId)) {
            Toast.makeText(context, messageFor("already_reported", hindi), Toast.LENGTH_SHORT).show()
            onComplete(false)
            return
        }

        val report = hashMapOf(
            "reporterId" to currentUid,
            "targetType" to targetType,
            "targetId" to targetId,
            "ownerId" to ownerId,
            "reason" to reason.take(200),
            "createdAt" to FieldValue.serverTimestamp()
        )

        com.example.utils.FirestoreProvider.get().collection("content_reports")
            .add(report)
            .addOnSuccessListener {
                markItemReported(context, targetId)
                Toast.makeText(context, messageFor("report_submitted", hindi), Toast.LENGTH_LONG).show()
                onComplete(true)
            }
            .addOnFailureListener { e ->
                android.util.Log.w("CommunityModeration", "Could not submit content report", e)
                Toast.makeText(context, messageFor("report_failed", hindi), Toast.LENGTH_SHORT).show()
                onComplete(false)
            }
    }

    fun blockUser(
        context: Context,
        blockedId: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
        val hindi = isHindi(context)
        if (currentUid.isNullOrBlank()) {
            Toast.makeText(context, messageFor("login_block", hindi), Toast.LENGTH_SHORT).show()
            onComplete(false)
            return
        }
        if (blockedId.isBlank() || blockedId == currentUid) {
            onComplete(false)
            return
        }

        val data = hashMapOf(
            "blockedId" to blockedId,
            "createdAt" to FieldValue.serverTimestamp()
        )

        com.example.utils.FirestoreProvider.get().collection("users")
            .document(currentUid)
            .collection("blocked")
            .document(blockedId)
            .set(data)
            .addOnSuccessListener {
                Toast.makeText(context, messageFor("user_blocked", hindi), Toast.LENGTH_SHORT).show()
                onComplete(true)
            }
            .addOnFailureListener { e ->
                android.util.Log.w("CommunityModeration", "Could not block user", e)
                Toast.makeText(context, messageFor("block_failed", hindi), Toast.LENGTH_SHORT).show()
                onComplete(false)
            }
    }

    fun unblockUser(
        context: Context,
        blockedId: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
        val hindi = isHindi(context)
        if (currentUid.isNullOrBlank()) {
            Toast.makeText(context, messageFor("login_block", hindi), Toast.LENGTH_SHORT).show()
            onComplete(false)
            return
        }
        if (blockedId.isBlank()) {
            onComplete(false)
            return
        }

        com.example.utils.FirestoreProvider.get().collection("users")
            .document(currentUid)
            .collection("blocked")
            .document(blockedId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(context, messageFor("user_unblocked", hindi), Toast.LENGTH_SHORT).show()
                onComplete(true)
            }
            .addOnFailureListener { e ->
                android.util.Log.w("CommunityModeration", "Could not unblock user", e)
                Toast.makeText(context, messageFor("unblock_failed", hindi), Toast.LENGTH_SHORT).show()
                onComplete(false)
            }
    }

    fun observeBlockedUsers(currentUid: String): Flow<Set<String>> = callbackFlow {
        if (currentUid.isBlank()) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }

        val listener = com.example.utils.FirestoreProvider.get().collection("users")
            .document(currentUid)
            .collection("blocked")
            .limit(200)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptySet())
                    return@addSnapshotListener
                }
                val set = snapshot?.documents?.mapNotNull { it.getString("blockedId") ?: it.id }?.toSet() ?: emptySet()
                trySend(set)
            }

        awaitClose { listener.remove() }
    }
}
