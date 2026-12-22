package com.example.utils

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "devbhasha_settings")

class ThemePreferencesManager(private val context: Context) {
    companion object {
        private const val TAG = "ThemePreferencesManager"
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode_enabled")

        @Volatile
        private var INSTANCE: ThemePreferencesManager? = null

        fun getInstance(context: Context): ThemePreferencesManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ThemePreferencesManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            Log.e(TAG, "Failed to read dark mode preference; falling back to default", exception)
            emit(emptyPreferences())
        }
        .map { preferences ->
            preferences[DARK_MODE_KEY] ?: false
        }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[DARK_MODE_KEY] = enabled
        }
    }

    suspend fun toggleDarkMode(): Boolean {
        var newMode = false
        context.dataStore.edit { preferences ->
            val current = preferences[DARK_MODE_KEY] ?: false
            newMode = !current
            preferences[DARK_MODE_KEY] = newMode
        }
        return newMode
    }
}
