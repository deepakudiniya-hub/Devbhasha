package com.example

import com.example.ui.components.sessionErrorText
import com.example.utils.PriceLabels
import com.example.utils.SessionBilling
import com.example.utils.SessionBillingException
import com.google.firebase.functions.FirebaseFunctionsException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class SessionBillingTest {

    @Test
    fun parseEpochMillis_handlesMillisSecondsIsoAndTimestampMap() {
        assertEquals(1_700_000_000_000L, SessionBilling.parseEpochMillis(1_700_000_000_000L))
        assertEquals(1_700_000_000_000L, SessionBilling.parseEpochMillis(1_700_000_000L))
        assertEquals(1_700_000_000_500L, SessionBilling.parseEpochMillis(mapOf("seconds" to 1_700_000_000L, "nanoseconds" to 500_000_000L)))
        assertEquals(1_700_000_000_123L, SessionBilling.parseEpochMillis("2023-11-14T22:13:20.123Z"))
        assertNull(SessionBilling.parseEpochMillis("invalid"))
    }

    @Test
    fun formatPaise_formatsWholeAndFractionalRupees() {
        assertEquals("₹199", PriceLabels.formatPaise(19900))
        assertEquals("₹12.05", PriceLabels.formatPaise(1205))
        assertEquals("₹0", PriceLabels.formatPaise(0))
    }

    @Test
    fun sessionErrorText_mapsInsufficientBalanceAndUnavailableProvider() {
        val lowBal = SessionBillingException(
            "Insufficient balance.",
            FirebaseFunctionsException.Code.FAILED_PRECONDITION
        )
        assertTrue(lowBal.isInsufficientBalance)
        assertTrue(sessionErrorText(lowBal, isHindi = false).contains("balance", ignoreCase = true))

        val offline = SessionBillingException(
            "Provider is not approved and available.",
            FirebaseFunctionsException.Code.FAILED_PRECONDITION
        )
        assertTrue(sessionErrorText(offline, isHindi = false).contains("offline", ignoreCase = true))
        assertTrue(sessionErrorText(offline, isHindi = true).contains("उपलब्ध"))
    }

    @Test
    fun sessionErrorText_mapsAuthPendingAndGenericErrorsBilingually() {
        val unauth = SessionBillingException(
            "Sign-in required.",
            FirebaseFunctionsException.Code.UNAUTHENTICATED
        )
        assertTrue(unauth.isUnauthenticated)
        assertTrue(sessionErrorText(unauth, isHindi = false).contains("log in", ignoreCase = true))
        assertTrue(sessionErrorText(unauth, isHindi = true).contains("लॉगिन"))

        val pending = SessionBillingException(
            "User already has a pending session.",
            FirebaseFunctionsException.Code.FAILED_PRECONDITION
        )
        assertTrue(sessionErrorText(pending, isHindi = false).contains("already active", ignoreCase = true))
        assertTrue(sessionErrorText(pending, isHindi = true).contains("सत्र चल रहा"))

        val unknown = RuntimeException("INTERNAL_STACK_TRACE_42")
        val enFallback = sessionErrorText(unknown, isHindi = false)
        val hiFallback = sessionErrorText(unknown, isHindi = true)
        assertTrue(enFallback.contains("Could not start session"))
        assertTrue(!enFallback.contains("INTERNAL_STACK_TRACE_42"))
        assertTrue(hiFallback.contains("सत्र शुरू नहीं हो सका"))
    }
}
