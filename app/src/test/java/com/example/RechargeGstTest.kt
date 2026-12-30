package com.example

import com.example.ui.screens.computeRechargeGstBreakdown
import com.example.ui.screens.formatPaiseAmount
import com.example.utils.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RechargeGstTest {

    @Test
    fun `GST is locked disabled so payable equals base amount`() {
        assertFalse(Constants.GST_ENABLED)
        assertEquals(0, Constants.GST_RATE_PERCENT)

        for (rupees in listOf(100, 150, 199, 299, 333, 499)) {
            val b = computeRechargeGstBreakdown(rupees)
            assertEquals(rupees * 100L, b.basePaise)
            assertEquals(0L, b.gstPaise)
            assertEquals(rupees * 100L, b.payablePaise)
            assertEquals("0", formatPaiseAmount(b.gstPaise))
            assertEquals(rupees.toString(), formatPaiseAmount(b.payablePaise))
        }
    }

    @Test
    fun `zero and negative inputs clamp safely to zero`() {
        val b0 = computeRechargeGstBreakdown(0)
        assertEquals(0L, b0.basePaise)
        assertEquals(0L, b0.gstPaise)
        assertEquals(0L, b0.payablePaise)
        assertEquals("0", formatPaiseAmount(b0.gstPaise))
        assertEquals("0", formatPaiseAmount(b0.payablePaise))

        val bNeg = computeRechargeGstBreakdown(-50)
        assertEquals(0L, bNeg.basePaise)
        assertEquals(0L, bNeg.gstPaise)
        assertEquals(0L, bNeg.payablePaise)
        assertEquals("0", formatPaiseAmount(-125L))
    }

    @Test
    fun `single digit paise pads with leading zero`() {
        assertEquals("10.05", formatPaiseAmount(1_005L))
        assertEquals("0.09", formatPaiseAmount(9L))
    }
}
