package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.components.SadhakReviewsBottomSheet
import com.example.ui.models.SadhakItem
import com.example.utils.FavoriteSadhaksStore
import com.example.utils.Pricing
import com.example.utils.localizedString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SadhakScreenOverlays(
    isHindi: Boolean,
    showFilterSheet: Boolean,
    selectedSort: SadhakSortOrder,
    selectedLanguage: SadhakLanguageFilter,
    selectedPrice: SadhakPriceFilter,
    selectedRating: SadhakRatingFilter,
    matchingCount: Int,
    onSortChange: (SadhakSortOrder) -> Unit,
    onLanguageChange: (SadhakLanguageFilter) -> Unit,
    onPriceChange: (SadhakPriceFilter) -> Unit,
    onRatingChange: (SadhakRatingFilter) -> Unit,
    onResetFilters: () -> Unit,
    onDismissFilterSheet: () -> Unit,
    activeSadhak: SadhakItem?,
    activeReviewsSadhak: SadhakItem?,
    favoriteIds: Set<String>,
    walletBalance: Double?,
    permissionNotice: String?,
    onDismissProfileSheet: () -> Unit,
    onAddBalance: () -> Unit,
    onChat: (SadhakItem) -> Unit,
    onCall: (SadhakItem) -> Unit,
    onRequestMicPermission: (SadhakItem) -> Unit,
    onBookSlot: (SadhakItem) -> Unit,
    onReviewsClick: (SadhakItem) -> Unit,
    onDismissReviews: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    if (showFilterSheet) {
        SadhakFilterBottomSheet(
            isHindi = isHindi,
            selectedSort = selectedSort,
            selectedLanguage = selectedLanguage,
            selectedPrice = selectedPrice,
            selectedRating = selectedRating,
            matchingCount = matchingCount,
            onSortChange = onSortChange,
            onLanguageChange = onLanguageChange,
            onPriceChange = onPriceChange,
            onRatingChange = onRatingChange,
            onReset = onResetFilters,
            onDismiss = onDismissFilterSheet
        )
    }

    if (activeSadhak != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissProfileSheet,
            sheetState = sheetState,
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
            modifier = Modifier.testTag("sadhak_profile_bottom_sheet")
        ) {
            SadhakProfileSheetContent(
                sadhak = activeSadhak,
                walletBalance = walletBalance,
                isHindi = isHindi,
                isFavorite = activeSadhak.id in favoriteIds,
                onToggleFavorite = { FavoriteSadhaksStore.toggle(context, activeSadhak.id) },
                permissionNotice = permissionNotice,
                onAddBalance = {
                    onDismissProfileSheet()
                    onAddBalance()
                },
                onChat = {
                    onDismissProfileSheet()
                    onChat(activeSadhak)
                },
                onCall = {
                    val minCall = Pricing.displayCallRate(activeSadhak).toDouble()
                    val currentBalance = walletBalance
                    if (currentBalance == null) {
                        Toast.makeText(
                            context,
                            context.localizedString(R.string.sadhak_wallet_loading_toast, isHindi),
                            Toast.LENGTH_SHORT
                        ).show()
                        return@SadhakProfileSheetContent
                    }
                    if (currentBalance < minCall) {
                        onDismissProfileSheet()
                        onAddBalance()
                        return@SadhakProfileSheetContent
                    }
                    val hasMic = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasMic) {
                        onDismissProfileSheet()
                        onCall(activeSadhak)
                    } else {
                        onRequestMicPermission(activeSadhak)
                    }
                },
                onBookSlot = {
                    onDismissProfileSheet()
                    onBookSlot(activeSadhak)
                },
                onReviewsClick = { onReviewsClick(activeSadhak) }
            )
        }
    }

    if (activeReviewsSadhak != null) {
        SadhakReviewsBottomSheet(
            sadhak = activeReviewsSadhak,
            isHindi = isHindi,
            onDismiss = onDismissReviews
        )
    }
}

@Composable
internal fun SadhakActiveFilterSummaryRow(
    selectedLanguage: SadhakLanguageFilter,
    selectedPrice: SadhakPriceFilter,
    selectedRating: SadhakRatingFilter,
    matchCount: Int,
    isHindi: Boolean,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val activeLabels = buildList {
            if (selectedLanguage != SadhakLanguageFilter.ALL) {
                add(context.localizedString(selectedLanguage.labelRes, isHindi))
            }
            if (selectedPrice != SadhakPriceFilter.ALL) {
                add(context.localizedString(selectedPrice.labelRes, isHindi))
            }
            if (selectedRating != SadhakRatingFilter.ALL) {
                add(context.localizedString(selectedRating.labelRes, isHindi))
            }
            add(context.localizedString(R.string.sadhak_filters_active_summary, isHindi, matchCount))
        }.joinToString(" · ")
        Text(
            text = activeLabels,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onClearAll,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("sadhak_clear_active_filters")
        ) {
            Text(
                text = context.localizedString(R.string.sadhak_filters_clear_all, isHindi),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.primary
            )
        }
    }
}

