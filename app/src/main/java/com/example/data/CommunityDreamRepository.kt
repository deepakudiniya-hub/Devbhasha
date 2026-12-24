package com.example.data

import android.content.Context
import android.util.Log
import com.example.ui.models.DreamCommentItem
import com.example.ui.models.PublicDreamItem
import com.example.ui.models.SadhakCommentSnippet
import com.example.utils.FirestoreProvider
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CommunityDreamRepository(context: Context) {

    private val db: FirebaseFirestore = FirestoreProvider.get(context)
    private val dreamsCollection = db.collection("public_dreams")

    companion object {
        private const val TAG = "CommunityDreamRepo"
        private const val MAX_AVATAR_ID_LEN = 32
        private const val MAX_PHOTO_URL_LEN = 1024

        @Volatile
        private var instance: CommunityDreamRepository? = null

        fun getInstance(context: Context): CommunityDreamRepository {
            return instance ?: synchronized(this) {
                instance ?: CommunityDreamRepository(context.applicationContext).also { instance = it }
            }
        }

        fun sanitizeAvatarId(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            return if (trimmed.startsWith("avatar_") && trimmed.length <= MAX_AVATAR_ID_LEN) trimmed else ""
        }

        fun sanitizePhotoUrl(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            return if (trimmed.startsWith("https://") && trimmed.length <= MAX_PHOTO_URL_LEN) trimmed else ""
        }
    }

    /**
     * Observes real-time stream of community dreams from public_dreams collection.
     * Public reads are enabled in Firestore rules so both guests and signed-in seekers
     * see live community dreams. Errors are logged and emitted as Result.failure rather
     * than silently masked with starter dreams.
     */
    fun observePublicDreams(currentUserId: String): Flow<Result<List<PublicDreamItem>>> = callbackFlow {
        val listenerRegistration = dreamsCollection
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    val firestoreCode = (error as? FirebaseFirestoreException)?.code?.name ?: "UNKNOWN"
                    Log.e(
                        TAG,
                        "Public dreams listener failed [code=$firestoreCode]: ${error.message}",
                        error
                    )
                    trySend(Result.failure(error))
                    close()
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val items = snapshot.documents.mapNotNull { doc ->
                        try {
                            val dreamId = doc.getString("dreamId") ?: doc.id
                            val userId = doc.getString("userId") ?: ""
                            val rawAuthorName = doc.getString("authorName")?.trim().orEmpty()
                            val authorCity = (doc.getString("authorCity") ?: doc.getString("city"))?.trim().orEmpty()
                            val authorAvatarId = sanitizeAvatarId(doc.getString("authorAvatarId"))
                            val authorPhotoUrl = sanitizePhotoUrl(doc.getString("authorPhotoUrl"))
                            var dreamText = doc.getString("dreamText") ?: ""
                            @Suppress("UNCHECKED_CAST")
                            var tags = (doc.get("tags") as? List<String>) ?: emptyList()
                            val timestamp = doc.getLong("timestamp")
                                ?: doc.getTimestamp("createdAt")?.toDate()?.time
                                ?: System.currentTimeMillis()
                            val likeCount = (doc.getLong("likeCount") ?: 0L).toInt()
                            val commentCount = (doc.getLong("commentCount") ?: 0L).toInt()

                            val isAnonymous = doc.getBoolean("isAnonymous") == true
                            val resolvedAuthorName = if (isAnonymous) {
                                "साधक भक्त"
                            } else if (rawAuthorName.isBlank() || rawAuthorName.equals("Anonymous", ignoreCase = true)) {
                                "Seeker"
                            } else {
                                rawAuthorName
                            }
                            val resolvedCity = if (isAnonymous) "" else authorCity

                            val topSadhakData = doc.get("topSadhakComment") as? Map<*, *>
                            val topSadhakComment = topSadhakData?.let {
                                val tsValue = when (val rawTs = it["timestamp"] ?: it["createdAt"]) {
                                    is Number -> rawTs.toLong()
                                    is Timestamp -> rawTs.toDate().time
                                    else -> 0L
                                }
                                SadhakCommentSnippet(
                                    commentId = it["commentId"]?.toString() ?: "",
                                    userId = (it["userId"] ?: it["sadhakId"])?.toString() ?: "",
                                    authorName = (it["authorName"] ?: it["sadhakName"])?.toString() ?: "Sadhak",
                                    text = it["text"]?.toString() ?: "",
                                    timestamp = tsValue,
                                    authorRole = it["authorRole"]?.toString() ?: "sadhak",
                                    authorAvatarId = sanitizeAvatarId(it["authorAvatarId"]?.toString()),
                                    authorPhotoUrl = sanitizePhotoUrl(it["authorPhotoUrl"]?.toString())
                                )
                            }

                            PublicDreamItem(
                                dreamId = dreamId,
                                userId = userId,
                                authorName = resolvedAuthorName,
                                authorCity = resolvedCity,
                                dreamText = dreamText,
                                tags = tags,
                                timestamp = timestamp,
                                likeCount = likeCount,
                                commentCount = commentCount,
                                isAnonymous = isAnonymous,
                                topSadhakComment = topSadhakComment,
                                authorAvatarId = if (isAnonymous) "" else authorAvatarId,
                                authorPhotoUrl = if (isAnonymous) "" else authorPhotoUrl
                            )
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed to parse dream document ${doc.id}: ${e.message}")
                            null
                        }
                    }

                    if (items.isEmpty()) {
                        trySend(Result.success(emptyList()))
                    } else {
                        trySend(Result.success(items))
                    }
                }
            }

        awaitClose {
            listenerRegistration.remove()
        }
    }

    /**
     * Observes comments for a specific dream in real-time.
     */
    fun observeComments(dreamId: String): Flow<List<DreamCommentItem>> = callbackFlow {
        val commentsRef = dreamsCollection.document(dreamId).collection("comments")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .limit(100)

        val listener = commentsRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(TAG, "Error observing comments for dream $dreamId: ${error.message}")
                trySend(emptyList())
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val comments = snapshot.documents.mapNotNull { doc ->
                    try {
                        val rawTs = doc.get("timestamp") ?: doc.get("createdAt")
                        val resolvedTs = when (rawTs) {
                            is Number -> rawTs.toLong()
                            is com.google.firebase.Timestamp -> rawTs.toDate().time
                            else -> System.currentTimeMillis()
                        }
                        DreamCommentItem(
                            commentId = doc.getString("commentId") ?: doc.id,
                            userId = doc.getString("userId") ?: "",
                            authorName = doc.getString("authorName") ?: "Seeker",
                            text = doc.getString("text") ?: "",
                            timestamp = resolvedTs,
                            authorRole = doc.getString("authorRole") ?: "user",
                            authorAvatarId = sanitizeAvatarId(doc.getString("authorAvatarId")),
                            authorPhotoUrl = sanitizePhotoUrl(doc.getString("authorPhotoUrl"))
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                trySend(comments)
            }
        }

        awaitClose {
            listener.remove()
        }
    }

    /**
     * Posts a new dream to public_dreams.
     */
    suspend fun postPublicDream(
        userId: String,
        authorName: String,
        dreamText: String,
        authorCity: String = "",
        customTags: List<String> = emptyList(),
        authorAvatarId: String = "",
        authorPhotoUrl: String = "",
        isAnonymous: Boolean = false
    ): Result<PublicDreamItem> {
        return try {
            val dreamId = UUID.randomUUID().toString()
            val finalAuthor = if (isAnonymous) {
                "साधक भक्त"
            } else {
                authorName.trim().takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) } ?: "Seeker"
            }
            val finalCity = if (isAnonymous) "" else authorCity.trim()
            val cleanAvatarId = if (isAnonymous) "" else sanitizeAvatarId(authorAvatarId)
            val cleanPhotoUrl = if (isAnonymous) "" else sanitizePhotoUrl(authorPhotoUrl)
            val detectedTags = autoDetectVedicTags(dreamText)
            val extractedTags = if (customTags.isNotEmpty()) {
                (customTags + detectedTags).distinct().take(4)
            } else {
                detectedTags
            }
            val now = System.currentTimeMillis()

            val dreamItem = PublicDreamItem(
                dreamId = dreamId,
                userId = userId,
                authorName = finalAuthor,
                authorCity = finalCity,
                dreamText = dreamText.trim(),
                tags = extractedTags,
                timestamp = now,
                likeCount = 0,
                commentCount = 0,
                isAnonymous = isAnonymous,
                authorAvatarId = cleanAvatarId,
                authorPhotoUrl = cleanPhotoUrl
            )

            val payload = hashMapOf<String, Any>(
                "dreamId" to dreamId,
                "userId" to userId,
                "authorName" to finalAuthor,
                "dreamText" to dreamText.trim(),
                "tags" to extractedTags,
                "timestamp" to now,
                "createdAt" to FieldValue.serverTimestamp(),
                "likeCount" to 0,
                "commentCount" to 0,
                "isAnonymous" to isAnonymous,
                "authorAvatarId" to cleanAvatarId,
                "authorPhotoUrl" to cleanPhotoUrl
            )
            if (finalCity.isNotBlank()) {
                payload["authorCity"] = finalCity
            }

            dreamsCollection.document(dreamId).set(payload).await()
            Result.success(dreamItem)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error posting public dream: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Toggles Pranam (Like) for a dream.
     * Cloud Function trigger onPublicDreamLikeWritten atomically updates likeCount on public_dreams/{dreamId}.
     */
    suspend fun togglePranamLike(dreamId: String, userId: String, isCurrentlyLiked: Boolean): Result<Boolean> {
        return try {
            val dreamDocRef = dreamsCollection.document(dreamId)
            val likeDocRef = dreamDocRef.collection("likes").document(userId)

            if (isCurrentlyLiked) {
                likeDocRef.delete().await()
            } else {
                likeDocRef.set(mapOf("userId" to userId, "timestamp" to System.currentTimeMillis())).await()
            }

            Result.success(!isCurrentlyLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling like for dream $dreamId: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Checks if current user has liked a dream.
     */
    suspend fun isDreamLikedByUser(dreamId: String, userId: String): Boolean {
        return try {
            val authUser = FirebaseAuth.getInstance().currentUser
            if (authUser == null || authUser.isAnonymous || userId.isBlank() || userId == "guest_explorer") {
                return false
            }
            val snap = dreamsCollection.document(dreamId).collection("likes").document(userId).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Posts a comment to public_dreams/{dreamId}/comments sub-collection.
     * Cloud Function trigger onPublicDreamCommentWritten atomically updates commentCount and topSadhakComment.
     */
    suspend fun postComment(
        dreamId: String,
        userId: String,
        authorName: String,
        text: String,
        authorRole: String = "user",
        authorAvatarId: String = "",
        authorPhotoUrl: String = ""
    ): Result<DreamCommentItem> {
        return try {
            val commentId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val cleanAvatarId = sanitizeAvatarId(authorAvatarId)
            val cleanPhotoUrl = sanitizePhotoUrl(authorPhotoUrl)
            val commentDocRef = dreamsCollection.document(dreamId).collection("comments").document(commentId)

            val commentItem = DreamCommentItem(
                commentId = commentId,
                userId = userId,
                authorName = authorName.ifBlank { if (authorRole == "sadhak") "Sadhak" else "Seeker" },
                text = text.trim(),
                timestamp = now,
                authorRole = authorRole,
                authorAvatarId = cleanAvatarId,
                authorPhotoUrl = cleanPhotoUrl
            )

            val commentPayload = hashMapOf<String, Any>(
                "userId" to userId,
                "authorName" to commentItem.authorName,
                "text" to text.trim(),
                "timestamp" to now,
                "authorRole" to authorRole,
                "authorAvatarId" to cleanAvatarId,
                "authorPhotoUrl" to cleanPhotoUrl
            )

            commentDocRef.set(commentPayload).await()

            Result.success(commentItem)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error posting comment for dream $dreamId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deletePublicDream(dreamId: String): Result<Unit> {
        return try {
            dreamsCollection.document(dreamId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting public dream $dreamId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(dreamId: String, commentId: String): Result<Unit> {
        return try {
            dreamsCollection.document(dreamId).collection("comments").document(commentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting comment $commentId on dream $dreamId: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Auto-detects spiritual & Vedic tags from text for structured community discovery.
     */
    private fun autoDetectVedicTags(text: String): List<String> {
        val detected = mutableListOf<String>()
        val lower = text.lowercase()

        val keywordToTag = mapOf(
            "शिव" to "Lord Shiva",
            "shiva" to "Lord Shiva",
            "मंदिर" to "Temple Vision",
            "temple" to "Temple Vision",
            "सर्प" to "Serpent",
            "snake" to "Serpent",
            "जल" to "Sacred Water",
            "water" to "Sacred Water",
            "गंगा" to "Holy Ganga",
            "ganga" to "Holy Ganga",
            "सूर्य" to "Surya Deva",
            "sun" to "Surya Deva",
            "चन्द्र" to "Chandra",
            "moon" to "Chandra",
            "दीपक" to "Sacred Flame",
            "diya" to "Sacred Flame",
            "गाय" to "Gau Mata",
            "cow" to "Gau Mata",
            "उड़ान" to "Flight / Sky",
            "flying" to "Flight / Sky",
            "पितृ" to "Ancestors",
            "ancestor" to "Ancestors",
            "कमल" to "Sacred Lotus",
            "lotus" to "Sacred Lotus"
        )

        for ((key, tag) in keywordToTag) {
            if (lower.contains(key) && !detected.contains(tag)) {
                detected.add(tag)
                if (detected.size >= 4) break
            }
        }

        if (detected.isEmpty()) {
            detected.add("Dream Vision")
        }

        return detected
    }
}
