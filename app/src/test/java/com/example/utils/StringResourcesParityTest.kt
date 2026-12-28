package com.example.utils

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class StringResourcesParityTest {

    private val placeholderRegex = Regex("%(?:\\d+\\$)?[sdfox]")
    private val devanagariRegex = Regex("[\\u0900-\\u097F]")

    private val nativeHindiLabelKeys = setOf(
        "login_language_hi",
        "language_name_hi",
        "consent_lang_hi"
    )

    private fun resolveResFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath"),
            File("../app/$relativePath")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate $relativePath from cwd=${File(".").absolutePath}")
    }

    private fun parseStrings(file: File): Map<String, String> {
        val factory = DocumentBuilderFactory.newInstance()
        val doc = factory.newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val result = linkedMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as? Element ?: continue
            val name = el.getAttribute("name")
            if (name.isNotBlank()) {
                result[name] = el.textContent.orEmpty()
            }
        }
        return result
    }

    private fun loadAllLocales(): Triple<Map<String, String>, Map<String, String>, Map<String, String>> = Triple(
        parseStrings(resolveResFile("src/main/res/values/strings.xml")),
        parseStrings(resolveResFile("src/main/res/values-hi/strings.xml")),
        parseStrings(resolveResFile("src/main/res/values-b+hi+Latn/strings.xml"))
    )

    @Test
    fun allThreeLocalesHaveExactKeyParity() {
        val (enStrings, hiStrings, hinglishStrings) = loadAllLocales()

        val missingInHi = enStrings.keys - hiStrings.keys
        val extraInHi = hiStrings.keys - enStrings.keys
        val missingInHinglish = enStrings.keys - hinglishStrings.keys
        val extraInHinglish = hinglishStrings.keys - enStrings.keys

        assertTrue("Keys missing in values-hi/strings.xml: $missingInHi", missingInHi.isEmpty())
        assertTrue("Extra keys in values-hi/strings.xml: $extraInHi", extraInHi.isEmpty())
        assertTrue("Keys missing in values-b+hi+Latn/strings.xml: $missingInHinglish", missingInHinglish.isEmpty())
        assertTrue("Extra keys in values-b+hi+Latn/strings.xml: $extraInHinglish", extraInHinglish.isEmpty())
        assertEquals(enStrings.size, hiStrings.size)
        assertEquals(enStrings.size, hinglishStrings.size)
    }

    @Test
    fun formatPlaceholdersMatchAcrossAllThreeLocales() {
        val (enStrings, hiStrings, hinglishStrings) = loadAllLocales()

        val mismatches = mutableListOf<String>()
        enStrings.forEach { (key, enValue) ->
            val enPlaceholders = placeholderRegex.findAll(enValue).map { it.value }.sorted().toList()
            val hiPlaceholders = hiStrings[key]?.let { placeholderRegex.findAll(it).map { m -> m.value }.sorted().toList() }
            val hlPlaceholders = hinglishStrings[key]?.let { placeholderRegex.findAll(it).map { m -> m.value }.sorted().toList() }
            if (enPlaceholders != hiPlaceholders || enPlaceholders != hlPlaceholders) {
                mismatches.add("$key: EN=$enPlaceholders HI=$hiPlaceholders HI-Latn=$hlPlaceholders")
            }
        }

        assertTrue("Format placeholder mismatches:\n${mismatches.joinToString("\n")}", mismatches.isEmpty())
    }

    @Test
    fun allLocaleValuesAreNonBlankAndScriptConstraintsHold() {
        val (enStrings, hiStrings, hinglishStrings) = loadAllLocales()

        val blankEn = enStrings.filterValues { it.isBlank() }.keys
        val blankHi = hiStrings.filterValues { it.isBlank() }.keys
        val blankHinglish = hinglishStrings.filterValues { it.isBlank() }.keys
        assertTrue("Blank EN strings: $blankEn", blankEn.isEmpty())
        assertTrue("Blank HI strings: $blankHi", blankHi.isEmpty())
        assertTrue("Blank HI-Latn strings: $blankHinglish", blankHinglish.isEmpty())

        val checkedPrefixes = listOf("remedy_", "dream_drishti_", "dream_time_", "wallet_time_", "notif_", "biometric_")
        val strayDevanagariEn = enStrings
            .filterKeys { key -> checkedPrefixes.any { key.startsWith(it) } }
            .filterValues { devanagariRegex.containsMatchIn(it) }
            .keys
        assertFalse("English strings contain Devanagari: $strayDevanagariEn", strayDevanagariEn.isNotEmpty())

        val strayDevanagariHinglish = hinglishStrings
            .filterKeys { it !in nativeHindiLabelKeys }
            .filterValues { devanagariRegex.containsMatchIn(it) }
            .keys
        assertFalse("Hinglish (hi-Latn) strings contain Devanagari: $strayDevanagariHinglish", strayDevanagariHinglish.isNotEmpty())
    }
}
