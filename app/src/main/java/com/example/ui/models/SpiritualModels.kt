package com.example.ui.models

import androidx.compose.ui.graphics.Color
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
        fun fromCode(code: String): AppLanguage = when (code.lowercase()) {
            "hi", "hindi" -> HINDI
            "hgl", "hinglish" -> HINGLISH
            "sa", "sanskrit" -> SANSKRIT
            else -> ENGLISH
        }
    }
}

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
    val isOnline: Boolean = true,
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
    val badgeHi: String = "Sadhak"
)

val AVATAR_PACKAGES = listOf(
    AvatarPackage(
        id = "avatars",
        titleHi = "Divine Sadhak Avatars (15)",
        titleEn = "Spiritual Avatars (15)",
        description = "Divine avatars for Vedic practice and spiritual identity"
    )
)

val ALL_AVATAR_OPTIONS = listOf(
    AvatarOption("avatar_01", "avatars", "Divine Sadhak 1", "Devotee 1", com.example.R.drawable.avatar_01, "", Color.Transparent, "Sacred spiritual form", "Sadhak"),
    AvatarOption("avatar_02", "avatars", "Divine Sadhak 2", "Devotee 2", com.example.R.drawable.avatar_02, "", Color.Transparent, "Ascetic and meditative form", "Sadhak"),
    AvatarOption("avatar_03", "avatars", "Divine Sadhak 3", "Devotee 3", com.example.R.drawable.avatar_03, "", Color.Transparent, "Vedic scholar form", "Sadhak"),
    AvatarOption("avatar_04", "avatars", "Divine Sadhak 4", "Devotee 4", com.example.R.drawable.avatar_04, "", Color.Transparent, "Devotion and practice form", "Sadhak"),
    AvatarOption("avatar_05", "avatars", "Divine Sadhak 5", "Devotee 5", com.example.R.drawable.avatar_05, "", Color.Transparent, "Calm mind and self-realization", "Sadhak"),
    AvatarOption("avatar_06", "avatars", "Divine Sadhak 6", "Devotee 6", com.example.R.drawable.avatar_06, "", Color.Transparent, "Pure Vedic Sadhak", "Sadhak"),
    AvatarOption("avatar_07", "avatars", "Divine Sadhak 7", "Devotee 7", com.example.R.drawable.avatar_07, "", Color.Transparent, "Radiant practice form", "Sadhak"),
    AvatarOption("avatar_08", "avatars", "Divine Sadhak 8", "Devotee 8", com.example.R.drawable.avatar_08, "", Color.Transparent, "Spiritual traveler", "Sadhak"),
    AvatarOption("avatar_09", "avatars", "Divine Sadhak 9", "Devotee 9", com.example.R.drawable.avatar_09, "", Color.Transparent, "Sanatani Sadhak", "Sadhak"),
    AvatarOption("avatar_10", "avatars", "Divine Sadhak 10", "Devotee 10", com.example.R.drawable.avatar_10, "", Color.Transparent, "Practice and renunciation form", "Sadhak"),
    AvatarOption("avatar_11", "avatars", "Divine Sadhak 11", "Devotee 11", com.example.R.drawable.avatar_11, "", Color.Transparent, "Devotional Sadhak", "Sadhak"),
    AvatarOption("avatar_12", "avatars", "Divine Sadhak 12", "Devotee 12", com.example.R.drawable.avatar_12, "", Color.Transparent, "Focused mind Sadhak", "Sadhak"),
    AvatarOption("avatar_13", "avatars", "Divine Sadhak 13", "Devotee 13", com.example.R.drawable.avatar_13, "", Color.Transparent, "Knowledge seeker Sadhak", "Sadhak"),
    AvatarOption("avatar_14", "avatars", "Divine Sadhak 14", "Devotee 14", com.example.R.drawable.avatar_14, "", Color.Transparent, "Path of truth and righteousness", "Sadhak"),
    AvatarOption("avatar_15", "avatars", "Divine Sadhak 15", "Devotee 15", com.example.R.drawable.avatar_15, "", Color.Transparent, "Supreme sacred form", "Sadhak")
)

fun getAvatarById(id: String): AvatarOption {
    return ALL_AVATAR_OPTIONS.find { it.id == id }
        ?: ALL_AVATAR_OPTIONS.first()
}

fun getAvatarDrawableRes(id: String): Int {
    return getAvatarById(id).drawableRes
}

data class DreamJournalEntry(
    val id: String,
    val title: String,
    val datePhase: String,
    val description: String,
    val tag: String,
    val tags: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val tagColor: Color = Color(0xFF67784F),
    val tagBg: Color = Color(0xFFE6ECD9),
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

data class RemedyProductItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val price: Int,
    val originalPrice: Int,
    val category: String, // "desk", "wellness", "drink"
    val iconEmoji: String = "🪔",
    val themeGradientStart: Color = Color(0xFFF3E3C3),
    val themeGradientEnd: Color = Color(0xFFDCBD85)
)

data class WalletTransaction(
    val id: String,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val isCredit: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "success" // "success" or "failed"
)
