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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.TopicFaqContent
import com.example.utils.localizedString

/**
 * 6. Explore by Life Topic with flat editorial medallions and inline expandable guidance preview.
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
    val borderColor = colorScheme.outline
    val inkPrimary = colorScheme.onBackground
    val inkMuted = colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = context.localizedString(R.string.home_life_topics_title, isHindi),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = inkPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp)
                    .semantics { heading() }
            )
            if (selectedTopicId != null) {
                IconButton(
                    onClick = { onSelectTopic(null) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_topics_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = context.localizedString(R.string.home_life_topics_clear_cd, isHindi),
                        tint = inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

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
                        .clip(RoundedCornerShape(12.dp))
                        .semantics { selected = isSelected }
                        .clickable(role = Role.Button) {
                            onSelectTopic(if (isSelected) null else topic.id)
                        }
                        .padding(horizontal = 2.dp, vertical = 4.dp)
                        .testTag("what_about_${topic.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) primaryColor else cardBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) primaryColor else borderColor
                        ),
                        shadowElevation = 0.dp,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = topic.icon,
                                contentDescription = null,
                                tint = if (isSelected) colorScheme.onPrimary else primaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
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
                val activeFaqItems = activeFaq.items(isHindi)
                val previewQa = activeFaqItems.firstOrNull()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderColor),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("home_topic_inline_card")
                ) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(primaryColor)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = activeFaq.title(isHindi),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                        .semantics { heading() }
                                )
                                Text(
                                    text = activeFaq.subtitle(isHindi),
                                    style = MaterialTheme.typography.bodySmall.copy(color = inkMuted),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (previewQa != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = previewQa.question,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface
                                    )
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = previewQa.answer,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = inkMuted),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = borderColor.copy(alpha = if (isDark) 0.55f else 0.78f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { onOpenFullTopic(activeFaq.topicId) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_topic_read_all_cta")
                                ) {
                                    Text(
                                        text = context.localizedString(
                                            R.string.home_redesign_read_all_qas,
                                            isHindi,
                                            activeFaqItems.size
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
}

/**
 * 7. Two-column Bento Pillars: Sapna Vichar and Sadhak Remedy (flat Warm Ivory + 1dp borders).
 */
@Composable
fun EditorialBentoPillars(
    dreamCount: Int,
    remedyActiveCount: Int,
    remedyTotalCount: Int,
    isHindi: Boolean,
    onDreamsClick: () -> Unit,
    onRemediesClick: () -> Unit,
    onShareDreamClick: () -> Unit = onDreamsClick,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val borderColor = colorScheme.outline
    val inkPrimary = colorScheme.onSurface
    val inkMuted = colorScheme.onSurfaceVariant
    val saffronAccent = colorScheme.primary
    val sandalwoodAccent = colorScheme.secondary
    val saffronIconBg = colorScheme.primaryContainer
    val sandalwoodIconBg = colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.55f else 0.42f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 0.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .then(rememberPressScaleModifier(onClick = onDreamsClick))
                .testTag("home_pillar_sapna_vichar")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val c = Offset(size.width * 0.94f, size.height * 0.14f)
                    val ringColor = saffronAccent.copy(alpha = if (isDark) 0.14f else 0.09f)
                    drawCircle(color = ringColor, radius = size.width * 0.34f, center = c, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = ringColor.copy(alpha = ringColor.alpha * 0.65f), radius = size.width * 0.22f, center = c, style = Stroke(width = 1.dp.toPx()))
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = saffronIconBg,
                                border = BorderStroke(1.dp, saffronAccent.copy(alpha = if (isDark) 0.35f else 0.22f)),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Bedtime,
                                        contentDescription = null,
                                        tint = saffronAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (dreamCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = saffronIconBg,
                                    border = BorderStroke(1.dp, saffronAccent.copy(alpha = if (isDark) 0.35f else 0.22f))
                                ) {
                                    Text(
                                        text = context.localizedString(
                                            R.string.home_redesign_pillar_dream_badge,
                                            isHindi,
                                            dreamCount
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onPrimaryContainer
                                        ),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = context.localizedString(R.string.home_redesign_pillar_dream_title, isHindi),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = inkPrimary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = context.localizedString(R.string.home_redesign_pillar_dream_subtitle, isHindi),
                            style = MaterialTheme.typography.bodySmall.copy(color = inkMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button, onClick = onShareDreamClick)
                            .padding(end = 6.dp)
                            .testTag("home_pillar_share_dream_cta")
                    ) {
                        Text(
                            text = context.localizedString(R.string.home_pillar_share_cta, isHindi),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = saffronAccent
                            ),
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = saffronAccent,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 0.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .then(rememberPressScaleModifier(onClick = onRemediesClick))
                .testTag("home_pillar_saral_upay")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val c = Offset(size.width * 0.94f, size.height * 0.14f)
                    val ringColor = sandalwoodAccent.copy(alpha = if (isDark) 0.15f else 0.11f)
                    drawCircle(color = ringColor, radius = size.width * 0.34f, center = c, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = ringColor.copy(alpha = ringColor.alpha * 0.65f), radius = size.width * 0.22f, center = c, style = Stroke(width = 1.dp.toPx()))
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = sandalwoodIconBg,
                                border = BorderStroke(1.dp, sandalwoodAccent.copy(alpha = if (isDark) 0.38f else 0.26f)),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Spa,
                                        contentDescription = null,
                                        tint = sandalwoodAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (remedyActiveCount > 0 || remedyTotalCount > 0) {
                                val remedyBadgeText = if (remedyTotalCount > 0 && remedyActiveCount != remedyTotalCount) {
                                    context.localizedString(
                                        R.string.home_redesign_pillar_remedy_ratio,
                                        isHindi,
                                        remedyActiveCount,
                                        remedyTotalCount
                                    )
                                } else {
                                    context.localizedString(
                                        R.string.home_redesign_pillar_remedy_badge,
                                        isHindi,
                                        remedyActiveCount
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = sandalwoodIconBg,
                                    border = BorderStroke(1.dp, sandalwoodAccent.copy(alpha = if (isDark) 0.38f else 0.26f))
                                ) {
                                    Text(
                                        text = remedyBadgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = sandalwoodAccent
                                        ),
                                        maxLines = 1,
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                            .testTag("home_pillar_remedy_count")
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = context.localizedString(R.string.home_redesign_pillar_remedy_title, isHindi),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = inkPrimary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = context.localizedString(R.string.home_redesign_pillar_remedy_subtitle, isHindi),
                            style = MaterialTheme.typography.bodySmall.copy(color = inkMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = context.localizedString(R.string.home_pillar_checkin_cta, isHindi),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = sandalwoodAccent
                            ),
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = sandalwoodAccent,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Low-visual-weight Trust & Privacy strip reinforcing confidentiality and verified Sadhaks.
 */
@Composable
fun TrustPrivacyStrip(
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outline.copy(alpha = if (isDark) 0.4f else 0.55f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
                .testTag("trust_privacy_strip"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = context.localizedString(R.string.trust_privacy_strip, isHindi),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
