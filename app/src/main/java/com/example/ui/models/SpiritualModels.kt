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
    val experienceHi: String = "",
    val experienceEn: String = "",
    val rating: String = "",
    val initialHi: String = "सा",
    val initialEn: String = "S",
    val isVerified: Boolean = false,
    val isOnline: Boolean = false,
    val consultationFee: String = "",
    val bio: String = "",
    val phone: String = "",
    val chatPricePerMin: Int = 0,
    val callPricePerMin: Int = 0,
    val sessionPrice30Min: Int = 0,
    val photoUrl: String = "",
    val languages: List<String> = emptyList()
) {
    fun getAvatarRes(): Int {
        val hash = if (id.isNotBlank()) id.hashCode() else nameHi.hashCode()
        val index = (hash and 0x7fffffff) % ALL_AVATAR_OPTIONS.size
        return ALL_AVATAR_OPTIONS[index].drawableRes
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
    val displayRating = if (rating > 0.0) String.format(Locale.US, "%.1f", rating) else ""
    val displayTitle = status.trim()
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
        experienceHi = "",
        experienceEn = "",
        rating = displayRating,
        initialHi = displayName.firstOrNull()?.toString() ?: "सा",
        initialEn = displayName.firstOrNull()?.uppercase() ?: "S",
        isVerified = isVerified,
        isOnline = checkOnline,
        consultationFee = "",
        bio = status.trim()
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
        titleHi = "आध्यात्मिक अवतार (7)",
        titleEn = "Spiritual Avatars (7)",
        description = "Sacred avatars for Vedic practice and spiritual identity"
    )
)

val ALL_AVATAR_OPTIONS = listOf(
    AvatarOption("avatar_01", "avatars", "वैदिक साधक", "Vedic Seeker", com.example.R.drawable.avatar_01, "", AvatarBgWarmIvory, "Sacred spiritual form", "साधक", "Seeker"),
    AvatarOption("avatar_02", "avatars", "ध्यान साधक", "Meditative Seeker", com.example.R.drawable.avatar_02, "", AvatarBgSoftSaffron, "Ascetic and meditative form", "साधक", "Seeker"),
    AvatarOption("avatar_04", "avatars", "भक्ति साधक", "Devotional Seeker", com.example.R.drawable.avatar_04, "", AvatarBgSoftSaffron, "Devotion and practice form", "साधक", "Seeker"),
    AvatarOption("avatar_08", "avatars", "आध्यात्मिक यात्री", "Spiritual Traveler", com.example.R.drawable.avatar_08, "", AvatarBgWarmSand, "Spiritual traveler", "साधक", "Seeker"),
    AvatarOption("avatar_09", "avatars", "सनातनी साधक", "Sanatani Seeker", com.example.R.drawable.avatar_09, "", AvatarBgSoftSage, "Sanatani seeker", "साधक", "Seeker"),
    AvatarOption("avatar_12", "avatars", "एकाग्र साधक", "Focused Seeker", com.example.R.drawable.avatar_12, "", AvatarBgSoftSaffron, "Focused mind seeker", "साधक", "Seeker"),
    AvatarOption("avatar_15", "avatars", "पावन साधक", "Sacred Seeker", com.example.R.drawable.avatar_15, "", AvatarBgWarmIvory, "Supreme sacred form", "साधक", "Seeker")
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
