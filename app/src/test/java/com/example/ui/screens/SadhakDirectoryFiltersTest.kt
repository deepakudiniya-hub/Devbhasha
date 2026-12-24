package com.example.ui.screens

import com.example.ui.models.SadhakItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SadhakDirectoryFiltersTest {

    private val sadhakDream = SadhakItem(
        id = "s1",
        nameEn = "Acharya Raghav",
        nameHi = "आचार्य राघव",
        titleEn = "Dream Interpretation",
        titleHi = "स्वप्न विश्लेषण",
        bio = "Vedic swapna guidance in Hindi and English",
        isOnline = true,
        rating = "4.8",
        chatPricePerMin = 12,
        callPricePerMin = 18
    )

    private val sadhakRemedy = SadhakItem(
        id = "s2",
        nameEn = "Pandit Meera",
        nameHi = "पंडित मीरा",
        titleEn = "Vedic Remedies",
        titleHi = "वैदिक उपाय",
        bio = "Sanskrit shastra and upay consultation",
        isOnline = false,
        rating = "4.3",
        chatPricePerMin = 20,
        callPricePerMin = 24
    )

    private val sadhakFamily = SadhakItem(
        id = "s3",
        nameEn = "Guru Devansh",
        nameHi = "गुरु देवांश",
        titleEn = "Family & Marriage Harmony",
        titleHi = "परिवार और विवाह मार्गदर्शन",
        bio = "Calm parivar peace counseling",
        isOnline = true,
        rating = "3.9",
        chatPricePerMin = 30,
        callPricePerMin = 35
    )

    private val sample = listOf(sadhakDream, sadhakRemedy, sadhakFamily)

    @Test
    fun allFilter_returnsEverySadhak() {
        val result = filterSadhaksDirectory(
            sadhaks = sample,
            searchQuery = "",
            selectedFilter = SadhakDirectoryFilter.ALL,
            favoriteIds = emptySet()
        )
        assertEquals(listOf("s1", "s2", "s3"), result.map { it.id })
    }

    @Test
    fun onlineFilter_returnsOnlyOnlineSadhaks() {
        val result = filterSadhaksDirectory(
            sadhaks = sample,
            searchQuery = "",
            selectedFilter = SadhakDirectoryFilter.ONLINE,
            favoriteIds = emptySet()
        )
        assertEquals(listOf("s1", "s3"), result.map { it.id })
    }

    @Test
    fun favoritesFilter_returnsSavedSadhaksOnly() {
        val result = filterSadhaksDirectory(
            sadhaks = sample,
            searchQuery = "",
            selectedFilter = SadhakDirectoryFilter.FAVORITES,
            favoriteIds = setOf("s2", "s3")
        )
        assertEquals(listOf("s2", "s3"), result.map { it.id })
    }

    @Test
    fun favoritesFilter_emptySetReturnsEmptyList() {
        val result = filterSadhaksDirectory(
            sadhaks = sample,
            searchQuery = "",
            selectedFilter = SadhakDirectoryFilter.FAVORITES,
            favoriteIds = emptySet()
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun specialtyFilters_matchDreamsRemediesAndFamily() {
        val dreams = filterSadhaksDirectory(sample, "", SadhakDirectoryFilter.DREAMS, emptySet())
        val remedies = filterSadhaksDirectory(sample, "", SadhakDirectoryFilter.REMEDIES, emptySet())
        val family = filterSadhaksDirectory(sample, "", SadhakDirectoryFilter.FAMILY, emptySet())

        assertEquals(listOf("s1"), dreams.map { it.id })
        assertEquals(listOf("s1", "s2"), remedies.map { it.id })
        assertEquals(listOf("s3"), family.map { it.id })
    }

    @Test
    fun searchQuery_matchesHindiEnglishAndBioCaseInsensitively() {
        assertEquals(
            listOf("s1"),
            filterSadhaksDirectory(sample, "  RAGHAV  ", SadhakDirectoryFilter.ALL, emptySet()).map { it.id }
        )
        assertEquals(
            listOf("s2"),
            filterSadhaksDirectory(sample, "मीरा", SadhakDirectoryFilter.ALL, emptySet()).map { it.id }
        )
        assertEquals(
            listOf("s3"),
            filterSadhaksDirectory(sample, "parivar", SadhakDirectoryFilter.ALL, emptySet()).map { it.id }
        )
    }

    @Test
    fun favoritesCombinedWithLanguagePriceAndRating_filtersAccurately() {
        val result = filterSadhaksDirectory(
            sadhaks = sample,
            searchQuery = "",
            selectedFilter = SadhakDirectoryFilter.FAVORITES,
            favoriteIds = setOf("s1", "s2", "s3"),
            selectedLanguage = SadhakLanguageFilter.SANSKRIT,
            selectedPrice = SadhakPriceFilter.UNDER_25,
            selectedRating = SadhakRatingFilter.FOUR_PLUS
        )
        assertEquals(listOf("s1", "s2"), result.map { it.id })
    }

    @Test
    fun noMatchingCriteria_returnsEmptyList() {
        val result = filterSadhaksDirectory(
            sadhaks = sample,
            searchQuery = "nonexistent_guru",
            selectedFilter = SadhakDirectoryFilter.ALL,
            favoriteIds = setOf("s1")
        )
        assertTrue(result.isEmpty())
    }
}
