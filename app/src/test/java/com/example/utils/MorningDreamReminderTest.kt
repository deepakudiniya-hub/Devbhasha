package com.example.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MorningDreamReminderTest {

    @Test
    fun `default reminder time is 7_00 AM and disabled by default`() {
        val defaults = DreamReminderSettings()
        assertEquals(false, defaults.enabled)
        assertEquals(7, defaults.hour)
        assertEquals(0, defaults.minute)
    }

    @Test
    fun `computeInitialDelayMillis schedules same day when target is later today`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 28, 6, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val delay = MorningDreamReminderManager.computeInitialDelayMillis(
            hour = 7,
            minute = 0,
            nowMillis = nowCal.timeInMillis
        )
        assertEquals(60 * 60 * 1000L, delay)
    }

    @Test
    fun `computeInitialDelayMillis schedules next day when target already passed`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 28, 8, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val delay = MorningDreamReminderManager.computeInitialDelayMillis(
            hour = 7,
            minute = 0,
            nowMillis = nowCal.timeInMillis
        )
        assertTrue(delay > 22 * 60 * 60 * 1000L)
        assertTrue(delay < 23 * 60 * 60 * 1000L)
    }
}
