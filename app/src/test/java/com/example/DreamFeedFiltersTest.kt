package com.example

import com.example.ui.models.PublicDreamItem
import com.example.ui.models.SadhakCommentSnippet
import com.example.ui.screens.DreamTopicFilter
import com.example.ui.screens.dreamMatchesQuery
import com.example.ui.screens.dreamMatchesTopicFilter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamFeedFiltersTest {

    private val templeDream = PublicDreamItem(
        dreamId = "d_temple",
        authorName = "Aarav",
        authorCity = "Jaipur",
        dreamText = "I walked into a glowing Shiva temple at dawn",
        tags = listOf("shiva", "dawn"),
        topSadhakComment = SadhakCommentSnippet(
            commentId = "c1",
            authorName = "Pandit Sharma",
            text = "Shubh sanket indicating inner clarity"
        )
    )

    private val waterDreamHi = PublicDreamItem(
        dreamId = "d_water_hi",
        authorName = "Meera",
        authorCity = "Varanasi",
        dreamText = "सपने में शांत गंगा नदी में स्नान किया",
        tags = listOf("गंगा")
    )

    private val ancestorsDream = PublicDreamItem(
        dreamId = "d_ancestors",
        authorName = "Rohan",
        authorCity = "Lucknow",
        dreamText = "My grandfather smiled and blessed me in the courtyard"
    )

    private val natureDream = PublicDreamItem(
        dreamId = "d_nature",
        authorName = "Kavya",
        authorCity = "Indore",
        dreamText = "Saw a white lotus blooming beside a cobra"
    )

    @Test
    fun topicFilterAllMatchesEveryDream() {
        assertTrue(dreamMatchesTopicFilter(templeDream, DreamTopicFilter.ALL))
        assertTrue(dreamMatchesTopicFilter(waterDreamHi, DreamTopicFilter.ALL))
        assertTrue(dreamMatchesTopicFilter(ancestorsDream, DreamTopicFilter.ALL))
    }

    @Test
    fun topicFilterSavedMatchesOnlyBookmarkedIds() {
        val savedIds = setOf("d_temple", "d_nature")
        assertTrue(dreamMatchesTopicFilter(templeDream, DreamTopicFilter.SAVED, savedIds))
        assertTrue(dreamMatchesTopicFilter(natureDream, DreamTopicFilter.SAVED, savedIds))
        assertFalse(dreamMatchesTopicFilter(waterDreamHi, DreamTopicFilter.SAVED, savedIds))
        assertFalse(dreamMatchesTopicFilter(templeDream, DreamTopicFilter.SAVED, emptySet()))
    }

    @Test
    fun topicFilterDrishtiMatchesOnlyDreamsWithSadhakComment() {
        assertTrue(dreamMatchesTopicFilter(templeDream, DreamTopicFilter.DRISHTI))
        assertFalse(dreamMatchesTopicFilter(waterDreamHi, DreamTopicFilter.DRISHTI))
    }

    @Test
    fun topicFilterKeywordsWorkInEnglishAndHindi() {
        assertTrue(dreamMatchesTopicFilter(templeDream, DreamTopicFilter.TEMPLE))
        assertFalse(dreamMatchesTopicFilter(templeDream, DreamTopicFilter.WATER))

        assertTrue(dreamMatchesTopicFilter(waterDreamHi, DreamTopicFilter.WATER))
        assertFalse(dreamMatchesTopicFilter(waterDreamHi, DreamTopicFilter.TEMPLE))

        assertTrue(dreamMatchesTopicFilter(ancestorsDream, DreamTopicFilter.ANCESTORS))
        assertTrue(dreamMatchesTopicFilter(natureDream, DreamTopicFilter.NATURE))
    }

    @Test
    fun queryFilterMatchesBlankTextAuthorCityTagsAndDrishti() {
        assertTrue(dreamMatchesQuery(templeDream, ""))
        assertTrue(dreamMatchesQuery(templeDream, "   "))
        assertTrue(dreamMatchesQuery(templeDream, "SHIVA TEMPLE"))
        assertTrue(dreamMatchesQuery(templeDream, "aarav"))
        assertTrue(dreamMatchesQuery(templeDream, "jaipur"))
        assertTrue(dreamMatchesQuery(templeDream, "dawn"))
        assertTrue(dreamMatchesQuery(templeDream, "inner clarity"))
        assertTrue(dreamMatchesQuery(waterDreamHi, "गंगा"))
        assertFalse(dreamMatchesQuery(waterDreamHi, "mountain"))
    }
}
