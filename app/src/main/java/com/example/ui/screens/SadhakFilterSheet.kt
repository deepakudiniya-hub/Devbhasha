package com.example.ui.screens

import com.example.ui.components.DevSheetDragHandle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.utils.localizedString

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SadhakFilterBottomSheet(
    isHindi: Boolean,
    selectedSort: SadhakSortOrder,
    selectedLanguage: SadhakLanguageFilter,
    selectedPrice: SadhakPriceFilter,
    selectedRating: SadhakRatingFilter,
    matchingCount: Int,
    onSortChange: (SadhakSortOrder) -> Unit,
    onLanguageChange: (SadhakLanguageFilter) -> Unit,
    onPriceChange: (SadhakPriceFilter) -> Unit,
    onRatingChange: (SadhakRatingFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
        dragHandle = { DevSheetDragHandle() },
        modifier = Modifier.testTag("sadhak_filter_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.localizedString(R.string.sadhak_filters_title, isHindi),
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = context.localizedString(R.string.reviews_close_cd, isHindi),
                        tint = colorScheme.onSurfaceVariant
                    )
                }
            }

            FilterOptionSection(
                title = context.localizedString(R.string.sadhak_filters_section_sort, isHindi)
            ) {
                SadhakSortOrder.entries.forEach { option ->
                    SelectableFilterPill(
                        label = context.localizedString(option.menuLabelRes, isHindi),
                        selected = selectedSort == option,
                        onClick = { onSortChange(option) },
                        testTag = "sadhak_sheet_sort_${option.id}"
                    )
                }
            }

            FilterOptionSection(
                title = context.localizedString(R.string.sadhak_filters_section_language, isHindi)
            ) {
                SadhakLanguageFilter.entries.forEach { option ->
                    SelectableFilterPill(
                        label = context.localizedString(option.labelRes, isHindi),
                        selected = selectedLanguage == option,
                        onClick = { onLanguageChange(option) },
                        testTag = "sadhak_sheet_lang_${option.id}"
                    )
                }
            }

            FilterOptionSection(
                title = context.localizedString(R.string.sadhak_filters_section_price, isHindi)
            ) {
                SadhakPriceFilter.entries.forEach { option ->
                    SelectableFilterPill(
                        label = context.localizedString(option.labelRes, isHindi),
                        selected = selectedPrice == option,
                        onClick = { onPriceChange(option) },
                        testTag = "sadhak_sheet_price_${option.id}"
                    )
                }
            }

            FilterOptionSection(
                title = context.localizedString(R.string.sadhak_filters_section_rating, isHindi)
            ) {
                SadhakRatingFilter.entries.forEach { option ->
                    SelectableFilterPill(
                        label = context.localizedString(option.labelRes, isHindi),
                        selected = selectedRating == option,
                        onClick = { onRatingChange(option) },
                        testTag = "sadhak_sheet_rating_${option.id}"
                    )
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.onSurface),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("sadhak_filter_reset_button")
                ) {
                    Text(
                        text = context.localizedString(R.string.sadhak_filters_reset, isHindi),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.6f)
                        .heightIn(min = 50.dp)
                        .testTag("sadhak_filter_apply_button")
                ) {
                    Text(
                        text = context.localizedString(R.string.sadhak_filters_apply_count, isHindi, matchingCount),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterOptionSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SelectableFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (selected) colorScheme.primary else colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) colorScheme.primary else colorScheme.outlineVariant
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}
