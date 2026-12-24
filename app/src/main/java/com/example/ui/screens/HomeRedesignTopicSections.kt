package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.online
import com.example.utils.TopicFaqContent
import com.example.utils.localizedString

/**
 * 6. Explore by Life Topic with inline expandable guidance preview.
 */
@Composable
fun EditorialLifeTopicsSection(
    topics: List<HomeTopicChip>,
    selectedTopicId: String?,
    isHindi: Boolean,
    onSelectTopic: (String?) -> Unit,
    onOpenFullTopic: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val primaryColor = colorScheme.primary
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val softBg = colorScheme.surfaceVariant
    val borderColor = colorScheme.outlineVariant
    val inkPrimary = colorScheme.onBackground
    val inkMuted = colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .testTag("home_topics_lazy_row"),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top
        ) {
            topics.forEach { topic ->
                val isSelected = selectedTopicId == topic.id
                val label = if (isHindi) topic.labelHi else topic.labelEn
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable {
                            onSelectTopic(if (isSelected) null else topic.id)
                        }
                        .padding(horizontal = 2.dp, vertical = 4.dp)
                        .testTag("what_about_${topic.id}")
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) primaryColor else cardBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) primaryColor else borderColor
                        ),
                        shadowElevation = if (isDark) 0.dp else if (isSelected) 4.dp else 1.5.dp,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.background(
                                if (isSelected) {
                                    Brush.linearGradient(listOf(primaryColor, colorScheme.tertiary))
                                } else {
                                    Brush.linearGradient(
                                        listOf(
                                            cardBg,
                                            colorScheme.primaryContainer.copy(alpha = if (isDark) 0.25f else 0.55f)
                                        )
                                    )
                                }
                            )
                        ) {
                            Icon(
                                imageVector = topic.icon,
                                contentDescription = label,
                                tint = if (isSelected) colorScheme.onPrimary else primaryColor,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) primaryColor else inkPrimary
                        ),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val activeFaq = selectedTopicId?.let { TopicFaqContent.get(it) }
        AnimatedVisibility(
            visible = activeFaq != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            if (activeFaq != null) {
                val previewQa = activeFaq.items.firstOrNull()
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = softBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .testTag("home_topic_inline_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeFaq.titleHi,
                                style = MaterialTheme.typography.titleMedium.copy(color = inkPrimary),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = activeFaq.subtitleHi,
                                style = MaterialTheme.typography.bodySmall.copy(color = inkMuted),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (previewQa != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = previewQa.question,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = inkPrimary
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = previewQa.answer,
                                style = MaterialTheme.typography.bodyMedium.copy(color = inkMuted)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = borderColor)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { onOpenFullTopic(activeFaq.topicId) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = context.localizedString(
                                        R.string.home_redesign_read_all_qas,
                                        isHindi,
                                        activeFaq.items.size
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 7. Two-column Bento Pillars: Sapna Vichar and Dev Remedy.
 */
@Composable
fun EditorialBentoPillars(
    dreamCount: Int,
    remedyDoneCount: Int,
    remedyTotalCount: Int,
    isHindi: Boolean,
    onDreamsClick: () -> Unit,
    onRemediesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val inkPrimary = colorScheme.onSurface
    val inkMuted = colorScheme.onSurfaceVariant
    val saffronBg = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.45f else 0.72f)
    val saffronAccent = colorScheme.primary
    val onlineColor = colorScheme.online
    val sageBg = onlineColor.copy(alpha = if (isDark) 0.14f else 0.10f)
    val badgeBg = if (isDark) colorScheme.surface else colorScheme.surfaceContainerLowest

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = saffronBg,
            border = BorderStroke(1.dp, saffronAccent.copy(alpha = 0.22f)),
            shadowElevation = if (isDark) 0.dp else 2.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(MaterialTheme.shapes.large)
                .then(rememberPressScaleModifier(onClick = onDreamsClick))
                .testTag("home_pillar_sapna_vichar")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.8f),
                                colorScheme.surfaceContainerLow
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val c = Offset(size.width * 0.92f, size.height * 0.18f)
                    val ringColor = saffronAccent.copy(alpha = if (isDark) 0.14f else 0.10f)
                    drawCircle(color = ringColor, radius = size.width * 0.34f, center = c, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = ringColor.copy(alpha = ringColor.alpha * 0.65f), radius = size.width * 0.22f, center = c, style = Stroke(width = 1.dp.toPx()))
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bedtime,
                                contentDescription = null,
                                tint = saffronAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = badgeBg,
                            border = BorderStroke(1.dp, saffronAccent.copy(alpha = 0.16f))
                        ) {
                            Text(
                                text = "$dreamCount",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = saffronAccent
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Column {
                        Text(
                            text = context.localizedString(R.string.home_redesign_pillar_dream_title, isHindi),
                            style = MaterialTheme.typography.titleMedium.copy(color = inkPrimary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = context.localizedString(R.string.home_redesign_pillar_dream_subtitle, isHindi),
                            style = MaterialTheme.typography.bodySmall.copy(color = inkMuted),
                            maxLines = 2
                        )
                    }
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = sageBg,
            border = BorderStroke(1.dp, onlineColor.copy(alpha = 0.22f)),
            shadowElevation = if (isDark) 0.dp else 2.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(MaterialTheme.shapes.large)
                .then(rememberPressScaleModifier(onClick = onRemediesClick))
                .testTag("home_pillar_saral_upay")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                onlineColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                                colorScheme.surfaceContainerLow
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val c = Offset(size.width * 0.9f, size.height * 0.2f)
                    val ringColor = onlineColor.copy(alpha = if (isDark) 0.14f else 0.10f)
                    drawCircle(color = ringColor, radius = size.width * 0.34f, center = c, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = ringColor.copy(alpha = ringColor.alpha * 0.65f), radius = size.width * 0.22f, center = c, style = Stroke(width = 1.dp.toPx()))
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Spa,
                                contentDescription = null,
                                tint = onlineColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = badgeBg,
                            border = BorderStroke(1.dp, onlineColor.copy(alpha = 0.16f))
                        ) {
                            Text(
                                text = "$remedyDoneCount/$remedyTotalCount",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = onlineColor
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Column {
                        Text(
                            text = context.localizedString(R.string.home_redesign_pillar_remedy_title, isHindi),
                            style = MaterialTheme.typography.titleMedium.copy(color = inkPrimary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = context.localizedString(R.string.home_redesign_pillar_remedy_subtitle, isHindi),
                            style = MaterialTheme.typography.bodySmall.copy(color = inkMuted),
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
