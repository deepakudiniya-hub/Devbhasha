package com.example.utils

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Coordinates per-app locale across API 24-37 without requiring AppCompatActivity
 * or overriding Compose LocalContext (so Activity/FragmentActivity casts stay intact).
 * - On Android 13+ (API 33+), persists and applies via platform LocaleManager.
 * - On API 24-32, applies via attachBaseContext() + Activity.recreate() on user switch.
 */
object AppLocaleManager {
    private const val PREFS_NAME = "devbhasha_user_prefs"
    private const val KEY_LANGUAGE = "user_language"

    private val _currentLocaleFlow = MutableStateFlow("en")
    val currentLocaleFlow: StateFlow<String> = _currentLocaleFlow.asStateFlow()

    fun normalize(lang: String?): String =
        if (lang.equals("hi", ignoreCase = true) || lang.equals("hindi", ignoreCase = true)) "hi" else "en"

    fun readPersistedLanguage(context: Context): String {
        val raw = runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LANGUAGE, "en")
        }.getOrNull()
        return normalize(raw)
    }

    fun wrapBaseContext(base: Context): Context {
        val lang = readPersistedLanguage(base)
        _currentLocaleFlow.value = lang
        val locale = Locale.forLanguageTag(lang)
        Locale.setDefault(locale)
        val config = localizedConfiguration(base.resources.configuration, lang)
        return base.createConfigurationContext(config)
    }

    fun applyAppLocale(
        context: Context,
        lang: String,
        recreateIfChanged: Boolean = true
    ) {
        val normalized = normalize(lang)
        val previous = _currentLocaleFlow.value
        val currentConfigTag = context.resources.configuration.locales.get(0)?.language
        val changed = !currentConfigTag.equals(normalized, ignoreCase = true) || previous != normalized
        _currentLocaleFlow.value = normalized
        val locale = Locale.forLanguageTag(normalized)
        Locale.setDefault(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val lm = context.getSystemService(LocaleManager::class.java)
                val target = LocaleList.forLanguageTags(normalized)
                if (lm != null && lm.applicationLocales != target) {
                    lm.applicationLocales = target
                }
            }
        } else if (changed && recreateIfChanged) {
            (context as? Activity)?.recreate()
        }
    }

    fun localizedConfiguration(base: Configuration, lang: String): Configuration {
        val normalized = normalize(lang)
        val targetLocale = Locale.forLanguageTag(normalized)
        return Configuration(base).apply {
            setLocale(targetLocale)
            setLayoutDirection(targetLocale)
        }
    }
}
