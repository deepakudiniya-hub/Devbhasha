package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpSupportFaqFiltersTest {

    private val sampleFaqs = listOf(
        HelpFaqItem(
            id = "faq_1",
            question = "1. How secure is my personal data?",
            answer = "Encrypted and stored securely on Firebase in alignment with the DPDP Act 2023.",
            category = HelpFaqCategory.SECURITY
        ),
        HelpFaqItem(
            id = "faq_2",
            question = "2. Can I withdraw my consent anytime?",
            answer = "Yes, withdraw consent anytime from Profile Settings.",
            category = HelpFaqCategory.CONSENT
        ),
        HelpFaqItem(
            id = "faq_3",
            question = "3. How can I delete my account and data?",
            answer = "Use Delete Account in Settings to permanently remove records.",
            category = HelpFaqCategory.CONSENT
        ),
        HelpFaqItem(
            id = "faq_4",
            question = "4. How do I contact the Grievance Officer?",
            answer = "Email support@devbhasha.com for privacy grievances within 48 hours.",
            category = HelpFaqCategory.GRIEVANCE
        ),
        HelpFaqItem(
            id = "faq_5",
            question = "5. Who are the data processors?",
            answer = "We use Google Firebase and Google Cloud under strict security controls.",
            category = HelpFaqCategory.SECURITY
        )
    )

    @Test
    fun allCategoryWithBlankQueryReturnsAllFaqs() {
        val result = filterHelpFaqs(sampleFaqs, HelpFaqCategory.ALL, "   ")
        assertEquals(sampleFaqs.map { it.id }, result.map { it.id })
    }

    @Test
    fun filtersBySpecificCategory() {
        assertEquals(
            listOf("faq_1", "faq_5"),
            filterHelpFaqs(sampleFaqs, HelpFaqCategory.SECURITY, "").map { it.id }
        )
        assertEquals(
            listOf("faq_2", "faq_3"),
            filterHelpFaqs(sampleFaqs, HelpFaqCategory.CONSENT, "").map { it.id }
        )
        assertEquals(
            listOf("faq_4"),
            filterHelpFaqs(sampleFaqs, HelpFaqCategory.GRIEVANCE, "").map { it.id }
        )
    }

    @Test
    fun matchesQuestionOrAnswerCaseInsensitively() {
        assertEquals(
            listOf("faq_3"),
            filterHelpFaqs(sampleFaqs, HelpFaqCategory.ALL, "PERMANENTLY").map { it.id }
        )
        assertEquals(
            listOf("faq_4"),
            filterHelpFaqs(sampleFaqs, HelpFaqCategory.ALL, "grievance officer").map { it.id }
        )
    }

    @Test
    fun combinesCategoryFilterAndTrimmedSearchQuery() {
        assertEquals(
            listOf("faq_5"),
            filterHelpFaqs(sampleFaqs, HelpFaqCategory.SECURITY, "  google cloud  ").map { it.id }
        )
        assertTrue(filterHelpFaqs(sampleFaqs, HelpFaqCategory.CONSENT, "firebase").isEmpty())
    }

    @Test
    fun returnsEmptyListWhenNoFaqMatches() {
        val result = filterHelpFaqs(sampleFaqs, HelpFaqCategory.ALL, "nonexistent_keyword_xyz")
        assertTrue(result.isEmpty())
    }
}
