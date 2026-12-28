package com.example.ui.models

import com.example.R
import com.example.utils.AppLocaleManager

enum class SwapnaSymbolCategory(val labelRes: Int) {
    NATURE(R.string.swapna_cat_nature),
    SACRED(R.string.swapna_cat_sacred),
    ANIMALS(R.string.swapna_cat_animals),
    EXPERIENCE(R.string.swapna_cat_experience),
    ANCESTORS(R.string.swapna_cat_ancestors),
    DAILY_LIFE(R.string.swapna_cat_daily_life)
}

data class DreamSymbol(
    val id: String,
    val category: SwapnaSymbolCategory,
    val titleEn: String,
    val titleHi: String,
    val titleHiLatn: String,
    val shortMeaningEn: String,
    val shortMeaningHi: String,
    val shortMeaningHiLatn: String,
    val calmReflectionEn: String,
    val calmReflectionHi: String,
    val calmReflectionHiLatn: String,
    val keywords: List<String>
) {
    fun titleFor(languageTag: String): String = when (AppLocaleManager.normalize(languageTag)) {
        AppLocaleManager.LANG_HI -> titleHi
        AppLocaleManager.LANG_HINGLISH -> titleHiLatn
        else -> titleEn
    }

    fun shortMeaningFor(languageTag: String): String = when (AppLocaleManager.normalize(languageTag)) {
        AppLocaleManager.LANG_HI -> shortMeaningHi
        AppLocaleManager.LANG_HINGLISH -> shortMeaningHiLatn
        else -> shortMeaningEn
    }

    fun calmReflectionFor(languageTag: String): String = when (AppLocaleManager.normalize(languageTag)) {
        AppLocaleManager.LANG_HI -> calmReflectionHi
        AppLocaleManager.LANG_HINGLISH -> calmReflectionHiLatn
        else -> calmReflectionEn
    }
}
