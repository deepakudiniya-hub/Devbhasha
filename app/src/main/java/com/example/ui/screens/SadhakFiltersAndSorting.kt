package com.example.ui.screens

import android.content.Context
import androidx.annotation.StringRes
import com.example.R
import com.example.ui.models.SadhakItem
import com.example.utils.Pricing
import com.example.utils.localizedString
import java.util.Locale

internal enum class SadhakDirectoryFilter(
    val id: String,
    @param:StringRes val labelRes: Int
) {
    ALL("all", R.string.sadhak_filter_all),
    ONLINE("online", R.string.sadhak_filter_online),
    FAVORITES("favorites", R.string.sadhak_filter_favorites),
    DREAMS("dreams", R.string.sadhak_filter_dreams),
    REMEDIES("remedies", R.string.sadhak_filter_remedies),
    FAMILY("family", R.string.sadhak_filter_family)
}

internal enum class SadhakSortOrder(
    val id: String,
    val chipLabelEn: String,
    val chipLabelHi: String,
    val menuLabelEn: String,
    val menuLabelHi: String
) {
    ONLINE("online", "Online", "ऑनलाइन", "Online first", "ऑनलाइन पहले"),
    RATING("rating", "Rating", "रेटिंग", "Top rated", "शीर्ष रेटिंग"),
    PRICE("price", "Price", "शुल्क", "Lowest price", "कम शुल्क")
}

internal enum class SadhakLanguageFilter(
    val id: String,
    @param:StringRes val labelRes: Int
) {
    ALL("all", R.string.sadhak_lang_all),
    HINDI("hindi", R.string.sadhak_lang_hindi),
    ENGLISH("english", R.string.sadhak_lang_english),
    SANSKRIT("sanskrit", R.string.sadhak_lang_sanskrit)
}

internal enum class SadhakPriceFilter(
    val id: String,
    @param:StringRes val labelRes: Int
) {
    ALL("all", R.string.sadhak_price_all),
    UNDER_15("under_15", R.string.sadhak_price_under_15),
    UNDER_25("under_25", R.string.sadhak_price_under_25),
    PLUS_25("plus_25", R.string.sadhak_price_plus_25)
}

internal enum class SadhakRatingFilter(
    val id: String,
    @param:StringRes val labelRes: Int
) {
    ALL("all", R.string.sadhak_rating_all),
    FOUR_PLUS("4_plus", R.string.sadhak_rating_4_plus),
    FOUR_FIVE_PLUS("4_5_plus", R.string.sadhak_rating_4_5_plus)
}

internal fun parseSadhakRatingScore(rawRating: String): Double? =
    rawRating.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }

internal fun effectiveSadhakStartingPrice(sadhak: SadhakItem): Int {
    val chatRate = Pricing.displayChatRate(sadhak)
    val callRate = Pricing.displayCallRate(sadhak)
    return minOf(chatRate, callRate)
}

internal fun sortSadhaks(list: List<SadhakItem>, order: SadhakSortOrder): List<SadhakItem> =
    when (order) {
        SadhakSortOrder.ONLINE -> list.sortedWith(
            compareByDescending<SadhakItem> { it.isOnline }
                .thenByDescending { parseSadhakRatingScore(it.rating) ?: -1.0 }
                .thenBy { it.nameEn.ifBlank { it.nameHi }.lowercase(Locale.ROOT) }
        )
        SadhakSortOrder.RATING -> list.sortedWith(
            compareByDescending<SadhakItem> { parseSadhakRatingScore(it.rating) ?: -1.0 }
                .thenByDescending { it.isOnline }
                .thenBy { effectiveSadhakStartingPrice(it) }
                .thenBy { it.nameEn.ifBlank { it.nameHi }.lowercase(Locale.ROOT) }
        )
        SadhakSortOrder.PRICE -> list.sortedWith(
            compareBy<SadhakItem> { effectiveSadhakStartingPrice(it) }
                .thenByDescending { it.isOnline }
                .thenByDescending { parseSadhakRatingScore(it.rating) ?: -1.0 }
                .thenBy { it.nameEn.ifBlank { it.nameHi }.lowercase(Locale.ROOT) }
        )
    }

internal fun sadhakSupportsLanguage(sadhak: SadhakItem, language: SadhakLanguageFilter): Boolean {
    if (language == SadhakLanguageFilter.ALL) return true
    val combined = "${sadhak.titleEn} ${sadhak.titleHi} ${sadhak.bio}".lowercase(Locale.ROOT)
    return when (language) {
        SadhakLanguageFilter.ALL -> true
        SadhakLanguageFilter.HINDI ->
            sadhak.titleHi.isNotBlank() || sadhak.nameHi.isNotBlank() ||
                combined.contains("hindi") || combined.contains("हिंदी") || combined.contains("हिन्दी")
        SadhakLanguageFilter.ENGLISH ->
            sadhak.titleEn.isNotBlank() || sadhak.nameEn.isNotBlank() ||
                combined.contains("english") || combined.contains("अंग्रेजी") || combined.contains("अंग्रेज़ी")
        SadhakLanguageFilter.SANSKRIT ->
            combined.contains("sanskrit") || combined.contains("संस्कृत") ||
                combined.contains("vedic") || combined.contains("वैदिक") ||
                combined.contains("shastra") || combined.contains("शास्त्र")
    }
}

