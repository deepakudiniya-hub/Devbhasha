package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.SadhakAvatar
import com.example.ui.components.formatSadhakRating
import com.example.ui.models.SadhakItem
import com.example.ui.theme.online
import com.example.utils.Pricing
import com.example.utils.localizedString

@Composable
internal fun SadhakProfileSheetContent(
    sadhak: SadhakItem,
    walletBalance: Double?,
    isHindi: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    permissionNotice: String?,
    onAddBalance: () -> Unit,
    onChat: () -> Unit,
    onCall: () -> Unit,
    onBookSlot: () -> Unit,
    onReviewsClick: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineColor = colorScheme.online

    val name = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
    val specialty = if (isHindi) sadhak.titleHi.ifBlank { sadhak.titleEn } else sadhak.titleEn.ifBlank { sadhak.titleHi }
    val exp = if (isHindi) sadhak.experienceHi.ifBlank { sadhak.experienceEn } else sadhak.experienceEn.ifBlank { sadhak.experienceHi }
    val chatRate = Pricing.displayChatRate(sadhak)
    val callRate = Pricing.displayCallRate(sadhak)
    val minRequired = if (sadhak.isOnline) minOf(chatRate, callRate).toDouble() else Pricing.MIN_SESSION_30_RUPEES.toDouble()
    val isBalanceLow = walletBalance != null && walletBalance < minRequired
    val languagesText = sadhakLanguageLabels(sadhak, context, isHindi).joinToString(", ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SadhakAvatar(
                sadhak = sadhak,
                isHindi = isHindi,
                size = 64.dp,
                borderColor = if (sadhak.isOnline) onlineColor else colorScheme.outlineVariant,
                borderWidth = 2.dp,
                backgroundColor = colorScheme.primaryContainer,
                initialTextColor = colorScheme.primary,
                initialFontSize = MaterialTheme.typography.titleLarge.fontSize,
                showOnlineBadge = true,
                onlineBadgeSize = 15.dp,
                onlineBadgeColor = onlineColor,
                onlineBadgeBorderWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = specialty.ifBlank { context.localizedString(R.string.sadhak_default_specialty, isHindi) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (sadhak.isVerified) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = context.localizedString(R.string.sadhak_kyc_verified_badge, isHindi),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("sadhak_sheet_favorite_button")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = context.localizedString(
                        if (isFavorite) R.string.sadhak_remove_saved_cd else R.string.sadhak_save_cd,
                        isHindi
                    ),
                    tint = if (isFavorite) colorScheme.primary else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (exp.isNotBlank()) {
                SheetMetricChip(
                    label = context.localizedString(R.string.sadhak_metric_experience, isHindi),
                    value = exp,
                    modifier = Modifier.weight(1f)
                )
            }
            SheetMetricChip(
                label = context.localizedString(R.string.sadhak_metric_rating, isHindi),
                value = formatSadhakRating(sadhak.rating, isHindi),
                onClick = onReviewsClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sadhak_sheet_rating_chip")
            )
            SheetMetricChip(
                label = context.localizedString(R.string.sadhak_metric_languages, isHindi),
                value = languagesText,
                modifier = Modifier.weight(1f)
            )
        }

        if (sadhak.bio.isNotBlank()) {
            Text(
                text = sadhak.bio,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface
            )
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = context.localizedString(R.string.sadhak_reassurance_line, isHindi),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colorScheme.onSecondaryContainer
                )
            }
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = colorScheme.surfaceVariant,
            border = BorderStroke(
                1.dp,
                if (isBalanceLow) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = context.localizedString(R.string.sadhak_wallet_balance_label, isHindi),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = walletBalance?.let { "₹${it.toInt()}" } ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface
                        )
                        if (walletBalance != null && sadhak.isOnline) {
                            val chatMins = if (chatRate > 0) (walletBalance / chatRate).toInt().coerceAtLeast(0) else 0
                            val callMins = if (callRate > 0) (walletBalance / callRate).toInt().coerceAtLeast(0) else 0
                            Text(
                                text = context.localizedString(R.string.sadhak_remaining_minutes, isHindi, chatMins, callMins),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (isBalanceLow) colorScheme.error else colorScheme.primary,
                                modifier = Modifier.testTag("sadhak_sheet_remaining_minutes")
                            )
                        }
                    }
                }
                if (isBalanceLow) {
                    OutlinedButton(
                        onClick = onAddBalance,
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.dp, colorScheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.primary),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("sadhak_sheet_add_balance")
                    ) {
                        Text(
                            text = context.localizedString(R.string.sadhak_add_balance, isHindi),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        if (!permissionNotice.isNullOrBlank()) {
            Text(
                text = permissionNotice,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.error
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onChat,
                enabled = sadhak.isOnline,
                shape = RoundedCornerShape(15.dp),
                border = BorderStroke(
                    1.2.dp,
                    if (sadhak.isOnline) colorScheme.primary else colorScheme.outlineVariant
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colorScheme.primary,
                    disabledContentColor = colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("sadhak_sheet_chat_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Chat,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = context.localizedString(R.string.sadhak_chat_cta, isHindi, chatRate),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onCall,
                enabled = sadhak.isOnline,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    disabledContainerColor = colorScheme.surfaceVariant,
                    disabledContentColor = colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("sadhak_sheet_call_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = context.localizedString(R.string.sadhak_call_cta, isHindi, callRate),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!sadhak.isOnline) {
            OutlinedButton(
                onClick = onBookSlot,
                shape = RoundedCornerShape(15.dp),
                border = BorderStroke(1.dp, colorScheme.primary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("sadhak_sheet_book_slot_button")
            ) {
                Text(
                    text = context.localizedString(R.string.sadhak_book_slot, isHindi),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
            Text(
                text = context.localizedString(R.string.sadhak_offline_hint, isHindi),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SadhakFilterBottomSheet(
    isHindi: Boolean,
    selectedSort: SadhakSortOrder,
    selectedLanguage: SadhakLanguageFilter,
    selectedPrice: SadhakPriceFilter,
    selectedRating: SadhakRatingFilter,
    matchingCount: Int,
    onSortChange: (SadhakSortOrder) -> Unit,
    onLanguageChange: (SadhakLanguageFilter) -> Unit,
    onPriceChange: (SadhakPriceFilter) -> Unit,
    onRatingChange: (SadhakRatingFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
        dragHandle = {
            Surface(
                shape = CircleShape,
                color = colorScheme.outlineVariant,
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 40.dp, height = 4.dp)
            ) {}
        },
        modifier = Modifier.testTag("sadhak_filter_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.localizedString(R.string.sadhak_filters_title, isHindi),
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = context.localizedString(R.string.reviews_close_cd, isHindi),
                        tint = colorScheme.onSurfaceVariant
                    )
                }
            }

            FilterOptionSection(
                title = context.localizedString(R.string.sadhak_filters_section_sort, isHindi)
            ) {
                SadhakSortOrder.entries.forEach { option ->
                    SelectableFilterPill(
                        label = context.localizedString(option.menuLabelRes, isHindi),
                        selected = selectedSort == option,
                        onClick = { onSortChange(option) },
                        testTag = "sadhak_sheet_sort_${option.id}"
                    )
                }
            }

            FilterOptionSection(
                title = context.localizedString(R.string.sadhak_filters_section_language, isHindi)
            ) {
                SadhakLanguageFilter.entries.forEach { option ->
                    SelectableFilterPill(
                        label = context.localizedString(option.labelRes, isHindi),
                        selected = selectedLanguage == option,
                        onClick = { onLanguageChange(option) },
                        testTag = "sadhak_sheet_lang_${option.id}"
                    )
                }
            }

            FilterOptionSection(
                title = context.localizedString(R.string.sadhak_filters_section_price, isHindi)
            ) {
                SadhakPriceFilter.entries.forEach { option ->
                    SelectableFilterPill(
                        label = context.localizedString(option.labelRes, isHindi),
                        selected = selectedPrice == option,
                        onClick = { onPriceChange(option) },
                        testTag = "sadhak_sheet_price_${option.id}"
                    )
                }
            }

            FilterOptionSection(
                title = context.localizedString(R.string.sadhak_filters_section_rating, isHindi)
            ) {
                SadhakRatingFilter.entries.forEach { option ->
                    SelectableFilterPill(
                        label = context.localizedString(option.labelRes, isHindi),
                        selected = selectedRating == option,
                        onClick = { onRatingChange(option) },
                        testTag = "sadhak_sheet_rating_${option.id}"
                    )
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.onSurface),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("sadhak_filter_reset_button")
                ) {
                    Text(
                        text = context.localizedString(R.string.sadhak_filters_reset, isHindi),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.6f)
                        .heightIn(min = 50.dp)
                        .testTag("sadhak_filter_apply_button")
                ) {
                    Text(
                        text = context.localizedString(R.string.sadhak_filters_apply_count, isHindi, matchingCount),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterOptionSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SelectableFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (selected) colorScheme.primary else colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) colorScheme.primary else colorScheme.outlineVariant
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
internal fun SheetMetricChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colorScheme.surfaceVariant,
        modifier = if (onClick != null) {
            modifier
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button, onClick = onClick)
        } else {
            modifier
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
