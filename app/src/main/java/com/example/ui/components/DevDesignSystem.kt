package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalDarkTheme

/**
 * Standardized Spacing Scale for DevBhasha
 */
object DevSpacing {
    val micro = 4.dp
    val small = 8.dp
    val compact = 12.dp
    val standard = 16.dp
    val comfortable = 20.dp
    val section = 24.dp
    val majorSection = 32.dp
}

/**
 * Standardized Shapes & Radii for DevBhasha (Consistent 22dp-24dp card radius, 14dp button radius, 999dp pill radius)
 */
object DevRadius {
    val micro = 4.dp
    val compact = 8.dp
    val button = 14.dp
    val card = 22.dp
    val cardLarge = 24.dp
    val sheet = 24.dp
    val pill = 999.dp
}

/**
 * Animated Shimmer Brush for Loading Skeletons
 */
@Composable
fun devShimmerBrush(): Brush {
    val colorScheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "dev_shimmer")
    val translateAnim = transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1250,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "dev_shimmer_translate"
    )
    val shimmerColors = listOf(
        colorScheme.surfaceContainer,
        colorScheme.secondaryContainer.copy(alpha = 0.35f),
        colorScheme.surfaceContainerLowest,
        colorScheme.surfaceContainer
    )
    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(x = translateAnim.value, y = 0f),
        end = Offset(x = translateAnim.value + 360f, y = 180f)
    )
}

@Composable
fun DevShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(devShimmerBrush())
    )
}

@Composable
fun DevDreamCardSkeleton(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    Surface(
        shape = RoundedCornerShape(DevRadius.cardLarge),
        color = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = if (isDark) 0.dp else 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(DevSpacing.comfortable)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(devShimmerBrush())
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(14.dp),
                        cornerRadius = 6.dp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.28f)
                            .height(10.dp),
                        cornerRadius = 5.dp
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            DevShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
                cornerRadius = 6.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
            DevShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(14.dp),
                cornerRadius = 6.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DevShimmerBox(
                    modifier = Modifier
                        .width(96.dp)
                        .height(28.dp),
                    cornerRadius = 999.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .width(96.dp)
                        .height(28.dp),
                    cornerRadius = 999.dp
                )
            }
        }
    }
}

@Composable
fun DevSadhakCardSkeleton(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(DevRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(DevSpacing.comfortable)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(devShimmerBrush())
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(16.dp),
                        cornerRadius = 6.dp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.4f)
                            .height(12.dp),
                        cornerRadius = 6.dp
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DevShimmerBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    cornerRadius = 14.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    cornerRadius = 14.dp
                )
            }
        }
    }
}

@Composable
fun DevWalletTransactionSkeleton(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(devShimmerBrush())
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DevShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.58f)
                        .height(14.dp),
                    cornerRadius = 6.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.42f)
                        .height(11.dp),
                    cornerRadius = 5.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.30f)
                        .height(9.dp),
                    cornerRadius = 4.dp
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DevShimmerBox(
                    modifier = Modifier
                        .width(54.dp)
                        .height(14.dp),
                    cornerRadius = 6.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .width(48.dp)
                        .height(18.dp),
                    cornerRadius = 999.dp
                )
            }
        }
    }
}

@Composable
fun DevRemedyCardSkeleton(modifier: Modifier = Modifier) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = if (isDark) 0.dp else 1.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DevShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(18.dp),
                    cornerRadius = 6.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .width(64.dp)
                        .height(22.dp),
                    cornerRadius = 999.dp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DevShimmerBox(
                    modifier = Modifier
                        .width(72.dp)
                        .height(20.dp),
                    cornerRadius = 999.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .width(60.dp)
                        .height(20.dp),
                    cornerRadius = 999.dp
                )
            }
            DevShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(13.dp),
                cornerRadius = 6.dp
            )
            DevShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(13.dp),
                cornerRadius = 6.dp
            )
            DevShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                cornerRadius = 12.dp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                DevShimmerBox(
                    modifier = Modifier
                        .width(64.dp)
                        .height(20.dp),
                    cornerRadius = 6.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .width(64.dp)
                        .height(20.dp),
                    cornerRadius = 6.dp
                )
            }
        }
    }
}

@Composable
fun DevCommentSkeleton(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(devShimmerBrush())
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DevShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.38f)
                        .height(12.dp),
                    cornerRadius = 5.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(11.dp),
                    cornerRadius = 5.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(11.dp),
                    cornerRadius = 5.dp
                )
            }
        }
    }
}

@Composable
fun DevReviewCardSkeleton(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DevShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.42f)
                        .height(13.dp),
                    cornerRadius = 5.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .width(56.dp)
                        .height(16.dp),
                    cornerRadius = 999.dp
                )
            }
            DevShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
                cornerRadius = 5.dp
            )
            DevShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(12.dp),
                cornerRadius = 5.dp
            )
        }
    }
}

/**
 * Primary Brand Button in solid Saffron with touch target >= 48dp, white text, and tactile press feedback
 */
@Composable
fun DevPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    Surface(
        shape = RoundedCornerShape(DevRadius.button),
        color = if (enabled && !isLoading) containerColor else containerColor.copy(alpha = 0.45f),
        shadowElevation = if (enabled && !isLoading) 2.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(DevRadius.button))
            .pressFeedback(enabled = enabled && !isLoading, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DevSpacing.comfortable, vertical = DevSpacing.compact + 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = contentColor
                )
                Spacer(modifier = Modifier.width(DevSpacing.small))
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(DevSpacing.small))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

/**
 * Standardized Empty State for lists, dreams, transactions, consultations
 */
@Composable
fun DevEmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    symbol: String = "",
    icon: ImageVector? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(DevRadius.cardLarge),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = DevSpacing.compact)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = DevSpacing.section, vertical = DevSpacing.majorSection)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (symbol.isNotBlank()) {
                        Text(text = symbol, style = MaterialTheme.typography.headlineMedium)
                    } else if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(30.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.SelfImprovement,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(DevSpacing.standard))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(DevSpacing.small))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (!actionText.isNullOrBlank() && onActionClick != null) {
                Spacer(modifier = Modifier.height(DevSpacing.comfortable))
                DevPrimaryButton(
                    text = actionText,
                    onClick = onActionClick,
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }
}
