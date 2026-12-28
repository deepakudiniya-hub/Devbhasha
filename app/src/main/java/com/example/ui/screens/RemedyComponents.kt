package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.SageGreenContainerDark
import com.example.ui.theme.SageGreenContainerLight
import com.example.ui.theme.SageGreenDark
import com.example.ui.theme.SageGreenLight
import com.example.utils.HapticFeedbackHelper
import com.example.utils.localizedString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun formatRemedyShareText(
    remedy: SadhakRemedyItem,
    defaultTitle: String,
    categoryLine: String?,
    durationLine: String?,
    footer: String
): String {
    val lines = mutableListOf<String>()
    val title = remedy.remedyTitle.trim().ifBlank { defaultTitle.trim() }
    lines.add(title)
    if (!categoryLine.isNullOrBlank()) lines.add(categoryLine.trim())
    if (!durationLine.isNullOrBlank()) lines.add(durationLine.trim())
    if (remedy.instruction.isNotBlank()) {
        lines.add("")
        lines.add(remedy.instruction.trim())
    }
    lines.add("")
    lines.add("— ${footer.trim()}")
    return lines.joinToString("\n")
}

private fun buildLocalizedRemedyText(context: Context, remedy: SadhakRemedyItem, isHi: Boolean): String {
    val defaultTitle = context.localizedString(R.string.remedy_default_title, isHi)
    val categoryLine = remedy.category.takeIf { it.isNotBlank() }?.let {
        context.localizedString(R.string.remedy_share_category_line, isHi, it)
    }
    val durationLine = remedy.duration.takeIf { it.isNotBlank() }?.let {
        context.localizedString(R.string.remedy_share_duration_line, isHi, it)
    }
    val footer = context.localizedString(R.string.remedy_share_footer, isHi)
    return formatRemedyShareText(
        remedy = remedy,
        defaultTitle = defaultTitle,
        categoryLine = categoryLine,
        durationLine = durationLine,
        footer = footer
    )
}

internal fun shareSadhakRemedy(context: Context, remedy: SadhakRemedyItem, isHi: Boolean) {
    val shareText = buildLocalizedRemedyText(context, remedy, isHi)
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    val chooserTitle = context.localizedString(R.string.remedy_share_chooser_title, isHi)
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
    }
}

internal fun copySadhakRemedy(
    context: Context,
    remedy: SadhakRemedyItem,
    isHi: Boolean,
    onCopied: ((String) -> Unit)?
) {
    val copyText = buildLocalizedRemedyText(context, remedy, isHi)
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val label = context.localizedString(R.string.remedy_default_title, isHi)
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, copyText))
    onCopied?.invoke(context.localizedString(R.string.remedy_copied_toast, isHi))
}

@Composable
internal fun RemedyStateCard(
    testTag: String,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    verticalPadding: Int = 32,
    content: @Composable () -> Unit
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = verticalPadding.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}

@Composable
internal fun SadhakRemedyCard(
    remedy: SadhakRemedyItem,
    isHi: Boolean,
    isDark: Boolean,
    dateLocale: Locale,
    isDoneToday: Boolean = false,
    streakDays: Int = 0,
    onToggleCheckIn: (() -> Unit)? = null,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit,
    onFollowUpClick: (() -> Unit)?
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val isActive = remedy.status.trim().equals("Active", ignoreCase = true)
    var expanded by remember(remedy.id) { mutableStateOf(false) }
    val dateStr = remember(remedy.timestampMillis, dateLocale) {
        if (remedy.timestampMillis > 0L) {
            SimpleDateFormat("dd MMM yyyy", dateLocale).format(Date(remedy.timestampMillis))
        } else {
            ""
        }
    }
    val pillBg = if (isActive) {
        if (isDark) SageGreenContainerDark else SageGreenContainerLight
    } else {
        colorScheme.surfaceVariant
    }
    val pillFg = if (isActive) {
        if (isDark) SageGreenDark else SageGreenLight
    } else {
        colorScheme.onSurfaceVariant
    }
    val isExpandable = remedy.instruction.length > 110

    Surface(
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(20.dp),
        color = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("remedy_card_${remedy.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = remedy.remedyTitle.ifBlank {
                        context.localizedString(R.string.remedy_default_title, isHi)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Surface(shape = CircleShape, color = pillBg) {
                    Text(
                        text = context.localizedString(
                            if (isActive) R.string.remedy_status_active else R.string.remedy_status_completed,
                            isHi
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (remedy.category.isNotBlank()) {
                    Surface(shape = CircleShape, color = colorScheme.primaryContainer) {
                        Text(
                            text = remedy.category,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
                if (remedy.duration.isNotBlank()) {
                    Surface(shape = CircleShape, color = colorScheme.secondaryContainer) {
                        Text(
                            text = remedy.duration,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
                if (dateStr.isNotBlank()) {
                    Text(
                        text = context.localizedString(R.string.remedy_updated_label, isHi, dateStr),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (remedy.instruction.isNotBlank()) {
                Text(
                    text = remedy.instruction,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (isExpandable) {
                    Text(
                        text = context.localizedString(
                            if (expanded) R.string.remedy_show_less else R.string.remedy_read_more,
                            isHi
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.primary
                    )
                }
            }

            if (isActive && onToggleCheckIn != null) {
                val sageFg = if (isDark) SageGreenDark else SageGreenLight
                val sageBg = if (isDark) SageGreenContainerDark else SageGreenContainerLight
                Surface(
                    onClick = {
                        HapticFeedbackHelper.playLightTap(haptic)
                        onToggleCheckIn()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDoneToday) sageBg else colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.7f),
                    border = BorderStroke(
                        1.dp,
                        if (isDoneToday) sageFg.copy(alpha = 0.45f) else colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("remedy_checkin_${remedy.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isDoneToday) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = if (isDoneToday) sageFg else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = context.localizedString(
                                    if (isDoneToday) R.string.remedy_checkin_done_today else R.string.remedy_checkin_mark_done,
                                    isHi
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isDoneToday) sageFg else colorScheme.onSurface
                            )
                        }
                        if (streakDays >= 2) {
                            Surface(
                                shape = CircleShape,
                                color = if (isDoneToday) colorScheme.surface.copy(alpha = 0.75f) else colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = context.localizedString(R.string.remedy_checkin_streak, isHi, streakDays),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDoneToday) sageFg else colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = colorScheme.outline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onCopyClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("remedy_copy_${remedy.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = context.localizedString(R.string.remedy_copy_cta, isHi),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                TextButton(
                    onClick = onShareClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("remedy_share_${remedy.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = context.localizedString(R.string.remedy_card_share_cta, isHi),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (onFollowUpClick != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = onFollowUpClick,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("remedy_follow_up_${remedy.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Chat,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = context.localizedString(R.string.remedy_follow_up_cta, isHi),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
