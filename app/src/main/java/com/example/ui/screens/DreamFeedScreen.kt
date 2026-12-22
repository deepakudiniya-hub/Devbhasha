package com.example.ui.screens

import android.app.Application
import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.models.DreamCommentItem
import com.example.ui.models.PublicDreamItem
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DeepSaffron
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryBg
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.ManropeHindFontFamily
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SaffronTint
import com.example.ui.theme.SoftContainer
import com.example.ui.theme.StatusGreenPill
import com.example.ui.theme.StatusGreenText
import com.example.ui.theme.StatusOnlineDot
import com.example.utils.CommunityModerationManager
import com.example.utils.UserSession
import com.example.viewmodel.CommunityDreamViewModel
import kotlinx.coroutines.launch
import java.util.Locale

private val DreamSymbolFilterChips = listOf(
    "All",
    "Temple",
    "River",
    "Ancestors",
    "Sun & Sky",
    "Sacred Cow"
)

private fun loadSavedDreamIds(context: Context, userId: String): Set<String> {
    val key = "saved_dreams_${userId.ifBlank { "guest" }}"
    val prefs = context.getSharedPreferences("devbhasha_saved_dreams_prefs", Context.MODE_PRIVATE)
    return prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()
}

private fun toggleSavedDreamId(context: Context, userId: String, dreamId: String): Set<String> {
    val key = "saved_dreams_${userId.ifBlank { "guest" }}"
    val prefs = context.getSharedPreferences("devbhasha_saved_dreams_prefs", Context.MODE_PRIVATE)
    val current = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
    if (!current.add(dreamId)) current.remove(dreamId)
    val next = current.toSet()
    prefs.edit().putStringSet(key, next).apply()
    return next
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DreamFeedScreen(
    userId: String,
    userName: String,
    onBackClick: () -> Unit = {},
    onAskSadhakPrivate: (String) -> Unit = {},
    onRequestLogin: () -> Unit = {},
    modifier: Modifier = Modifier,
    showTopAppBar: Boolean = true,
    openComposerOnLaunch: Boolean = false,
    onComposerOpened: () -> Unit = {},
    isHindiOverride: Boolean? = null,
    viewModel: CommunityDreamViewModel = viewModel(
        factory = CommunityDreamViewModel.Factory(
            LocalContext.current.applicationContext as Application
        )
    )
) {
    BackHandler(enabled = showTopAppBar) {
        onBackClick()
    }

    val context = LocalContext.current
    val isHindi = isHindiOverride ?: remember { UserSession(context).isHindi() }
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val bg = if (isDark) colorScheme.background else IvoryBg
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else CardSurface
    val softBg = if (isDark) colorScheme.surfaceVariant else SoftContainer
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val inkPrimary = if (isDark) colorScheme.onBackground else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk

    val currentAuthUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
    val isGuest = userId == "guest_explorer" || userId.isBlank() ||
        currentAuthUser == null || currentAuthUser.isAnonymous
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var blockedUserIds by remember { mutableStateOf(setOf<String>()) }
    var isVerifiedSadhak by remember(userId) { mutableStateOf(false) }
    var savedOnly by rememberSaveable { mutableStateOf(false) }
    var selectedSymbol by rememberSaveable { mutableStateOf("All") }
    var savedDreamIds by remember(userId) { mutableStateOf(loadSavedDreamIds(context, userId)) }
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

    LaunchedEffect(userId, isGuest) {
        val authUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        if (!isGuest && !authUid.isNullOrBlank()) {
            com.example.utils.FirestoreProvider.get(context)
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
        containerColor = bg,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (showTopAppBar) 16.dp else 156.dp)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showShareSheet = true },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                text = {
                    Text(
                        text = if (isHindi) "सपना लिखें" else "Share Dream",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                containerColor = primaryColor,
                contentColor = if (isDark) colorScheme.onPrimary else Color.White,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .padding(bottom = if (showTopAppBar) 0.dp else 104.dp)
                    .testTag("dreams_share_fab")
            )
        },
        topBar = {
            if (showTopAppBar) {
                Surface(
                    color = cardBg,
                    modifier = Modifier.statusBarsPadding()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier.testTag("dream_feed_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = inkPrimary
                                )
                            }
                            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                                Text(
                                    text = if (isHindi) "स्वप्न विचार" else "Sapna Vichar",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        letterSpacing = 0.sp,
                                        color = inkPrimary
                                    )
                                )
                            }
                            IconButton(
                                onClick = { savedOnly = !savedOnly },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dreams_saved_filter_button")
                            ) {
                                Icon(
                                    imageVector = if (savedOnly) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (savedOnly) "Showing saved dreams" else "Filter saved dreams",
                                    tint = if (savedOnly) primaryColor else inkMuted
                                )
                            }
                        }
                        HorizontalDivider(color = borderColor)
                    }
                }
            }
        }
    ) { innerPadding ->
        val visibleDreams = remember(uiState.dreams, blockedUserIds, savedOnly, savedDreamIds, selectedSymbol) {
            uiState.dreams
                .filter { it.userId !in blockedUserIds }
                .filter { !savedOnly || it.dreamId in savedDreamIds }
                .filter { matchesDreamSymbolFilter(it, selectedSymbol) }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("dream_feed_lazy_column"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = 188.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!showTopAppBar) {
                item(key = "dreams_editorial_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isHindi) "स्वप्न विचार" else "Sapna Vichar",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 27.sp,
                                    lineHeight = 33.sp,
                                    letterSpacing = 0.sp,
                                    color = inkPrimary
                                ),
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = if (isHindi) "सत्यापित साधक दृष्टि एवं सामुदायिक विमर्श" else "Calm dream reflection & Verified Sadhak Drishti",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 13.sp,
                                color = inkMuted
                            )
                        }
                        IconButton(
                            onClick = { savedOnly = !savedOnly },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dreams_saved_filter_button")
                        ) {
                            Icon(
                                imageVector = if (savedOnly) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (savedOnly) "Showing saved dreams" else "Filter saved dreams",
                                tint = if (savedOnly) primaryColor else inkMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Symbol Filter Chips
            item(key = "dreams_symbol_chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(DreamSymbolFilterChips, key = { it }) { chip ->
                        val isSelected = selectedSymbol == chip
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) primaryColor else cardBg,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) primaryColor else borderColor
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedSymbol = chip }
                                .testTag("dream_filter_${chip.lowercase().replace(" ", "_")}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = chip,
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        if (isDark) colorScheme.onPrimary else Color.White
                                    } else {
                                        inkPrimary
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            if (isGuest) {
                item(key = "dreams_guest_banner") {
                    Surface(
                        onClick = onRequestLogin,
                        shape = RoundedCornerShape(18.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = if (isHindi) "अतिथि के रूप में पढ़ रहे हैं" else "Reading as Guest",
                                    fontFamily = ManropeHindFontFamily,
                                    color = inkPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isHindi) "सपना साझा करने के लिए साइन इन करें।" else "Sign in with your real profile to share a dream.",
                                    fontFamily = ManropeHindFontFamily,
                                    color = inkMuted,
                                    fontSize = 12.sp
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = primaryColor
                            ) {
                                Text(
                                    text = if (isHindi) "साइन इन" else "Sign In",
                                    fontFamily = ManropeHindFontFamily,
                                    color = if (isDark) colorScheme.onPrimary else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            uiState.feedLoadError?.let { feedError ->
                item(key = "dreams_error_banner") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dream_feed_error_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = feedError,
                                fontFamily = ManropeHindFontFamily,
                                color = inkPrimary,
                                fontSize = 12.5.sp,
                                modifier = Modifier.weight(1f).padding(end = 10.dp)
                            )
                            OutlinedButton(
                                onClick = { viewModel.retryLoadDreams() },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, primaryColor),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("dream_feed_inline_retry_button")
                            ) {
                                Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            when {
                uiState.isLoading && uiState.dreams.isEmpty() -> {
                    item(key = "dreams_loading") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            com.example.ui.components.DevDreamCardSkeleton()
                            com.example.ui.components.DevDreamCardSkeleton()
                        }
                    }
                }

                visibleDreams.isEmpty() -> {
                    item(key = "dreams_empty") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(softBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (savedOnly) Icons.Outlined.BookmarkBorder else Icons.Outlined.Bedtime,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = when {
                                        savedOnly -> if (isHindi) "कोई सहेजा हुआ सपना नहीं" else "No saved dreams yet"
                                        selectedSymbol != "All" -> if (isHindi) "इस प्रतीक से कोई सपना नहीं मिला" else "No dreams match $selectedSymbol"
                                        uiState.feedLoadError != null -> if (isHindi) "सपने लोड नहीं हो सके" else "Could not load dreams"
                                        else -> if (isHindi) "अभी कोई सपना साझा नहीं किया गया" else "No dream reflections yet"
                                    },
                                    fontFamily = ManropeHindFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (savedOnly || selectedSymbol != "All") {
                                        if (isHindi) "सभी सपने देखने के लिए फ़िल्टर हटाएं।" else "Clear the filter to browse all shared dreams."
                                    } else {
                                        if (isHindi) "सत्यापित साधक दृष्टि पाने के लिए 'सपना लिखें' दबाएं।" else "Tap Share Dream below to receive Verified Sadhak Drishti."
                                    },
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 13.sp,
                                    color = inkMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                OutlinedButton(
                                    onClick = {
                                        if (savedOnly || selectedSymbol != "All") {
                                            savedOnly = false
                                            selectedSymbol = "All"
                                        } else {
                                            viewModel.retryLoadDreams()
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, primaryColor),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("dream_feed_retry_button")
                                ) {
                                    Text(
                                        text = if (savedOnly || selectedSymbol != "All") {
                                            if (isHindi) "फ़िल्टर हटाएं" else "Reset filters"
                                        } else {
                                            if (isHindi) "पुनः प्रयास करें" else "Retry"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    items(
                        items = visibleDreams,
                        key = { it.dreamId }
                    ) { dream ->
                        DreamConsultationCard(
                            dream = dream,
                            isSaved = dream.dreamId in savedDreamIds,
                            onCardClick = { viewModel.openCommentsSheet(dream) },
                            onPranamClick = {
                                if (isGuest) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (isHindi) "सपनों की सराहना करने के लिए कृपया साइन इन करें"
                                            else "Please sign in to acknowledge dreams"
                                        )
                                    }
                                    onRequestLogin()
                                } else {
                                    viewModel.togglePranamLike(dream)
                                }
                            },
                            onDiscussClick = { viewModel.openCommentsSheet(dream) },
                            onSaveClick = {
                                savedDreamIds = toggleSavedDreamId(context, userId, dream.dreamId)
                            },
                            onConsultClick = { onAskSadhakPrivate(dream.dreamText) },
                            onReportClick = {
                                reportReason = "Spam"
                                reportTargetData = Triple("dream", dream.dreamId, dream.userId)
                            },
                            onBlockClick = {
                                CommunityModerationManager.blockUser(context, dream.userId)
                            }
                        )
                    }
                }
            }

            item(key = "dreams_disclaimer_footer") {
                DreamDisclaimerFooter(isHindi = isHindi)
            }
        }
    }

    // Share Your Dream ModalBottomSheet (real named seeker only, no anonymous toggle)
    if (showShareSheet) {
        val shareSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!uiState.isPostingDream) showShareSheet = false },
            sheetState = shareSheetState,
            containerColor = cardBg,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = {
                Surface(
                    shape = RoundedCornerShape(2.dp),
                    color = borderColor,
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 8.dp)
                        .size(width = 36.dp, height = 4.dp)
                ) {}
            },
            modifier = Modifier.testTag("share_dream_bottom_sheet")
        ) {
            ShareDreamSheetContent(
                seekerName = userName,
                isPosting = uiState.isPostingDream,
                isHindi = isHindi,
                onShareDream = { text, category, onClear ->
                    if (isGuest) {
                        showShareSheet = false
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (isHindi) "अपना सपना साझा करने के लिए कृपया साइन इन करें"
                                else "Please sign in to share your dream"
                            )
                        }
                        onRequestLogin()
                    } else {
                        viewModel.postDream(
                            dreamText = text,
                            selectedCategory = category,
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
                }
            )
        }
    }

    // Dream Detail ModalBottomSheet (full dream, full Drishti + deep 1:1 link, replies, input)
    uiState.activeCommentsDream?.let { openedDream ->
        val activeDream = uiState.dreams.find { it.dreamId == openedDream.dreamId } ?: openedDream
        val detailSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeCommentsSheet() },
            sheetState = detailSheetState,
            containerColor = cardBg,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            modifier = Modifier.testTag("dream_comments_bottom_sheet")
        ) {
            DreamCommentsSheetContent(
                dream = activeDream,
                comments = uiState.activeComments.filter { it.userId !in blockedUserIds },
                isLoading = uiState.isLoadingComments,
                isPosting = uiState.isPostingComment,
                isVerifiedSadhak = isVerifiedSadhak,
                isHindi = isHindi,
                onClose = {
                    scope.launch {
                        detailSheetState.hide()
                        viewModel.closeCommentsSheet()
                    }
                },
                onAskDeeper = {
                    viewModel.closeCommentsSheet()
                    onAskSadhakPrivate(activeDream.dreamText)
                },
                onPostComment = { text, role, onClear ->
                    if (isGuest) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (isHindi) "टिप्पणी करने के लिए कृपया साइन इन करें"
                                else "Please sign in to post comments"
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
                onReportComment = { comment ->
                    reportReason = "Spam"
                    reportTargetData = Triple("comment", comment.commentId, comment.userId)
                },
                onBlockUser = { authorId ->
                    CommunityModerationManager.blockUser(context, authorId)
                }
            )
        }
    }

    reportTargetData?.let { (targetType, targetId, ownerId) ->
        AlertDialog(
            onDismissRequest = { reportTargetData = null },
            containerColor = cardBg,
            title = {
                Text(
                    text = "Report ${targetType.replaceFirstChar { it.uppercase() }}",
                    fontWeight = FontWeight.Bold,
                    color = inkPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select a reason for reporting:", fontSize = 13.sp, color = inkMuted)
                    CommunityModerationManager.REPORT_REASONS.forEach { reason ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { reportReason = reason }
                        ) {
                            RadioButton(
                                selected = reportReason == reason,
                                onClick = { reportReason = reason }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(reason, fontSize = 14.sp, color = inkPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        CommunityModerationManager.reportContent(
                            context = context,
                            targetType = targetType,
                            targetId = targetId,
                            ownerId = ownerId,
                            reason = reportReason
                        )
                        reportTargetData = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Text(if (isHindi) "रिपोर्ट करें" else "Report", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { reportTargetData = null }) {
                    Text(if (isHindi) "रद्द करें" else "Cancel", color = inkMuted)
                }
            }
        )
    }
}

@Composable
fun DreamCommentsSheetContent(
    dream: PublicDreamItem,
    comments: List<DreamCommentItem>,
    isLoading: Boolean,
    isPosting: Boolean,
    isVerifiedSadhak: Boolean = false,
    isHindi: Boolean = false,
    onClose: () -> Unit,
    onAskDeeper: () -> Unit = {},
    onPostComment: (text: String, role: String, onClear: () -> Unit) -> Unit,
    onReportComment: (DreamCommentItem) -> Unit = {},
    onBlockUser: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var newCommentText by remember { mutableStateOf("") }
    var selectedRole by remember(isVerifiedSadhak) { mutableStateOf("user") }
    val focusManager = LocalFocusManager.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val softBg = if (isDark) colorScheme.surfaceVariant else SoftContainer

    val seekerName = dream.authorName.trim()
        .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
        ?: "Seeker"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$seekerName's Dream",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 19.sp,
                        letterSpacing = 0.sp,
                        color = inkPrimary
                    )
                )
                Text(
                    text = formatDreamRelativeTime(dream.timestamp),
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 12.sp,
                    color = inkMuted
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_comments_sheet_button")
            ) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = inkMuted)
            }
        }

        HorizontalDivider(color = borderColor)

        LazyColumn(
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "detail_full_dream") {
                Text(
                    text = dream.dreamText,
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    color = inkPrimary
                )
            }

            dream.topSadhakComment?.let { drishti ->
                item(key = "detail_drishti_inset") {
                    VerifiedSadhakDrishtiInset(
                        sadhakComment = drishti,
                        showDeepLink = true,
                        onDeepConsultClick = onAskDeeper
                    )
                }
            }

            item(key = "detail_replies_header") {
                Text(
                    text = "Community Replies (${comments.size})",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkMuted
                )
            }

            if (isLoading && comments.isEmpty()) {
                item(key = "detail_loading_comments") {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(90.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = primaryColor, modifier = Modifier.size(26.dp))
                    }
                }
            } else if (comments.isEmpty()) {
                item(key = "detail_no_comments") {
                    Text(
                        text = if (isHindi) "अभी कोई टिप्पणी नहीं है। शांत और सम्मानजनक विचार साझा करें।" else "No replies yet. Share a calm, respectful reflection.",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.sp,
                        color = inkMuted
                    )
                }
            } else {
                items(items = comments, key = { it.commentId }) { comment ->
                    CommentItemCard(
                        comment = comment,
                        isHindi = isHindi,
                        onReportClick = { onReportComment(comment) },
                        onBlockClick = { onBlockUser(comment.userId) }
                    )
                }
            }
        }

        HorizontalDivider(color = borderColor)

        if (isVerifiedSadhak) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Reply as:", fontSize = 12.sp, color = inkMuted)
                listOf("user" to "Seeker", "sadhak" to "Verified Sadhak").forEach { (role, label) ->
                    val active = selectedRole == role
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) (if (role == "sadhak") StatusGreenPill else SaffronTint) else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (active) (if (role == "sadhak") StatusOnlineDot else primaryColor) else borderColor
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selectedRole = role }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) (if (role == "sadhak") StatusGreenText else primaryColor) else inkMuted
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newCommentText,
                onValueChange = { newCommentText = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("comment_input_field"),
                placeholder = {
                    Text(
                        text = if (selectedRole == "sadhak") "Write Vedic Drishti..." else "Add a thoughtful reply...",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.5.sp,
                        color = inkMuted
                    )
                },
                maxLines = 3,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primaryColor,
                    unfocusedBorderColor = borderColor,
                    focusedContainerColor = softBg,
                    unfocusedContainerColor = softBg,
                    focusedTextColor = inkPrimary,
                    unfocusedTextColor = inkPrimary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (newCommentText.isNotBlank() && !isPosting) {
                            focusManager.clearFocus()
                            onPostComment(newCommentText, selectedRole) {
                                newCommentText = ""
                            }
                        }
                    }
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onPostComment(newCommentText, selectedRole) {
                        newCommentText = ""
                    }
                },
                enabled = newCommentText.isNotBlank() && !isPosting,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("submit_comment_button")
            ) {
                if (isPosting) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = if (isHindi) "उत्तर भेजें" else "Send Reply",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CommentItemCard(
    comment: DreamCommentItem,
    isHindi: Boolean = false,
    onReportClick: () -> Unit = {},
    onBlockClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isSadhak = comment.authorRole.equals("sadhak", ignoreCase = true)
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk
    val bgColor = if (isSadhak) {
        if (isDark) colorScheme.secondaryContainer.copy(alpha = 0.45f) else StatusGreenPill
    } else {
        if (isDark) colorScheme.surfaceVariant else SoftContainer
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(
            1.dp,
            if (isSadhak) StatusOnlineDot.copy(alpha = 0.25f) else if (isDark) colorScheme.outlineVariant else HairlineBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("comment_card_${comment.commentId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isSadhak) StatusOnlineDot else SaffronTint),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSadhak) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Text(
                            text = comment.authorName.take(1).uppercase(Locale.getDefault()),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepSaffron
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = comment.authorName.ifBlank { if (isSadhak) "Verified Sadhak" else "Seeker" },
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkPrimary
                    )
                    Text(
                        text = formatDreamRelativeTime(comment.timestamp),
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 11.sp,
                        color = inkMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(onClick = onReportClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isHindi) "रिपोर्ट" else "Report", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(onClick = onBlockClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isHindi) "ब्लॉक" else "Block", fontSize = 11.sp, color = inkMuted)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = comment.text,
                fontFamily = ManropeHindFontFamily,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = inkPrimary
            )
        }
    }
}
