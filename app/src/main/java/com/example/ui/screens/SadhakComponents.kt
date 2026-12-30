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
import androidx.compose.material.icons.outlined.Call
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
import com.example.ui.theme.DeepSaffron
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.OnPrimaryLight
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
    onReviewsClick: () -> Unit,
    onChatClick: () -> Unit = onOpenSheet,
    onCallClick: () -> Unit = onOpenSheet
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineColor = colorScheme.online
    val offlineDotColor = if (isDark) colorScheme.outline else colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val primaryActionBg = if (isDark) DeepSaffron else colorScheme.primary
    val primaryActionFg = if (isDark) OnPrimaryLight else colorScheme.onPrimary

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sadhak_card_scale"
    )

    val rawName = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
    val name = remember(rawName) { formatSadhakDisplayName(rawName) }
    val rawSpecialty = if (isHindi) sadhak.titleHi.ifBlank { sadhak.titleEn } else sadhak.titleEn.ifBlank { sadhak.titleHi }
    val specialty = remember(rawSpecialty) { resolveSadhakSpecialty(rawSpecialty) }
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
        color = cardBg,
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
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                SadhakAvatar(
                    sadhak = sadhak,
                    isHindi = isHindi,
                    size = 48.dp,
                    borderColor = if (sadhak.isOnline) onlineColor else colorScheme.outline,
                    borderWidth = 1.5.dp,
                    backgroundColor = colorScheme.primaryContainer,
                    initialTextColor = colorScheme.onPrimaryContainer,
                    initialFontSize = MaterialTheme.typography.titleMedium.fontSize,
                    showOnlineBadge = true,
                    showOfflineBadge = true,
                    onlineBadgeSize = 13.dp,
                    onlineBadgeColor = onlineColor,
                    offlineBadgeColor = offlineDotColor,
                    onlineBadgeBorderWidth = 2.dp,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 1.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    // Line 1: Title Case Name + Verified + Online badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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

                    // Line 2: Specialty / title (hidden cleanly when missing or generic "Sadhak")
                    if (specialty.isNotBlank()) {
                        Text(
                            text = specialty,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Line 3: Experience · Languages (single concise line)
                    if (metaLine.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.testTag("sadhak_languages_${sadhak.id}")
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

                Spacer(modifier = Modifier.width(6.dp))

                // Trailing column keeps Rating pill and 48dp Favorite heart cleanly separated
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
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
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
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

                    IconButton(
                        onClick = {
                            HapticFeedbackHelper.playLightTap(haptic)
                            onToggleFavorite()
                        },
                        modifier = Modifier.testTag("sadhak_favorite_button_${sadhak.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = context.localizedString(
                                if (isFavorite) R.string.sadhak_remove_saved_cd else R.string.sadhak_save_cd,
                                isHindi
                            ),
                            tint = if (isFavorite) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = colorScheme.outline
            )
            Spacer(modifier = Modifier.height(6.dp))

            if (sadhak.isOnline) {
                Text(
                    text = context.localizedString(R.string.sadhak_compact_rates, isHindi, chatRate, callRate),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(bottom = 2.dp)
                        .testTag("sadhak_rates_${sadhak.id}")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    HapticFeedbackHelper.playLightTap(haptic)
                                    onChatClick()
                                }
                            )
                            .testTag("sadhak_chat_button_${sadhak.id}")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = primaryActionBg,
                            shadowElevation = if (isDark) 0.dp else 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Chat,
                                    contentDescription = null,
                                    tint = primaryActionFg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = context.localizedString(R.string.sadhak_label_chat, isHindi),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = primaryActionFg,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    HapticFeedbackHelper.playLightTap(haptic)
                                    onCallClick()
                                }
                            )
                            .testTag("sadhak_call_button_${sadhak.id}")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Call,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = context.localizedString(R.string.sadhak_label_call, isHindi),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = context.localizedString(R.string.sadhak_compact_rates, isHindi, chatRate, callRate),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                            .testTag("sadhak_rates_${sadhak.id}")
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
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
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) colorScheme.primaryContainer.copy(alpha = 0.55f) else colorScheme.primaryContainer,
                            border = BorderStroke(1.25.dp, colorScheme.primary),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = if (isDark) colorScheme.onPrimaryContainer else colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = context.localizedString(R.string.sadhak_book_slot, isHindi),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isDark) colorScheme.onPrimaryContainer else colorScheme.primary,
                                    maxLines = 1
                                )
                            }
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
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = if (isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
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
                    .heightIn(min = 48.dp)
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
