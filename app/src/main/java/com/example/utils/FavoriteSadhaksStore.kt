package com.example.utils

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Client-only store for saved/favorite Sadhak IDs.
 * Persists locally in SharedPreferences so Firestore schemas and rules remain untouched.
 */
object FavoriteSadhaksStore {
    private const val PREFS_NAME = "devbhasha_favorite_sadhaks"
    private const val KEY_IDS = "favorite_sadhak_ids"

    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _favoriteIds.value = prefs.getStringSet(KEY_IDS, emptySet())?.toSet().orEmpty()
            loaded = true
        }
    }

    fun isFavorite(sadhakId: String): Boolean = sadhakId in _favoriteIds.value

    fun toggle(context: Context, sadhakId: String): Boolean {
        if (sadhakId.isBlank()) return false
        ensureLoaded(context)
        val current = _favoriteIds.value
        val updated = if (sadhakId in current) current - sadhakId else current + sadhakId
        _favoriteIds.value = updated
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_IDS, updated)
            .apply()
        return sadhakId in updated
    }

    fun clearOnLogout(context: Context) {
        synchronized(this) {
            _favoriteIds.value = emptySet()
            loaded = false
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_IDS)
                .apply()
        }
    }
}
