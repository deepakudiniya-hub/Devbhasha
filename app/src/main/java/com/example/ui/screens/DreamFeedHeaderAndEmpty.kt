package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.R
import com.example.utils.localizedString

@Composable
internal fun DreamFeedTopBar(
    savedOnly: Boolean,
    isHindi: Boolean,
    onBackClick: () -> Unit,
    onToggleSaved: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        color = colorScheme.surfaceContainerLow,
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
                        contentDescription = context.localizedString(R.string.dream_back_cd, isHindi),
                        tint = colorScheme.onSurface
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                ) {
                    Text(
                        text = context.localizedString(R.string.dream_title, isHindi),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onToggleSaved,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dreams_saved_filter_button")
                ) {
                    Icon(
                        imageVector = if (savedOnly) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = context.localizedString(
                            if (savedOnly) R.string.dream_saved_filter_on_cd else R.string.dream_saved_filter_off_cd,
                            isHindi
                        ),
                        tint = if (savedOnly) colorScheme.primary else colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = colorScheme.outlineVariant)
        }
    }
}

@Composable
internal fun DreamFeedEditorialHeader(
    effectiveSavedOnly: Boolean,
    isHindi: Boolean,
    onToggleSaved: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                text = context.localizedString(R.string.dream_title, isHindi),
                style = MaterialTheme.typography.displaySmall,
                color = colorScheme.onBackground,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = context.localizedString(R.string.dream_subtitle, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        }
        IconButton(
            onClick = onToggleSaved,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("dreams_saved_filter_button")
        ) {
            Icon(
                imageVector = if (effectiveSavedOnly) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = context.localizedString(
                    if (effectiveSavedOnly) R.string.dream_saved_filter_on_cd else R.string.dream_saved_filter_off_cd,
                    isHindi
                ),
                tint = if (effectiveSavedOnly) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
internal fun DreamFeedEmptyStateCard(
    effectiveSavedOnly: Boolean,
    hasActiveFilters: Boolean,
    hasLoadError: Boolean,
    isHindi: Boolean,
    onAction: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        shape = MaterialTheme.shapes.large,
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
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
                    .background(colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (effectiveSavedOnly) Icons.Outlined.BookmarkBorder else Icons.Outlined.Bedtime,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = when {
                    effectiveSavedOnly -> context.localizedString(R.string.dream_empty_saved_title, isHindi)
                    hasActiveFilters -> context.localizedString(R.string.dream_empty_filtered_title, isHindi)
                    hasLoadError -> context.localizedString(R.string.dream_empty_error_title, isHindi)
                    else -> context.localizedString(R.string.dream_empty_default_title, isHindi)
                },
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = context.localizedString(
                    when {
                        effectiveSavedOnly -> R.string.dream_empty_saved_subtitle
                        hasActiveFilters -> R.string.dream_empty_filtered_subtitle
                        else -> R.string.dream_empty_default_subtitle
                    },
                    isHindi
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(15.dp),
                border = BorderStroke(1.dp, colorScheme.primary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.primary),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("dream_feed_retry_button")
            ) {
                Text(
                    text = context.localizedString(
                        if (hasActiveFilters) R.string.dream_reset_filters else R.string.dream_retry,
                        isHindi
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
