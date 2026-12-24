package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.online
import com.example.utils.RemedyProgressStore
import com.example.utils.SaralUpayCatalog
import com.example.utils.SaralUpayItem
import com.example.utils.localizedString

/**
 * Saral Upay (Remedies Tab) — M3-aligned editorial design system.
 * Backed by SaralUpayCatalog and date-scoped RemedyProgressStore synced with Home.
 */
@Composable
fun BentoEditorialRemedyScreen(
    isHindi: Boolean = false,
    language: String = if (isHindi) "hi" else "en",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isHi = language.lowercase() in listOf("hi", "hindi") || isHindi
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineColor = colorScheme.online

    LaunchedEffect(Unit) {
        RemedyProgressStore.ensureLoaded(context)
    }

    val completedIds by RemedyProgressStore.completedIds.collectAsStateWithLifecycle()
    val allItems = SaralUpayCatalog.items
    val totalCount = allItems.size
    val doneCount = remember(completedIds, allItems) {
        allItems.count { it.id in completedIds }
    }
    val progressTarget = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 360),
        label = "saral_upay_progress"
    )

    var selectedCategory by rememberSaveable { mutableStateOf("all") }
    var showPendingOnly by rememberSaveable { mutableStateOf(false) }
    var activeUpay by remember { mutableStateOf<SaralUpayItem?>(null) }

    val categories = remember(isHi) {
        listOf(
            "all" to context.localizedString(R.string.remedy_cat_all, isHi),
            "morning" to context.localizedString(R.string.remedy_cat_morning, isHi),
            "evening" to context.localizedString(R.string.remedy_cat_evening, isHi),
            "family" to context.localizedString(R.string.remedy_cat_family, isHi)
        )
    }

    val filteredItems = remember(selectedCategory, showPendingOnly, completedIds, allItems) {
        val byCategory = if (selectedCategory == "all") allItems else allItems.filter { it.categoryKey == selectedCategory }
        if (showPendingOnly) byCategory.filter { it.id !in completedIds } else byCategory
    }

    val disclaimerText = context.localizedString(R.string.remedy_disclaimer, isHi)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "remedy_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = context.localizedString(R.string.remedy_title, isHi),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onBackground,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                            .testTag("remedy_screen_title")
                    )
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, onlineColor.copy(alpha = 0.28f)),
                        modifier = Modifier.testTag("remedy_done_count_pill")
                    ) {
                        Text(
                            text = context.localizedString(R.string.remedy_done_count, isHi, doneCount, totalCount),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = context.localizedString(R.string.remedy_subtitle, isHi),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "remedy_progress_bar") {
            val pct = (animatedProgress.coerceIn(0f, 1f) * 100f).toInt()
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                shadowElevation = if (isDark) 0.dp else 1.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = context.localizedString(R.string.remedy_progress_title, isHi),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(colorScheme.surfaceVariant)
                            .testTag("remedy_progress_track")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(colorScheme.primary, colorScheme.tertiary)
                                    )
                                )
                        )
                    }
                }
            }
        }

        item(key = "remedy_category_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                items(categories, key = { it.first }) { (catKey, label) ->
                    val isSelected = selectedCategory == catKey
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) colorScheme.primary else colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) colorScheme.primary else colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 40.dp)
                            .clip(CircleShape)
                            .clickable { selectedCategory = catKey }
                            .testTag("remedy_filter_$catKey")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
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
                item(key = "remedy_pending_toggle") {
                    Surface(
                        shape = CircleShape,
                        color = if (showPendingOnly) colorScheme.secondaryContainer else colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (showPendingOnly) colorScheme.secondary else colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 40.dp)
                            .clip(CircleShape)
                            .clickable { showPendingOnly = !showPendingOnly }
                            .testTag("remedy_filter_pending_only")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            if (showPendingOnly) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = context.localizedString(R.string.remedy_filter_pending_only, isHi),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (showPendingOnly) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (showPendingOnly) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item(key = "remedy_empty_all_done") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .testTag("remedy_empty_all_done_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = onlineColor,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = context.localizedString(R.string.remedy_empty_all_done_title, isHi),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = context.localizedString(R.string.remedy_empty_all_done_subtitle, isHi),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                showPendingOnly = false
                                selectedCategory = "all"
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("remedy_clear_filters_button")
                        ) {
                            Text(
                                text = context.localizedString(R.string.remedy_clear_filters_cta, isHi),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        items(filteredItems, key = { it.id }) { item ->
            val isDone = item.id in completedIds
            val title = if (isHi) item.titleHi else item.titleEn
            val subtitle = if (isHi) item.subtitleHi else item.subtitleEn
            val duration = if (isHi) item.durationHi else item.durationEn
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.98f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "remedy_card_scale"
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isDone) onlineColor.copy(alpha = 0.4f) else colorScheme.outlineVariant
                ),
                shadowElevation = if (isDone || isDark) 0.dp else 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { activeUpay = item }
                    )
                    .testTag("remedy_card_${item.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { RemedyProgressStore.toggle(context, item.id) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("remedy_toggle_${item.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (isDone) onlineColor else Color.Transparent)
                                .border(
                                    width = if (isDone) 0.dp else 1.8.dp,
                                    color = if (isDone) onlineColor else colorScheme.outline,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = context.localizedString(R.string.remedy_completed_cd, isHi),
                                    tint = colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isDone) colorScheme.onSurfaceVariant else colorScheme.onSurface,
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isDone) colorScheme.secondaryContainer else colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = duration,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isDone) colorScheme.onSecondaryContainer else colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = context.localizedString(R.string.remedy_view_steps, isHi),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = { shareSaralUpay(context, item, isHi) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("remedy_share_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = context.localizedString(R.string.remedy_share_cd, isHi),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        item(key = "remedy_disclaimer_footer") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .testTag("remedy_disclaimer_footer")
            ) {
                Text(
                    text = disclaimerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }

    val currentSheetItem = activeUpay
    if (currentSheetItem != null) {
        RemedyStepsBottomSheet(
            item = currentSheetItem,
            isDone = currentSheetItem.id in completedIds,
            isHi = isHi,
            disclaimerText = disclaimerText,
            onToggleDone = { RemedyProgressStore.toggle(context, currentSheetItem.id) },
            onDismiss = { activeUpay = null }
        )
    }
}
