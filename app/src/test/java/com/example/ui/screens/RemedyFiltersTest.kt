package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemedyFiltersTest {

    private val sampleRemedies = listOf(
        SadhakRemedyItem(
            id = "r1",
            remedyTitle = "Morning Diya",
            status = "Active",
            timestampMillis = 1_000L
        ),
        SadhakRemedyItem(
            id = "r2",
            remedyTitle = "Tulsi Water",
            status = " completed ",
            timestampMillis = 3_000L
        ),
        SadhakRemedyItem(
            id = "r3",
            remedyTitle = "Evening Mantra",
            status = "ACTIVE",
            timestampMillis = 2_000L
        ),
        SadhakRemedyItem(
            id = "r4",
            remedyTitle = "Charity Offering",
            status = "Completed",
            timestampMillis = 4_000L
        )
    )

    @Test
    fun sortRemediesByNewestOrdersDescendingByTimestampMillis() {
        val sorted = sortRemediesByNewest(sampleRemedies)
        assertEquals(listOf("r4", "r2", "r3", "r1"), sorted.map { it.id })
    }

    @Test
    fun filterRemediesHandlesAllActiveCompletedAndUnknownKeys() {
        assertEquals(
            listOf("r1", "r2", "r3", "r4"),
            filterRemedies(sampleRemedies, "all").map { it.id }
        )
        assertEquals(
            listOf("r1", "r3"),
            filterRemedies(sampleRemedies, "active").map { it.id }
        )
        assertEquals(
            listOf("r1", "r3"),
            filterRemedies(sampleRemedies, "  ACTIVE ").map { it.id }
        )
        assertEquals(
            listOf("r2", "r4"),
            filterRemedies(sampleRemedies, "completed").map { it.id }
        )
        assertEquals(
            listOf("r2", "r4"),
            filterRemedies(sampleRemedies, "CoMpLeTeD").map { it.id }
        )
        assertEquals(
            listOf("r1", "r2", "r3", "r4"),
            filterRemedies(sampleRemedies, "something_else").map { it.id }
        )
    }

    @Test
    fun countsActiveAndCompletedCaseInsensitively() {
        assertEquals(2, countActiveRemedies(sampleRemedies))
        assertEquals(2, countCompletedRemedies(sampleRemedies))
    }

    @Test
    fun emptyListReturnsEmptyAndZeroCounts() {
        val empty = emptyList<SadhakRemedyItem>()
        assertTrue(sortRemediesByNewest(empty).isEmpty())
        assertTrue(filterRemedies(empty, "all").isEmpty())
        assertTrue(filterRemedies(empty, "active").isEmpty())
        assertTrue(filterRemedies(empty, "completed").isEmpty())
        assertEquals(0, countActiveRemedies(empty))
        assertEquals(0, countCompletedRemedies(empty))
    }

    @Test
    fun formatRemedyShareTextIncludesOptionalFieldsAndFallbackTitle() {
        val full = formatRemedyShareText(
            remedy = SadhakRemedyItem(
                id = "r1",
                remedyTitle = "Morning Diya",
                category = "Peace",
                duration = "21 Days",
                instruction = "Light a ghee lamp at sunrise."
            ),
            defaultTitle = "Sadhak Remedy",
            categoryLine = "Category: Peace",
            durationLine = "Duration: 21 Days",
            footer = "Shared from Devbhasha"
        )
        assertTrue(full.contains("Morning Diya"))
        assertTrue(full.contains("Category: Peace"))
        assertTrue(full.contains("Duration: 21 Days"))
        assertTrue(full.contains("Light a ghee lamp at sunrise."))
        assertTrue(full.contains("— Shared from Devbhasha"))

        val minimal = formatRemedyShareText(
            remedy = SadhakRemedyItem(id = "r2", remedyTitle = "   ", instruction = ""),
            defaultTitle = "Sadhak Remedy",
            categoryLine = null,
            durationLine = null,
            footer = "Shared from Devbhasha"
        )
        assertEquals("Sadhak Remedy\n\n— Shared from Devbhasha", minimal)
    }
}
