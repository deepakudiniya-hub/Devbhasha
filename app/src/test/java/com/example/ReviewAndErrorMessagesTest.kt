package com.example

import com.example.ui.components.buildReviewCallablePayload
import com.example.utils.CommunityModerationManager
import com.example.utils.RazorpayPaymentManager
import com.razorpay.Checkout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ReviewAndErrorMessagesTest {

    @Test
    fun buildReviewCallablePayload_usesCanonicalCommentKeyAndTrimsWhitespace() {
        val payload = buildReviewCallablePayload(
            sessionId = "sess_123",
            rating = 5,
            comment = "  Clear Vedic guidance  ",
            tags = listOf("Practical Remedies", "Patient & Polite"),
            isAnonymous = true
        )

        assertEquals("sess_123", payload["sessionId"])
        assertEquals(5, payload["rating"])
        assertEquals("Clear Vedic guidance", payload["comment"])
        assertFalse(payload.containsKey("reviewText"))
        assertEquals(listOf("Practical Remedies", "Patient & Polite"), payload["tags"])
        assertEquals(true, payload["isAnonymous"])
    }

    @Test
    fun razorpayOrderErrorMessage_mapsKnownCodesAndHidesRawDetails() {
        val unauthEn = RazorpayPaymentManager.friendlyOrderErrorMessage("UNAUTHENTICATED", isHindi = false)
        val unauthHi = RazorpayPaymentManager.friendlyOrderErrorMessage("Sign-in required", isHindi = true)
        assertTrue(unauthEn.contains("sign in", ignoreCase = true))
        assertTrue(unauthHi.contains("लॉगिन"))

        val appCheckEn = RazorpayPaymentManager.friendlyOrderErrorMessage("AppCheck token rejected", isHindi = false)
        val appCheckHi = RazorpayPaymentManager.friendlyOrderErrorMessage("Too many attempts", isHindi = true)
        assertTrue(appCheckEn.contains("busy", ignoreCase = true))
        assertTrue(appCheckHi.contains("व्यस्त"))

        val rawFallbackEn = RazorpayPaymentManager.friendlyOrderErrorMessage("BAD_REQUEST_502_INTERNAL", isHindi = false)
        val rawFallbackHi = RazorpayPaymentManager.friendlyOrderErrorMessage("BAD_REQUEST_502_INTERNAL", isHindi = true)
        assertFalse(rawFallbackEn.contains("BAD_REQUEST_502_INTERNAL"))
        assertFalse(rawFallbackHi.contains("BAD_REQUEST_502_INTERNAL"))
        assertTrue(rawFallbackEn.contains("try again", ignoreCase = true))
        assertTrue(rawFallbackHi.contains("पुनः प्रयास"))
    }

    @Test
    fun razorpayPaymentErrorMessage_mapsCancelNetworkAndHidesRawJson() {
        assertTrue(
            RazorpayPaymentManager.friendlyPaymentErrorMessage(Checkout.PAYMENT_CANCELED, null, isHindi = false)
                .contains("cancelled", ignoreCase = true)
        )
        assertTrue(
            RazorpayPaymentManager.friendlyPaymentErrorMessage(-1, "User cancelled payment", isHindi = true)
                .contains("रद्द")
        )
        assertTrue(
            RazorpayPaymentManager.friendlyPaymentErrorMessage(Checkout.NETWORK_ERROR, null, isHindi = false)
                .contains("Network", ignoreCase = true)
        )
        assertTrue(
            RazorpayPaymentManager.friendlyPaymentErrorMessage(Checkout.NETWORK_ERROR, null, isHindi = true)
                .contains("नेटवर्क")
        )

        val jsonErr = """{"error":{"code":"BAD_REQUEST_ERROR","description":"raw sdk failure"}}"""
        val fallbackEn = RazorpayPaymentManager.friendlyPaymentErrorMessage(999, jsonErr, isHindi = false)
        val fallbackHi = RazorpayPaymentManager.friendlyPaymentErrorMessage(999, jsonErr, isHindi = true)
        assertFalse(fallbackEn.contains("BAD_REQUEST_ERROR"))
        assertFalse(fallbackEn.contains("raw sdk failure"))
        assertFalse(fallbackHi.contains("BAD_REQUEST_ERROR"))
        assertTrue(fallbackEn.contains("refunded", ignoreCase = true))
        assertTrue(fallbackHi.contains("वापस"))
    }

    @Test
    fun razorpayVerificationAndGatewayMessages_areBilingual() {
        assertTrue(RazorpayPaymentManager.friendlyVerificationFailureMessage(isHindi = false).contains("verified", ignoreCase = true))
        assertTrue(RazorpayPaymentManager.friendlyVerificationFailureMessage(isHindi = true).contains("सत्यापित"))
        assertTrue(RazorpayPaymentManager.friendlyGatewayOpenErrorMessage(isHindi = false).contains("gateway", ignoreCase = true))
        assertTrue(RazorpayPaymentManager.friendlyGatewayOpenErrorMessage(isHindi = true).contains("पेमेंट गेटवे"))
    }

    @Test
    fun communityModerationMessages_coverBothEnglishAndHindi() {
        val keys = listOf(
            "login_report",
            "already_reported",
            "report_submitted",
            "report_failed",
            "login_block",
            "user_blocked",
            "block_failed"
        )
        keys.forEach { key ->
            val en = CommunityModerationManager.messageFor(key, isHindi = false)
            val hi = CommunityModerationManager.messageFor(key, isHindi = true)
            assertTrue("Expected non-blank English message for $key", en.isNotBlank())
            assertTrue("Expected non-blank Hindi message for $key", hi.isNotBlank())
            assertFalse("Expected distinct Hindi translation for $key", en == hi)
        }
    }
}
