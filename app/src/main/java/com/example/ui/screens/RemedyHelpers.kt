package com.example.ui.screens

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.utils.FirestoreProvider
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import java.util.Locale

data class SadhakRemedyItem(
    val id: String = "",
    val providerId: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val remedyTitle: String = "",
    val category: String = "",
    val instruction: String = "",
    val duration: String = "",
    val status: String = "Active",
    val timestamp: Timestamp? = null,
    val timestampMillis: Long = timestamp?.toDate()?.time ?: 0L
)

data class RemedyFeedState(
    val items: List<SadhakRemedyItem> = emptyList(),
    val isLoading: Boolean = false,
    val loadError: Boolean = false
)

internal fun sortRemediesByNewest(items: List<SadhakRemedyItem>): List<SadhakRemedyItem> =
    items.sortedByDescending { it.timestampMillis }

internal fun countActiveRemedies(items: List<SadhakRemedyItem>): Int =
    items.count { it.status.trim().equals("Active", ignoreCase = true) }

internal fun countCompletedRemedies(items: List<SadhakRemedyItem>): Int =
    items.count { it.status.trim().equals("Completed", ignoreCase = true) }

internal fun filterRemedies(items: List<SadhakRemedyItem>, filterKey: String): List<SadhakRemedyItem> =
    when (filterKey.trim().lowercase(Locale.ROOT)) {
        "active" -> items.filter { it.status.trim().equals("Active", ignoreCase = true) }
        "completed" -> items.filter { it.status.trim().equals("Completed", ignoreCase = true) }
        else -> items
    }

/**
 * Single lifecycle-safe Firestore snapshot listener for the signed-in seeker's Sadhak remedies.
 * Skips querying for guests/unauthenticated users to match Firestore security rules.
 */
@Composable
internal fun rememberLiveSadhakRemedies(
    context: Context,
    userId: String?,
    retryKey: Int = 0
): RemedyFeedState {
    var state by remember(userId) {
        val canQuery = !userId.isNullOrBlank() && userId != "guest_explorer"
        mutableStateOf(RemedyFeedState(isLoading = canQuery))
    }

    DisposableEffect(context, userId, retryKey) {
        val authUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        val effectiveUid = authUser?.takeIf { !it.isAnonymous }?.uid
        if (effectiveUid.isNullOrBlank() || userId == "guest_explorer") {
            state = RemedyFeedState(items = emptyList(), isLoading = false, loadError = false)
            return@DisposableEffect onDispose {}
        }

        state = state.copy(isLoading = state.items.isEmpty(), loadError = false)
        val listener = runCatching {
            val db = FirestoreProvider.get(context)
            db.collection("remedies")
                .whereEqualTo("userId", effectiveUid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        state = state.copy(isLoading = false, loadError = true)
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val parsed = snapshot.documents.map { doc ->
                            val ts = doc.getTimestamp("timestamp")
                            SadhakRemedyItem(
                                id = doc.getString("id")?.takeIf { it.isNotBlank() } ?: doc.id,
                                providerId = doc.getString("providerId").orEmpty(),
                                userId = doc.getString("userId").orEmpty(),
                                sessionId = doc.getString("sessionId").orEmpty(),
                                remedyTitle = doc.getString("remedyTitle").orEmpty(),
                                category = doc.getString("category").orEmpty(),
                                instruction = doc.getString("instruction").orEmpty(),
                                duration = doc.getString("duration").orEmpty(),
                                status = doc.getString("status")?.takeIf { it.isNotBlank() } ?: "Active",
                                timestamp = ts,
                                timestampMillis = ts?.toDate()?.time ?: 0L
                            )
                        }
                        state = RemedyFeedState(
                            items = sortRemediesByNewest(parsed),
                            isLoading = false,
                            loadError = false
                        )
                    }
                }
        }.onFailure {
            state = state.copy(isLoading = false, loadError = true)
        }.getOrNull()

        onDispose {
            listener?.remove()
        }
    }

    return state
}

/**
 * Client-side daily progress check-in store persisted in SharedPreferences.
 * Keeps Firestore rules and Cloud Functions untouched while letting seekers track daily practice.
 */
internal object RemedyCheckInStore {
    private const val PREFS_NAME = "devbhasha_remedy_checkins"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun storageKey(userId: String, remedyId: String): String {
        val safeUser = userId.trim().ifBlank { "guest" }
        return "checkin_${safeUser}_${remedyId.trim()}"
    }

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(java.util.Date(nowMillis))
    }

    private fun dayKeyOffset(daysAgo: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(java.util.Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return todayKey(cal.timeInMillis)
    }

    fun getDates(context: Context, userId: String, remedyId: String): Set<String> {
        return prefs(context).getStringSet(storageKey(userId, remedyId), emptySet())?.toSet() ?: emptySet()
    }

    fun isDoneToday(context: Context, userId: String, remedyId: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return todayKey(nowMillis) in getDates(context, userId, remedyId)
    }

    fun toggleToday(
        context: Context,
        userId: String,
        remedyId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val today = todayKey(nowMillis)
        val current = getDates(context, userId, remedyId).toMutableSet()
        val nowDone = if (today in current) {
            current.remove(today)
            false
        } else {
            current.add(today)
            true
        }
        // Keep last 90 days max to stay compact
        val trimmed = current.sortedDescending().take(90).toSet()
        prefs(context).edit().putStringSet(storageKey(userId, remedyId), trimmed).apply()
        return nowDone
    }

    fun currentStreak(
        context: Context,
        userId: String,
        remedyId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val dates = getDates(context, userId, remedyId)
        if (dates.isEmpty()) return 0
        var streak = 0
        val startOffset = if (todayKey(nowMillis) in dates) 0 else 1
        while (dayKeyOffset(startOffset + streak, nowMillis) in dates) {
            streak++
        }
        return streak
    }
}
