package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.utils.CardComment
import com.example.utils.CommentRepository
import com.example.utils.FirestoreCardContent
import com.example.utils.UserSession
import com.example.utils.localizedString
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date

@Composable
internal fun CardCommentsSection(
    cardId: String,
    isHindi: Boolean,
    commentsList: List<CardComment>,
    commentDateFormatter: SimpleDateFormat,
    newCommentText: String,
    selectedRating: Int,
    isPostingComment: Boolean,
    onCommentTextChange: (String) -> Unit,
    onRatingChange: (Int) -> Unit,
    onPostingChange: (Boolean) -> Unit,
    onCommentsUpdated: (List<CardComment>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_comments_section")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.Chat,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = context.localizedString(R.string.card_comments_title, isHindi),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = context.localizedString(R.string.card_rate_label, isHindi),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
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
                        onClick = { onRatingChange(i) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("card_comment_star_$i")
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.Star else Icons.Outlined.Star,
                            contentDescription = context.localizedString(R.string.card_stars_cd, isHindi, i),
                            tint = if (isSelected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .size(22.dp)
                                .scale(scale)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = newCommentText,
                onValueChange = onCommentTextChange,
                placeholder = {
                    Text(
                        text = context.localizedString(R.string.card_comment_hint, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.outlineVariant,
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_comment_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    val text = newCommentText.trim()
                    if (text.isBlank()) return@Button
                    val authUser = FirebaseAuth.getInstance().currentUser
                    if (authUser == null) {
                        Toast.makeText(
                            context,
                            context.localizedString(R.string.card_comment_sign_in_required, isHindi),
                            Toast.LENGTH_SHORT
                        ).show()
                        return@Button
                    }
                    val authorName = UserSession(context).getUserName()
                        .takeIf { it.isNotBlank() && it != "Sadhak" }
                        ?: authUser.displayName?.trim()?.takeIf { it.isNotBlank() }
                        ?: "Devotee"
                    coroutineScope.launch {
                        onPostingChange(true)
                        val success = CommentRepository.postComment(cardId, authorName, text, selectedRating)
                        if (success) {
                            onCommentTextChange("")
                            onRatingChange(5)
                            onCommentsUpdated(CommentRepository.fetchComments(cardId))
                            Toast.makeText(
                                context,
                                context.localizedString(R.string.card_comment_posted, isHindi),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                context.localizedString(R.string.card_comment_failed, isHindi),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        onPostingChange(false)
                    }
                },
                enabled = newCommentText.isNotBlank() && !isPostingComment,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                shape = RoundedCornerShape(15.dp),
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 48.dp)
                    .testTag("card_comment_post_button")
            ) {
                if (isPostingComment) {
                    CircularProgressIndicator(
                        color = colors.onPrimary,
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = context.localizedString(R.string.card_post_comment, isHindi),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = colors.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            if (commentsList.isEmpty()) {
                Text(
                    text = context.localizedString(R.string.card_no_comments, isHindi),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    fontStyle = FontStyle.Italic
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    commentsList.forEachIndexed { index, comment ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_comment_item_${comment.id.ifBlank { index.toString() }}")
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
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            for (s in 1..5) {
                                                Icon(
                                                    imageVector = if (s <= comment.rating) Icons.Default.Star else Icons.Outlined.Star,
                                                    contentDescription = null,
                                                    tint = if (s <= comment.rating) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.45f),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = commentDateFormatter.format(Date(comment.timestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = comment.commentText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun getDefaultCardContent(context: Context, cardId: String): FirestoreCardContent {
    val (titleRes, descRes, remedyResList) = when (cardId) {
        "family" -> Triple(
            R.string.default_card_family_title,
            R.string.default_card_family_desc,
            listOf(
                R.string.default_card_family_remedy_1,
                R.string.default_card_family_remedy_2,
                R.string.default_card_family_remedy_3
            )
        )
        "career" -> Triple(
            R.string.default_card_career_title,
            R.string.default_card_career_desc,
            listOf(
                R.string.default_card_career_remedy_1,
                R.string.default_card_career_remedy_2,
                R.string.default_card_career_remedy_3
            )
        )
        "marriage" -> Triple(
            R.string.default_card_marriage_title,
            R.string.default_card_marriage_desc,
            listOf(
                R.string.default_card_marriage_remedy_1,
                R.string.default_card_marriage_remedy_2,
                R.string.default_card_marriage_remedy_3
            )
        )
        "wealth" -> Triple(
            R.string.default_card_wealth_title,
            R.string.default_card_wealth_desc,
            listOf(
                R.string.default_card_wealth_remedy_1,
                R.string.default_card_wealth_remedy_2,
                R.string.default_card_wealth_remedy_3
            )
        )
        "negativity" -> Triple(
            R.string.default_card_negativity_title,
            R.string.default_card_negativity_desc,
            listOf(
                R.string.default_card_negativity_remedy_1,
                R.string.default_card_negativity_remedy_2,
                R.string.default_card_negativity_remedy_3
            )
        )
        "pitrdosh" -> Triple(
            R.string.default_card_pitrdosh_title,
            R.string.default_card_pitrdosh_desc,
            listOf(
                R.string.default_card_pitrdosh_remedy_1,
                R.string.default_card_pitrdosh_remedy_2,
                R.string.default_card_pitrdosh_remedy_3
            )
        )
        "health" -> Triple(
            R.string.default_card_health_title,
            R.string.default_card_health_desc,
            listOf(
                R.string.default_card_health_remedy_1,
                R.string.default_card_health_remedy_2,
                R.string.default_card_health_remedy_3
            )
        )
        else -> Triple(
            R.string.default_card_default_title,
            R.string.default_card_default_desc,
            listOf(
                R.string.default_card_default_remedy_1,
                R.string.default_card_default_remedy_2,
                R.string.default_card_default_remedy_3
            )
        )
    }

    return FirestoreCardContent(
        cardId = cardId,
        titleHi = context.localizedString(titleRes, isHindi = true),
        titleEn = context.localizedString(titleRes, isHindi = false),
        emoji = "",
        descriptionHi = context.localizedString(descRes, isHindi = true),
        descriptionEn = context.localizedString(descRes, isHindi = false),
        remedies = remedyResList.map { context.localizedString(it, isHindi = true) },
        remediesEn = remedyResList.map { context.localizedString(it, isHindi = false) },
        existsInCloud = false
    )
}

