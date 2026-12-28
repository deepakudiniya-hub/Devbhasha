package com.example.ui.screens

import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DevShimmerBox
import com.example.ui.components.SadhakAvatar
import com.example.ui.components.devShimmerBrush
import com.example.ui.components.formatSadhakRating
import com.example.ui.models.SadhakItem
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.online
import com.example.utils.HapticFeedbackHelper
import com.example.utils.Pricing
import com.example.utils.localizedString
import java.util.Locale

@Composable
internal fun EditorialSadhakDirectoryCard(
    sadhak: SadhakItem,
    isHindi: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenSheet: () -> Unit,
    onReviewsClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineColor = colorScheme.online

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sadhak_card_scale"
    )

    val name = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
    val specialty = if (isHindi) sadhak.titleHi.ifBlank { sadhak.titleEn } else sadhak.titleEn.ifBlank { sadhak.titleHi }
    val exp = if (isHindi) sadhak.experienceHi.ifBlank { sadhak.experienceEn } else sadhak.experienceEn.ifBlank { sadhak.experienceHi }
    val chatRate = Pricing.displayChatRate(sadhak)
    val callRate = Pricing.displayCallRate(sadhak)

    val languagesText = remember(sadhak.languages, isHindi, context) {
        sadhak.languages
            .map { raw ->
                when (raw.trim().lowercase(Locale.ROOT)) {
                    "hi", "hindi", "हिन्दी", "हिंदी" -> context.localizedString(R.string.sadhak_lang_hindi, isHindi)
                    "en", "english", "अंग्रेजी", "अंग्रेज़ी" -> context.localizedString(R.string.sadhak_lang_english, isHindi)
                    "sa", "sanskrit", "संस्कृत" -> context.localizedString(R.string.sadhak_lang_sanskrit, isHindi)
                    else -> raw.trim()
                }
            }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
    }

    val metaLine = remember(exp, languagesText) {
        listOf(exp.trim(), languagesText.trim()).filter { it.isNotBlank() }.joinToString(" · ")
    }
    val hasRating = (parseSadhakRatingScore(sadhak.rating) ?: 0.0) > 0.0
    val ratingText = formatSadhakRating(if (hasRating) sadhak.rating else "", isHindi)

    Surface(
        onClick = onOpenSheet,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("sadhak_directory_card_${sadhak.id}")
    ) {
        Column(
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 5.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SadhakAvatar(
                        sadhak = sadhak,
                        isHindi = isHindi,
                        size = 46.dp,
                        borderColor = if (sadhak.isOnline) onlineColor else colorScheme.outlineVariant,
                        borderWidth = 1.5.dp,
                        backgroundColor = colorScheme.primaryContainer,
                        initialTextColor = colorScheme.primary,
                        initialFontSize = MaterialTheme.typography.titleMedium.fontSize,
                        showOnlineBadge = true,
                        onlineBadgeSize = 12.dp,
                        onlineBadgeColor = onlineColor,
                        onlineBadgeBorderWidth = 2.dp
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Line 1: Name + Verified + Online badge (only when online) + Rating on right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (sadhak.isVerified) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = context.localizedString(R.string.sadhak_verified_cd, isHindi),
                                        tint = onlineColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                if (sadhak.isOnline) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = onlineColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                                        modifier = Modifier.testTag("sadhak_online_badge_${sadhak.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(onlineColor)
                                            )
                                            Text(
                                                text = context.localizedString(R.string.sadhak_filter_online, isHindi),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = onlineColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = context.localizedString(R.string.sadhak_view_reviews_cd, isHindi),
                                        onClick = onReviewsClick
                                    )
                                    .testTag("sadhak_rating_badge_${sadhak.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                                ) {
                                    if (hasRating) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                    Text(
                                        text = ratingText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colorScheme.onSecondaryContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Line 2: Specialty / title (single line, ellipsis)
                        Text(
                            text = specialty.ifBlank { context.localizedString(R.string.sadhak_default_specialty, isHindi) },
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 36.dp)
                        )

                        // Line 3: Experience · Languages (single concise line)
                        if (metaLine.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .padding(end = 36.dp)
                                    .testTag("sadhak_languages_${sadhak.id}")
                            ) {
                                Icon(
                                    imageVector = if (languagesText.isNotBlank()) Icons.Outlined.Language else Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Compact favorite heart aligned cleanly beside Lines 2–3 with full 48dp touch target
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 12.dp, y = 10.dp)
                        .testTag("sadhak_favorite_button_${sadhak.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = context.localizedString(
                            if (isFavorite) R.string.sadhak_remove_saved_cd else R.string.sadhak_save_cd,
                            isHindi
                        ),
                        tint = if (isFavorite) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = colorScheme.outline
            )
            // Bottom row: minimum 48dp touch target for the 33dp pill naturally creates ~8dp visual margin above & below
            Spacer(modifier = Modifier.height(1.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.localizedString(R.string.sadhak_compact_rates, isHindi, chatRate, callRate),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                        .testTag("sadhak_rates_${sadhak.id}")
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                HapticFeedbackHelper.playLightTap(haptic)
                                onOpenSheet()
                            }
                        )
                        .testTag("sadhak_connect_pill_${sadhak.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (sadhak.isOnline) {
                            colorScheme.primary
                        } else if (isDark) {
                            colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            colorScheme.primaryContainer
                        },
                        border = if (sadhak.isOnline) null else BorderStroke(1.25.dp, colorScheme.primary),
                        shadowElevation = if (sadhak.isOnline && !isDark) 1.5.dp else 0.dp,
                        modifier = Modifier.height(33.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = context.localizedString(
                                    if (sadhak.isOnline) R.string.sadhak_connect else R.string.sadhak_book_slot,
                                    isHindi
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (sadhak.isOnline) colorScheme.onPrimary else colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SadhakLoadingSkeletonCard() {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(devShimmerBrush())
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DevShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(0.54f)
                                .height(14.dp),
                            cornerRadius = 5.dp
                        )
                        DevShimmerBox(
                            modifier = Modifier
                                .width(42.dp)
                                .height(18.dp),
                            cornerRadius = 999.dp
                        )
                    }
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.46f)
                            .height(11.dp),
                        cornerRadius = 5.dp
                    )
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .height(11.dp),
                        cornerRadius = 5.dp
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = colorScheme.outline
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                DevShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.48f)
                        .height(14.dp),
                    cornerRadius = 5.dp
                )
                DevShimmerBox(
                    modifier = Modifier
                        .width(86.dp)
                        .height(33.dp),
                    cornerRadius = 999.dp
                )
            }
        }
    }
}

@Composable
internal fun SadhakDirectoryStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    cardTestTag: String = "sadhak_state_card",
    actionTestTag: String = "sadhak_state_action_button"
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(
                onClick = onAction,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(actionTestTag)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = colorScheme.primary
                )
            }
        }
    }
}

internal val SadhakSortOrder.menuLabelRes: Int
    @StringRes get() = when (this) {
        SadhakSortOrder.ONLINE -> R.string.sadhak_sort_menu_online
        SadhakSortOrder.RATING -> R.string.sadhak_sort_menu_rating
        SadhakSortOrder.PRICE -> R.string.sadhak_sort_menu_price
    }

internal val SadhakSortOrder.chipLabelRes: Int
    @StringRes get() = when (this) {
        SadhakSortOrder.ONLINE -> R.string.sadhak_sort_chip_online
        SadhakSortOrder.RATING -> R.string.sadhak_sort_chip_rating
        SadhakSortOrder.PRICE -> R.string.sadhak_sort_chip_price
    }
