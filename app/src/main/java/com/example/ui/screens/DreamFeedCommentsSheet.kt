package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.components.DevCommentSkeleton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.models.DreamCommentItem
import com.example.ui.models.PublicDreamItem
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.online
import com.example.utils.localizedString
import java.util.Locale

internal enum class DreamTopicFilter(val labelRes: Int) {
    ALL(R.string.dream_filter_all),
    SAVED(R.string.dream_filter_saved),
    DRISHTI(R.string.dream_filter_drishti),
    TEMPLE(R.string.dream_filter_temple),
    ANCESTORS(R.string.dream_filter_ancestors),
    WATER(R.string.dream_filter_water),
    NATURE(R.string.dream_filter_nature)
}

internal fun dreamMatchesTopicFilter(
    dream: PublicDreamItem,
    filter: DreamTopicFilter,
    savedDreamIds: Set<String> = emptySet()
): Boolean {
    if (filter == DreamTopicFilter.ALL) return true
    if (filter == DreamTopicFilter.SAVED) return dream.dreamId in savedDreamIds
    if (filter == DreamTopicFilter.DRISHTI) return dream.topSadhakComment != null
    val haystack = buildString {
        append(dream.dreamText)
        append(' ')
        append(dream.tags.joinToString(" "))
        dream.topSadhakComment?.text?.let {
            append(' ')
            append(it)
        }
    }.lowercase(Locale.ROOT)
    val keywords = when (filter) {
        DreamTopicFilter.TEMPLE -> listOf(
            "temple", "mandir", "shiva", "shiv", "ganesh", "devi", "durga", "hanuman",
            "krishna", "ram", "puja", "pooja", "diya", "lamp", "deity", "god", "idol",
            "मंदिर", "शिव", "गणेश", "देवी", "दुर्गा", "हनुमान", "कृष्ण", "राम", "पूजा", "दीप", "भगवान", "मूर्ति"
        )
        DreamTopicFilter.ANCESTORS -> listOf(
            "ancestor", "father", "mother", "grandparent", "grandfather", "grandmother",
            "pitra", "pitr", "dad", "mom", "elder", "deceased",
            "पूर्वज", "पितृ", "पिता", "माता", "दादा", "दादी", "नाना", "नानी", "बुजुर्ग"
        )
        DreamTopicFilter.WATER -> listOf(
            "water", "river", "ganga", "ocean", "sea", "rain", "flood", "lake", "pond", "well",
            "जल", "पानी", "नदी", "गंगा", "समुद्र", "बारिश", "वर्षा", "बाढ़", "तालाब", "कुआं"
        )
        DreamTopicFilter.NATURE -> listOf(
            "snake", "cobra", "serpent", "cow", "elephant", "dog", "bird", "lion", "tiger",
            "cat", "horse", "tree", "forest", "flower", "lotus",
            "सांप", "नाग", "सर्प", "गाय", "हाथी", "कुत्ता", "पक्षी", "शेर", "पेड़", "वन", "फूल", "कमल"
        )
        else -> emptyList()
    }
    return keywords.any { haystack.contains(it) }
}

internal fun dreamMatchesQuery(dream: PublicDreamItem, rawQuery: String): Boolean {
    val q = rawQuery.trim().lowercase(Locale.ROOT)
    if (q.isEmpty()) return true
    return dream.dreamText.lowercase(Locale.ROOT).contains(q) ||
        dream.authorName.lowercase(Locale.ROOT).contains(q) ||
        dream.authorCity.lowercase(Locale.ROOT).contains(q) ||
        dream.tags.any { it.lowercase(Locale.ROOT).contains(q) } ||
        (dream.topSadhakComment?.text?.lowercase(Locale.ROOT)?.contains(q) == true)
}

