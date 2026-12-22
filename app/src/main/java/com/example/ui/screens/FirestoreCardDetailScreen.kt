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
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.models.SadhakItem
import com.example.ui.theme.*
import com.example.utils.CardContentRepository
import com.example.utils.FirestoreCardContent
import com.example.utils.CommentRepository
import com.example.utils.CardComment
import com.example.utils.UserSession
import com.google.firebase.auth.FirebaseAuth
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
                // Empty state fallback when no document exists in Firestore collection
                cardContent = getDefaultCardContent(cardId, isHindi)
                errorMessage = if (isHindi) 
                    "क्लाउड डेटाबेस पर कार्ड ID '$cardId' का कोई दस्तावेज़ नहीं मिला। (Empty State Fallback सक्रिय)" 
                else 
                    "No corresponding document found in Firestore collection for card ID '$cardId'. (Showing fallback state)"
            }
            commentsList = CommentRepository.fetchComments(cardId)
        } catch (e: Exception) {
            cardContent = getDefaultCardContent(cardId, isHindi)
            errorMessage = if (isHindi) "क्लाउड फेच Error: ${e.localizedMessage}" else "Cloud fetch error: ${e.localizedMessage}"
            commentsList = CommentRepository.fetchComments(cardId)
        } finally {
            isLoading = false
        }
    }

    val displayContent = cardContent ?: getDefaultCardContent(cardId, isHindi)
    val title = if (currentLangCode == "hi") displayContent.titleHi.ifBlank { displayContent.titleEn } else displayContent.titleEn.ifBlank { displayContent.titleHi }
    val description = if (currentLangCode == "hi") displayContent.descriptionHi.ifBlank { displayContent.descriptionEn } else displayContent.descriptionEn.ifBlank { displayContent.descriptionHi }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = displayContent.emoji, fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = title,
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                actions = {
                    val context = LocalContext.current
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine(title)
                                appendLine()
                                appendLine(description)
                                appendLine()
                                appendLine("वैदिक उपाय / Remedies:")
                                displayContent.remedies.forEach { remedy ->
                                    appendLine("• $remedy")
                                }
                                appendLine()
                                appendLine("— Sanatan Vedic Sadhak App")
                            }
                            val intent = android.content.Intent().apply {
                                action = android.content.Intent.ACTION_SEND
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_SUBJECT, title)
                                putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(android.content.Intent.createChooser(intent, "Share via"))
                        }
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.onBackground)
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
                            cardContent = getDefaultCardContent(cardId, isHindi)
                            errorMessage = if (isHindi) "क्लाउड डेटाबेस पर कार्ड ID '$cardId' का कोई दस्तावेज़ नहीं मिला।" else "No corresponding document found in Firestore."
                        }
                    } catch (e: Exception) {
                        errorMessage = e.localizedMessage
                    } finally {
                        isRefreshing = false
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // Loading Indicator state
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Terra)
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindi) "क्लाउड दस्तावेज़ अनुपलब्ध (Empty State)" else "Cloud Document Not Found",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = errorMessage.orEmpty(),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                                    lineHeight = 16.sp
                                )
                            }
                            IconButton(onClick = {
                                coroutineScope.launch {
                                    isLoading = true
                                    val retryContent = CardContentRepository.fetchCardContent(cardId)
                                    if (retryContent.existsInCloud) {
                                        cardContent = retryContent
                                        errorMessage = null
                                    } else {
                                        errorMessage = if (isHindi) "पुनः प्रयास: अभी भी क्लाउड पर दस्तावेज़ नहीं मिला।" else "Retry: Document still not found on cloud."
                                    }
                                    isLoading = false
                                }
                            }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Retry Cloud Fetch", tint = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }
            }

            // Hero Card Section
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.2.dp, Saffron.copy(alpha = 0.3f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SaffronLight,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = displayContent.emoji, fontSize = 28.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = title,
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Ink,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = description,
                            fontSize = 13.5.sp,
                            color = InkSoft,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 20.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = if (displayContent.existsInCloud) "Cloud Synced ID: ${displayContent.cardId}" else "Local Fallback ID: ${displayContent.cardId}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (displayContent.existsInCloud) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Remedies Section
            item {
                Text(
                    text = if (currentLangCode == "hi") "वैदिक उपाय एवं मार्गदर्शन" else "Vedic Remedies & Guidance",
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Ink
                )
            }

            items(
                count = displayContent.remedies.size,
                key = { index -> "remedy_${index}_${displayContent.remedies[index].hashCode()}" }
            ) { index ->
                val remedy = displayContent.remedies[index]
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SaffronLight,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            text = remedy,
                            fontSize = 13.5.sp,
                            color = Ink,
                            lineHeight = 20.sp,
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
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(24.dp))
                            Column {
                                Text(
                                    text = if (currentLangCode == "hi") "पंडित जी से सीधा परामर्श" else "Direct Consultation",
                                    fontFamily = com.example.ui.theme.ManropeHindFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (currentLangCode == "hi") "व्यक्तिगत समाधान हेतु चैट या कॉल करें" else "Private chat or voice call guidance",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val targetSadhak = sadhaks.firstOrNull()
                        if (targetSadhak == null) {
                            Text(
                                text = if (currentLangCode == "hi") "अभी कोई साधक उपलब्ध नहीं हैं।" else "No sadhak available right now.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (targetSadhak.chatPricePerMin > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                submittedMessage = "पंडित जी से चैट प्रारंभ की जा रही है..."
                                                onStartChat(targetSadhak)
                                            }
                                    ) {
                                        Text("Chat\n₹${targetSadhak.chatPricePerMin}/min", color = MaterialTheme.colorScheme.surface, textAlign = TextAlign.Center, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (targetSadhak.callPricePerMin > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Saffron,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                submittedMessage = "पंडित जी से कॉल जोड़ी जा रही है..."
                                                onStartCall(targetSadhak)
                                            }
                                    ) {
                                        Text("Call\n₹${targetSadhak.callPricePerMin}/min", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (targetSadhak.sessionPrice30Min > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Saffron,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                submittedMessage = "सत्र प्रारंभ किया जा रहा है..."
                                                onStartCall(targetSadhak)
                                            }
                                    ) {
                                        Text("Session (30m)\n₹${targetSadhak.sessionPrice30Min}", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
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
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Sage, modifier = Modifier.size(16.dp))
                                Text(
                                    text = submittedMessage.orEmpty(),
                                    color = Sage,
                                    fontSize = 12.sp,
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
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(20.dp))
                            Text(
                                text = if (currentLangCode == "hi") "Sadhak अनुभव एवं टिप्पणियाँ" else "User Comments & Feedback",
                                fontFamily = AppFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Ink
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Star Rating Selector
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (currentLangCode == "hi") "रेटिंग दें:" else "Rate:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            for (i in 1..5) {
                                val isSelected = i <= selectedRating
                                val scale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.25f else 1.0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow
                                    ),
                                    label = "star_scale_$i"
                                )
                                IconButton(
                                    onClick = { selectedRating = i },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) androidx.compose.material.icons.Icons.Default.Star else androidx.compose.material.icons.Icons.Outlined.Star,
                                        contentDescription = "$i stars",
                                        tint = if (isSelected) SaffronPrimary else InkFaint,
                                        modifier = Modifier.size(22.dp).scale(scale)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Comment Input Field
                        OutlinedTextField(
                            value = newCommentText,
                            onValueChange = { newCommentText = it },
                            placeholder = {
                                Text(
                                    text = if (currentLangCode == "hi") "अपनी टिप्पणी या अनुभव यहाँ लिखें..." else "Write your feedback or comment here...",
                                    fontSize = 12.5.sp,
                                    color = InkFaint
                                )
                            },
                            singleLine = false,
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Saffron,
                                unfocusedBorderColor = EditorialLineStrong,
                                focusedContainerColor = PaperCard,
                                unfocusedContainerColor = PaperCard
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                val text = newCommentText.trim()
                                if (text.isBlank()) return@Button
                                val authUser = FirebaseAuth.getInstance().currentUser
                                if (authUser == null) {
                                    Toast.makeText(
                                        context,
                                        if (currentLangCode == "hi") "टिप्पणी भेजने के लिए कृपया साइन इन करें" else "Please sign in to post a comment",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@Button
                                }
                                val authorName = UserSession(context).getUserName()
                                    .takeIf { it.isNotBlank() && it != "Sadhak" }
                                    ?: authUser.displayName?.trim()?.takeIf { it.isNotBlank() }
                                    ?: "Devotee"
                                coroutineScope.launch {
                                    isPostingComment = true
                                    val success = CommentRepository.postComment(cardId, authorName, text, selectedRating)
                                    if (success) {
                                        newCommentText = ""
                                        selectedRating = 5
                                        commentsList = CommentRepository.fetchComments(cardId)
                                        Toast.makeText(
                                            context,
                                            if (currentLangCode == "hi") "टिप्पणी सफलतापूर्वक सहेजी गई" else "Comment posted",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            if (currentLangCode == "hi") "टिप्पणी भेजने में समस्या हुई, पुनः प्रयास करें" else "Unable to post comment. Please try again.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    isPostingComment = false
                                }
                            },
                            enabled = newCommentText.isNotBlank() && !isPostingComment,
                            colors = ButtonDefaults.buttonColors(containerColor = Saffron),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .align(Alignment.End)
                                .heightIn(min = 48.dp)
                        ) {
                            if (isPostingComment) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text(
                                    text = if (currentLangCode == "hi") "टिप्पणी भेजें" else "Post Comment",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = BorderLight)
                        Spacer(modifier = Modifier.height(12.dp))

                        if (commentsList.isEmpty()) {
                            Text(
                                text = if (currentLangCode == "hi") "अभी तक कोई टिप्पणी नहीं है। पहली टिप्पणी आप लिखें!" else "No comments yet. Be the first to share your feedback!",
                                fontSize = 12.sp,
                                color = InkSoft,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                commentsList.forEach { comment ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = comment.userName,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.5.sp,
                                                        color = Ink
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        for (s in 1..5) {
                                                            Icon(
                                                                imageVector = if (s <= comment.rating) androidx.compose.material.icons.Icons.Default.Star else androidx.compose.material.icons.Icons.Outlined.Star,
                                                                contentDescription = null,
                                                                tint = if (s <= comment.rating) SaffronPrimary else InkFaint,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                val dateStr = java.text.SimpleDateFormat("d MMM, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(comment.timestamp))
                                                Text(
                                                    text = dateStr,
                                                    fontSize = 12.sp,
                                                    color = InkFaint
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = comment.commentText,
                                                fontSize = 12.5.sp,
                                                color = InkSoft,
                                                lineHeight = 17.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}

private fun getDefaultCardContent(cardId: String, isHindi: Boolean): FirestoreCardContent {
    return when (cardId) {
        "family" -> FirestoreCardContent(
            cardId = cardId,
            titleHi = "पारिवारिक शांति एवं क्लेश निवारण",
            titleEn = "Family Peace & Harmony",
            emoji = "",
            descriptionHi = "परिवार में आपसी मनमुटाव, गृह क्लेश, आपसी प्रेम की कमी और वास्तु दोष का वैदिक समाधान।",
            descriptionEn = "Vedic solutions for family disputes, lack of harmony, and domestic peace.",
            remedies = listOf(
                "प्रतिदिन घर के मुख्य द्वार पर शुद्ध घी का दीपक जलाएं।",
                "गुरुवार को पीले वस्त्र धारण कर बृहस्पति स्तोत्र का पाठ करें।",
                "परिवार के सभी सदस्य मिलकर सामूहिक रूप से संध्या आरती करें।"
            ),
            existsInCloud = false
        )
        "career" -> FirestoreCardContent(
            cardId = cardId,
            titleHi = "करियर, व्यापार एवं सफलता",
            titleEn = "Career & Business Success",
            emoji = "",
            descriptionHi = "नौकरी में उन्नति, व्यवसाय में वृद्धि, आर्थिक बाधाओं और साक्षात्कार में सफलता के उपाय।",
            descriptionEn = "Solutions for career advancement, business growth, and overcoming obstacles.",
            remedies = listOf(
                "प्रत्येक बुधवार को गणेश जी को दूर्वा व मोदक अर्पित करें।",
                "कार्यक्षेत्र में उत्तर दिशा की ओर मुख करके कार्य करें।",
                "शनिवार को पीपल के वृक्ष के नीचे सरसों के तेल का दीपक जलाएं।"
            ),
            existsInCloud = false
        )
        "marriage" -> FirestoreCardContent(
            cardId = cardId,
            titleHi = "विवाह, प्रेम एवं संबंध",
            titleEn = "Marriage & Relationships",
            emoji = "",
            descriptionHi = "विवाह में आ रही बाधाएं, मांगलिक दोष, वैवाहिक जीवन में मधुरता और प्रेम संबंध के उपाय।",
            descriptionEn = "Remedies for marriage delays, manglik dosha, and relationship harmony.",
            remedies = listOf(
                "शीघ्र विवाह हेतु गुरुवार को केले के वृक्ष का पूजन करें।",
                "माता गौरी और भगवान शिव की नियमित पूजा अर्चना करें।",
                "शुक्रवार को जरूरतमंदों को सफेद वस्तु या चावल का दान करें।"
            ),
            existsInCloud = false
        )
        "wealth" -> FirestoreCardContent(
            cardId = cardId,
            titleHi = "धन, समृद्धि एवं लक्ष्मी कृपा",
            titleEn = "Wealth, Prosperity & Abundance",
            emoji = "",
            descriptionHi = "आर्थिक तंगी, व्यापार में नुकसान, धन संचय में बाधा और स्थिर आय हेतु शास्त्रसम्मत वैदिक उपाय।",
            descriptionEn = "Vedic solutions for financial stability, wealth accumulation, and business prosperity.",
            remedies = listOf(
                "शुक्रवार को कनकधारा स्तोत्र अथवा श्री सूक्त का पाठ करें।",
                "घर की तिजोरी या धन स्थान पर लाल कपड़े में एकाक्षी नारियल रखें।",
                "प्रतिदिन प्रथम रोटी गौमाता को गुड़ के साथ अर्पित करें।"
            ),
            existsInCloud = false
        )
        "negativity" -> FirestoreCardContent(
            cardId = cardId,
            titleHi = "नकारात्मक ऊर्जा एवं नजर दोष निवारण",
            titleEn = "Negativity & Evil Eye Protection",
            emoji = "",
            descriptionHi = "अकारण भय, घर में भारीपन, नजर दोष, नकारात्मक ऊर्जा और मानसिक अशांति से संपूर्ण मुक्ति के उपाय।",
            descriptionEn = "Vedic protective remedies against negative energies, evil eye, and distress.",
            remedies = listOf(
                "प्रतिदिन संध्याकाल में घर में गूगल और लोबान की धूप दें।",
                "नित्य हनुमान चालीसा अथवा बजरंग बाण का 7 बार पाठ करें।",
                "शनिवार को सेंधा नमक मिले जल से घर में पोंछा लगाएं।"
            ),
            existsInCloud = false
        )
        "pitrdosh" -> FirestoreCardContent(
            cardId = cardId,
            titleHi = "पितृदोष शांति एवं पितृ कृपा",
            titleEn = "Pitra Dosh Relief & Ancestral Blessings",
            emoji = "",
            descriptionHi = "वंश वृद्धि में बाधा, पारिवारिक अशांति, कार्यों में अड़चन और पितृ दोष से मुक्ति के प्रामाणिक उपाय।",
            descriptionEn = "Authentic Vedic remedies for Pitra Dosh relief, peace of ancestors, and family blessings.",
            remedies = listOf(
                "प्रत्येक अमावस्या को पितरों के निमित्त काले तिल, जल और दुग्ध से तर्पण करें।",
                "पीपल के वृक्ष में दोपहर से पूर्व जल और कच्चा दूध अर्पित कर परिक्रमा करें।",
                "ब्राह्मण अथवा जरूरतमंद को अन्न, वस्त्र और फल का दान करें।"
            ),
            existsInCloud = false
        )
        "health" -> FirestoreCardContent(
            cardId = cardId,
            titleHi = "स्वास्थ्य, आरोग्य एवं शांति",
            titleEn = "Health & Well-being",
            emoji = "",
            descriptionHi = "दीर्घकालिक स्वास्थ्य समस्याएं, मानसिक तनाव, अनिद्रा और शारीरिक ऊर्जा में वृद्धि के उपाय।",
            descriptionEn = "Vedic health remedies for chronic issues, stress, and vitality.",
            remedies = listOf(
                "महामृत्युंजय मंत्र का 108 बार नियमित जप करें।",
                "प्रातःकाल सूर्योदय के समय तांबे के लोटे से सूर्य को अर्घ्य दें।",
                "सोमवार को शिवलिंग पर कच्चा दूध व बेलपत्र अर्पित करें।"
            ),
            existsInCloud = false
        )
        else -> FirestoreCardContent(
            cardId = cardId,
            titleHi = "वैदिक समाधान एवं मार्गदर्शन",
            titleEn = "Vedic Guidance & Remedies",
            emoji = "",
            descriptionHi = "आपके जीवन की विशिष्ट समस्याओं के लिए पराशर पद्धति एवं वैदिक आध्यात्मिक आधारित समाधान।",
            descriptionEn = "Personalized Vedic solutions based on your unique card selection.",
            remedies = listOf(
                "नित्य प्रातः अपने इष्टदेव का स्मरण कर दिन की शुरुआत करें।",
                "सात्विक आहार अपनाएं और नियमित ध्यान (Meditation) करें।",
                "किसी अनुभवी वैदिक आचार्य से व्यक्तिगत परामर्श लें।"
            ),
            existsInCloud = false
        )
    }
}
