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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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

/**
 * 4. Verified Sadhaks Horizontal Carousel with Warm Ivory shimmer, error retry, or empty state.
 */
@Composable
fun EditorialOnlineSadhaksSection(
    sadhaks: List<SadhakItem>,
    isHindi: Boolean,
    onChatClick: (SadhakItem) -> Unit,
    onCallClick: (SadhakItem) -> Unit = onChatClick,
    onSeeAllClick: () -> Unit,
    isLoading: Boolean = false,
    loadError: String? = null,
    onRetryClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineSadhaks = remember(sadhaks) { sadhaks.filter { it.isOnline } }
    val primaryColor = colorScheme.primary
    val onlineColor = colorScheme.online
    val inkPrimary = colorScheme.onBackground
    val inkMuted = colorScheme.onSurfaceVariant
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val borderColor = colorScheme.outline

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = context.localizedString(R.string.home_redesign_verified_sadhaks_title, isHindi),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = inkPrimary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (onlineSadhaks.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = onlineColor.copy(alpha = if (isDark) 0.18f else 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(onlineColor)
                            )
                            Text(
                                text = context.localizedString(R.string.home_redesign_online_count, isHindi, onlineSadhaks.size),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = onlineColor
                                )
                            )
                        }
                    }
                }
            }
            TextButton(
                onClick = onSeeAllClick,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = context.localizedString(R.string.home_redesign_see_all, isHindi),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        when {
            isLoading && sadhaks.isEmpty() -> {
                EditorialOnlineSadhaksShimmerRow(
                    isHindi = isHindi,
                    cardBg = cardBg,
                    borderColor = borderColor
                )
            }

            !loadError.isNullOrBlank() && sadhaks.isEmpty() -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderColor),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_online_sadhaks_error_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colorScheme.errorContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = context.localizedString(R.string.home_sadhaks_load_error, isHindi),
                            style = MaterialTheme.typography.bodySmall.copy(color = inkMuted),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                HapticFeedbackHelper.playLightTap(haptic)
                                onRetryClick()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, primaryColor),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_sadhaks_retry_button")
                        ) {
                            Text(
                                text = context.localizedString(R.string.settings_retry, isHindi),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            onlineSadhaks.isEmpty() -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderColor),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_online_sadhaks_empty_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SelfImprovement,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = context.localizedString(R.string.home_redesign_no_sadhaks_online, isHindi),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = context.localizedString(R.string.home_redesign_browse_sadhaks_hint, isHindi),
                                    style = MaterialTheme.typography.bodySmall.copy(color = inkMuted),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    HapticFeedbackHelper.playLightTap(haptic)
                                    onSeeAllClick()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryColor,
                                    contentColor = colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("home_sadhaks_browse_button")
                            ) {
                                Text(
                                    text = context.localizedString(R.string.home_redesign_browse_sadhaks_cta, isHindi),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    HapticFeedbackHelper.playLightTap(haptic)
                                    onSeeAllClick()
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.72f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("home_sadhaks_book_slot_button")
                            ) {
                                Text(
                                    text = context.localizedString(R.string.home_redesign_book_slot_cta, isHindi),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("home_online_sadhaks_row")
                ) {
                    items(onlineSadhaks, key = { it.id }) { sadhak ->
                        EditorialSadhakCarouselCard(
                            sadhak = sadhak,
                            isHindi = isHindi,
                            onChatClick = { onChatClick(sadhak) },
                            onCallClick = { onCallClick(sadhak) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialOnlineSadhaksShimmerRow(
    isHindi: Boolean,
    cardBg: Color,
    borderColor: Color
) {
    val context = LocalContext.current
    val loadingCd = context.localizedString(R.string.home_sadhaks_loading_cd, isHindi)
    val shimmerBrush = devShimmerBrush()
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        userScrollEnabled = false,
        modifier = Modifier
            .semantics { contentDescription = loadingCd }
            .testTag("home_online_sadhaks_shimmer")
    ) {
        items(2) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = 0.dp,
                modifier = Modifier.width(246.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(shimmerBrush)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            DevShimmerBox(
                                modifier = Modifier
                                    .fillMaxWidth(0.72f)
                                    .height(14.dp),
                                cornerRadius = 6.dp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            DevShimmerBox(
                                modifier = Modifier
                                    .fillMaxWidth(0.48f)
                                    .height(11.dp),
                                cornerRadius = 5.dp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = borderColor.copy(alpha = 0.55f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DevShimmerBox(
                            modifier = Modifier
                                .width(104.dp)
                                .height(24.dp),
                            cornerRadius = 999.dp
                        )
                        DevShimmerBox(
                            modifier = Modifier
                                .width(78.dp)
                                .height(36.dp),
                            cornerRadius = 12.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialSadhakCarouselCard(
    sadhak: SadhakItem,
    isHindi: Boolean,
    onChatClick: () -> Unit,
    onCallClick: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val borderColor = colorScheme.outline
    val primaryColor = colorScheme.primary
    val onlineColor = colorScheme.online
    val inkPrimary = colorScheme.onSurface
    val inkMuted = colorScheme.onSurfaceVariant

    val name = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
    val specialty = if (isHindi) sadhak.titleHi.ifBlank { sadhak.titleEn } else sadhak.titleEn.ifBlank { sadhak.titleHi }
    val chatRate = Pricing.displayChatRate(sadhak)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = Modifier
            .width(246.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(rememberPressScaleModifier(onClick = onChatClick))
            .testTag("home_sadhak_card_${sadhak.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                SadhakAvatar(
                    sadhak = sadhak,
                    isHindi = isHindi,
                    size = 44.dp,
                    borderColor = primaryColor.copy(alpha = 0.65f),
                    borderWidth = 1.5.dp,
                    backgroundColor = colorScheme.primaryContainer,
                    initialTextColor = colorScheme.onPrimaryContainer,
                    initialFontSize = MaterialTheme.typography.titleMedium.fontSize,
                    showOnlineBadge = true,
                    onlineBadgeSize = 12.dp,
                    onlineBadgeColor = onlineColor,
                    onlineBadgeBorderWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = inkPrimary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (sadhak.isVerified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = context.localizedString(R.string.home_redesign_verified_cd, isHindi),
                                tint = onlineColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = specialty.ifBlank { context.localizedString(R.string.home_redesign_default_specialty, isHindi) },
                        style = MaterialTheme.typography.bodySmall.copy(color = inkMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = borderColor.copy(alpha = if (isDark) 0.55f else 0.78f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = onlineColor.copy(alpha = if (isDark) 0.18f else 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val hasRating = sadhak.rating.isNotBlank() && (sadhak.rating.toDoubleOrNull() ?: 0.0) > 0.0
                            if (hasRating) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = onlineColor,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = formatSadhakRating(if (hasRating) sadhak.rating else "", isHindi),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = onlineColor
                                )
                            )
                        }
                    }
                    Text(
                        text = context.localizedString(R.string.home_redesign_rate_per_min, isHindi, chatRate),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary
                        )
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = primaryColor,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onCallClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Call,
                            contentDescription = null,
                            tint = colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = context.localizedString(R.string.home_redesign_call_cta, isHindi),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
        }
    }
}
