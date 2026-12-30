package com.example

import com.example.ui.components.formatSadhakRating
import com.example.ui.components.parseSadhakReview
import com.example.ui.components.reviewAuthorLabel
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class SadhakReviewsTest {

    @Test
    fun formatSadhakRating_showsNewWhenBlankAndPreservesRealRating() {
        assertEquals("New", formatSadhakRating("", isHindi = false))
        assertEquals("नया", formatSadhakRating("   ", isHindi = true))
        assertEquals("4.8", formatSadhakRating("4.8", isHindi = false))
        assertEquals("4.8", formatSadhakRating(" 4.8 ", isHindi = true))
    }

    @Test
    fun reviewAuthorLabel_masksIdentityAndIsBilingual() {
        assertEquals("Anonymous Seeker", reviewAuthorLabel(isAnonymous = true, isHindi = false))
        assertEquals("गुमनाम साधक", reviewAuthorLabel(isAnonymous = true, isHindi = true))
        assertEquals("Verified Seeker", reviewAuthorLabel(isAnonymous = false, isHindi = false))
        assertEquals("सत्यापित साधक", reviewAuthorLabel(isAnonymous = false, isHindi = true))
    }

    @Test
    fun parseSadhakReview_filtersHiddenInvalidRatingsAndDeduplicatesTags() {
        assertNull(parseSadhakReview("r_hidden", mapOf("hidden" to true, "rating" to 5)))
        assertNull(parseSadhakReview("r_zero", mapOf("rating" to 0)))
        assertNull(parseSadhakReview("r_missing", emptyMap()))

        val ts = Timestamp(Date(1_700_000_000_000L))
        val parsed = parseSadhakReview(
            "r_ok",
            mapOf(
                "rating" to 7,
                "comment" to "  Very peaceful session  ",
                "tags" to listOf("Calm", "  Calm  ", "Practical", "", 123),
                "isAnonymous" to true,
                "createdAt" to ts,
                "userId" to "secret_uid_123"
            )
        )
        val parsedNonNull = requireNotNull(parsed)
        assertEquals("r_ok", parsedNonNull.reviewId)
        assertEquals(5, parsedNonNull.rating)
        assertEquals("Very peaceful session", parsedNonNull.comment)
        assertEquals(listOf("Calm", "Practical"), parsedNonNull.tags)
        assertTrue(parsedNonNull.isAnonymous)
        assertEquals(1_700_000_000_000L, parsedNonNull.createdAtMillis)

        val nonAnon = requireNotNull(parseSadhakReview("r_pub", mapOf("rating" to "4", "isAnonymous" to false)))
        assertEquals(4, nonAnon.rating)
        assertFalse(nonAnon.isAnonymous)
    }
}