@Composable
fun DreamCommentsSheetContent(
    dream: PublicDreamItem,
    comments: List<DreamCommentItem>,
    isLoading: Boolean,
    isPosting: Boolean,
    isVerifiedSadhak: Boolean = false,
    isHindi: Boolean = false,
    currentUserId: String = "",
    onClose: () -> Unit,
    onAskDeeper: () -> Unit = {},
    onPostComment: (text: String, role: String, onClear: () -> Unit) -> Unit,
    onDeleteComment: (DreamCommentItem) -> Unit = {},
    onReportComment: (DreamCommentItem) -> Unit = {},
    onBlockUser: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var newCommentText by remember { mutableStateOf("") }
    var selectedRole by remember(isVerifiedSadhak) { mutableStateOf("user") }
    val focusManager = LocalFocusManager.current
    val colorScheme = MaterialTheme.colorScheme

    val seekerName = if (dream.isAnonymous) {
        context.localizedString(R.string.dream_anonymous_author, isHindi)
    } else {
        dream.authorName.trim()
            .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
            ?: context.localizedString(R.string.dream_seeker_default, isHindi)
    }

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
                    text = context.localizedString(R.string.dream_owner_title, isHindi, seekerName),
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface
                )
                Text(
                    text = formatDreamRelativeTime(context, dream.timestamp, isHindi = isHindi),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_comments_sheet_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = context.localizedString(R.string.dream_close_cd, isHindi),
                    tint = colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider(color = colorScheme.outlineVariant)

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
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurface
                )
            }

            dream.topSadhakComment?.let { drishti ->
                item(key = "detail_drishti_inset") {
                    VerifiedSadhakDrishtiInset(
                        sadhakComment = drishti,
                        showDeepLink = true,
                        isHindi = isHindi,
                        onDeepConsultClick = onAskDeeper
                    )
                }
            }

            item(key = "detail_replies_header") {
                Text(
                    text = context.localizedString(R.string.dream_replies_header, isHindi, comments.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            if (isLoading && comments.isEmpty()) {
                item(key = "detail_loading_comments") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        repeat(3) {
                            DevCommentSkeleton()
                        }
                    }
                }
            } else if (comments.isEmpty()) {
                item(key = "detail_no_comments") {
                    Text(
                        text = context.localizedString(R.string.dream_no_replies, isHindi),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(items = comments, key = { it.commentId }) { comment ->
                    CommentItemCard(
                        comment = comment,
                        isHindi = isHindi,
                        isOwner = currentUserId.isNotBlank() && comment.userId == currentUserId,
                        onDeleteClick = { onDeleteComment(comment) },
                        onReportClick = { onReportComment(comment) },
                        onBlockClick = { onBlockUser(comment.userId) }
                    )
                }
            }
        }

        HorizontalDivider(color = colorScheme.outlineVariant)

        if (isVerifiedSadhak) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.localizedString(R.string.dream_reply_as, isHindi),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
                listOf(
                    "user" to context.localizedString(R.string.dream_seeker_default, isHindi),
                    "sadhak" to context.localizedString(R.string.dream_verified_sadhak, isHindi)
                ).forEach { (role, label) ->
                    val active = selectedRole == role
                    val activeBg = if (role == "sadhak") colorScheme.secondaryContainer else colorScheme.primaryContainer
                    val activeBorder = if (role == "sadhak") colorScheme.online else colorScheme.primary
                    val activeText = if (role == "sadhak") colorScheme.onSecondaryContainer else colorScheme.onPrimaryContainer
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (active) activeBg else Color.Transparent,
                        border = BorderStroke(1.dp, if (active) activeBorder else colorScheme.outlineVariant),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { selectedRole = role }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) activeText else colorScheme.onSurfaceVariant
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
                        text = context.localizedString(
                            if (selectedRole == "sadhak") R.string.dream_reply_hint_sadhak else R.string.dream_reply_hint_seeker,
                            isHindi
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                },
                maxLines = 3,
                shape = MaterialTheme.shapes.large,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colorScheme.primary,
                    unfocusedBorderColor = colorScheme.outlineVariant,
                    focusedContainerColor = colorScheme.surfaceVariant,
                    unfocusedContainerColor = colorScheme.surfaceVariant,
                    focusedTextColor = colorScheme.onSurface,
                    unfocusedTextColor = colorScheme.onSurface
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
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("submit_comment_button")
            ) {
                if (isPosting) {
                    CircularProgressIndicator(color = colorScheme.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = context.localizedString(R.string.dream_send_reply_cd, isHindi),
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
    isOwner: Boolean = false,
    onDeleteClick: () -> Unit = {},
    onReportClick: () -> Unit = {},
    onBlockClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isSadhak = comment.authorRole.equals("sadhak", ignoreCase = true)
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineColor = colorScheme.online
    val bgColor = if (isSadhak) {
        colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.45f else 0.85f)
    } else {
        colorScheme.surfaceVariant
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = bgColor,
        border = BorderStroke(
            1.dp,
            if (isSadhak) onlineColor.copy(alpha = 0.35f) else colorScheme.outline
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("comment_card_${comment.commentId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSadhak) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(onlineColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = context.localizedString(R.string.dream_verified_sadhak, isHindi),
                            tint = colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                } else {
                    CommunityAuthorAvatar(
                        name = comment.authorName,
                        avatarId = comment.authorAvatarId,
                        photoUrl = comment.authorPhotoUrl,
                        size = 28.dp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = comment.authorName.ifBlank {
                            context.localizedString(
                                if (isSadhak) R.string.dream_verified_sadhak else R.string.dream_seeker_default,
                                isHindi
                            )
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = formatDreamRelativeTime(context, comment.timestamp, isHindi = isHindi),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                if (isOwner) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(onClick = onDeleteClick)
                            .testTag("comment_delete_button_${comment.commentId}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = context.localizedString(R.string.dream_action_delete, isHindi),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.error
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(onClick = onReportClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = context.localizedString(R.string.dream_action_report, isHindi),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.error
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(onClick = onBlockClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = context.localizedString(R.string.dream_action_block, isHindi),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = comment.text,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface
            )
        }
    }
}
