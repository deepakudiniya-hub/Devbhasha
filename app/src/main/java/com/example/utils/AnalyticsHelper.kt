package com.example.utils

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Centralized, privacy-safe Firebase Analytics helper for Devbhasha.
 *
 * Tracks core engagement journeys including:
 * - Sadhak_View
 * - Dream_Recorded
 * - Remedy_Consultation_Started
 * - wallet_recharge_success
 * - session_start / session_end
 * - free_dream_chat_used
 * - scripture_exploration
 *
 * Strictly avoids logging PII (names, phone numbers, emails, or raw user text).
 */
object AnalyticsHelper {
    const val EVENT_SADHAK_VIEW = "Sadhak_View"
    const val EVENT_DREAM_RECORDED = "Dream_Recorded"
    const val EVENT_REMEDY_CONSULTATION_STARTED = "Remedy_Consultation_Started"

    @Volatile
    private var analytics: FirebaseAnalytics? = null

    fun init(context: Context) {
        if (analytics == null) {
            synchronized(this) {
                if (analytics == null) {
                    analytics = FirebaseAnalytics.getInstance(context.applicationContext)
                }
            }
        }
    }

    /**
     * Logs 'Sadhak_View' when a user views the Sadhak directory or inspects/interacts with a Sadhak profile.
     */
    fun logSadhakView(
        sadhakId: String = "",
        specialty: String = "",
        source: String = "sadhak_directory",
        isOnline: Boolean = true
    ) {
        val bundle = Bundle().apply {
            if (sadhakId.isNotBlank()) {
                putString("sadhak_id", sadhakId)
            }
            if (specialty.isNotBlank()) {
                putString("specialty", specialty.take(60))
            }
            putString("source", source)
            putString("online_status", if (isOnline) "online" else "offline")
        }
        analytics?.logEvent(EVENT_SADHAK_VIEW, bundle)
    }

    /**
     * Logs 'Dream_Recorded' when a user records a dream in the journal, posts to the Dream feed,
     * or submits a dream for Sadhak interpretation.
     */
    fun logDreamRecorded(
        source: String = "dream_feed",
        isAnonymous: Boolean = false,
        categoryTag: String = ""
    ) {
        val bundle = Bundle().apply {
            putString("source", source)
            putString("visibility", if (isAnonymous) "anonymous" else "named")
            if (categoryTag.isNotBlank()) {
                putString("category_tag", categoryTag.take(40))
            }
        }
        analytics?.logEvent(EVENT_DREAM_RECORDED, bundle)
    }

    /**
     * Logs 'Remedy_Consultation_Started' when a user initiates a remedy or spiritual consultation
     * (chat, call, 30-min session, or remedy guidance request).
     */
    fun logRemedyConsultationStarted(
        sadhakId: String = "",
        consultationType: String = "chat",
        topicOrCategory: String = ""
    ) {
        val bundle = Bundle().apply {
            if (sadhakId.isNotBlank()) {
                putString("sadhak_id", sadhakId)
            }
            putString("consultation_type", consultationType.lowercase())
            if (topicOrCategory.isNotBlank()) {
                putString("topic_category", topicOrCategory.take(50))
            }
        }
        analytics?.logEvent(EVENT_REMEDY_CONSULTATION_STARTED, bundle)
    }

    fun logWalletRechargeSuccess() {
        analytics?.logEvent("wallet_recharge_success", Bundle())
    }

    fun logSessionStart(type: String) {
        val bundle = Bundle().apply {
            putString("type", type.lowercase())
        }
        analytics?.logEvent("consultation_session_start", bundle)
    }

    fun logSessionEnd() {
        analytics?.logEvent("session_end", Bundle())
    }

    fun logFreeDreamChatUsed() {
        analytics?.logEvent("free_dream_chat_used", Bundle())
    }

    fun logScriptureExploration(featureName: String, topicOrId: String = "") {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.CONTENT_TYPE, "scripture_exploration")
            putString(FirebaseAnalytics.Param.ITEM_NAME, featureName)
            if (topicOrId.isNotBlank()) {
                putString(FirebaseAnalytics.Param.ITEM_ID, topicOrId)
            }
        }
        analytics?.logEvent(FirebaseAnalytics.Event.SELECT_CONTENT, bundle)
        analytics?.logEvent("scripture_exploration", Bundle().apply {
            putString("feature", featureName)
            if (topicOrId.isNotBlank()) {
                putString("topic_id", topicOrId)
            }
        })
    }
}
