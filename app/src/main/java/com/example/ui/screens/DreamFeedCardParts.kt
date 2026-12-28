package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.models.SadhakCommentSnippet
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.online
import com.example.utils.HapticFeedbackHelper
import com.example.utils.localizedString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VerifiedSadhakDrishtiInset(
    sadhakComment: SadhakCommentSnippet,
    showDeepLink: Boolean = false,
    isHindi: Boolean = false,
    onDeepConsultClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val insetBg = if (isDark) colorScheme.surfaceVariant.copy(alpha = 0.72f) else colorScheme.primaryContainer.copy(alpha = 0.55f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = insetBg,
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = if (isDark) 0.34f else 0.22f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sadhak_highlight_box")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(colorScheme.primary)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = colorScheme.online,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = context.localizedString(R.string.dream_drishti_label, isHindi),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = sadhakComment.authorName.ifBlank { context.localizedString(R.string.dream_verified_sadhak, isHindi) },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = sadhakComment.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface
                )
                if (showDeepLink) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        onClick = {
                            HapticFeedbackHelper.playLightTap(haptic)
                            onDeepConsultClick()
                        },
                        shape = CircleShape,
                        color = if (isDark) colorScheme.primaryContainer else colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = if (isDark) 0.55f else 0.35f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("drishti_ask_deeper_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = context.localizedString(R.string.dream_ask_deeper_cta, isHindi),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DreamInlineSharePromptCard(
    isHindi: Boolean,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        onClick = {
            HapticFeedbackHelper.playLightTap(haptic)
            onShareClick()
        },
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = if (isDark) 0.dp else 1.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dreams_inline_share_prompt")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = context.localizedString(R.string.dream_inline_share_prompt, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Surface(
                shape = CircleShape,
                color = colorScheme.primary,
                modifier = Modifier.testTag("dreams_inline_share_button")
            ) {
                Text(
                    text = context.localizedString(R.string.dream_inline_share_cta, isHindi),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onPrimary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun DreamDisclaimerFooter(
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    Text(
        text = context.localizedString(R.string.dream_disclaimer, isHindi),
        style = MaterialTheme.typography.bodySmall,
        color = colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("dream_feed_disclaimer")
    )
}

fun formatDreamRelativeTime(context: Context, timestamp: Long, isHindi: Boolean = false): String {
    if (timestamp <= 0L) return context.localizedString(R.string.dream_time_recently, isHindi)
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60_000L -> context.localizedString(R.string.dream_time_just_now, isHindi)
        diff < 3600_000L -> {
            val mins = diff / 60_000L
            context.localizedString(R.string.dream_time_mins_ago, isHindi, mins)
        }
        diff < 86400_000L -> {
            val hrs = diff / 3600_000L
            context.localizedString(R.string.dream_time_hours_ago, isHindi, hrs)
        }
        diff < 604800_000L -> {
            val days = diff / 86400_000L
            context.localizedString(R.string.dream_time_days_ago, isHindi, days)
        }
        else -> SimpleDateFormat("dd MMM, yyyy", Locale.ENGLISH).format(Date(timestamp))
    }
}
