package com.example.utils

import android.util.Log
import androidx.annotation.Keep
import com.example.BuildConfig
import com.example.R
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Immutable snapshot of dynamic UI strings and feature flags managed via Firebase Remote Config.
 */
@Keep
data class RemoteConfigState(
    // Feature Flags
    val isPoochhoQuickCardEnabled: Boolean = true,
    val isDreamFeedEnabled: Boolean = true,
    val isRemedyStoreEnabled: Boolean = true,
    val isBannersCarouselEnabled: Boolean = true,
    val isMaintenanceModeEnabled: Boolean = false,
    val minVersionCodeSeeker: Int = 0,

    // Dynamic UI Strings
    val homeSearchHint: String = "Search sadhaks or topics...",
    val poochhoCardBadge: String = "Quick Spiritual Guidance",
    val poochhoCardTitle: String = "Have a question on your mind?",
    val poochhoCardSubtitle: String = "Describe your concern and receive personalized Vedic guidance",
    val poochhoCardInputHint: String = "Ask your question here...",
    val sadhakScreenTitle: String = "Verified Vedic Sadhaks",
    val sadhakScreenSubtitle: String = "1-on-1 Vedic consultation & spiritual guidance",
    val remedyScreenTitle: String = "Remedy & Vedic Wisdom",
    val remedyScreenSubtitle: String = "Sacred daily practices, Sadhak guidance & energized items",
    val announcementBannerText: String = "",
    val maintenanceMessage: String = "We are upgrading our systems. Please check back shortly."
)

/**
 * Centralized Firebase Remote Config manager that enables dynamic updates to UI strings
 * and feature flags without requiring a Google Play Store update.
 */
@Keep
object RemoteConfigManager {
    private const val TAG = "RemoteConfigManager"

    // Parameter Keys — Feature Flags
    const val KEY_FEATURE_POOCHHO_QUICK_CARD = "feature_poochho_quick_card_enabled"
    const val KEY_FEATURE_DREAM_FEED = "feature_dream_feed_enabled"
    const val KEY_FEATURE_REMEDY_STORE = "feature_remedy_store_enabled"
    const val KEY_FEATURE_BANNERS_CAROUSEL = "feature_banners_carousel_enabled"
    const val KEY_FEATURE_MAINTENANCE_MODE = "feature_maintenance_mode"
    const val KEY_MIN_VERSION_CODE_SEEKER = "min_version_code_seeker"

    // Parameter Keys — Dynamic UI Strings
    const val KEY_UI_HOME_SEARCH_HINT = "ui_home_search_hint"
    const val KEY_UI_POOCHHO_CARD_BADGE = "ui_poochho_card_badge"
    const val KEY_UI_POOCHHO_CARD_TITLE = "ui_poochho_card_title"
    const val KEY_UI_POOCHHO_CARD_SUBTITLE = "ui_poochho_card_subtitle"
    const val KEY_UI_POOCHHO_CARD_INPUT_HINT = "ui_poochho_card_input_hint"
    const val KEY_UI_SADHAK_SCREEN_TITLE = "ui_sadhak_screen_title"
    const val KEY_UI_SADHAK_SCREEN_SUBTITLE = "ui_sadhak_screen_subtitle"
    const val KEY_UI_REMEDY_SCREEN_TITLE = "ui_remedy_screen_title"
    const val KEY_UI_REMEDY_SCREEN_SUBTITLE = "ui_remedy_screen_subtitle"
    const val KEY_UI_ANNOUNCEMENT_BANNER_TEXT = "ui_announcement_banner_text"
    const val KEY_UI_MAINTENANCE_MESSAGE = "ui_maintenance_message"

    private val isInitialized = AtomicBoolean(false)

    private val _configState = MutableStateFlow(RemoteConfigState())
    val configState: StateFlow<RemoteConfigState> = _configState.asStateFlow()

