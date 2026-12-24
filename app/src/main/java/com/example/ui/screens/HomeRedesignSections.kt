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
import androidx.compose.material.icons.outlined.SelfImprovement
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.SadhakAvatar
import com.example.ui.components.formatSadhakRating
import com.example.ui.models.SadhakItem
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.OfferGradientEnd
import com.example.ui.theme.OfferGradientStart
import com.example.ui.theme.OnPrimaryContainerDark
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.online
import com.example.utils.Pricing
import com.example.utils.localizedString

/**
 * 4. Verified Sadhaks Horizontal Carousel with live online status badge or compact empty state.
 */
@Composable
fun EditorialOnlineSadhaksSection(
    sadhaks: List<SadhakItem>,
    isHindi: Boolean,
    onChatClick: (SadhakItem) -> Unit,
    onCallClick: (SadhakItem) -> Unit = onChatClick,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineSadhaks = remember(sadhaks) { sadhaks.filter { it.isOnline } }
    val primaryColor = colorScheme.primary
    val onlineColor = colorScheme.online
    val inkPrimary = colorScheme.onBackground
    val inkMuted = colorScheme.onSurfaceVariant
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val borderColor = colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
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
                        color = inkPrimary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (onlineSadhaks.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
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

        Spacer(modifier = Modifier.height(6.dp))

        if (onlineSadhaks.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cardBg,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("home_online_sadhaks_empty_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SelfImprovement,
                                contentDescription = null,
                                tint = inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = context.localizedString(R.string.home_redesign_no_sadhaks_online, isHindi),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = inkPrimary
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = context.localizedString(R.string.home_redesign_browse_sadhaks_hint, isHindi),
                                style = MaterialTheme.typography.bodySmall.copy(color = inkMuted),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onSeeAllClick,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, primaryColor),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_sadhaks_browse_button")
                    ) {
                        Text(
                            text = context.localizedString(R.string.home_redesign_browse_cta, isHindi),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
    val borderColor = colorScheme.outlineVariant
    val primaryColor = colorScheme.primary
    val onlineColor = colorScheme.online
    val inkPrimary = colorScheme.onSurface
    val inkMuted = colorScheme.onSurfaceVariant

    val name = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
    val specialty = if (isHindi) sadhak.titleHi.ifBlank { sadhak.titleEn } else sadhak.titleEn.ifBlank { sadhak.titleHi }
    val chatRate = Pricing.displayChatRate(sadhak)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = Modifier
            .width(260.dp)
            .clip(MaterialTheme.shapes.large)
            .then(rememberPressScaleModifier(onClick = onChatClick))
            .testTag("home_sadhak_card_${sadhak.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                SadhakAvatar(
                    sadhak = sadhak,
                    isHindi = isHindi,
                    size = 48.dp,
                    borderColor = primaryColor.copy(alpha = 0.65f),
                    borderWidth = 1.5.dp,
                    backgroundColor = colorScheme.primaryContainer,
                    initialTextColor = primaryColor,
                    initialFontSize = MaterialTheme.typography.titleMedium.fontSize,
                    showOnlineBadge = true,
                    onlineBadgeSize = 13.dp,
                    onlineBadgeColor = onlineColor,
                    onlineBadgeBorderWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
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

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = borderColor.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(10.dp))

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
                    shape = MaterialTheme.shapes.medium,
                    color = primaryColor,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClick = onCallClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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

/**
 * 5. Featured Offer Banner with layered mandala watermark.
 */
@Composable
fun FeaturedOfferAndAdSlot(
    isHindi: Boolean,
    onClaimClick: () -> Unit,
    adState: NativeAdSlotState = NativeAdSlotState.Collapsed,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val onBannerColor = Color.White
    val onBannerTint = SaffronContainer

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = OfferGradientStart,
            shadowElevation = 5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 122.dp)
                .clip(MaterialTheme.shapes.large)
                .then(rememberPressScaleModifier(onClick = onClaimClick))
                .testTag("home_featured_offer_banner")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(OfferGradientStart, OfferGradientEnd),
                            start = Offset(0f, 0f),
                            end = Offset(900f, 380f)
                        )
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val center = Offset(size.width * 0.9f, size.height * 0.52f)
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            OnPrimaryContainerDark.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.height * 1.15f
                    )
                    drawCircle(brush = glowBrush, radius = size.height * 1.15f, center = center)
                    val wmColor = onBannerTint.copy(alpha = 0.16f)
                    drawCircle(color = wmColor, radius = size.height * 0.78f, center = center, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = wmColor, radius = size.height * 0.56f, center = center, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = wmColor, radius = size.height * 0.34f, center = center, style = Stroke(width = 1.dp.toPx()))
                    val spokes = 16
                    for (i in 0 until spokes) {
                        val angleRad = Math.toRadians(i * (360.0 / spokes))
                        val outerX = center.x + (size.height * 0.78f * kotlin.math.cos(angleRad)).toFloat()
                        val outerY = center.y + (size.height * 0.78f * kotlin.math.sin(angleRad)).toFloat()
                        drawLine(
                            color = wmColor.copy(alpha = 0.09f),
                            start = center,
                            end = Offset(outerX, outerY),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = onBannerColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = context.localizedString(R.string.home_redesign_offer_badge, isHindi),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = onBannerTint
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = context.localizedString(R.string.home_redesign_offer_title, isHindi),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = onBannerColor
                            )
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = context.localizedString(R.string.home_redesign_offer_subtitle, isHindi),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = onBannerTint.copy(alpha = 0.95f)
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = onBannerTint,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onClaimClick)
                            .testTag("home_offer_claim_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = context.localizedString(R.string.home_redesign_offer_claim_cta, isHindi),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = OfferGradientStart
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
