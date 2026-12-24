package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.online
import com.example.utils.localizedString

@Composable
internal fun SadhakDirectoryHeader(
    onlineCount: Int,
    isHindi: Boolean
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineColor = colorScheme.online

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sadhaks_header"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                text = context.localizedString(R.string.sadhak_header_title, isHindi),
                style = MaterialTheme.typography.displaySmall,
                color = colorScheme.onBackground,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = context.localizedString(R.string.sadhak_header_subtitle, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        }

        Surface(
            shape = MaterialTheme.shapes.small,
            color = if (onlineCount > 0) colorScheme.secondaryContainer else colorScheme.surfaceVariant,
            border = BorderStroke(
                1.dp,
                if (onlineCount > 0) onlineColor.copy(alpha = 0.25f) else colorScheme.outlineVariant
            ),
            modifier = Modifier.testTag("sadhaks_online_count_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (onlineCount > 0) onlineColor else colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                )
                Text(
                    text = context.localizedString(R.string.sadhak_online_count, isHindi, onlineCount),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (onlineCount > 0) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun SadhakOfflineBanner(isHindi: Boolean) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        shape = MaterialTheme.shapes.large,
        color = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.45f else 0.9f),
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sadhaks_offline_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WifiOff,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = context.localizedString(R.string.sadhak_offline_banner, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun SadhakSearchAndFilterRow(
    searchQuery: String,
    sheetFilterCount: Int,
    isHindi: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onOpenFilters: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = colorScheme.surfaceContainerLow,
            shadowElevation = if (isDark) 0.dp else 1.5.dp,
            border = BorderStroke(
                1.dp,
                if (searchQuery.isNotBlank()) colorScheme.primary.copy(alpha = 0.55f) else colorScheme.outlineVariant
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .testTag("sadhaks_search_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = context.localizedString(R.string.sadhak_search_cd, isHindi),
                    tint = if (searchQuery.isNotBlank()) colorScheme.primary else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = context.localizedString(R.string.sadhak_search_hint, isHindi),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sadhaks_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sadhaks_search_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = context.localizedString(R.string.sadhak_search_clear_cd, isHindi),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.small,
            color = if (sheetFilterCount > 0) colorScheme.primary else colorScheme.surfaceContainerLow,
            border = BorderStroke(
                1.dp,
                if (sheetFilterCount > 0) colorScheme.primary else colorScheme.outlineVariant
            ),
            shadowElevation = if (isDark) 0.dp else 1.5.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 52.dp)
                .clip(MaterialTheme.shapes.small)
                .clickable { onOpenFilters() }
                .testTag("sadhak_filters_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = context.localizedString(R.string.sadhak_filters_button, isHindi),
                    tint = if (sheetFilterCount > 0) colorScheme.onPrimary else colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                if (sheetFilterCount > 0) {
                    Text(
                        text = "$sheetFilterCount",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
internal fun SadhakFilterChipsAndSortRow(
    selectedFilter: SadhakDirectoryFilter,
    selectedSort: SadhakSortOrder,
    favoriteCount: Int,
    showSortMenu: Boolean,
    isHindi: Boolean,
    onSelectFilter: (SadhakDirectoryFilter) -> Unit,
    onToggleSortMenu: (Boolean) -> Unit,
    onSelectSort: (SadhakSortOrder) -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineColor = colorScheme.online

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sadhak_filter_chips_row")
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("sadhak_filter_chips_list")
        ) {
            items(SadhakDirectoryFilter.entries, key = { it.id }) { filter ->
                val isSelected = selectedFilter == filter
                val label = if (filter == SadhakDirectoryFilter.FAVORITES && favoriteCount > 0) {
                    context.localizedString(R.string.sadhak_filter_favorites_count, isHindi, favoriteCount)
                } else {
                    context.localizedString(filter.labelRes, isHindi)
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) colorScheme.primary else colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) colorScheme.primary else colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onSelectFilter(filter) }
                        .testTag("sadhak_filter_${filter.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (filter == SadhakDirectoryFilter.ONLINE && !isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(onlineColor)
                            )
                        } else if (filter == SadhakDirectoryFilter.FAVORITES) {
                            Icon(
                                imageVector = if (isSelected || favoriteCount > 0) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = null,
                                tint = if (isSelected) colorScheme.onPrimary else colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        Box {
            val isCustomSort = selectedSort != SadhakSortOrder.ONLINE
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (isCustomSort) colorScheme.primary.copy(alpha = 0.14f) else colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (isCustomSort) colorScheme.primary else colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onToggleSortMenu(true) }
                    .testTag("sadhak_sort_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapVert,
                        contentDescription = context.localizedString(R.string.sadhak_sort_cd, isHindi),
                        tint = if (isCustomSort) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = context.localizedString(selectedSort.chipLabelRes, isHindi),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isCustomSort) colorScheme.primary else colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            DropdownMenu(
                expanded = showSortMenu,
                onDismissRequest = { onToggleSortMenu(false) },
                containerColor = colorScheme.surfaceContainerLow
            ) {
                SadhakSortOrder.entries.forEach { option ->
                    val isActive = selectedSort == option
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = context.localizedString(option.menuLabelRes, isHindi),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isActive) colorScheme.primary else colorScheme.onSurface
                            )
                        },
                        trailingIcon = if (isActive) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = context.localizedString(R.string.sadhak_selected_cd, isHindi),
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            onSelectSort(option)
                            onToggleSortMenu(false)
                        },
                        modifier = Modifier.testTag("sadhak_sort_option_${option.id}")
                    )
                }
            }
        }
    }
}
