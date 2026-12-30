package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.models.SadhakItem
import com.example.utils.AnalyticsHelper
import com.example.utils.FavoriteSadhaksStore
import com.example.utils.Pricing
import com.example.utils.localizedString
import com.google.firebase.auth.FirebaseAuth

/**
 * Verified Sadhaks directory screen with M3 theming, live online count,
 * client-side sort & filter (specialty, online, saved, language, price, rating),
 * explicit Loading/Offline/Error/Empty states, and Profile & Action ModalBottomSheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SadhakScreen(
    sadhakList: List<SadhakItem>,
    onChatClick: (SadhakItem) -> Unit,
    onCallClick: (SadhakItem) -> Unit,
    onSessionClick: (SadhakItem) -> Unit,
    onRetry: () -> Unit = {},
    userName: String = "",
    walletBalance: Double? = null,
    onAddBalance: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onRequestReviewsSignIn: () -> Unit = {},
    isHindi: Boolean = false,
    isLoading: Boolean = false,
    loadError: String? = null,
    isOffline: Boolean = false,
    isFirstRechargeEligible: Boolean = true,
    onClaimFirstRecharge: () -> Unit = onAddBalance,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        FavoriteSadhaksStore.ensureLoaded(context)
        AnalyticsHelper.logSadhakView(source = "sadhak_tab")
    }
    val favoriteIds by FavoriteSadhaksStore.favoriteIds.collectAsStateWithLifecycle()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(SadhakDirectoryFilter.ALL) }
    var selectedSort by rememberSaveable { mutableStateOf(SadhakSortOrder.ONLINE) }
    var selectedLanguage by rememberSaveable { mutableStateOf(SadhakLanguageFilter.ALL) }
    var selectedPrice by rememberSaveable { mutableStateOf(SadhakPriceFilter.ALL) }
    var selectedRating by rememberSaveable { mutableStateOf(SadhakRatingFilter.ALL) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedSadhak by remember { mutableStateOf<SadhakItem?>(null) }
    var reviewsSadhak by remember { mutableStateOf<SadhakItem?>(null) }
    var pendingCallSadhak by remember { mutableStateOf<SadhakItem?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    val openReviewsFor: (SadhakItem) -> Unit = { sadhak ->
        val user = FirebaseAuth.getInstance().currentUser
        if (user != null && !user.isAnonymous) {
            reviewsSadhak = sadhak
        } else {
            onRequestReviewsSignIn()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingCallSadhak
        pendingCallSadhak = null
        if (granted && target != null) {
            selectedSadhak = null
            onCallClick(target)
        } else if (!granted) {
            permissionNotice = context.localizedString(R.string.sadhak_mic_permission_required, isHindi)
            if (selectedSadhak == null) {
                Toast.makeText(
                    context,
                    context.localizedString(R.string.sadhak_mic_permission_required, isHindi),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val handleDirectCall: (SadhakItem) -> Unit = { sadhak ->
        val minCall = Pricing.displayCallRate(sadhak).toDouble()
        val currentBalance = walletBalance
        when {
            currentBalance == null -> {
                Toast.makeText(
                    context,
                    context.localizedString(R.string.sadhak_wallet_loading_toast, isHindi),
                    Toast.LENGTH_SHORT
                ).show()
            }
            currentBalance < minCall -> onAddBalance()
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED -> onCallClick(sadhak)
            else -> {
                pendingCallSadhak = sadhak
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val sortedList = remember(sadhakList, selectedSort) {
        sortSadhaks(sadhakList, selectedSort)
    }

    val filteredList = remember(
        sortedList, searchQuery, selectedFilter, favoriteIds,
        selectedLanguage, selectedPrice, selectedRating
    ) {
        filterSadhaksDirectory(
            sadhaks = sortedList,
            searchQuery = searchQuery,
            selectedFilter = selectedFilter,
            favoriteIds = favoriteIds,
            selectedLanguage = selectedLanguage,
            selectedPrice = selectedPrice,
            selectedRating = selectedRating
        )
    }

    val sheetFilterCount = listOf(
        selectedLanguage != SadhakLanguageFilter.ALL,
        selectedPrice != SadhakPriceFilter.ALL,
        selectedRating != SadhakRatingFilter.ALL
    ).count { it }

    val hasAnyActiveFilter = searchQuery.isNotBlank() ||
        selectedFilter != SadhakDirectoryFilter.ALL ||
        sheetFilterCount > 0

    val clearAllFilters: () -> Unit = {
        searchQuery = ""
        selectedFilter = SadhakDirectoryFilter.ALL
        selectedLanguage = SadhakLanguageFilter.ALL
        selectedPrice = SadhakPriceFilter.ALL
        selectedRating = SadhakRatingFilter.ALL
        selectedSort = SadhakSortOrder.ONLINE
    }

    var isPullRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(isPullRefreshing, isLoading) {
        if (isPullRefreshing) {
            kotlinx.coroutines.delay(if (isLoading) 1200L else 450L)
            if (!isLoading) isPullRefreshing = false
        }
    }
    LaunchedEffect(isPullRefreshing) {
        if (isPullRefreshing) {
            kotlinx.coroutines.delay(2500L)
            isPullRefreshing = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        EditorialHomeHeader(
            userName = userName,
            balanceAmount = walletBalance,
            isHindi = isHindi,
            onWalletClick = onAddBalance,
            onProfileClick = onProfileClick
        )

        PullToRefreshBox(
            isRefreshing = isPullRefreshing,
            onRefresh = {
                isPullRefreshing = true
                onRetry()
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("sadhaks_pull_to_refresh")
        ) {
            val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("sadhaks_lazy_column"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = 140.dp + navBarBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            if (isOffline) {
                item(key = "sadhaks_offline_banner") {
                    SadhakOfflineBanner(isHindi = isHindi)
                }
            }

            if (isFirstRechargeEligible) {
                item(key = "sadhaks_first_recharge_banner") {
                    SadhakFirstRechargeOfferBanner(
                        isHindi = isHindi,
                        onClaimClick = onClaimFirstRecharge
                    )
                }
            }

            item(key = "sadhaks_search_bar") {
                SadhakSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    isHindi = isHindi
                )
            }

            item(key = "sadhaks_filter_chips") {
                SadhakFilterChipsAndSortRow(
                    selectedFilter = selectedFilter,
                    selectedSort = selectedSort,
                    favoriteCount = favoriteIds.size,
                    resultCount = filteredList.size,
                    showSortMenu = showSortMenu,
                    isHindi = isHindi,
                    onSelectFilter = { selectedFilter = it },
                    onToggleSortMenu = { showSortMenu = it },
                    onSelectSort = { selectedSort = it }
                )
            }

            if (sheetFilterCount > 0) {
                item(key = "sadhaks_active_filter_summary") {
                    SadhakActiveFilterSummaryRow(
                        selectedLanguage = selectedLanguage,
                        selectedPrice = selectedPrice,
                        selectedRating = selectedRating,
                        matchCount = filteredList.size,
                        isHindi = isHindi,
                        onClearAll = clearAllFilters
                    )
                }
            }

            when {
                isLoading && sadhakList.isEmpty() -> {
                    items(count = 3, key = { "skeleton_$it" }) {
                        SadhakLoadingSkeletonCard()
                    }
                }

                loadError != null && sadhakList.isEmpty() -> {
                    item(key = "sadhaks_error_state") {
                        SadhakDirectoryStateCard(
                            icon = Icons.Outlined.WifiOff,
                            title = context.localizedString(R.string.sadhak_error_title, isHindi),
                            subtitle = loadError,
                            actionLabel = context.localizedString(R.string.sadhak_retry, isHindi),
                            onAction = onRetry,
                            cardTestTag = "sadhak_error_state_card",
                            actionTestTag = "sadhak_error_retry_button"
                        )
                    }
                }

                filteredList.isEmpty() && selectedFilter == SadhakDirectoryFilter.FAVORITES && favoriteIds.isEmpty() -> {
                    item(key = "sadhaks_empty_favorites_state") {
                        SadhakDirectoryStateCard(
                            icon = Icons.Outlined.FavoriteBorder,
                            title = context.localizedString(R.string.sadhak_empty_favorites_title, isHindi),
                            subtitle = context.localizedString(R.string.sadhak_empty_favorites_subtitle, isHindi),
                            actionLabel = context.localizedString(R.string.sadhak_empty_favorites_cta, isHindi),
                            onAction = { selectedFilter = SadhakDirectoryFilter.ALL },
                            cardTestTag = "sadhak_empty_state_card",
                            actionTestTag = "sadhak_empty_action_button"
                        )
                    }
                }

                filteredList.isEmpty() -> {
                    item(key = "sadhaks_empty_state") {
                        SadhakDirectoryStateCard(
                            icon = Icons.Outlined.SelfImprovement,
                            title = context.localizedString(
                                if (hasAnyActiveFilter) R.string.sadhak_empty_filtered_title else R.string.sadhak_empty_online_title,
                                isHindi
                            ),
                            subtitle = context.localizedString(
                                if (hasAnyActiveFilter) R.string.sadhak_empty_filtered_subtitle else R.string.sadhak_empty_online_subtitle,
                                isHindi
                            ),
                            actionLabel = context.localizedString(
                                if (hasAnyActiveFilter) R.string.sadhak_reset_filters else R.string.sadhak_retry,
                                isHindi
                            ),
                            onAction = {
                                if (hasAnyActiveFilter) {
                                    clearAllFilters()
                                } else {
                                    onRetry()
                                }
                            },
                            cardTestTag = "sadhak_empty_state_card",
                            actionTestTag = "sadhak_empty_action_button"
                        )
                    }
                }

                else -> {
                    items(filteredList, key = { it.id }) { sadhak ->
                        EditorialSadhakDirectoryCard(
                            sadhak = sadhak,
                            isHindi = isHindi,
                            isFavorite = sadhak.id in favoriteIds,
                            onToggleFavorite = { FavoriteSadhaksStore.toggle(context, sadhak.id) },
                            onOpenSheet = { selectedSadhak = sadhak },
                            onReviewsClick = { openReviewsFor(sadhak) },
                            onChatClick = { onChatClick(sadhak) },
                            onCallClick = { handleDirectCall(sadhak) }
                        )
                    }
                }
            }
            }
        }
    }

    SadhakScreenOverlays(
        isHindi = isHindi,
        showFilterSheet = showFilterSheet,
        selectedSort = selectedSort,
        selectedLanguage = selectedLanguage,
        selectedPrice = selectedPrice,
        selectedRating = selectedRating,
        matchingCount = filteredList.size,
        onSortChange = { selectedSort = it },
        onLanguageChange = { selectedLanguage = it },
        onPriceChange = { selectedPrice = it },
        onRatingChange = { selectedRating = it },
        onResetFilters = {
            selectedSort = SadhakSortOrder.ONLINE
            selectedLanguage = SadhakLanguageFilter.ALL
            selectedPrice = SadhakPriceFilter.ALL
            selectedRating = SadhakRatingFilter.ALL
        },
        onDismissFilterSheet = { showFilterSheet = false },
        activeSadhak = selectedSadhak,
        activeReviewsSadhak = reviewsSadhak,
        favoriteIds = favoriteIds,
        walletBalance = walletBalance,
        permissionNotice = permissionNotice,
        onDismissProfileSheet = {
            selectedSadhak = null
            permissionNotice = null
        },
        onAddBalance = onAddBalance,
        onChat = onChatClick,
        onCall = onCallClick,
        onRequestMicPermission = { sadhak ->
            pendingCallSadhak = sadhak
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        onBookSlot = onSessionClick,
        onReviewsClick = { openReviewsFor(it) },
        onDismissReviews = { reviewsSadhak = null }
    )
}
