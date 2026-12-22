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
    private var lastObservedUid: String? = null

    init {
        syncUserSession(userSession.getUserId())
    }

    private fun resolveActiveUid(fallbackUserId: String = userSession.getUserId()): String {
        val firebaseUid = runCatching {
            FirebaseAuth.getInstance().currentUser
                ?.takeIf { !it.isAnonymous }
                ?.uid
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
        if (firebaseUid != null) return firebaseUid
        return fallbackUserId.takeIf { it.isNotBlank() && it != "guest_explorer" }.orEmpty()
    }

    fun syncUserSession(userId: String) {
        val resolvedUid = resolveActiveUid(userId)
        if (lastObservedUid == resolvedUid && dreamsJob?.isActive == true) {
            return
        }
        lastObservedUid = resolvedUid
        observeDreams(resolvedUid)
        if (resolvedUid.isNotBlank()) {
            loadSeekerCity(resolvedUid)
        } else {
            cachedSeekerCity = ""
        }
    }

    private fun loadSeekerCity(userId: String) {
        val targetUid = resolveActiveUid(userId)
        if (targetUid.isBlank()) return
        com.example.utils.FirestoreProvider.get(getApplication())
            .collection("users")
            .document(targetUid)
            .get()
            .addOnSuccessListener { doc ->
                val raw = doc.getString("cityStateCountry")
                    ?: doc.getString("city")
                    ?: ""
                val city = raw.split(",").firstOrNull()?.trim().orEmpty()
                if (city.isNotBlank()) cachedSeekerCity = city
            }
    }

    fun retryLoadDreams() {
        val resolvedUid = resolveActiveUid()
        lastObservedUid = resolvedUid
        observeDreams(resolvedUid)
        if (resolvedUid.isNotBlank()) {
            loadSeekerCity(resolvedUid)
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
                    Log.e("CommunityDreamVM", "observeDreams failed [code=${code ?: "UNKNOWN"}]: ${err.message}", err)
                    val retryMsg = if (!code.isNullOrBlank()) {
                        "Unable to load live community dreams ($code). Tap Retry."
                    } else {
                        "Unable to load live community dreams. Tap Retry."
                    }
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
            _uiState.update { current ->
                if (current.userLikes.isEmpty()) current
                else current.copy(
                    userLikes = emptySet(),
                    dreams = current.dreams.map { it.copy(isLikedByMe = false) }
                )
            }
            return
        }

        likesJob = viewModelScope.launch {
            val realDreamIds = dreamList
                .map { it.dreamId }
                .filterNot { it.startsWith("starter_dream_") }
            val fetchedLikes = if (realDreamIds.isEmpty()) {
                emptySet()
            } else {
                coroutineScope {
                    realDreamIds.map { dreamId ->
                        async {
                            if (repository.isDreamLikedByUser(dreamId, resolvedUid)) dreamId else null
                        }
                    }.awaitAll().filterNotNull().toSet()
                }
            }
            _uiState.update { current ->
                current.copy(
                    userLikes = fetchedLikes,
                    dreams = current.dreams.map { dream ->
                        dream.copy(isLikedByMe = fetchedLikes.contains(dream.dreamId))
                    }
                )
            }
        }
    }

    fun postDream(
        dreamText: String,
        selectedCategory: String = "",
        onSuccess: () -> Unit
    ) {
        val trimmed = dreamText.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please describe your dream") }
            return
        }

        val authUid = resolveActiveUid()
        if (authUid.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please sign in to share your dream") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPostingDream = true, errorMessage = null) }
            val authorName = userSession.getUserName()
                .trim()
                .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
                ?: "Seeker"
            val customTags = if (selectedCategory.isNotBlank()) listOf(selectedCategory.trim()) else emptyList()

            val result = repository.postPublicDream(
                userId = authUid,
                authorName = authorName,
                dreamText = trimmed,
                authorCity = cachedSeekerCity,
                customTags = customTags
            )

            result.onSuccess {
                com.example.utils.AnalyticsHelper.logDreamRecorded(
                    source = "community_dream_feed",
                    isAnonymous = false,
                    categoryTag = selectedCategory
                )
                _uiState.update {
                    it.copy(
                        isPostingDream = false,
                        postSuccessMessage = "Dream shared for Vedic Drishti"
                    )
                }
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPostingDream = false,
                        errorMessage = err.localizedMessage ?: "Failed to share dream"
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
        val isCurrentlyLiked = _uiState.value.userLikes.contains(dream.dreamId)

        // Optimistic UI update
        val updatedLikes = _uiState.value.userLikes.toMutableSet().apply {
            if (isCurrentlyLiked) remove(dream.dreamId) else add(dream.dreamId)
        }
        val updatedDreams = _uiState.value.dreams.map {
            if (it.dreamId == dream.dreamId) {
                it.copy(
                    isLikedByMe = !isCurrentlyLiked,
                    likeCount = if (isCurrentlyLiked) maxOf(0, it.likeCount - 1) else it.likeCount + 1
                )
            } else it
        }

        _uiState.update { it.copy(dreams = updatedDreams, userLikes = updatedLikes) }

        viewModelScope.launch {
            val result = repository.togglePranamLike(dream.dreamId, authUid, isCurrentlyLiked)
            result.onFailure {
                // Revert on failure
                val revertedLikes = _uiState.value.userLikes.toMutableSet().apply {
                    if (isCurrentlyLiked) add(dream.dreamId) else remove(dream.dreamId)
                }
                val revertedDreams = _uiState.value.dreams.map {
                    if (it.dreamId == dream.dreamId) {
                        it.copy(isLikedByMe = isCurrentlyLiked, likeCount = dream.likeCount)
                    } else it
                }
                _uiState.update { it.copy(dreams = revertedDreams, userLikes = revertedLikes) }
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
            val authorName = if (authorRole == "sadhak") {
                "Verified Sadhak"
            } else {
                userSession.getUserName().ifBlank { "Seeker" }
            }

            val result = repository.postComment(
                dreamId = dream.dreamId,
                userId = authUid,
                authorName = authorName,
                text = trimmed,
                authorRole = authorRole
            )

            result.onSuccess {
                _uiState.update { it.copy(isPostingComment = false) }
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPostingComment = false,
                        errorMessage = err.localizedMessage ?: "Failed to post comment"
                    )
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
