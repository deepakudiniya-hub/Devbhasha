package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.models.SadhakItem
import com.example.ui.theme.*
import com.example.utils.CardContentRepository
import com.example.utils.FirestoreCardContent
import com.example.utils.CommentRepository
import com.example.utils.CardComment
import com.example.utils.localizedString
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirestoreCardDetailScreen(
    cardId: String,
    onBackClick: () -> Unit,
    onStartChat: (SadhakItem) -> Unit = {},
    onStartCall: (SadhakItem) -> Unit = {},
    sadhaks: List<SadhakItem> = emptyList(),
    isHindi: Boolean = true,
    language: String = "hi",
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    val currentLangCode = when {
        language.lowercase() in listOf("hgl", "hinglish") -> "hgl"
        language.lowercase() in listOf("hi", "hindi") || isHindi -> "hi"
        else -> "en"
    }

    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var cardContent by remember { mutableStateOf<FirestoreCardContent?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullToRefreshState()
    var submittedMessage by remember { mutableStateOf<String?>(null) }
    var commentsList by remember { mutableStateOf<List<CardComment>>(emptyList()) }
    var newCommentText by remember { mutableStateOf("") }
    var selectedRating by remember { mutableStateOf(5) }
    var isPostingComment by remember { mutableStateOf(false) }
    val commentDateFormatter = remember {
        java.text.SimpleDateFormat("d MMM, HH:mm", java.util.Locale.getDefault())
    }
    val colors = MaterialTheme.colorScheme

    val unavailableMessage = androidx.compose.ui.res.stringResource(R.string.card_content_unavailable)
    // State-based fetching from Firestore using the card's unique ID with fallback empty state handling
    LaunchedEffect(cardId) {
        isLoading = true
        errorMessage = null
        try {
            val remoteContent = CardContentRepository.fetchCardContent(cardId)
            if (remoteContent.existsInCloud) {
                cardContent = remoteContent
                errorMessage = null
            } else {
                android.util.Log.w("CardDetail", "Card content missing in cloud for cardId=$cardId")
                cardContent = getDefaultCardContent(context, cardId)
                errorMessage = unavailableMessage
            }
            commentsList = CommentRepository.fetchComments(cardId)
        } catch (e: Exception) {
            android.util.Log.e("CardDetail", "fetch failed for $cardId", e)
            cardContent = getDefaultCardContent(context, cardId)
            errorMessage = unavailableMessage
            commentsList = CommentRepository.fetchComments(cardId)
        } finally {
            isLoading = false
        }
    }

    val displayContent = cardContent ?: getDefaultCardContent(context, cardId)
    val title = if (currentLangCode == "hi") displayContent.titleHi.ifBlank { displayContent.titleEn } else displayContent.titleEn.ifBlank { displayContent.titleHi }
    val description = if (currentLangCode == "hi") displayContent.descriptionHi.ifBlank { displayContent.descriptionEn } else displayContent.descriptionEn.ifBlank { displayContent.descriptionHi }
    val displayRemedies = if (currentLangCode == "hi") {
        displayContent.remedies
    } else {
        displayContent.remediesEn.ifEmpty { displayContent.remedies }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("card_detail_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayContent.emoji,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("card_detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = context.localizedString(R.string.card_back_cd, currentLangCode == "hi"), tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                actions = {
                    val shareContext = LocalContext.current
                    val isHiShare = currentLangCode == "hi"
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine(title)
                                appendLine()
                                appendLine(description)
                                appendLine()
                                appendLine(shareContext.localizedString(R.string.card_remedies_header, isHiShare))
                                displayRemedies.forEach { remedy ->
                                    appendLine("• $remedy")
                                }
                                appendLine()
                                appendLine("— Devbhasha")
                            }
                            val intent = android.content.Intent().apply {
                                action = android.content.Intent.ACTION_SEND
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_SUBJECT, title)
                                putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                            }
                            shareContext.startActivity(
                                android.content.Intent.createChooser(
                                    intent,
                                    shareContext.localizedString(R.string.card_share_chooser, isHiShare)
                                )
                            )
                        },
                        modifier = Modifier.testTag("card_detail_share_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = context.localizedString(R.string.card_share_cd, currentLangCode == "hi"), tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            state = pullRefreshState,
            onRefresh = {
                coroutineScope.launch {
                    isRefreshing = true
                    try {
                        val remoteContent = CardContentRepository.fetchCardContent(cardId)
                        if (remoteContent.existsInCloud) {
                            cardContent = remoteContent
                            errorMessage = null
                        } else {
                            android.util.Log.w("CardDetail", "Card content missing on refresh for cardId=$cardId")
                            cardContent = getDefaultCardContent(context, cardId)
                            errorMessage = unavailableMessage
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("CardDetail", "refresh failed for $cardId", e)
                        errorMessage = unavailableMessage
                    } finally {
                        isRefreshing = false
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("card_detail_pull_refresh")
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .testTag("card_detail_list"),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // Loading Indicator state
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                            .testTag("card_detail_loading"),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.primary)
                    }
                }
            }

            // Fallback / Empty State Notification Banner when document is missing in Firestore
            if (errorMessage != null && !isLoading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_detail_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = context.localizedString(R.string.card_cloud_missing_title, currentLangCode == "hi"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                )
                            }
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        isLoading = true
                                        val retryContent = CardContentRepository.fetchCardContent(cardId)
                                        if (retryContent.existsInCloud) {
                                            cardContent = retryContent
                                            errorMessage = null
                                        } else {
                                            android.util.Log.w("CardDetail", "Retry failed: cardId=$cardId unavailable")
                                            errorMessage = unavailableMessage
                                        }
                                        isLoading = false
                                    }
                                },
                                modifier = Modifier.testTag("card_detail_retry_button")
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = context.localizedString(R.string.card_retry_cd, currentLangCode == "hi"),
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            // Hero Card Section
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.2.dp, colors.primary.copy(alpha = 0.28f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_detail_hero_card")
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (displayContent.emoji.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = colors.primaryContainer,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = displayContent.emoji,
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.surfaceContainerHigh
                        ) {
                            Text(
                                text = if (displayContent.existsInCloud) "Cloud Synced ID: ${displayContent.cardId}" else "Local Fallback ID: ${displayContent.cardId}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (displayContent.existsInCloud) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Remedies Section
            item {
                Text(
                    text = context.localizedString(R.string.card_remedies_section_title, currentLangCode == "hi"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onBackground
                )
            }

            items(
                count = displayRemedies.size,
                key = { index -> "remedy_${index}_${displayRemedies[index].hashCode()}" }
            ) { index ->
                val remedy = displayRemedies[index]
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_detail_remedy_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primaryContainer,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = remedy,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Consult Verified Sadhak Section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_detail_consult_card")
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
                            Column {
                                Text(
                                    text = context.localizedString(R.string.card_consult_title, currentLangCode == "hi"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = context.localizedString(R.string.card_consult_subtitle, currentLangCode == "hi"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val targetSadhak = sadhaks.firstOrNull()
                        val isHiLang = currentLangCode == "hi"
                        if (targetSadhak == null) {
                            Text(
                                text = context.localizedString(R.string.card_no_sadhak, isHiLang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val chatRate = com.example.utils.Pricing.displayChatRate(targetSadhak)
                                val callRate = com.example.utils.Pricing.displayCallRate(targetSadhak)
                                Surface(
                                    shape = RoundedCornerShape(15.dp),
                                    color = colors.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .clickable {
                                            submittedMessage = context.localizedString(R.string.card_starting_chat, isHiLang)
                                            onStartChat(targetSadhak)
                                        }
                                        .testTag("card_detail_chat_cta")
                                ) {
                                    Text(
                                        context.localizedString(R.string.card_chat_rate_multiline, isHiLang, chatRate),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.surface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(15.dp),
                                    color = colors.primary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .clickable {
                                            submittedMessage = context.localizedString(R.string.card_connecting_call, isHiLang)
                                            onStartCall(targetSadhak)
                                        }
                                        .testTag("card_detail_call_cta")
                                ) {
                                    Text(
                                        context.localizedString(R.string.card_call_rate_multiline, isHiLang, callRate),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.onPrimary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                if (targetSadhak.sessionPrice30Min > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(15.dp),
                                        color = colors.primary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(15.dp))
                                            .clickable {
                                                submittedMessage = context.localizedString(R.string.card_starting_session, isHiLang)
                                                onStartCall(targetSadhak)
                                            }
                                            .testTag("card_detail_session_cta")
                                    ) {
                                        Text(
                                            context.localizedString(R.string.card_session_rate_multiline, isHiLang, targetSadhak.sessionPrice30Min),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.onPrimary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (submittedMessage != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.online, modifier = Modifier.size(16.dp))
                                Text(
                                    text = submittedMessage.orEmpty(),
                                    color = colors.online,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Comments & Feedback Section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                CardCommentsSection(
                    cardId = cardId,
                    isHindi = currentLangCode == "hi",
                    commentsList = commentsList,
                    commentDateFormatter = commentDateFormatter,
                    newCommentText = newCommentText,
                    selectedRating = selectedRating,
                    isPostingComment = isPostingComment,
                    onCommentTextChange = { newCommentText = it },
                    onRatingChange = { selectedRating = it },
                    onPostingChange = { isPostingComment = it },
                    onCommentsUpdated = { commentsList = it }
                )
            }
        }
    }
}
}
