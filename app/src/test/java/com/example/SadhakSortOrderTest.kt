package com.example.ui.screens

import com.example.ui.models.SadhakItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SadhakSortOrderTest {

    private val sadhakOnlineHighPriceLowRating = SadhakItem(
        id = "s1",
        nameEn = "Aarav",
        isOnline = true,
        rating = "4.2",
        chatPricePerMin = 40,
        callPricePerMin = 50
    )

    private val sadhakOfflineTopRatingMidPrice = SadhakItem(
        id = "s2",
        nameEn = "Bhavna",
        isOnline = false,
        rating = "4.9",
        chatPricePerMin = 25,
        callPricePerMin = 30
    )

    private val sadhakOnlineUnratedLowPrice = SadhakItem(
        id = "s3",
        nameEn = "Chetan",
        isOnline = true,
        rating = "",
        chatPricePerMin = 15,
        callPricePerMin = 20
    )

    private val sadhakOfflineMidRatingLowPrice = SadhakItem(
        id = "s4",
        nameEn = "Devika",
        isOnline = false,
        rating = "4.5",
        chatPricePerMin = 15,
        callPricePerMin = 18
    )

    @Test
    fun parseSadhakRatingScore_handlesValidBlankAndInvalidValues() {
        assertEquals(4.8, requireNotNull(parseSadhakRatingScore("4.8")), 0.001)
        assertEquals(5.0, requireNotNull(parseSadhakRatingScore(" 5 ")), 0.001)
        assertNull(parseSadhakRatingScore(""))
        assertNull(parseSadhakRatingScore("New"))
        assertNull(parseSadhakRatingScore("0"))
        assertNull(parseSadhakRatingScore("-1.2"))
    }

    @Test
    fun sortSadhaks_onlineFirst_placesOnlineThenRating() {
        val sorted = sortSadhaks(
            listOf(
                sadhakOfflineTopRatingMidPrice,
                sadhakOnlineUnratedLowPrice,
                sadhakOfflineMidRatingLowPrice,
                sadhakOnlineHighPriceLowRating
            ),
            SadhakSortOrder.ONLINE
        )
        assertEquals(listOf("s1", "s3", "s2", "s4"), sorted.map { it.id })
    }

    @Test
    fun sortSadhaks_rating_placesUnratedLastAndBreaksTiesByOnline() {
        val sorted = sortSadhaks(
            listOf(
                sadhakOnlineUnratedLowPrice,
                sadhakOfflineMidRatingLowPrice,
                sadhakOnlineHighPriceLowRating,
                sadhakOfflineTopRatingMidPrice
            ),
            SadhakSortOrder.RATING
        )
        assertEquals(listOf("s2", "s4", "s1", "s3"), sorted.map { it.id })
    }

    @Test
    fun sortSadhaks_price_sortsAscendingAndBreaksTiesByOnline() {
        val sorted = sortSadhaks(
            listOf(
                sadhakOnlineHighPriceLowRating,
                sadhakOfflineMidRatingLowPrice,
                sadhakOfflineTopRatingMidPrice,
                sadhakOnlineUnratedLowPrice
            ),
            SadhakSortOrder.PRICE
        )
        assertEquals(listOf("s3", "s4", "s2", "s1"), sorted.map { it.id })
    }
}