    /**
     * Configures Firebase Remote Config with XML defaults, performs an initial fetch & activate,
     * and attaches a real-time ConfigUpdateListener for instant live updates.
     */
    fun initAndFetch() {
        try {
            val remoteConfig = FirebaseRemoteConfig.getInstance()

            if (isInitialized.compareAndSet(false, true)) {
                val configSettings = FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(if (BuildConfig.DEBUG) 60L else 3600L)
                    .setFetchTimeoutInSeconds(15L)
                    .build()

                remoteConfig.setConfigSettingsAsync(configSettings)
                remoteConfig.setDefaultsAsync(R.xml.remote_config_defaults)
                    .addOnCompleteListener {
                        refreshStateFromRemoteConfig(remoteConfig)
                    }

                // Listen for real-time Remote Config pushes from the Firebase Console
                runCatching {
                    remoteConfig.addOnConfigUpdateListener(object : ConfigUpdateListener {
                        override fun onUpdate(configUpdate: ConfigUpdate) {
                            Log.d(TAG, "Remote Config real-time update keys: ${configUpdate.updatedKeys}")
                            remoteConfig.activate().addOnCompleteListener {
                                refreshStateFromRemoteConfig(remoteConfig)
                            }
                        }

                        override fun onError(error: FirebaseRemoteConfigException) {
                            Log.w(TAG, "Remote Config real-time listener error: ${error.message}")
                        }
                    })
                }
            }

            remoteConfig.fetchAndActivate()
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Log.d(TAG, "Remote Config fetchAndActivate succeeded (updated=${task.result})")
                    } else {
                        Log.w(TAG, "Remote Config fetchAndActivate used cached/default values")
                    }
                    refreshStateFromRemoteConfig(remoteConfig)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firebase Remote Config", e)
        }
    }

    private fun refreshStateFromRemoteConfig(remoteConfig: FirebaseRemoteConfig) {
        try {
            val defaults = RemoteConfigState()
            _configState.value = RemoteConfigState(
                isPoochhoQuickCardEnabled = remoteConfig.getBoolean(KEY_FEATURE_POOCHHO_QUICK_CARD),
                isDreamFeedEnabled = remoteConfig.getBoolean(KEY_FEATURE_DREAM_FEED),
                isRemedyStoreEnabled = remoteConfig.getBoolean(KEY_FEATURE_REMEDY_STORE),
                isBannersCarouselEnabled = remoteConfig.getBoolean(KEY_FEATURE_BANNERS_CAROUSEL),
                isMaintenanceModeEnabled = remoteConfig.getBoolean(KEY_FEATURE_MAINTENANCE_MODE),
                minVersionCodeSeeker = remoteConfig.getLong(KEY_MIN_VERSION_CODE_SEEKER).toInt(),

                homeSearchHint = remoteConfig.getString(KEY_UI_HOME_SEARCH_HINT)
                    .ifBlank { defaults.homeSearchHint },
                poochhoCardBadge = remoteConfig.getString(KEY_UI_POOCHHO_CARD_BADGE)
                    .ifBlank { defaults.poochhoCardBadge },
                poochhoCardTitle = remoteConfig.getString(KEY_UI_POOCHHO_CARD_TITLE)
                    .ifBlank { defaults.poochhoCardTitle },
                poochhoCardSubtitle = remoteConfig.getString(KEY_UI_POOCHHO_CARD_SUBTITLE)
                    .ifBlank { defaults.poochhoCardSubtitle },
                poochhoCardInputHint = remoteConfig.getString(KEY_UI_POOCHHO_CARD_INPUT_HINT)
                    .ifBlank { defaults.poochhoCardInputHint },
                sadhakScreenTitle = remoteConfig.getString(KEY_UI_SADHAK_SCREEN_TITLE)
                    .ifBlank { defaults.sadhakScreenTitle },
                sadhakScreenSubtitle = remoteConfig.getString(KEY_UI_SADHAK_SCREEN_SUBTITLE)
                    .ifBlank { defaults.sadhakScreenSubtitle },
                remedyScreenTitle = remoteConfig.getString(KEY_UI_REMEDY_SCREEN_TITLE)
                    .ifBlank { defaults.remedyScreenTitle },
                remedyScreenSubtitle = remoteConfig.getString(KEY_UI_REMEDY_SCREEN_SUBTITLE)
                    .ifBlank { defaults.remedyScreenSubtitle },
                announcementBannerText = remoteConfig.getString(KEY_UI_ANNOUNCEMENT_BANNER_TEXT).trim(),
                maintenanceMessage = remoteConfig.getString(KEY_UI_MAINTENANCE_MESSAGE)
                    .ifBlank { defaults.maintenanceMessage }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Error reading Remote Config values: ${e.message}")
        }
    }

    fun getString(key: String, defaultValue: String = ""): String = runCatching {
        FirebaseRemoteConfig.getInstance().getString(key).ifBlank { defaultValue }
    }.getOrDefault(defaultValue)

    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean = runCatching {
        FirebaseRemoteConfig.getInstance().getBoolean(key)
    }.getOrDefault(defaultValue)

    fun getLong(key: String, defaultValue: Long = 0L): Long = runCatching {
        FirebaseRemoteConfig.getInstance().getLong(key)
    }.getOrDefault(defaultValue)
}