internal fun sadhakMatchesPriceFilter(sadhak: SadhakItem, priceFilter: SadhakPriceFilter): Boolean {
    val startPrice = effectiveSadhakStartingPrice(sadhak)
    return when (priceFilter) {
        SadhakPriceFilter.ALL -> true
        SadhakPriceFilter.UNDER_15 -> startPrice <= 15
        SadhakPriceFilter.UNDER_25 -> startPrice <= 25
        SadhakPriceFilter.PLUS_25 -> startPrice >= 25
    }
}

internal fun sadhakMatchesRatingFilter(sadhak: SadhakItem, ratingFilter: SadhakRatingFilter): Boolean {
    val rating = parseSadhakRatingScore(sadhak.rating) ?: 0.0
    return when (ratingFilter) {
        SadhakRatingFilter.ALL -> true
        SadhakRatingFilter.FOUR_PLUS -> rating >= 4.0
        SadhakRatingFilter.FOUR_FIVE_PLUS -> rating >= 4.5
    }
}

internal fun sadhakLanguageLabels(sadhak: SadhakItem, context: Context, isHindi: Boolean): List<String> {
    val out = mutableListOf<String>()
    if (sadhakSupportsLanguage(sadhak, SadhakLanguageFilter.HINDI)) {
        out += context.localizedString(R.string.sadhak_lang_hindi, isHindi)
    }
    if (sadhakSupportsLanguage(sadhak, SadhakLanguageFilter.ENGLISH)) {
        out += context.localizedString(R.string.sadhak_lang_english, isHindi)
    }
    if (sadhakSupportsLanguage(sadhak, SadhakLanguageFilter.SANSKRIT)) {
        out += context.localizedString(R.string.sadhak_lang_sanskrit, isHindi)
    }
    if (out.isEmpty()) {
        out += context.localizedString(R.string.sadhak_lang_hindi, isHindi)
    }
    return out
}

/**
 * Formats Latin Sadhak display names to clean Title Case (e.g. "ishika Bhuranda" -> "Ishika Bhuranda")
 * without mutating Devanagari script or existing uppercase characters.
 */
internal fun formatSadhakDisplayName(raw: String): String {
    val trimmed = raw.trim().replace(Regex("\\s+"), " ")
    if (trimmed.isEmpty()) return ""
    return trimmed.split(" ").joinToString(" ") { word ->
        if (word.isEmpty()) {
            word
        } else {
            val first = word[0]
            if (first.isLetter() && first.isLowerCase() && first.code < 128) {
                first.uppercaseChar() + word.substring(1)
            } else {
                word
            }
        }
    }
}

/**
 * Returns a clean specialty string, hiding blank or redundant generic labels like "Sadhak".
 */
internal fun resolveSadhakSpecialty(rawSpecialty: String): String {
    val trimmed = rawSpecialty.trim()
    if (trimmed.isBlank()) return ""
    val normalized = trimmed.lowercase(Locale.ROOT)
    return if (normalized == "sadhak" || normalized == "saadhak" || normalized == "साधक") {
        ""
    } else {
        trimmed
    }
}

internal fun filterSadhaksDirectory(
    sadhaks: List<SadhakItem>,
    searchQuery: String,
    selectedFilter: SadhakDirectoryFilter,
    favoriteIds: Set<String>,
    selectedLanguage: SadhakLanguageFilter = SadhakLanguageFilter.ALL,
    selectedPrice: SadhakPriceFilter = SadhakPriceFilter.ALL,
    selectedRating: SadhakRatingFilter = SadhakRatingFilter.ALL
): List<SadhakItem> {
    val q = searchQuery.trim().lowercase(Locale.ROOT)
    return sadhaks.filter { sadhak ->
        val matchesSearch = q.isBlank() ||
            sadhak.nameEn.lowercase(Locale.ROOT).contains(q) ||
            sadhak.nameHi.lowercase(Locale.ROOT).contains(q) ||
            sadhak.titleEn.lowercase(Locale.ROOT).contains(q) ||
            sadhak.titleHi.lowercase(Locale.ROOT).contains(q) ||
            sadhak.bio.lowercase(Locale.ROOT).contains(q) ||
            sadhak.languages.any { it.lowercase(Locale.ROOT).contains(q) }

        val combined = "${sadhak.titleEn} ${sadhak.titleHi} ${sadhak.bio}".lowercase(Locale.ROOT)
        val matchesCategory = when (selectedFilter) {
            SadhakDirectoryFilter.ALL -> true
            SadhakDirectoryFilter.ONLINE -> sadhak.isOnline
            SadhakDirectoryFilter.FAVORITES -> sadhak.id in favoriteIds
            SadhakDirectoryFilter.DREAMS ->
                combined.contains("dream") || combined.contains("swapna") || combined.contains("स्वप्न")
            SadhakDirectoryFilter.REMEDIES ->
                combined.contains("remed") || combined.contains("upay") || combined.contains("उपाय") || combined.contains("vedic")
            SadhakDirectoryFilter.FAMILY ->
                combined.contains("family") || combined.contains("parivar") || combined.contains("marriage") || combined.contains("परिवार")
        }
        matchesSearch &&
            matchesCategory &&
            sadhakSupportsLanguage(sadhak, selectedLanguage) &&
            sadhakMatchesPriceFilter(sadhak, selectedPrice) &&
            sadhakMatchesRatingFilter(sadhak, selectedRating)
    }
}

