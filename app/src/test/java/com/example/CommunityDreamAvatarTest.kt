package com.example

import com.example.data.CommunityDreamRepository
import com.example.ui.models.DreamCommentItem
import com.example.ui.models.PublicDreamItem
import com.example.ui.models.SadhakCommentSnippet
import org.junit.Assert.assertEquals
import org.junit.Test

class CommunityDreamAvatarTest {

    @Test
    fun sanitizeAvatarId_acceptsValidPresetAndRejectsInvalidValues() {
        assertEquals("avatar_03", CommunityDreamRepository.sanitizeAvatarId("  avatar_03  "))
        assertEquals("", CommunityDreamRepository.sanitizeAvatarId(""))
        assertEquals("", CommunityDreamRepository.sanitizeAvatarId(null))
        assertEquals("", CommunityDreamRepository.sanitizeAvatarId("monogram"))
        assertEquals("", CommunityDreamRepository.sanitizeAvatarId("avatar_" + "a".repeat(30)))
    }

    @Test
    fun sanitizePhotoUrl_acceptsHttpsWithinLimitAndRejectsUnsafeUrls() {
        val validUrl = "https://firebasestorage.googleapis.com/v0/b/demo/o/avatar.jpg"
        assertEquals(validUrl, CommunityDreamRepository.sanitizePhotoUrl(" $validUrl "))
        assertEquals("", CommunityDreamRepository.sanitizePhotoUrl("http://example.com/a.jpg"))
        assertEquals("", CommunityDreamRepository.sanitizePhotoUrl("javascript:alert(1)"))
        assertEquals("", CommunityDreamRepository.sanitizePhotoUrl("https://example.com/" + "a".repeat(1020)))
        assertEquals("", CommunityDreamRepository.sanitizePhotoUrl(null))
    }

    @Test
    fun dreamModels_defaultAvatarFieldsToEmptyString() {
        val snippet = SadhakCommentSnippet()
        val dream = PublicDreamItem()
        val comment = DreamCommentItem()
        assertEquals("", snippet.authorAvatarId)
        assertEquals("", snippet.authorPhotoUrl)
        assertEquals("", dream.authorAvatarId)
        assertEquals("", dream.authorPhotoUrl)
        assertEquals("", comment.authorAvatarId)
        assertEquals("", comment.authorPhotoUrl)
    }
}
