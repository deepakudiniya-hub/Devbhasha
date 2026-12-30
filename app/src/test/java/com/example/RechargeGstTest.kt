package com.example

import com.example.ui.screens.computeRechargeGstBreakdown
import com.example.ui.screens.formatPaiseAmount
import com.example.utils.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RechargeGstTest {

    @Test
    fun `GST flag defaults to false until GSTIN is registered`() {
        assertFalse(Constants.GST_ENABLED)
    }

    @Test
    fun `when GST is disabled payable equals exact base recharge amount`() {
        val amounts = listOf(100, 150, 199, 299, 333, 499)
        amounts.forEach { rupees ->
            val b = computeRechargeGstBreakdown(rupees)
            assertEquals(rupees * 100L, b.basePaise)
            assertEquals(0L, b.gstPaise)
            assertEquals(rupees * 100L, b.payablePaise)
            assertEquals("0", formatPaiseAmount(b.gstPaise))
            assertEquals(rupees.toString(), formatPaiseAmount(b.payablePaise))
        }
    }

    @Test
    fun `100 rupee recharge has whole-rupee GST and payable when GST enabled`() {
        val b = computeRechargeGstBreakdown(100, gstEnabled = true)
        assertEquals(10_000L, b.basePaise)
        assertEquals(1_800L, b.gstPaise)
        assertEquals(11_800L, b.payablePaise)
        assertEquals("18", formatPaiseAmount(b.gstPaise))
        assertEquals("118", formatPaiseAmount(b.payablePaise))
    }

    @Test
    fun `199 rupee recharge formats fractional GST and payable when GST enabled`() {
        val b = computeRechargeGstBreakdown(199, gstEnabled = true)
        assertEquals(19_900L, b.basePaise)
        assertEquals(3_582L, b.gstPaise)
        assertEquals(23_482L, b.payablePaise)
        assertEquals("35.82", formatPaiseAmount(b.gstPaise))
        assertEquals("234.82", formatPaiseAmount(b.payablePaise))
    }

    @Test
    fun `299 rupee recharge formats fractional GST and payable when GST enabled`() {
        val b = computeRechargeGstBreakdown(299, gstEnabled = true)
        assertEquals(29_900L, b.basePaise)
        assertEquals(5_382L, b.gstPaise)
        assertEquals(35_282L, b.payablePaise)
        assertEquals("53.82", formatPaiseAmount(b.gstPaise))
        assertEquals("352.82", formatPaiseAmount(b.payablePaise))
    }

    @Test
    fun `499 rupee recharge formats fractional GST and payable when GST enabled`() {
        val b = computeRechargeGstBreakdown(499, gstEnabled = true)
        assertEquals(49_900L, b.basePaise)
        assertEquals(8_982L, b.gstPaise)
        assertEquals(58_882L, b.payablePaise)
        assertEquals("89.82", formatPaiseAmount(b.gstPaise))
        assertEquals("588.82", formatPaiseAmount(b.payablePaise))
    }

    @Test
    fun `custom recharge amounts compute exact exclusive 18 percent GST when enabled`() {
        val b150 = computeRechargeGstBreakdown(150, gstEnabled = true)
        assertEquals(15_000L, b150.basePaise)
        assertEquals(2_700L, b150.gstPaise)
        assertEquals(17_700L, b150.payablePaise)
        assertEquals("27", formatPaiseAmount(b150.gstPaise))
        assertEquals("177", formatPaiseAmount(b150.payablePaise))

        val b333 = computeRechargeGstBreakdown(333, gstEnabled = true)
        assertEquals(33_300L, b333.basePaise)
        assertEquals(5_994L, b333.gstPaise)
        assertEquals(39_294L, b333.payablePaise)
        assertEquals("59.94", formatPaiseAmount(b333.gstPaise))
        assertEquals("392.94", formatPaiseAmount(b333.payablePaise))
    }

    @Test
    fun `zero and negative inputs clamp safely to zero`() {
        val b0 = computeRechargeGstBreakdown(0)
        assertEquals(0L, b0.basePaise)
        assertEquals(0L, b0.gstPaise)
        assertEquals(0L, b0.payablePaise)
        assertEquals("0", formatPaiseAmount(b0.gstPaise))
        assertEquals("0", formatPaiseAmount(b0.payablePaise))

        val bNeg = computeRechargeGstBreakdown(-50, gstEnabled = true)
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
