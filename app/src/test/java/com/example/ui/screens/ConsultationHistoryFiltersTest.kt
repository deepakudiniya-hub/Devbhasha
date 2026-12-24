package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsultationHistoryFiltersTest {

    private val sampleRecords = listOf(
        ConsultationRecord(
            id = "c1",
            providerId = "s1",
            sadhakName = "Acharya Sharma",
            sadhakTitle = "Vedic Astrologer",
            type = "call",
            rating = 5,
            feedback = "Very calm and insightful session",
            tags = listOf("career", "clarity"),
            durationSeconds = 600,
            amountRupees = 150.0
        ),
        ConsultationRecord(
            id = "c2",
            providerId = "s2",
            sadhakName = "Pandit Verma",
            sadhakTitle = "Vastu Guide",
            type = "chat",
            rating = 4,
            feedback = "Helpful home tips",
            tags = listOf("vastu", "family"),
            durationSeconds = 305,
            amountRupees = 80.0
        ),
        ConsultationRecord(
            id = "c3",
            providerId = "s1",
            sadhakName = "Acharya Sharma",
            sadhakTitle = "Vedic Astrologer",
            type = "chat",
            rating = 0,
            feedback = "",
            tags = emptyList(),
            durationSeconds = 120,
            amountRupees = null
        )
    )

    @Test
    fun filterByTab_filtersCallsChatsRatedAndUnrated() {
        assertEquals(3, filterConsultationHistory(sampleRecords, "all", "").size)
        assertEquals(listOf("c1"), filterConsultationHistory(sampleRecords, "calls", "").map { it.id })
        assertEquals(listOf("c2", "c3"), filterConsultationHistory(sampleRecords, "chats", "").map { it.id })
        assertEquals(listOf("c3"), filterConsultationHistory(sampleRecords, "unrated", "").map { it.id })
        assertEquals(listOf("c1", "c2"), filterConsultationHistory(sampleRecords, "rated", "").map { it.id })
    }

    @Test
    fun filterBySearch_matchesNameTitleFeedbackAndTagsCaseInsensitively() {
        assertEquals(listOf("c1", "c3"), filterConsultationHistory(sampleRecords, "all", "SHARMA").map { it.id })
        assertEquals(listOf("c2"), filterConsultationHistory(sampleRecords, "all", "vastu guide").map { it.id })
        assertEquals(listOf("c1"), filterConsultationHistory(sampleRecords, "all", "insightful").map { it.id })
        assertEquals(listOf("c2"), filterConsultationHistory(sampleRecords, "all", "FAMILY").map { it.id })
    }

    @Test
    fun filterCombinesTabAndSearch_returnsEmptyWhenNoMatch() {
        assertEquals(listOf("c3"), filterConsultationHistory(sampleRecords, "chats", "sharma").map { it.id })
        assertTrue(filterConsultationHistory(sampleRecords, "calls", "vastu").isEmpty())
    }

    @Test
    fun computeSummary_calculatesCountsMinutesSpendAndAverageRating() {
        val summary = computeConsultationHistorySummary(sampleRecords)
        assertEquals(3, summary.totalCount)
        assertEquals(1, summary.callCount)
        assertEquals(2, summary.chatCount)
        // 600 + 305 + 120 = 1025s -> rounded up to 18 mins
        assertEquals(18, summary.totalMinutes)
        assertEquals(230.0, summary.totalSpentRupees, 0.001)
        assertEquals(2, summary.ratedCount)
        assertEquals("4.5", summary.avgRating)
    }

    @Test
    fun computeSummary_handlesEmptyListGracefully() {
        val summary = computeConsultationHistorySummary(emptyList())
        assertEquals(0, summary.totalCount)
        assertEquals(0, summary.callCount)
        assertEquals(0, summary.chatCount)
        assertEquals(0, summary.totalMinutes)
        assertEquals(0.0, summary.totalSpentRupees, 0.001)
        assertEquals(0, summary.ratedCount)
        assertEquals("—", summary.avgRating)
    }
}
