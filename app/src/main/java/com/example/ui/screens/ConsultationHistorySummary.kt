package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.localizedString
import java.util.Locale

internal data class ConsultationHistorySummary(
    val totalCount: Int,
    val callCount: Int,
    val chatCount: Int,
    val totalMinutes: Int,
    val totalSpentRupees: Double,
    val ratedCount: Int,
    val avgRating: String
)

internal fun filterConsultationHistory(
    records: List<ConsultationRecord>,
    tabFilter: String,
    searchQuery: String
): List<ConsultationRecord> {
    val tabFiltered = when (tabFilter) {
        "calls" -> records.filter { it.type.lowercase(Locale.ROOT) == "call" }
        "chats" -> records.filter { it.type.lowercase(Locale.ROOT) == "chat" }
        "unrated" -> records.filter { it.rating == 0 }
        "rated" -> records.filter { it.rating > 0 }
        else -> records
    }
    val trimmed = searchQuery.trim().lowercase(Locale.ROOT)
    if (trimmed.isEmpty()) return tabFiltered
    return tabFiltered.filter { record ->
        record.sadhakName.lowercase(Locale.ROOT).contains(trimmed) ||
            record.sadhakTitle.lowercase(Locale.ROOT).contains(trimmed) ||
            record.feedback.lowercase(Locale.ROOT).contains(trimmed) ||
            record.tags.any { it.lowercase(Locale.ROOT).contains(trimmed) }
    }
}

internal fun computeConsultationHistorySummary(
    records: List<ConsultationRecord>
): ConsultationHistorySummary {
    val totalCount = records.size
    val callCount = records.count { it.type.lowercase(Locale.ROOT) == "call" }
    val chatCount = records.count { it.type.lowercase(Locale.ROOT) == "chat" }
    val totalSeconds = records.sumOf { it.durationSeconds.coerceAtLeast(0) }
    val totalMinutes = if (totalSeconds <= 0) 0 else (totalSeconds + 59) / 60
    val totalSpentRupees = records.sumOf { (it.amountRupees ?: 0.0).coerceAtLeast(0.0) }
    val ratedRecords = records.filter { it.rating > 0 }
    val ratedCount = ratedRecords.size
    val avgRating = if (ratedCount > 0) {
        String.format(Locale.US, "%.1f", ratedRecords.map { it.rating }.average())
    } else "—"
    return ConsultationHistorySummary(
        totalCount = totalCount,
        callCount = callCount,
        chatCount = chatCount,
        totalMinutes = totalMinutes,
        totalSpentRupees = totalSpentRupees,
        ratedCount = ratedCount,
        avgRating = avgRating
    )
}

@Composable
internal fun ConsultationHistorySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val isActive = query.isNotBlank()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (isActive) 1.25.dp else 1.dp,
            color = if (isActive) colorScheme.primary else colorScheme.outline
        ),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = if (query.isNotEmpty()) 4.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = if (isActive) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = context.localizedString(R.string.hist_search_hint, isHindi),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("history_search_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = context.localizedString(R.string.hist_search_clear_cd, isHindi),
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ConsultationHistorySummaryCard(
    summary: ConsultationHistorySummary,
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val dividerColor = colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.72f)
    val spentDisplay = if (summary.totalSpentRupees % 1.0 == 0.0) {
        "₹${summary.totalSpentRupees.toInt()}"
    } else {
        String.format(Locale.US, "₹%.0f", summary.totalSpentRupees)
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("history_summary_strip"),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
            ) {
                Text(
                    text = "${summary.totalCount}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = context.localizedString(R.string.hist_stat_total, isHindi),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(dividerColor)
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
            ) {
                Text(
                    text = "${summary.totalMinutes}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("history_summary_minutes")
                )
                Text(
                    text = context.localizedString(R.string.hist_stat_minutes, isHindi),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(dividerColor)
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
            ) {
                Text(
                    text = spentDisplay,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("history_summary_spent")
                )
                Text(
                    text = context.localizedString(R.string.hist_stat_spent, isHindi),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(dividerColor)
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = summary.avgRating,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = context.localizedString(R.string.hist_stat_avg_rating, isHindi),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
