package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.models.SadhakCommentSnippet
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.OfferAntiqueGold
import com.example.ui.theme.OfferCharcoalStart
import com.example.ui.theme.OfferSaffronStart
import com.example.ui.theme.OfferTerracottaEnd
import com.example.ui.theme.OfferWarmGoldMuted
import com.example.ui.theme.OfferWarmIvory
import com.example.ui.theme.online
import com.example.utils.HapticFeedbackHelper
import com.example.utils.localizedString
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VerifiedSadhakDrishtiInset(
    sadhakComment: SadhakCommentSnippet,
    showDeepLink: Boolean = false,
    isHindi: Boolean = false,
    onDeepConsultClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val insetBg = if (isDark) colorScheme.surfaceVariant.copy(alpha = 0.72f) else colorScheme.primaryContainer.copy(alpha = 0.55f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = insetBg,
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = if (isDark) 0.34f else 0.22f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sadhak_highlight_box")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(colorScheme.primary)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = colorScheme.online,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = context.localizedString(R.string.dream_drishti_label, isHindi),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = sadhakComment.authorName.ifBlank { context.localizedString(R.string.dream_verified_sadhak, isHindi) },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = sadhakComment.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface
                )
                if (showDeepLink) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        onClick = {
                            HapticFeedbackHelper.playLightTap(haptic)
                            onDeepConsultClick()
                        },
                        shape = CircleShape,
                        color = if (isDark) colorScheme.primaryContainer else colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = if (isDark) 0.55f else 0.35f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("drishti_ask_deeper_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = context.localizedString(R.string.dream_ask_deeper_cta, isHindi),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DreamCardBanner(
    isHindi: Boolean,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalDarkTheme.current
    val bannerCd = context.localizedString(R.string.dream_card_banner_cd, isHindi)
    val cardShape = RoundedCornerShape(16.dp)

    // Smooth entrance animation whenever entering the Dreams tab
    val entranceProgress = remember { Animatable(0f) }
    val entranceOffset = remember { Animatable(14f) }
    LaunchedEffect(Unit) {
        launch {
            entranceProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        launch {
            entranceOffset.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
    }

    // Subtle, calm breathing pulse for the antique-gold border, crescent watermark, and CTA pill
    val infiniteTransition = rememberInfiniteTransition(label = "dream_card_pulse")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dream_card_pulse_fraction"
    )
    val borderAlphaBase = if (isDark) 0.48f else 0.38f
    val borderAlpha = borderAlphaBase + (0.28f * pulseFraction)
    val crescentAlpha = 0.16f + (0.14f * pulseFraction)
    val ctaScale = 1f + (0.035f * pulseFraction)

    Surface(
        shape = cardShape,
        color = OfferCharcoalStart,
        border = BorderStroke(
            width = 1.dp,
            color = OfferAntiqueGold.copy(alpha = borderAlpha)
        ),
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = entranceProgress.value
                alpha = p
                translationY = entranceOffset.value.dp.toPx()
                val scale = 0.97f + (0.03f * p)
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .clickable {
                HapticFeedbackHelper.playLightTap(haptic)
                onCreateClick()
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = bannerCd
            }
            .testTag("dreams_card_banner")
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
            // Faint sacred crescent & mandala watermark anchored on the right edge
            Canvas(
                modifier = Modifier
                    .matchParentSize()
            ) {
                val center = Offset(x = size.width - 18.dp.toPx(), y = size.height * 0.5f)
                val outerRadius = size.height * 0.72f
                val innerRadius = outerRadius * 0.62f
                val stroke = Stroke(width = 1.dp.toPx())
                val softGold = OfferAntiqueGold.copy(alpha = 0.13f)
                val softerGold = OfferAntiqueGold.copy(alpha = 0.08f)

                drawCircle(color = softGold, radius = outerRadius, center = center, style = stroke)
                drawCircle(color = softerGold, radius = innerRadius, center = center, style = stroke)

                val petalCount = 8
                val petalPath = Path()
                for (i in 0 until petalCount) {
                    rotate(degrees = i * (360f / petalCount), pivot = center) {
                        petalPath.reset()
                        petalPath.moveTo(center.x, center.y - innerRadius * 0.45f)
                        petalPath.quadraticTo(
                            center.x + outerRadius * 0.20f,
                            center.y - outerRadius * 0.68f,
                            center.x,
                            center.y - outerRadius
                        )
                        petalPath.quadraticTo(
                            center.x - outerRadius * 0.20f,
                            center.y - outerRadius * 0.68f,
                            center.x,
                            center.y - innerRadius * 0.45f
                        )
                        drawPath(path = petalPath, color = softGold, style = stroke)
                    }
                }

                // Subtle crescent moon silhouette nested inside the mandala
                val moonCenter = Offset(x = center.x - innerRadius * 0.08f, y = center.y)
                val moonRadius = innerRadius * 0.36f
                val fullCircle = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = moonCenter.x - moonRadius,
                            top = moonCenter.y - moonRadius,
                            right = moonCenter.x + moonRadius,
                            bottom = moonCenter.y + moonRadius
                        )
                    )
                }
                val cutoutOffset = moonRadius * 0.48f
                val cutoutCircle = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = moonCenter.x - moonRadius + cutoutOffset,
                            top = moonCenter.y - moonRadius - moonRadius * 0.16f,
                            right = moonCenter.x + moonRadius + cutoutOffset,
                            bottom = moonCenter.y + moonRadius - moonRadius * 0.16f
                        )
                    )
                }
                val crescent = Path().apply {
                    op(fullCircle, cutoutCircle, PathOperation.Difference)
                }
                drawPath(path = crescent, color = OfferAntiqueGold.copy(alpha = crescentAlpha))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = context.localizedString(R.string.dream_card_banner_eyebrow, isHindi),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp
                        ),
                        color = OfferAntiqueGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = context.localizedString(R.string.dream_card_banner_title, isHindi),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = OfferWarmIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = context.localizedString(R.string.dream_card_banner_subtitle, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = OfferWarmGoldMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable {
                            HapticFeedbackHelper.playLightTap(haptic)
                            onCreateClick()
                        }
                        .testTag("dreams_card_banner_cta")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = OfferSaffronStart,
                        modifier = Modifier.graphicsLayer {
                            scaleX = ctaScale
                            scaleY = ctaScale
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = context.localizedString(R.string.dream_card_banner_cta, isHindi),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = OfferWarmIvory,
                                maxLines = 1,
                                softWrap = false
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
}

@Composable
fun DreamInlineSharePromptCard(
    isHindi: Boolean,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        onClick = {
            HapticFeedbackHelper.playLightTap(haptic)
            onShareClick()
        },
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = if (isDark) 0.dp else 1.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dreams_inline_share_prompt")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = context.localizedString(R.string.dream_inline_share_prompt, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Surface(
                shape = CircleShape,
                color = colorScheme.primary,
                modifier = Modifier.testTag("dreams_inline_share_button")
            ) {
                Text(
                    text = context.localizedString(R.string.dream_inline_share_cta, isHindi),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onPrimary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun DreamDisclaimerFooter(
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    Text(
        text = context.localizedString(R.string.dream_disclaimer, isHindi),
        style = MaterialTheme.typography.bodySmall,
        color = colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("dream_feed_disclaimer")
    )
}

fun formatDreamRelativeTime(context: Context, timestamp: Long, isHindi: Boolean = false): String {
    if (timestamp <= 0L) return context.localizedString(R.string.dream_time_recently, isHindi)
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60_000L -> context.localizedString(R.string.dream_time_just_now, isHindi)
        diff < 3600_000L -> {
            val mins = diff / 60_000L
            context.localizedString(R.string.dream_time_mins_ago, isHindi, mins)
        }
        diff < 86400_000L -> {
            val hrs = diff / 3600_000L
            context.localizedString(R.string.dream_time_hours_ago, isHindi, hrs)
        }
        diff < 604800_000L -> {
            val days = diff / 86400_000L
            context.localizedString(R.string.dream_time_days_ago, isHindi, days)
        }
        else -> SimpleDateFormat("dd MMM, yyyy", Locale.ENGLISH).format(Date(timestamp))
    }
}
