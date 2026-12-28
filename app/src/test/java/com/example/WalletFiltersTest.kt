package com.example

import com.example.ui.models.WalletTransaction
import com.example.ui.screens.computeWalletTotals
import com.example.ui.screens.estimateTalkMinutes
import com.example.ui.screens.filterWalletTransactions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletFiltersTest {

    private val sampleTransactions = listOf(
        WalletTransaction(
            id = "t1",
            title = "Wallet Recharge",
            subtitle = "Razorpay",
            amount = 500.0,
            isCredit = true,
            status = "success"
        ),
        WalletTransaction(
            id = "t2",
            title = "Chat Consultation",
            subtitle = "Acharya Dev",
            amount = 120.0,
            isCredit = false,
            status = "success"
        ),
        WalletTransaction(
            id = "t3",
            title = "Cashback Bonus",
            subtitle = "Offer",
            amount = 50.0,
            isCredit = true,
            status = "success"
        ),
        WalletTransaction(
            id = "t4",
            title = "Voice Consultation",
            subtitle = "Pandit Joshi",
            amount = 200.0,
            isCredit = false,
            status = "success"
        )
    )

    @Test
    fun filterAllAndUnknownReturnFullList() {
        assertEquals(4, filterWalletTransactions(sampleTransactions, "all").size)
        assertEquals(4, filterWalletTransactions(sampleTransactions, "unknown").size)
        assertTrue(filterWalletTransactions(emptyList(), "credits").isEmpty())
    }

    @Test
    fun filterCreditsReturnsOnlyCredits() {
        val credits = filterWalletTransactions(sampleTransactions, "credits")
        assertEquals(listOf("t1", "t3"), credits.map { it.id })
        assertTrue(credits.all { it.isCredit })
    }

    @Test
    fun filterDebitsReturnsOnlyDebits() {
        val debits = filterWalletTransactions(sampleTransactions, "debits")
        assertEquals(listOf("t2", "t4"), debits.map { it.id })
        assertTrue(debits.none { it.isCredit })
    }

    @Test
    fun computeTotalsSumsCreditsAndDebitsAccurately() {
        val totals = computeWalletTotals(sampleTransactions)
        assertEquals(550.0, totals.totalCredits, 0.001)
        assertEquals(320.0, totals.totalDebits, 0.001)
        assertEquals(2, totals.creditCount)
        assertEquals(2, totals.debitCount)
    }

    @Test
    fun computeTotalsHandlesEmptyList() {
        val totals = computeWalletTotals(emptyList())
        assertEquals(0.0, totals.totalCredits, 0.001)
        assertEquals(0.0, totals.totalDebits, 0.001)
        assertEquals(0, totals.creditCount)
        assertEquals(0, totals.debitCount)
    }

    @Test
    fun filterWithSearchQueryMatchesTitleSubtitleAndId() {
        assertEquals(listOf("t1"), filterWalletTransactions(sampleTransactions, "all", "razorpay").map { it.id })
        assertEquals(listOf("t4"), filterWalletTransactions(sampleTransactions, "debits", "JOSHI").map { it.id })
        assertEquals(listOf("t3"), filterWalletTransactions(sampleTransactions, "credits", "t3").map { it.id })
        assertTrue(filterWalletTransactions(sampleTransactions, "credits", "joshi").isEmpty())
    }

    @Test
    fun estimateTalkMinutesHandlesNullZeroAndPositiveBalances() {
        assertEquals(0, estimateTalkMinutes(null))
        assertEquals(0, estimateTalkMinutes(0.0))
        assertEquals(0, estimateTalkMinutes(-50.0))
        assertEquals(6, estimateTalkMinutes(100.0, ratePerMin = 15))
        assertEquals(33, estimateTalkMinutes(500.0, ratePerMin = 15))
        assertEquals(0, estimateTalkMinutes(100.0, ratePerMin = 0))
    }
}
