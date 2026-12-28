package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.OfferAmberGoldEnd
import com.example.ui.theme.OfferAntiqueGold
import com.example.ui.theme.OfferCharcoalStart
import com.example.ui.theme.OfferSaffronStart
import com.example.ui.theme.OfferTerracottaEnd
import com.example.ui.theme.OfferWarmGoldMuted
import com.example.ui.theme.OfferWarmIvory
import com.example.ui.theme.online
import com.example.utils.HapticFeedbackHelper
import com.example.utils.localizedString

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
internal fun SadhakFirstRechargeOfferBanner(
    isHindi: Boolean,
    onClaimClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape(16.dp)

    Surface(
        onClick = {
            HapticFeedbackHelper.playLightTap(haptic)
            onClaimClick()
        },
        shape = cardShape,
        color = OfferCharcoalStart,
        border = BorderStroke(1.dp, OfferAntiqueGold.copy(alpha = 0.55f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("sadhaks_first_recharge_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(OfferCharcoalStart, OfferTerracottaEnd)
                    )
                )
        ) {
            // Subtle sacred lotus / mandala line-art watermark on the right side
            Canvas(modifier = Modifier.matchParentSize()) {
                val center = Offset(x = size.width * 0.88f, y = size.height * 0.52f)
                val outerRadius = size.height * 0.72f
                val innerRadius = size.height * 0.42f
                val stroke = Stroke(width = 1.dp.toPx())
                val softGold = OfferAntiqueGold.copy(alpha = 0.14f)
                val softerGold = OfferAntiqueGold.copy(alpha = 0.10f)

                drawCircle(color = softGold, radius = outerRadius, center = center, style = stroke)
                drawCircle(color = softerGold, radius = innerRadius, center = center, style = stroke)

                val petalCount = 12
                val petalPath = Path()
                for (i in 0 until petalCount) {
                    rotate(degrees = i * (360f / petalCount), pivot = center) {
                        petalPath.reset()
                        petalPath.moveTo(center.x, center.y - innerRadius * 0.35f)
                        petalPath.quadraticTo(
                            center.x + outerRadius * 0.24f,
                            center.y - outerRadius * 0.62f,
                            center.x,
                            center.y - outerRadius
                        )
                        petalPath.quadraticTo(
                            center.x - outerRadius * 0.24f,
                            center.y - outerRadius * 0.62f,
                            center.x,
                            center.y - innerRadius * 0.35f
                        )
                        drawPath(path = petalPath, color = softGold, style = stroke)
                    }
                }

                drawCircle(
                    color = OfferAntiqueGold.copy(alpha = 0.2f),
                    radius = 3.dp.toPx(),
                    center = center
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = OfferAntiqueGold.copy(alpha = 0.14f),
                        border = BorderStroke(0.75.dp, OfferAntiqueGold.copy(alpha = 0.5f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = OfferAntiqueGold,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = context.localizedString(R.string.sadhak_offer_badge, isHindi),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = OfferAntiqueGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = context.localizedString(R.string.sadhak_offer_title, isHindi),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = OfferWarmIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = context.localizedString(R.string.sadhak_offer_subtitle, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = OfferWarmGoldMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(OfferSaffronStart, OfferAmberGoldEnd)
                            )
                        )
                        .testTag("sadhaks_offer_claim_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = context.localizedString(R.string.sadhak_offer_claim_cta, isHindi),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = OfferWarmIvory,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = OfferWarmIvory,
                            modifier = Modifier.size(13.dp)
                        )
                    }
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
    resultCount: Int = 0,
    showSortMenu: Boolean,
    isHindi: Boolean,
    onSelectFilter: (SadhakDirectoryFilter) -> Unit,
    onToggleSortMenu: (Boolean) -> Unit,
    onSelectSort: (SadhakSortOrder) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineColor = colorScheme.online
    val chipBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sadhak_filter_chips_row")
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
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
                    shape = CircleShape,
                    color = if (isSelected) colorScheme.primary else chipBg,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) colorScheme.primary else colorScheme.outline
                    ),
                    shadowElevation = if (isDark || isSelected) 0.dp else 1.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (resultCount > 0) {
                    context.localizedString(R.string.sadhak_showing_count, isHindi, resultCount)
                } else {
                    ""
                },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onSurfaceVariant
            )

            Box {
                val isCustomSort = selectedSort != SadhakSortOrder.ONLINE
                Surface(
                    shape = CircleShape,
                    color = if (isCustomSort) colorScheme.primaryContainer else chipBg,
                    border = BorderStroke(
                        1.dp,
                        if (isCustomSort) colorScheme.primary else colorScheme.outline
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onToggleSortMenu(true) }
                        .testTag("sadhak_sort_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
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
}
