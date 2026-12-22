package com.example.ui.models

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AvatarBgSoftSaffron
import com.example.ui.theme.AvatarBgSoftSage
import com.example.ui.theme.AvatarBgWarmIvory
import com.example.ui.theme.AvatarBgWarmSand
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SaffronSoft
import com.example.ui.theme.SandalwoodContainer
import com.example.ui.theme.SandalwoodSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppLanguage {
    HINDI, ENGLISH, HINGLISH, SANSKRIT;

    val code: String
        get() = when (this) {
            HINDI -> "hi"
            ENGLISH -> "en"
            HINGLISH -> "hgl"
            SANSKRIT -> "sa"
        }

    companion object {
        fun fromCode(code: String): AppLanguage = when (code.lowercase(Locale.ROOT)) {
            "hi", "hindi" -> HINDI
            "hgl", "hinglish" -> HINGLISH
            "sa", "sanskrit" -> SANSKRIT
            else -> ENGLISH
        }
    }
}

@Keep
data class SadhakItem(
    val id: String = "",
    val nameHi: String = "",
    val nameEn: String = "",
    val titleHi: String = "",
    val titleEn: String = "",
    val experienceHi: String = "10+ वर्ष",
    val experienceEn: String = "10+ yrs",
    val rating: String = "4.9",
    val initialHi: String = "सा",
    val initialEn: String = "S",
    val isVerified: Boolean = true,
    val isOnline: Boolean = false,
    val consultationFee: String = "",
    val bio: String = "वैदिक परंपरा के अनुसार सटीक मार्गदर्शन और अचूक उपाय प्रदान करते हैं।",
    val phone: String = "",
    val chatPricePerMin: Int = 0,
    val callPricePerMin: Int = 0,
    val sessionPrice30Min: Int = 0,
    val photoUrl: String = ""
) {
    fun getAvatarRes(): Int {
        val hash = if (id.isNotBlank()) Math.abs(id.hashCode()) else Math.abs(nameHi.hashCode())
        val index = (hash % 15) + 1
        val avatarId = String.format(Locale.US, "avatar_%02d", index)
        return getAvatarDrawableRes(avatarId)
    }
}

typealias Sadhak = SadhakItem

@Keep
data class Seeker(
    val id: String = "",
    val name: String = "",
    val rating: Double = 0.0,
    val status: String = "",
    val isVerified: Boolean = false,
    val isOnline: Boolean = false
)

fun Seeker.toSadhakItem(): SadhakItem {
    val displayName = if (name.isNotBlank()) name else "Vedic Sadhak"
    val displayRating = if (rating > 0.0) String.format(Locale.US, "%.1f", rating) else "5.0"
    val displayTitle = if (status.isNotBlank()) status else "Vedic Guidance"
    val checkOnline = isOnline ||
        status.equals("online", ignoreCase = true) ||
        status.contains("online", ignoreCase = true) ||
        status.contains("सक्रिय", ignoreCase = true) ||
        status.contains("उपलब्ध", ignoreCase = true)
    return SadhakItem(
        id = id,
        nameHi = displayName,
        nameEn = displayName,
        titleHi = displayTitle,
        titleEn = displayTitle,
        experienceHi = "Experienced",
        experienceEn = "Experienced",
        rating = displayRating,
        initialHi = displayName.firstOrNull()?.toString() ?: "सा",
        initialEn = displayName.firstOrNull()?.uppercase() ?: "S",
        isVerified = isVerified,
        isOnline = checkOnline,
        consultationFee = "",
        bio = if (status.isNotBlank()) status else "Guidance according to Vedic tradition."
    )
}

data class AvatarPackage(
    val id: String,
    val titleHi: String,
    val titleEn: String,
    val description: String
)

data class AvatarOption(
    val id: String,
    val packageId: String = "avatars",
    val nameHi: String,
    val nameEn: String,
    val drawableRes: Int,
    val symbol: String = "",
    val bgColor: Color = Color.Transparent,
    val descriptionHi: String = "",
    val badgeHi: String = "साधक",
    val badgeEn: String = "Seeker"
)

val AVATAR_PACKAGES = listOf(
    AvatarPackage(
        id = "avatars",
        titleHi = "आध्यात्मिक अवतार (15)",
        titleEn = "Spiritual Avatars (15)",
        description = "Sacred avatars for Vedic practice and spiritual identity"
    )
)

