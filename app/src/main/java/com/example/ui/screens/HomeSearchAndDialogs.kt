package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.models.SadhakItem
import com.example.ui.theme.online
import com.example.utils.FirestoreCardContent
import com.example.utils.localizedString

@Composable
internal fun HomeInlineSearchResultsCard(
    trimmedQuery: String,
    isHindi: Boolean,
    matchedTopics: List<HomeTopicChip>,
    matchedCards: List<Pair<String, FirestoreCardContent>>,
    matchedMantras: List<VedicMantraItem>,
    matchedSadhaks: List<SadhakItem>,
    onClearSearch: () -> Unit,
    onTopicClick: (HomeTopicChip) -> Unit,
    onCardClick: (String) -> Unit,
    onMantraClick: (VedicMantraItem) -> Unit,
    onSadhakClick: (SadhakItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val hasMatches = matchedTopics.isNotEmpty() ||
        matchedCards.isNotEmpty() ||
        matchedMantras.isNotEmpty() ||
        matchedSadhaks.isNotEmpty()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("home_search_results_card")
    ) {
        if (!hasMatches) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.localizedString(R.string.home_search_no_matches, isHindi, trimmedQuery),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                )
                TextButton(
                    onClick = onClearSearch,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_search_empty_clear")
                ) {
                    Text(
                        text = context.localizedString(R.string.home_search_clear, isHindi),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.primary
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (matchedTopics.isNotEmpty()) {
                    SearchSectionHeader(context.localizedString(R.string.home_search_section_topics, isHindi))
                    matchedTopics.forEach { topic ->
                        SearchResultRow(
                            icon = topic.icon,
                            label = if (isHindi) topic.labelHi else topic.labelEn,
                            onClick = { onTopicClick(topic) }
                        )
                    }
                }

                if (matchedCards.isNotEmpty()) {
                    SearchSectionHeader(context.localizedString(R.string.home_search_section_cards, isHindi))
                    matchedCards.take(4).forEach { (cardId, content) ->
                        SearchResultRow(
                            icon = Icons.Outlined.AutoStories,
                            label = if (isHindi) content.titleHi.ifBlank { content.titleEn } else content.titleEn.ifBlank { content.titleHi },
                            onClick = { onCardClick(cardId) }
                        )
                    }
                }

                if (matchedMantras.isNotEmpty()) {
                    SearchSectionHeader(context.localizedString(R.string.home_search_section_mantras, isHindi))
                    matchedMantras.take(4).forEach { mantra ->
                        SearchResultRow(
                            icon = Icons.Outlined.SelfImprovement,
                            label = context.localizedString(mantra.titleRes, isHindi),
                            onClick = { onMantraClick(mantra) }
                        )
                    }
                }

                if (matchedSadhaks.isNotEmpty()) {
                    SearchSectionHeader(context.localizedString(R.string.home_search_section_sadhaks, isHindi))
                    matchedSadhaks.take(4).forEach { sadhak ->
                        val sName = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSadhakClick(sadhak) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = sName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Text(
                                    text = context.localizedString(
                                        if (sadhak.isOnline) R.string.home_search_status_online
                                        else R.string.home_search_status_book,
                                        isHindi
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (sadhak.isOnline) colorScheme.online else colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun SearchResultRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun HomeNotificationsDialog(
    liveNotice: String?,
    isHindi: Boolean,
    onManageAlerts: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colorScheme.surface,
        title = {
            Text(
                text = context.localizedString(R.string.home_notifications_title, isHindi),
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = liveNotice ?: context.localizedString(R.string.home_notifications_empty, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onManageAlerts,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("home_notifications_manage_button")
            ) {
                Text(
                    text = context.localizedString(R.string.home_notifications_manage, isHindi),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("home_notifications_close_button")
            ) {
                Text(
                    text = context.localizedString(R.string.settings_close, isHindi),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@Composable
fun AnnouncementStrip(text: String) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Campaign,
                contentDescription = null,
                tint = colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onSecondaryContainer
            )
        }
    }
}
