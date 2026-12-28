package com.example

import com.example.data.SwapnaShastraRepository
import com.example.utils.AppLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwapnaShastraRepositoryTest {

    @Test
    fun repositoryContainsExactly30UniqueOfflineSymbols() {
        val symbols = SwapnaShastraRepository.symbols
        assertEquals(30, symbols.size)
        assertEquals(30, symbols.map { it.id }.toSet().size)
    }

    @Test
    fun allSymbolsHaveNonBlankLocalizedFieldsAndKeywords() {
        for (symbol in SwapnaShastraRepository.symbols) {
            assertTrue("Blank titleEn for ${symbol.id}", symbol.titleEn.isNotBlank())
            assertTrue("Blank titleHi for ${symbol.id}", symbol.titleHi.isNotBlank())
            assertTrue("Blank titleHiLatn for ${symbol.id}", symbol.titleHiLatn.isNotBlank())
            assertTrue("Blank shortMeaningEn for ${symbol.id}", symbol.shortMeaningEn.isNotBlank())
            assertTrue("Blank shortMeaningHi for ${symbol.id}", symbol.shortMeaningHi.isNotBlank())
            assertTrue("Blank shortMeaningHiLatn for ${symbol.id}", symbol.shortMeaningHiLatn.isNotBlank())
            assertTrue("Blank calmReflectionEn for ${symbol.id}", symbol.calmReflectionEn.isNotBlank())
            assertTrue("Blank calmReflectionHi for ${symbol.id}", symbol.calmReflectionHi.isNotBlank())
            assertTrue("Blank calmReflectionHiLatn for ${symbol.id}", symbol.calmReflectionHiLatn.isNotBlank())
            assertTrue("Empty keywords for ${symbol.id}", symbol.keywords.isNotEmpty())
        }
    }

    @Test
    fun searchMatchesEnglishHindiDevanagariAndHinglish() {
        assertTrue(SwapnaShastraRepository.search("").isEmpty())
        assertTrue(SwapnaShastraRepository.search("   ").isEmpty())

        assertTrue(SwapnaShastraRepository.search("water").any { it.id == "water_river" })
        assertTrue(SwapnaShastraRepository.search("paani").any { it.id == "water_river" })
        assertTrue(SwapnaShastraRepository.search("नदी").any { it.id == "water_river" })

        assertTrue(SwapnaShastraRepository.search("mandir").any { it.id == "temple_mandir" })
        assertTrue(SwapnaShastraRepository.search("मंदिर").any { it.id == "temple_mandir" })

        assertTrue(SwapnaShastraRepository.search("saanp").any { it.id == "snake" })
        assertTrue(SwapnaShastraRepository.search("सर्प").any { it.id == "snake" })

        assertTrue(SwapnaShastraRepository.search("purvaj").any { it.id == "ancestors_pitra" })
        assertTrue(SwapnaShastraRepository.search("पूर्वज").any { it.id == "ancestors_pitra" })

        assertTrue(SwapnaShastraRepository.search("joote").any { it.id == "lost_shoes" })
        assertTrue(SwapnaShastraRepository.search("chappal").any { it.id == "lost_shoes" })
    }

    @Test
    fun popularSymbolsReturns5ValidSymbols() {
        val popular = SwapnaShastraRepository.popularSymbols()
        assertEquals(5, popular.size)
        assertTrue(popular.any { it.id == "water_river" })
        assertTrue(popular.any { it.id == "temple_mandir" })
        assertTrue(popular.any { it.id == "snake" })
    }

    @Test
    fun languageAccessorsSelectCorrectScript() {
        val temple = SwapnaShastraRepository.symbols.first { it.id == "temple_mandir" }
        assertEquals(temple.titleEn, temple.titleFor(AppLocaleManager.LANG_EN))
        assertEquals(temple.titleHi, temple.titleFor(AppLocaleManager.LANG_HI))
        assertEquals(temple.titleHiLatn, temple.titleFor(AppLocaleManager.LANG_HINGLISH))
        assertFalse(temple.titleHiLatn.any { it in '\u0900'..'\u097F' })
    }
}
