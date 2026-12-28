package com.example.ui.screens

import android.app.Application
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.SwapnaShastraRepository
import com.example.ui.components.DevDreamCardSkeleton
import com.example.ui.models.DreamSymbol
import com.example.utils.AppLocaleManager
import com.example.utils.CommunityModerationManager
import com.example.utils.FirestoreProvider
import com.example.utils.SavedDreamsStore
import com.example.utils.UserSession
import com.example.utils.localizedString
import com.example.viewmodel.CommunityDreamViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DreamFeedScreen(
    userId: String,
    userName: String,
    onBackClick: () -> Unit = {},
    onAskSadhakPrivate: (String) -> Unit = {},
    onRequestLogin: () -> Unit = {},
    walletBalance: Double? = null,
    onWalletClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    showTopAppBar: Boolean = true,
    openComposerOnLaunch: Boolean = false,
    onComposerOpened: () -> Unit = {},
    isHindiOverride: Boolean? = null,
    viewModel: CommunityDreamViewModel = viewModel(
        factory = CommunityDreamViewModel.Factory(
            (LocalContext.current.applicationContext as? Application)
                ?: LocalActivity.current?.application
                ?: error("DreamFeedScreen requires an Application context")
        )
    )
) {
    BackHandler(enabled = showTopAppBar) { onBackClick() }

    val context = LocalContext.current
    val persistedLang by AppLocaleManager.currentLocaleFlow.collectAsStateWithLifecycle()
    val effectiveLanguageTag = when {
        isHindiOverride == true -> AppLocaleManager.LANG_HI
        isHindiOverride == false -> AppLocaleManager.LANG_EN
        else -> AppLocaleManager.normalize(persistedLang)
    }
    val isHindi = isHindiOverride ?: (effectiveLanguageTag == AppLocaleManager.LANG_HI || remember { UserSession(context).isHindi() })
    val colorScheme = MaterialTheme.colorScheme

    val firebaseAuth = remember { FirebaseAuth.getInstance() }
    var currentAuthUser by remember { mutableStateOf(firebaseAuth.currentUser) }
    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentAuthUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }
    val isGuest = userId == "guest_explorer" || userId.isBlank() ||
        currentAuthUser == null || currentAuthUser?.isAnonymous == true
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var blockedUserIds by remember { mutableStateOf(setOf<String>()) }
    var isVerifiedSadhak by remember(userId) { mutableStateOf(false) }
    var savedOnly by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedTopic by rememberSaveable { mutableStateOf(DreamTopicFilter.ALL) }
    var symbolSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedDreamSymbol by remember { mutableStateOf<DreamSymbol?>(null) }
    val matchedSymbols = remember(symbolSearchQuery) {
        SwapnaShastraRepository.search(symbolSearchQuery)
    }
    val savedDreamIds by remember(userId) {
        SavedDreamsStore.observe(context, userId)
    }.collectAsStateWithLifecycle()
    var showShareSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(openComposerOnLaunch) {
        if (openComposerOnLaunch) {
            showShareSheet = true
            onComposerOpened()
        }
    }

    LaunchedEffect(userId, isGuest) {
        viewModel.syncUserSession(userId)
    }

    LaunchedEffect(userId, isGuest) {
        if (!isGuest && userId.isNotBlank()) {
            CommunityModerationManager.observeBlockedUsers(userId).collect {
                blockedUserIds = it
            }
        } else {
            blockedUserIds = emptySet()
        }
    }

    LaunchedEffect(userId, isGuest, currentAuthUser?.uid) {
        val authUid = currentAuthUser?.uid
        if (!isGuest && !authUid.isNullOrBlank()) {
            FirestoreProvider.get(context)
                .collection("providers")
                .document(authUid)
                .get()
                .addOnSuccessListener { doc ->
                    val status = doc.getString("status").orEmpty()
                    val verified = doc.getBoolean("isVerified") == true
                    isVerifiedSadhak = status == "APPROVED" && verified
                }
                .addOnFailureListener { isVerifiedSadhak = false }
        } else {
            isVerifiedSadhak = false
        }
    }

    var reportTargetData by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var reportReason by remember { mutableStateOf("Spam") }
    var deleteDreamId by remember { mutableStateOf<String?>(null) }
    var deleteCommentTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingBlockUserId by remember { mutableStateOf<String?>(null) }
    val activeAuthUid = if (!isGuest) currentAuthUser?.uid.orEmpty() else ""

    LaunchedEffect(uiState.postSuccessMessage) {
        uiState.postSuccessMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (showTopAppBar) 16.dp else 120.dp)
            )
        },
        topBar = {
            if (showTopAppBar) {
                DreamFeedTopBar(
                    isHindi = isHindi,
                    onBackClick = onBackClick
                )
            } else {
                EditorialHomeHeader(
                    userName = userName,
                    balanceAmount = walletBalance,
                    isHindi = isHindi,
                    onWalletClick = onWalletClick,
                    onProfileClick = onProfileClick
                )
            }
        }
    ) { innerPadding ->
        val effectiveSavedOnly = savedOnly || selectedTopic == DreamTopicFilter.SAVED
        val hasActiveFilters = effectiveSavedOnly || searchQuery.isNotBlank() || selectedTopic != DreamTopicFilter.ALL
        val visibleDreams = remember(uiState.dreams, blockedUserIds, effectiveSavedOnly, savedDreamIds, searchQuery, selectedTopic) {
            uiState.dreams
                .filter { it.userId !in blockedUserIds }
                .filter { !effectiveSavedOnly || it.dreamId in savedDreamIds }
                .filter { dreamMatchesTopicFilter(it, selectedTopic, savedDreamIds) }
                .filter { dreamMatchesQuery(it, searchQuery) }
        }

        var isPullRefreshing by remember { mutableStateOf(false) }
        LaunchedEffect(uiState.isLoading, isPullRefreshing) {
            if (isPullRefreshing && !uiState.isLoading) {
                kotlinx.coroutines.delay(300L)
                isPullRefreshing = false
            }
        }

        PullToRefreshBox(
            isRefreshing = isPullRefreshing,
            onRefresh = {
                isPullRefreshing = true
                viewModel.retryLoadDreams()
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("dream_feed_pull_to_refresh")
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("dream_feed_lazy_column"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = if (showTopAppBar) 12.dp else 4.dp,
                bottom = if (showTopAppBar) 24.dp else 140.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item(key = "swapna_quick_search") {
                SwapnaShastraQuickSearchSection(
                    query = symbolSearchQuery,
                    languageTag = effectiveLanguageTag,
                    isHindi = isHindi,
                    onQueryChange = { symbolSearchQuery = it }
                )
            }

            if (symbolSearchQuery.isNotBlank()) {
                item(key = "swapna_results_header") {
                    SwapnaShastraResultsHeader(
                        matchCount = matchedSymbols.size,
                        onClear = { symbolSearchQuery = "" }
                    )
                }

                if (matchedSymbols.isEmpty()) {
                    item(key = "swapna_no_match") {
                        SwapnaNoMatchCard(
                            query = symbolSearchQuery,
                            onAskSadhak = { rawQuery ->
                                val prefill = context.localizedString(
                                    R.string.swapna_sheet_ask_prefill,
                                    isHindi,
                                    rawQuery.trim()
                                )
                                onAskSadhakPrivate(prefill)
                            }
                        )
                    }
                } else {
                    items(items = matchedSymbols, key = { "symbol_${it.id}" }) { symbol ->
                        SwapnaSymbolResultCard(
                            symbol = symbol,
                            languageTag = effectiveLanguageTag,
                            onClick = { selectedDreamSymbol = symbol }
                        )
                    }
                }

                item(key = "swapna_feed_divider") {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = colorScheme.outline,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }

            item(key = "dreams_search_bar") {
                DreamFeedSearchBar(
                    query = searchQuery,
                    isHindi = isHindi,
                    onQueryChange = { searchQuery = it }
                )
            }

            item(key = "dreams_topic_filters") {
                DreamFeedTopicFiltersRow(
                    selectedTopic = selectedTopic,
                    effectiveSavedOnly = effectiveSavedOnly,
                    savedCount = savedDreamIds.size,
                    isHindi = isHindi,
                    onSelectFilter = { filter ->
                        selectedTopic = filter
                        savedOnly = (filter == DreamTopicFilter.SAVED)
                    }
                )
            }

            item(key = "dreams_card_banner") {
                DreamCardBanner(
                    isHindi = isHindi,
                    onCreateClick = {
                        if (isGuest) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.localizedString(R.string.dream_signin_share_msg, isHindi)
                                )
                            }
                            onRequestLogin()
                        } else {
                            showShareSheet = true
                        }
                    }
                )
            }

            if (hasActiveFilters && visibleDreams.isNotEmpty()) {
                item(key = "dreams_active_filter_summary") {
                    DreamFeedActiveFilterSummary(
                        count = visibleDreams.size,
                        isHindi = isHindi,
                        onReset = {
                            searchQuery = ""
                            selectedTopic = DreamTopicFilter.ALL
                            savedOnly = false
                        }
                    )
                }
            }

            if (isGuest) {
                item(key = "dreams_guest_banner") {
                    DreamFeedGuestBanner(
                        isHindi = isHindi,
                        onRequestLogin = onRequestLogin
                    )
                }
            }

            item(key = "dreams_inline_share_prompt") {
                DreamInlineSharePromptCard(
                    isHindi = isHindi,
                    onShareClick = { showShareSheet = true }
                )
            }

            uiState.feedLoadError?.let { feedError ->
                item(key = "dreams_error_banner") {
                    DreamFeedErrorBanner(
                        feedError = feedError,
                        isHindi = isHindi,
                        onRetry = { viewModel.retryLoadDreams() }
                    )
                }
            }

            when {
                uiState.isLoading && uiState.dreams.isEmpty() -> {
                    item(key = "dreams_loading") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DevDreamCardSkeleton()
                            DevDreamCardSkeleton()
                            DevDreamCardSkeleton()
                        }
                    }
                }

                visibleDreams.isEmpty() -> {
                    item(key = "dreams_empty") {
                        DreamFeedEmptyStateCard(
                            effectiveSavedOnly = effectiveSavedOnly,
                            hasActiveFilters = hasActiveFilters,
                            hasLoadError = uiState.feedLoadError != null,
                            isHindi = isHindi,
                            onAction = {
                                if (hasActiveFilters) {
                                    savedOnly = false
                                    searchQuery = ""
                                    selectedTopic = DreamTopicFilter.ALL
                                } else {
                                    viewModel.retryLoadDreams()
                                }
                            },
                            onShareClick = { showShareSheet = true }
                        )
                    }
                }

                else -> {
                    items(items = visibleDreams, key = { it.dreamId }) { dream ->
                        DreamConsultationCard(
                            dream = dream,
                            isSaved = dream.dreamId in savedDreamIds,
                            isOwner = activeAuthUid.isNotBlank() && dream.userId == activeAuthUid,
                            isHindi = isHindi,
                            onCardClick = { viewModel.openCommentsSheet(dream) },
                            onPranamClick = {
                                if (isGuest) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.localizedString(R.string.dream_signin_like_msg, isHindi)
                                        )
                                    }
                                    onRequestLogin()
                                } else {
                                    viewModel.togglePranamLike(dream)
                                }
                            },
                            onDiscussClick = { viewModel.openCommentsSheet(dream) },
                            onSaveClick = {
                                val nowSaved = SavedDreamsStore.toggle(context, userId, dream.dreamId)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.localizedString(
                                            if (nowSaved) R.string.dream_saved_toast else R.string.dream_removed_toast,
                                            isHindi
                                        )
                                    )
                                }
                            },
                            onShareClick = {
                                val shareAuthor = if (dream.isAnonymous) {
                                    context.localizedString(R.string.dream_anonymous_author, isHindi)
                                } else {
                                    dream.authorName.trim()
                                        .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
                                        ?: context.localizedString(R.string.dream_seeker_default, isHindi)
                                }
                                val drishti = dream.topSadhakComment
                                val shareText = if (drishti != null && drishti.text.isNotBlank()) {
                                    context.localizedString(
                                        R.string.dream_share_with_drishti_template,
                                        isHindi,
                                        dream.dreamText,
                                        shareAuthor,
                                        drishti.authorName.ifBlank { context.localizedString(R.string.dream_verified_sadhak, isHindi) },
                                        drishti.text
                                    )
                                } else {
                                    context.localizedString(
                                        R.string.dream_share_template,
                                        isHindi,
                                        dream.dreamText,
                                        shareAuthor
                                    )
                                }
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                runCatching {
                                    val chooser = Intent.createChooser(
                                        shareIntent,
                                        context.localizedString(R.string.dream_share_chooser, isHindi)
                                    ).apply {
                                        if (context !is android.app.Activity) {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    }
                                    context.startActivity(chooser)
                                }
                            },
                            onConsultClick = { onAskSadhakPrivate(dream.dreamText) },
                            onDeleteClick = { deleteDreamId = dream.dreamId },
                            onReportClick = {
                                reportReason = "Spam"
                                reportTargetData = Triple("dream", dream.dreamId, dream.userId)
                            },
                            onBlockClick = { pendingBlockUserId = dream.userId }
                        )
                    }
                }
            }

            item(key = "dreams_disclaimer_footer") {
                DreamDisclaimerFooter(isHindi = isHindi)
            }
            }
        }
    }

    val activeCommentsDream = uiState.activeCommentsDream?.let { openedDream ->
        uiState.dreams.find { it.dreamId == openedDream.dreamId } ?: openedDream
    }
    DreamFeedOverlays(
        userName = userName,
        activeAuthUid = activeAuthUid,
        isGuest = isGuest,
        isHindi = isHindi,
        isVerifiedSadhak = isVerifiedSadhak,
        isPostingDream = uiState.isPostingDream,
        showShareSheet = showShareSheet,
        activeCommentsDream = activeCommentsDream,
        activeComments = uiState.activeComments,
        isLoadingComments = uiState.isLoadingComments,
        isPostingComment = uiState.isPostingComment,
        blockedUserIds = blockedUserIds,
        reportTargetData = reportTargetData,
        reportReason = reportReason,
        pendingBlockUserId = pendingBlockUserId,
        deleteDreamId = deleteDreamId,
        deleteCommentTarget = deleteCommentTarget,
        onDismissShareSheet = { showShareSheet = false },
        onShareDream = { text, isAnonymous, onClear ->
            if (isGuest) {
                showShareSheet = false
                scope.launch {
                    snackbarHostState.showSnackbar(
                        context.localizedString(R.string.dream_signin_share_msg, isHindi)
                    )
                }
                onRequestLogin()
            } else {
                viewModel.postDream(
                    dreamText = text,
                    isAnonymous = isAnonymous,
                    onSuccess = {
                        onClear()
                        showShareSheet = false
                    }
                )
            }
        },
        onAskSadhakPrivate = { text ->
            showShareSheet = false
            onAskSadhakPrivate(text)
        },
        onDismissComments = { viewModel.closeCommentsSheet() },
        onPostComment = { text, role, onClear ->
            if (isGuest) {
                scope.launch {
                    snackbarHostState.showSnackbar(
                        context.localizedString(R.string.dream_signin_comment_msg, isHindi)
                    )
                }
                onRequestLogin()
            } else {
                val effectiveRole = if (role == "sadhak" && isVerifiedSadhak) "sadhak" else "user"
                viewModel.postComment(
                    text = text,
                    authorRole = effectiveRole,
                    onSuccess = onClear
                )
            }
        },
        onRequestDeleteComment = { deleteCommentTarget = it },
        onRequestReport = { reportTargetData = it },
        onReportReasonChange = { reportReason = it },
        onDismissReport = { reportTargetData = null },
        onRequestBlock = { pendingBlockUserId = it },
        onDismissBlock = { pendingBlockUserId = null },
        onDismissDeleteDream = { deleteDreamId = null },
        onConfirmDeleteDream = { targetDreamId ->
            deleteDreamId = null
            viewModel.deleteDream(targetDreamId) {
                if (targetDreamId in savedDreamIds) {
                    SavedDreamsStore.toggle(context, userId, targetDreamId)
                }
            }
        },
        onDismissDeleteComment = { deleteCommentTarget = null },
        onConfirmDeleteComment = { targetDreamId, targetCommentId ->
            deleteCommentTarget = null
            viewModel.deleteComment(targetDreamId, targetCommentId)
        }
    )

    selectedDreamSymbol?.let { symbol ->
        SwapnaSymbolDetailBottomSheet(
            symbol = symbol,
            languageTag = effectiveLanguageTag,
            isHindi = isHindi,
            onDismiss = { selectedDreamSymbol = null },
            onAskVerifiedSadhak = { prefillQuestion ->
                onAskSadhakPrivate(prefillQuestion)
            }
        )
    }
}