val ALL_AVATAR_OPTIONS = listOf(
    AvatarOption("avatar_01", "avatars", "वैदिक साधक", "Vedic Seeker", com.example.R.drawable.avatar_01, "", AvatarBgWarmIvory, "Sacred spiritual form", "साधक", "Seeker"),
    AvatarOption("avatar_02", "avatars", "ध्यान साधक", "Meditative Seeker", com.example.R.drawable.avatar_02, "", AvatarBgSoftSaffron, "Ascetic and meditative form", "साधक", "Seeker"),
    AvatarOption("avatar_03", "avatars", "ज्ञान साधक", "Vedic Scholar", com.example.R.drawable.avatar_03, "", AvatarBgWarmSand, "Vedic scholar form", "साधक", "Seeker"),
    AvatarOption("avatar_04", "avatars", "भक्ति साधक", "Devotional Seeker", com.example.R.drawable.avatar_04, "", AvatarBgSoftSage, "Devotion and practice form", "साधक", "Seeker"),
    AvatarOption("avatar_05", "avatars", "शांत चित्त", "Calm Mind", com.example.R.drawable.avatar_05, "", AvatarBgWarmIvory, "Calm mind and self-realization", "साधक", "Seeker"),
    AvatarOption("avatar_06", "avatars", "सात्विक साधक", "Pure Seeker", com.example.R.drawable.avatar_06, "", AvatarBgSoftSaffron, "Pure Vedic seeker", "साधक", "Seeker"),
    AvatarOption("avatar_07", "avatars", "तेजस्वी साधक", "Radiant Seeker", com.example.R.drawable.avatar_07, "", AvatarBgWarmSand, "Radiant practice form", "साधक", "Seeker"),
    AvatarOption("avatar_08", "avatars", "आध्यात्मिक यात्री", "Spiritual Traveler", com.example.R.drawable.avatar_08, "", AvatarBgSoftSage, "Spiritual traveler", "साधक", "Seeker"),
    AvatarOption("avatar_09", "avatars", "सनातनी साधक", "Sanatani Seeker", com.example.R.drawable.avatar_09, "", AvatarBgWarmIvory, "Sanatani seeker", "साधक", "Seeker"),
    AvatarOption("avatar_10", "avatars", "तपस्वी साधक", "Practice Seeker", com.example.R.drawable.avatar_10, "", AvatarBgSoftSaffron, "Practice and renunciation form", "साधक", "Seeker"),
    AvatarOption("avatar_11", "avatars", "श्रद्धा साधक", "Faith Seeker", com.example.R.drawable.avatar_11, "", AvatarBgWarmSand, "Devotional seeker", "साधक", "Seeker"),
    AvatarOption("avatar_12", "avatars", "एकाग्र साधक", "Focused Seeker", com.example.R.drawable.avatar_12, "", AvatarBgSoftSage, "Focused mind seeker", "साधक", "Seeker"),
    AvatarOption("avatar_13", "avatars", "विद्या साधक", "Knowledge Seeker", com.example.R.drawable.avatar_13, "", AvatarBgWarmIvory, "Knowledge seeker", "साधक", "Seeker"),
    AvatarOption("avatar_14", "avatars", "सत्य पथिक", "Truth Seeker", com.example.R.drawable.avatar_14, "", AvatarBgSoftSaffron, "Path of truth and righteousness", "साधक", "Seeker"),
    AvatarOption("avatar_15", "avatars", "पावन साधक", "Sacred Seeker", com.example.R.drawable.avatar_15, "", AvatarBgWarmSand, "Supreme sacred form", "साधक", "Seeker")
)

fun getAvatarById(id: String): AvatarOption {
    return ALL_AVATAR_OPTIONS.find { it.id == id }
        ?: ALL_AVATAR_OPTIONS.first()
}

fun getAvatarDrawableRes(id: String): Int {
    return getAvatarById(id).drawableRes
}

@Keep
data class DreamJournalEntry(
    val id: String,
    val title: String,
    val datePhase: String,
    val description: String,
    val tag: String,
    val tags: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val tagColor: Color = SandalwoodSecondary,
    val tagBg: Color = SandalwoodContainer,
    val meaning: String? = null,
    val answeredBy: String? = null
) {
    fun getAllTags(): List<String> {
        val list = mutableListOf<String>()
        if (tags.isNotEmpty()) {
            list.addAll(tags)
        }
        if (tag.isNotBlank() && !list.contains(tag)) {
            list.add(0, tag)
        }
        return list.distinct()
    }

    fun getFormattedDateTime(): String {
        return if (timestamp > 0L) {
            val date = Date(timestamp)
            SimpleDateFormat("d MMM yyyy · hh:mm a", Locale.getDefault()).format(date)
        } else {
            datePhase.ifBlank { "Today" }
        }
    }

    fun getFormattedDateOnly(): String {
        return if (timestamp > 0L) {
            val date = Date(timestamp)
            SimpleDateFormat("d MMM yyyy (EEEE)", Locale.getDefault()).format(date)
        } else {
            datePhase.ifBlank { "Today" }
        }
    }

    fun getFormattedTimeOnly(): String {
        return if (timestamp > 0L) {
            val date = Date(timestamp)
            SimpleDateFormat("hh:mm a", Locale.getDefault()).format(date)
        } else {
            ""
        }
    }
}

@Keep
data class RemedyProductItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val price: Int,
    val originalPrice: Int,
    val category: String, // "desk", "wellness", "drink"
    val iconEmoji: String = "",
    val themeGradientStart: Color = SaffronContainer,
    val themeGradientEnd: Color = SaffronSoft
)

@Keep
data class WalletTransaction(
    val id: String,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val isCredit: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "success", // "success" or "failed"
    val purpose: String = ""
)
