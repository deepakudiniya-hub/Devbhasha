package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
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
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = {
            Text(
                text = context.localizedString(R.string.hist_search_hint, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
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
        },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colorScheme.surfaceContainerLow,
            unfocusedContainerColor = colorScheme.surfaceContainerLow,
            focusedBorderColor = colorScheme.primary,
            unfocusedBorderColor = colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("history_search_input")
    )
}

@Composable
internal fun ConsultationHistorySummaryCard(
    summary: ConsultationHistorySummary,
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val spentDisplay = if (summary.totalSpentRupees % 1.0 == 0.0) {
        "₹${summary.totalSpentRupees.toInt()}"
    } else {
        String.format(Locale.US, "₹%.0f", summary.totalSpentRupees)
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("history_summary_strip"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${summary.totalCount}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.primary
                    )
                    Text(
                        text = context.localizedString(R.string.hist_stat_total, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(colorScheme.outlineVariant)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${summary.totalMinutes}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.secondary,
                        modifier = Modifier.testTag("history_summary_minutes")
                    )
                    Text(
                        text = context.localizedString(R.string.hist_stat_minutes, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(colorScheme.outlineVariant)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = spentDisplay,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onSurface,
                        modifier = Modifier.testTag("history_summary_spent")
                    )
                    Text(
                        text = context.localizedString(R.string.hist_stat_spent, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(colorScheme.outlineVariant)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = summary.avgRating,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = context.localizedString(R.string.hist_stat_avg_rating, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
