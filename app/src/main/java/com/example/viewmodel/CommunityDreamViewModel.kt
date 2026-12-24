package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CommunityDreamRepository
import com.example.ui.models.DreamCommentItem
import com.example.ui.models.PublicDreamItem
import com.example.utils.UserSession
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CommunityDreamUiState(
    val dreams: List<PublicDreamItem> = emptyList(),
    val isLoading: Boolean = true,
    val feedLoadError: String? = null,
    val isPostingDream: Boolean = false,
    val postSuccessMessage: String? = null,
    val errorMessage: String? = null,
    val activeCommentsDream: PublicDreamItem? = null,
    val activeComments: List<DreamCommentItem> = emptyList(),
    val isLoadingComments: Boolean = false,
    val isPostingComment: Boolean = false,
    val userLikes: Set<String> = emptySet()
)

class CommunityDreamViewModel(
    application: Application,
    private val repository: CommunityDreamRepository
) : AndroidViewModel(application) {

    private val userSession = UserSession(application)
    private val _uiState = MutableStateFlow(CommunityDreamUiState())
    val uiState: StateFlow<CommunityDreamUiState> = _uiState.asStateFlow()

    private var dreamsJob: Job? = null
    private var likesJob: Job? = null
    private var commentsJob: Job? = null

    private var cachedSeekerCity: String = ""
    private var cachedSeekerPhotoUrl: String = ""
    private var lastObservedUid: String? = null
    private val checkedLikeDreamIds = mutableSetOf<String>()
    private val inFlightLikeToggleIds = mutableSetOf<String>()

    init {
        syncUserSession(userSession.getUserId())
    }

    private fun resolveActiveUid(): String {
        return runCatching {
            FirebaseAuth.getInstance().currentUser
                ?.takeIf { !it.isAnonymous }
                ?.uid
                ?.takeIf { it.isNotBlank() && it != "guest_explorer" }
        }.getOrNull().orEmpty()
    }

    fun syncUserSession(@Suppress("UNUSED_PARAMETER") userId: String) {
        val resolvedUid = resolveActiveUid()
        if (lastObservedUid == resolvedUid && dreamsJob?.isActive == true && _uiState.value.feedLoadError == null) {
            return
        }
        val uidChanged = lastObservedUid != resolvedUid
        lastObservedUid = resolvedUid
        cachedSeekerCity = ""
        cachedSeekerPhotoUrl = ""
        checkedLikeDreamIds.clear()
        inFlightLikeToggleIds.clear()
        if (uidChanged) {
            _uiState.update { current ->
                current.copy(
                    userLikes = emptySet(),
                    dreams = current.dreams.map { it.copy(isLikedByMe = false) }
                )
            }
        }
        observeDreams(resolvedUid)
        if (resolvedUid.isNotBlank()) {
            loadSeekerProfileMeta(resolvedUid)
        }
    }

    private fun loadSeekerProfileMeta(targetUid: String) {
        if (targetUid.isBlank()) return
        com.example.utils.FirestoreProvider.get(getApplication())
            .collection("users")
            .document(targetUid)
            .get()
            .addOnSuccessListener { doc ->
                if (lastObservedUid != targetUid) return@addOnSuccessListener
                val raw = doc.getString("cityStateCountry")
                    ?: doc.getString("city")
                    ?: ""
                val city = raw.split(",").firstOrNull()?.trim().orEmpty()
                if (city.isNotBlank()) cachedSeekerCity = city
                val rawPhoto = doc.getString("avatarUrl")?.takeIf { it.isNotBlank() }
                    ?: doc.getString("photoUrl")
                cachedSeekerPhotoUrl = CommunityDreamRepository.sanitizePhotoUrl(rawPhoto)
            }
            .addOnFailureListener { err ->
                Log.w("CommunityDreamVM", "loadSeekerProfileMeta failed for $targetUid: ${err.message}")
            }
    }

    fun retryLoadDreams() {
        val resolvedUid = resolveActiveUid()
        lastObservedUid = resolvedUid
        checkedLikeDreamIds.clear()
        observeDreams(resolvedUid)
        if (resolvedUid.isNotBlank()) {
            loadSeekerProfileMeta(resolvedUid)
        }
    }

    private fun observeDreams(resolvedUid: String) {
        dreamsJob?.cancel()
        likesJob?.cancel()
        dreamsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = it.dreams.isEmpty(),
                    feedLoadError = null
                )
            }
            repository.observePublicDreams(resolvedUid).collect { result ->
                result.onSuccess { dreamList ->
                    val existingLikes = _uiState.value.userLikes
                    val immediateDreams = dreamList.map { dream ->
                        dream.copy(isLikedByMe = existingLikes.contains(dream.dreamId))
                    }

                    _uiState.update { current ->
                        current.copy(
                            dreams = immediateDreams,
                            isLoading = false,
                            feedLoadError = null
                        )
                    }

                    refreshLikesInBackground(dreamList, resolvedUid)
                }.onFailure { err ->
                    val code = (err as? FirebaseFirestoreException)?.code?.name
                    val isPermissionDenied = code == "PERMISSION_DENIED"
                    if (isPermissionDenied) {
                        Log.e(
                            "CommunityDreamVM",
                            "observeDreams failed [code=PERMISSION_DENIED]: Verify firestore.rules are deployed to named DB and App Check debug token is registered if enforcement is enabled.",
                            err
                        )
                    } else {
                        Log.e("CommunityDreamVM", "observeDreams failed [code=${code ?: "UNKNOWN"}]: ${err.message}", err)
                    }
                    val retryMsg = "Unable to load live community dreams. Tap Retry."
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            feedLoadError = retryMsg
                        )
                    }
                }
            }
        }
    }

    private fun refreshLikesInBackground(dreamList: List<PublicDreamItem>, resolvedUid: String) {
        likesJob?.cancel()
        if (resolvedUid.isBlank()) {
            checkedLikeDreamIds.clear()
            _uiState.update { current ->
                if (current.userLikes.isEmpty()) current
                else current.copy(
                    userLikes = emptySet(),
                    dreams = current.dreams.map { it.copy(isLikedByMe = false) }
                )
            }
            return
        }

        val uncheckedDreamIds = dreamList
            .map { it.dreamId }
            .filter { it.isNotBlank() && !checkedLikeDreamIds.contains(it) && !inFlightLikeToggleIds.contains(it) }
        if (uncheckedDreamIds.isEmpty()) return

        likesJob = viewModelScope.launch {
            val fetchedMap = coroutineScope {
                uncheckedDreamIds.map { dreamId ->
                    async { dreamId to repository.isDreamLikedByUser(dreamId, resolvedUid) }
                }.awaitAll().toMap()
            }
            if (lastObservedUid != resolvedUid) return@launch
            checkedLikeDreamIds.addAll(fetchedMap.keys)
            _uiState.update { current ->
                val updatedLikes = current.userLikes.toMutableSet()
                for ((dreamId, liked) in fetchedMap) {
                    if (inFlightLikeToggleIds.contains(dreamId)) continue
                    if (liked) updatedLikes.add(dreamId) else updatedLikes.remove(dreamId)
                }
                current.copy(
                    userLikes = updatedLikes,
                    dreams = current.dreams.map { dream ->
                        dream.copy(isLikedByMe = updatedLikes.contains(dream.dreamId))
                    }
                )
            }
        }
    }

    fun postDream(
        dreamText: String,
        isAnonymous: Boolean = false,
        onSuccess: () -> Unit
    ) {
        if (_uiState.value.isPostingDream) return
        val trimmed = dreamText.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please describe your dream") }
            return
        }
        val words = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (trimmed.length < 10 || words.size < 2) {
            _uiState.update {
                it.copy(errorMessage = "Please describe your dream in a few words (at least 10 characters)")
            }
            return
        }

        val authUid = resolveActiveUid()
        if (authUid.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please sign in to share your dream") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPostingDream = true, errorMessage = null) }
            val authorName = if (isAnonymous) {
                "साधक भक्त"
            } else {
                userSession.getUserName()
                    .trim()
                    .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
                    ?: "Seeker"
            }
            val authorAvatarId = if (isAnonymous) "" else CommunityDreamRepository.sanitizeAvatarId(userSession.getAvatarId())
            val authorPhotoUrl = if (isAnonymous) "" else cachedSeekerPhotoUrl

            val result = repository.postPublicDream(
                userId = authUid,
                authorName = authorName,
                dreamText = trimmed,
                authorCity = if (isAnonymous) "" else cachedSeekerCity,
                authorAvatarId = authorAvatarId,
                authorPhotoUrl = authorPhotoUrl,
                isAnonymous = isAnonymous
            )

            result.onSuccess {
                com.example.utils.AnalyticsHelper.logDreamRecorded(
                    source = "community_dream_feed",
                    isAnonymous = isAnonymous,
                    categoryTag = ""
                )
                _uiState.update {
                    it.copy(
                        isPostingDream = false,
                        postSuccessMessage = "Dream shared for Vedic Drishti"
                    )
                }
                onSuccess()
            }.onFailure { err ->
                android.util.Log.w("CommunityDreamVM", "Failed to share dream", err)
                _uiState.update {
                    it.copy(
                        isPostingDream = false,
                        errorMessage = "Failed to share dream"
                    )
                }
            }
        }
    }

    fun togglePranamLike(dream: PublicDreamItem) {
        val authUid = resolveActiveUid()
        if (authUid.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please sign in to acknowledge dreams") }
            return
        }
        if (!inFlightLikeToggleIds.add(dream.dreamId)) return

        val isCurrentlyLiked = _uiState.value.userLikes.contains(dream.dreamId)
        val optimisticDelta = if (isCurrentlyLiked) -1 else 1
        val revertDelta = -optimisticDelta

        // Optimistic UI update
        _uiState.update { current ->
            val updatedLikes = current.userLikes.toMutableSet().apply {
                if (isCurrentlyLiked) remove(dream.dreamId) else add(dream.dreamId)
            }
            val updatedDreams = current.dreams.map {
                if (it.dreamId == dream.dreamId) {
                    it.copy(
                        isLikedByMe = !isCurrentlyLiked,
                        likeCount = maxOf(0, it.likeCount + optimisticDelta)
                    )
                } else it
            }
            current.copy(dreams = updatedDreams, userLikes = updatedLikes)
        }

        viewModelScope.launch {
            try {
                val result = repository.togglePranamLike(dream.dreamId, authUid, isCurrentlyLiked)
                if (lastObservedUid != authUid) return@launch
                result.onSuccess {
                    checkedLikeDreamIds.add(dream.dreamId)
                }.onFailure { err ->
                    android.util.Log.w("CommunityDreamVM", "Failed to update acknowledgement", err)
                    // Revert by delta so concurrent likeCount updates are preserved.
                    _uiState.update { current ->
                        val revertedLikes = current.userLikes.toMutableSet().apply {
                            if (isCurrentlyLiked) add(dream.dreamId) else remove(dream.dreamId)
                        }
                        val revertedDreams = current.dreams.map {
                            if (it.dreamId == dream.dreamId) {
                                it.copy(
                                    isLikedByMe = isCurrentlyLiked,
                                    likeCount = maxOf(0, it.likeCount + revertDelta)
                                )
                            } else it
                        }
                        current.copy(
                            dreams = revertedDreams,
                            userLikes = revertedLikes,
                            errorMessage = "Failed to update acknowledgement"
                        )
                    }
                }
            } finally {
                if (lastObservedUid == authUid) {
                    inFlightLikeToggleIds.remove(dream.dreamId)
                }
            }
        }
    }

    fun openCommentsSheet(dream: PublicDreamItem) {
        commentsJob?.cancel()
        _uiState.update {
            it.copy(
                activeCommentsDream = dream,
                isLoadingComments = true,
                activeComments = emptyList()
            )
        }

        commentsJob = viewModelScope.launch {
            repository.observeComments(dream.dreamId).collect { comments ->
                _uiState.update {
                    it.copy(
                        activeComments = comments,
                        isLoadingComments = false
                    )
                }
            }
        }
    }

    fun closeCommentsSheet() {
        commentsJob?.cancel()
        _uiState.update { it.copy(activeCommentsDream = null, activeComments = emptyList()) }
    }

    fun postComment(
        text: String,
        authorRole: String = "user",
        onSuccess: () -> Unit
    ) {
        if (_uiState.value.isPostingComment) return
        val dream = _uiState.value.activeCommentsDream ?: return
        val trimmed = text.trim()
        if (trimmed.isBlank()) return

        val authUid = resolveActiveUid()
        if (authUid.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please sign in to post comments") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPostingComment = true) }
            val sessionDisplayName = userSession.getUserName().trim()
            val authorName = if (authorRole == "sadhak") {
                sessionDisplayName.ifBlank { "Sadhak" }
            } else {
                sessionDisplayName.ifBlank { "Seeker" }
            }

            val authorAvatarId = CommunityDreamRepository.sanitizeAvatarId(userSession.getAvatarId())
            val authorPhotoUrl = cachedSeekerPhotoUrl

            val result = repository.postComment(
                dreamId = dream.dreamId,
                userId = authUid,
                authorName = authorName,
                text = trimmed,
                authorRole = authorRole,
                authorAvatarId = authorAvatarId,
                authorPhotoUrl = authorPhotoUrl
            )

            result.onSuccess {
                _uiState.update { it.copy(isPostingComment = false) }
                onSuccess()
            }.onFailure { err ->
                android.util.Log.w("CommunityDreamVM", "Failed to post comment", err)
                _uiState.update {
                    it.copy(
                        isPostingComment = false,
                        errorMessage = "Failed to post comment"
                    )
                }
            }
        }
    }

    fun deleteDream(
        dreamId: String,
        onSuccess: () -> Unit = {}
    ) {
        val authUid = resolveActiveUid()
        if (authUid.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please sign in to delete your dream") }
            return
        }
        val target = _uiState.value.dreams.find { it.dreamId == dreamId }
        if (target != null && target.userId != authUid) {
            _uiState.update { it.copy(errorMessage = "You can only delete your own dreams") }
            return
        }
        viewModelScope.launch {
            val result = repository.deletePublicDream(dreamId)
            result.onSuccess {
                checkedLikeDreamIds.remove(dreamId)
                val closingActive = _uiState.value.activeCommentsDream?.dreamId == dreamId
                if (closingActive) commentsJob?.cancel()
                _uiState.update { current ->
                    current.copy(
                        dreams = current.dreams.filterNot { it.dreamId == dreamId },
                        userLikes = current.userLikes - dreamId,
                        activeCommentsDream = if (closingActive) null else current.activeCommentsDream,
                        activeComments = if (closingActive) emptyList() else current.activeComments,
                        postSuccessMessage = "Dream deleted"
                    )
                }
                onSuccess()
            }.onFailure { err ->
                android.util.Log.w("CommunityDreamVM", "Failed to delete dream", err)
                _uiState.update {
                    it.copy(errorMessage = "Failed to delete dream")
                }
            }
        }
    }

    fun deleteComment(
        dreamId: String,
        commentId: String,
        onSuccess: () -> Unit = {}
    ) {
        val authUid = resolveActiveUid()
        if (authUid.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please sign in to delete your reply") }
            return
        }
        val target = _uiState.value.activeComments.find { it.commentId == commentId }
        if (target != null && target.userId != authUid) {
            _uiState.update { it.copy(errorMessage = "You can only delete your own replies") }
            return
        }
        viewModelScope.launch {
            val result = repository.deleteComment(dreamId, commentId)
            result.onSuccess {
                _uiState.update { current ->
                    current.copy(
                        activeComments = current.activeComments.filterNot { it.commentId == commentId },
                        postSuccessMessage = "Reply deleted"
                    )
                }
                onSuccess()
            }.onFailure { err ->
                android.util.Log.w("CommunityDreamVM", "Failed to delete reply", err)
                _uiState.update {
                    it.copy(errorMessage = "Failed to delete reply")
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(postSuccessMessage = null, errorMessage = null) }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val repo = CommunityDreamRepository.getInstance(application)
            return CommunityDreamViewModel(application, repo) as T
        }
    }
}
