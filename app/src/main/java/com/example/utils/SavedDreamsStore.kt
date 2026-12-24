package com.example.utils

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Client-only store for bookmarked community dream IDs, scoped per user ID.
 * Persists locally in SharedPreferences using the existing preference name and key
 * so Firestore schemas and rules remain untouched and prior bookmarks are preserved.
 */
object SavedDreamsStore {
    private const val PREFS_NAME = "devbhasha_saved_dreams_prefs"

    private fun keyFor(userId: String): String = "saved_dreams_${userId.ifBlank { "guest" }}"

    private val _savedIdsByUser = mutableMapOf<String, MutableStateFlow<Set<String>>>()

    private fun flowFor(context: Context, userId: String): MutableStateFlow<Set<String>> {
        val key = keyFor(userId)
        return synchronized(this) {
            _savedIdsByUser.getOrPut(key) {
                val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                MutableStateFlow(prefs.getStringSet(key, emptySet())?.toSet().orEmpty())
            }
        }
    }

    fun observe(context: Context, userId: String): StateFlow<Set<String>> =
        flowFor(context, userId).asStateFlow()

    fun getSavedIds(context: Context, userId: String): Set<String> =
        flowFor(context, userId).value

    fun toggle(context: Context, userId: String, dreamId: String): Boolean {
        if (dreamId.isBlank()) return false
        val key = keyFor(userId)
        val state = flowFor(context, userId)
        val current = state.value
        val updated = if (dreamId in current) current - dreamId else current + dreamId
        state.value = updated
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(key, updated)
            .apply()
        return dreamId in updated
    }
}
