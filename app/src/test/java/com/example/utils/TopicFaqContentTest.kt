package com.example.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TopicFaqContentTest {

    private val expectedTopicIds = listOf("family", "wealth", "negativity", "pitrdosh", "health")
    private val devanagariRegex = Regex("[\\u0900-\\u097F]")

    @Test
    fun allExpectedTopicsExist() {
        assertEquals(expectedTopicIds, TopicFaqContent.topicIds)
        expectedTopicIds.forEach { topicId ->
            assertNotNull("Missing topic: $topicId", TopicFaqContent.get(topicId))
        }
    }

    @Test
    fun everyTopicHasTenNonBlankItemsInBothLanguages() {
        expectedTopicIds.forEach { topicId ->
            val topic = requireNotNull(TopicFaqContent.get(topicId))
            assertTrue("titleHi blank for $topicId", topic.titleHi.isNotBlank())
            assertTrue("subtitleHi blank for $topicId", topic.subtitleHi.isNotBlank())
            assertTrue("titleEn blank for $topicId", topic.titleEn.isNotBlank())
            assertTrue("subtitleEn blank for $topicId", topic.subtitleEn.isNotBlank())
            assertEquals("HI count mismatch for $topicId", 10, topic.items.size)
            assertEquals("EN count mismatch for $topicId", 10, topic.itemsEn.size)

            topic.items.forEachIndexed { idx, item ->
                assertTrue("HI Q blank for $topicId[$idx]", item.question.isNotBlank())
                assertTrue("HI A blank for $topicId[$idx]", item.answer.isNotBlank())
            }
            topic.itemsEn.forEachIndexed { idx, item ->
                assertTrue("EN Q blank for $topicId[$idx]", item.question.isNotBlank())
                assertTrue("EN A blank for $topicId[$idx]", item.answer.isNotBlank())
            }
        }
    }

    @Test
    fun englishContentContainsNoDevanagariCharacters() {
        expectedTopicIds.forEach { topicId ->
            val topic = requireNotNull(TopicFaqContent.get(topicId))
            assertFalse("titleEn contains Devanagari for $topicId", devanagariRegex.containsMatchIn(topic.titleEn))
            assertFalse("subtitleEn contains Devanagari for $topicId", devanagariRegex.containsMatchIn(topic.subtitleEn))
            topic.itemsEn.forEachIndexed { idx, item ->
                assertFalse("EN Q contains Devanagari for $topicId[$idx]", devanagariRegex.containsMatchIn(item.question))
                assertFalse("EN A contains Devanagari for $topicId[$idx]", devanagariRegex.containsMatchIn(item.answer))
            }
        }
    }

    @Test
    fun languageHelpersReturnMatchingLocaleContent() {
        expectedTopicIds.forEach { topicId ->
            val topic = requireNotNull(TopicFaqContent.get(topicId))
            assertEquals(topic.titleHi, topic.title(isHindi = true))
            assertEquals(topic.titleEn, topic.title(isHindi = false))
            assertEquals(topic.subtitleHi, topic.subtitle(isHindi = true))
            assertEquals(topic.subtitleEn, topic.subtitle(isHindi = false))
            assertEquals(topic.items, topic.items(isHindi = true))
            assertEquals(topic.itemsEn, topic.items(isHindi = false))

            assertEquals(topic.titleHi, TopicFaqContent.title(topicId, isHindi = true))
            assertEquals(topic.titleEn, TopicFaqContent.title(topicId, isHindi = false))
            assertEquals(topic.subtitleHi, TopicFaqContent.subtitle(topicId, isHindi = true))
            assertEquals(topic.subtitleEn, TopicFaqContent.subtitle(topicId, isHindi = false))
            assertEquals(topic.items, TopicFaqContent.items(topicId, isHindi = true))
            assertEquals(topic.itemsEn, TopicFaqContent.items(topicId, isHindi = false))
        }
    }

    @Test
    fun unknownTopicReturnsSafeFallbacks() {
        assertNull(TopicFaqContent.get("unknown_topic"))
        assertEquals("unknown_topic", TopicFaqContent.title("unknown_topic", isHindi = true))
        assertEquals("unknown_topic", TopicFaqContent.title("unknown_topic", isHindi = false))
        assertEquals("", TopicFaqContent.subtitle("unknown_topic", isHindi = false))
        assertTrue(TopicFaqContent.items("unknown_topic", isHindi = true).isEmpty())
        assertTrue(TopicFaqContent.items("unknown_topic", isHindi = false).isEmpty())
    }
}
