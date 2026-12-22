package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import java.util.Locale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.components.SadhakAvatar
import com.example.ui.components.SadhakReviewsBottomSheet
import com.example.ui.components.formatSadhakRating
import com.example.ui.models.SadhakItem
import com.google.firebase.auth.FirebaseAuth
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DeepSaffron
import com.example.ui.theme.DeepSaffronAccent
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryBg
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.ManropeHindFontFamily
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SaffronTint
import com.example.ui.theme.SoftContainer
import com.example.ui.theme.StatusGreenPill
import com.example.ui.theme.StatusGreenText
import com.example.ui.theme.StatusOnlineDot
import com.example.utils.Pricing

private enum class SadhakDirectoryFilter(
    val id: String,
    val labelEn: String,
    val labelHi: String
) {
    ALL("all", "All", "सभी"),
    ONLINE("online", "Online", "ऑनलाइन"),
    DREAMS("dreams", "Dreams", "स्वप्न"),
    REMEDIES("remedies", "Remedies", "उपाय"),
    FAMILY("family", "Family", "परिवार")
}

internal enum class SadhakSortOrder(
    val id: String,
    val chipLabelEn: String,
    val chipLabelHi: String,
    val menuLabelEn: String,
    val menuLabelHi: String
) {
    ONLINE("online", "Online", "ऑनलाइन", "Online first", "ऑनलाइन पहले"),
    RATING("rating", "Rating", "रेटिंग", "Top rated", "शीर्ष रेटिंग"),
    PRICE("price", "Price", "शुल्क", "Lowest price", "कम शुल्क")
}

internal fun parseSadhakRatingScore(rawRating: String): Double? =
    rawRating.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }

internal fun effectiveSadhakStartingPrice(sadhak: SadhakItem): Int {
    val chatRate = Pricing.clampPerMinRate(sadhak.chatPricePerMin)
    val callRate = Pricing.clampPerMinRate(sadhak.callPricePerMin)
    return minOf(chatRate, callRate)
}

internal fun sortSadhaks(list: List<SadhakItem>, order: SadhakSortOrder): List<SadhakItem> =
    when (order) {
        SadhakSortOrder.ONLINE -> list.sortedWith(
            compareByDescending<SadhakItem> { it.isOnline }
                .thenByDescending { parseSadhakRatingScore(it.rating) ?: -1.0 }
                .thenBy { it.nameEn.ifBlank { it.nameHi }.lowercase(Locale.ROOT) }
        )
        SadhakSortOrder.RATING -> list.sortedWith(
            compareByDescending<SadhakItem> { parseSadhakRatingScore(it.rating) ?: -1.0 }
                .thenByDescending { it.isOnline }
                .thenBy { effectiveSadhakStartingPrice(it) }
                .thenBy { it.nameEn.ifBlank { it.nameHi }.lowercase(Locale.ROOT) }
        )
        SadhakSortOrder.PRICE -> list.sortedWith(
            compareBy<SadhakItem> { effectiveSadhakStartingPrice(it) }
                .thenByDescending { it.isOnline }
                .thenByDescending { parseSadhakRatingScore(it.rating) ?: -1.0 }
                .thenBy { it.nameEn.ifBlank { it.nameHi }.lowercase(Locale.ROOT) }
        )
    }

/**
 * Verified Sadhaks Tab — Warm Editorial Ivory & Deep Saffron design system.
 * Uses keyed LazyColumn (`key = { it.id }`), live online count synced with Home,
 * explicit Loading/Offline/Error/Empty states, and Profile & Action ModalBottomSheet.
 * No Consultations sub-tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SadhakScreen(
    sadhakList: List<SadhakItem>,
    onChatClick: (SadhakItem) -> Unit,
    onCallClick: (SadhakItem) -> Unit,
    onSessionClick: (SadhakItem) -> Unit,
    onSadhakClick: (SadhakItem) -> Unit,
    onRetry: () -> Unit = {},
    walletBalance: Double? = null,
    onAddBalance: () -> Unit = {},
    onRequestReviewsSignIn: () -> Unit = {},
    isHindi: Boolean = false,
    isLoading: Boolean = false,
    loadError: String? = null,
    isOffline: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        com.example.utils.AnalyticsHelper.logSadhakView(source = "sadhak_tab")
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(SadhakDirectoryFilter.ALL) }
    var selectedSort by rememberSaveable { mutableStateOf(SadhakSortOrder.ONLINE) }
    var showSortMenu by remember { mutableStateOf(false) }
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
            permissionNotice = if (isHindi) {
                "कॉल शुरू करने के लिए माइक्रोफ़ोन अनुमति आवश्यक है।"
            } else {
                "Microphone permission is required to place a voice call."
            }
        }
    }

    val sortedList = remember(sadhakList, selectedSort) {
        sortSadhaks(sadhakList, selectedSort)
    }
    val onlineCount = remember(sortedList) {
        sortedList.count { it.isOnline }
    }

    val filteredList = remember(sortedList, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        sortedList.filter { sadhak ->
            val matchesSearch = q.isBlank() ||
                sadhak.nameEn.lowercase().contains(q) ||
                sadhak.nameHi.lowercase().contains(q) ||
                sadhak.titleEn.lowercase().contains(q) ||
                sadhak.titleHi.lowercase().contains(q) ||
                sadhak.bio.lowercase().contains(q)

            val combined = (sadhak.titleEn + " " + sadhak.titleHi + " " + sadhak.bio).lowercase()
            val matchesFilter = when (selectedFilter) {
                SadhakDirectoryFilter.ALL -> true
                SadhakDirectoryFilter.ONLINE -> sadhak.isOnline
                SadhakDirectoryFilter.DREAMS ->
                    combined.contains("dream") || combined.contains("swapna") || combined.contains("स्वप्न")
                SadhakDirectoryFilter.REMEDIES ->
                    combined.contains("remed") || combined.contains("upay") || combined.contains("उपाय") || combined.contains("vedic")
                SadhakDirectoryFilter.FAMILY ->
                    combined.contains("family") || combined.contains("parivar") || combined.contains("marriage") || combined.contains("परिवार")
            }
            matchesSearch && matchesFilter
        }
    }

    val bg = if (isDark) colorScheme.background else IvoryBg
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else CardSurface
    val softBg = if (isDark) colorScheme.surfaceVariant else SoftContainer
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val inkPrimary = if (isDark) colorScheme.onBackground else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .testTag("sadhaks_lazy_column"),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 12.dp,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Editorial Header with live X Online pill
        item(key = "sadhaks_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (isHindi) "सत्यापित साधक" else "Verified Sadhaks",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 27.sp,
                            lineHeight = 33.sp,
                            letterSpacing = 0.sp,
                            color = inkPrimary
                        ),
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = if (isHindi) "निजी 1:1 चैट, कॉल एवं सत्र" else "Calm 1:1 chat, call & guided sessions",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.sp,
                        color = inkMuted
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (onlineCount > 0) {
                        if (isDark) colorScheme.secondaryContainer else StatusGreenPill
                    } else {
                        softBg
                    },
                    border = BorderStroke(
                        1.dp,
                        if (onlineCount > 0) StatusOnlineDot.copy(alpha = 0.25f) else borderColor
                    ),
                    modifier = Modifier.testTag("sadhaks_online_count_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (onlineCount > 0) StatusOnlineDot else inkMuted.copy(alpha = 0.5f))
                        )
                        Text(
                            text = if (isHindi) "$onlineCount ऑनलाइन" else "$onlineCount Online",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (onlineCount > 0) {
                                if (isDark) colorScheme.onSecondaryContainer else StatusGreenText
                            } else {
                                inkMuted
                            }
                        )
                    }
                }
            }
        }

        // Offline Banner
        if (isOffline) {
            item(key = "sadhaks_offline_banner") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) colorScheme.primaryContainer.copy(alpha = 0.4f) else SaffronTint,
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WifiOff,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isHindi) "आप ऑफ़लाइन हैं। लाइव उपलब्धता के लिए इंटरनेट जांचें।" else "You appear offline. Reconnect to refresh live availability.",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.5.sp,
                            color = inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Rounded Search Bar
        item(key = "sadhaks_search_bar") {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = softBg,
                border = BorderStroke(
                    1.dp,
                    if (searchQuery.isNotBlank()) primaryColor.copy(alpha = 0.45f) else Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("sadhaks_search_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = if (isHindi) "खोजें" else "Search",
                        tint = if (searchQuery.isNotBlank()) primaryColor else inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = if (isHindi) "नाम या विशेषज्ञता खोजें..." else "Search by name or specialty...",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 14.sp,
                                color = inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 14.5.sp,
                                color = inkPrimary
                            ),
                            cursorBrush = SolidColor(primaryColor),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (isHindi) "साफ़ करें" else "Clear search",
                                tint = inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                }
            }
        }

        // Horizontal Filter Chips + Pinned Compact Sort Chip (min 40.dp height, 48.dp touch target)
        item(key = "sadhaks_filter_chips") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(SadhakDirectoryFilter.entries, key = { it.id }) { filter ->
                        val isSelected = selectedFilter == filter
                        val label = if (isHindi) filter.labelHi else filter.labelEn
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) primaryColor else cardBg,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) primaryColor else borderColor
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedFilter = filter }
                                .testTag("sadhak_filter_${filter.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (filter == SadhakDirectoryFilter.ONLINE && !isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(StatusOnlineDot)
                                    )
                                }
                                Text(
                                    text = label,
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        if (isDark) colorScheme.onPrimary else Color.White
                                    } else {
                                        inkPrimary
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Box {
                    val isCustomSort = selectedSort != SadhakSortOrder.ONLINE
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isCustomSort) primaryColor.copy(alpha = 0.12f) else cardBg,
                        border = BorderStroke(
                            1.dp,
                            if (isCustomSort) primaryColor else borderColor
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showSortMenu = true }
                            .testTag("sadhak_sort_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapVert,
                                contentDescription = if (isHindi) "क्रम बदलें" else "Sort Sadhaks",
                                tint = if (isCustomSort) primaryColor else inkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isHindi) selectedSort.chipLabelHi else selectedSort.chipLabelEn,
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCustomSort) primaryColor else inkPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = cardBg
                    ) {
                        SadhakSortOrder.entries.forEach { option ->
                            val isActive = selectedSort == option
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isHindi) option.menuLabelHi else option.menuLabelEn,
                                        fontFamily = ManropeHindFontFamily,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActive) primaryColor else inkPrimary
                                    )
                                },
                                trailingIcon = if (isActive) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = if (isHindi) "चयनित" else "Selected",
                                            tint = primaryColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    selectedSort = option
                                    showSortMenu = false
                                },
                                modifier = Modifier.testTag("sadhak_sort_option_${option.id}")
                            )
                        }
                    }
                }
            }
        }

        // States: Loading, Error, Empty, Content
        when {
            isLoading && sadhakList.isEmpty() -> {
                items(count = 3, key = { "skeleton_$it" }) {
                    SadhakLoadingSkeletonCard(cardBg = cardBg, softBg = softBg, borderColor = borderColor)
                }
            }

            loadError != null && sadhakList.isEmpty() -> {
                item(key = "sadhaks_error_state") {
                    SadhakDirectoryStateCard(
                        icon = Icons.Outlined.WifiOff,
                        title = if (isHindi) "साधक सूची लोड नहीं हो सकी" else "Couldn't load Sadhaks",
                        subtitle = loadError,
                        actionLabel = if (isHindi) "पुनः प्रयास करें" else "Retry",
                        onAction = onRetry,
                        cardBg = cardBg,
                        borderColor = borderColor,
                        primaryColor = primaryColor,
                        inkPrimary = inkPrimary,
                        inkMuted = inkMuted
                    )
                }
            }

            filteredList.isEmpty() -> {
                val hasActiveFilter = searchQuery.isNotBlank() || selectedFilter != SadhakDirectoryFilter.ALL
                item(key = "sadhaks_empty_state") {
                    SadhakDirectoryStateCard(
                        icon = Icons.Outlined.SelfImprovement,
                        title = if (hasActiveFilter) {
                            if (isHindi) "इस फ़िल्टर में कोई साधक नहीं मिले" else "No matching Sadhaks"
                        } else {
                            if (isHindi) "अभी कोई साधक ऑनलाइन नहीं हैं" else "No Sadhaks online right now"
                        },
                        subtitle = if (hasActiveFilter) {
                            if (isHindi) "सभी सत्यापित साधकों को देखने के लिए फ़िल्टर रीसेट करें।" else "Reset filters or clear your search to see all available Sadhaks."
                        } else {
                            if (isHindi) "कृपया थोड़ी देर बाद पुनः देखें या रिफ्रेश करें।" else "Verified Sadhaks come online throughout the day. Tap Retry to refresh."
                        },
                        actionLabel = if (hasActiveFilter) {
                            if (isHindi) "फ़िल्टर रीसेट करें" else "Reset filters"
                        } else {
                            if (isHindi) "रिफ्रेश करें" else "Retry"
                        },
                        onAction = {
                            if (hasActiveFilter) {
                                searchQuery = ""
                                selectedFilter = SadhakDirectoryFilter.ALL
                            } else {
                                onRetry()
                            }
                        },
                        cardBg = cardBg,
                        borderColor = borderColor,
                        primaryColor = primaryColor,
                        inkPrimary = inkPrimary,
                        inkMuted = inkMuted
                    )
                }
            }

            else -> {
                items(filteredList, key = { it.id }) { sadhak ->
                    EditorialSadhakDirectoryCard(
                        sadhak = sadhak,
                        isHindi = isHindi,
                        onOpenSheet = {
                            selectedSadhak = sadhak
                        },
                        onReviewsClick = {
                            openReviewsFor(sadhak)
                        }
                    )
                }
            }
        }
    }

    // Sadhak Profile & Action ModalBottomSheet
    val activeSadhak = selectedSadhak
    if (activeSadhak != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                selectedSadhak = null
                permissionNotice = null
            },
            sheetState = sheetState,
            containerColor = cardBg,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = {
                Surface(
                    shape = RoundedCornerShape(2.dp),
                    color = borderColor,
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 8.dp)
                        .size(width = 36.dp, height = 4.dp)
                ) {}
            },
            modifier = Modifier.testTag("sadhak_profile_bottom_sheet")
        ) {
            SadhakProfileSheetContent(
                sadhak = activeSadhak,
                walletBalance = walletBalance,
                isHindi = isHindi,
                permissionNotice = permissionNotice,
                onAddBalance = {
                    selectedSadhak = null
                    onAddBalance()
                },
                onChat = {
                    selectedSadhak = null
                    onChatClick(activeSadhak)
                },
                onCall = {
                    val minCall = Pricing.clampPerMinRate(activeSadhak.callPricePerMin).toDouble()
                    val hasBalance = (walletBalance ?: 0.0) >= minCall
                    if (!hasBalance) {
                        selectedSadhak = null
                        onAddBalance()
                        return@SadhakProfileSheetContent
                    }
                    val hasMic = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasMic) {
                        selectedSadhak = null
                        onCallClick(activeSadhak)
                    } else {
                        pendingCallSadhak = activeSadhak
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onBookSlot = {
                    selectedSadhak = null
                    onSessionClick(activeSadhak)
                },
                onReviewsClick = {
                    openReviewsFor(activeSadhak)
                }
            )
        }
    }

    val activeReviewsSadhak = reviewsSadhak
    if (activeReviewsSadhak != null) {
        SadhakReviewsBottomSheet(
            sadhak = activeReviewsSadhak,
            isHindi = isHindi,
            onDismiss = { reviewsSadhak = null }
        )
    }
}

@Composable
private fun EditorialSadhakDirectoryCard(
    sadhak: SadhakItem,
    isHindi: Boolean,
    onOpenSheet: () -> Unit,
    onReviewsClick: () -> Unit
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else CardSurface
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk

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
    val chatRate = sadhak.chatPricePerMin.takeIf { it > 0 } ?: 15
    val callRate = sadhak.callPricePerMin.takeIf { it > 0 } ?: 20

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onOpenSheet
            )
            .testTag("sadhak_directory_card_${sadhak.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SadhakAvatar(
                    sadhak = sadhak,
                    isHindi = isHindi,
                    size = 56.dp,
                    borderColor = if (sadhak.isOnline) StatusOnlineDot else borderColor,
                    borderWidth = 2.dp,
                    backgroundColor = if (isDark) colorScheme.primaryContainer else SaffronTint,
                    initialTextColor = primaryColor,
                    initialFontSize = 19.sp,
                    showOnlineBadge = true,
                    onlineBadgeSize = 14.dp,
                    onlineBadgeColor = StatusOnlineDot,
                    onlineBadgeBorderWidth = 2.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = name,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (sadhak.isVerified) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = if (isHindi) "सत्यापित" else "Verified",
                                tint = StatusOnlineDot,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = specialty.ifBlank { if (isHindi) "वैदिक मार्गदर्शन" else "Vedic Guidance" },
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.sp,
                        color = inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = exp,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = inkMuted
                        )
                        val ratingText = formatSadhakRating(sadhak.rating, isHindi)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = if (isHindi) "समीक्षाएं देखें" else "View reviews",
                                    onClick = onReviewsClick
                                )
                                .testTag("sadhak_rating_badge_${sadhak.id}")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) colorScheme.secondaryContainer else StatusGreenPill
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = ratingText,
                                        fontFamily = ManropeHindFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = borderColor)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isHindi) "चैट" else "Chat",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.sp,
                            color = inkMuted
                        )
                        Text(
                            text = "₹$chatRate/min",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary
                        )
                    }
                    Column {
                        Text(
                            text = if (isHindi) "कॉल" else "Call",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.sp,
                            color = inkMuted
                        )
                        Text(
                            text = "₹$callRate/min",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (sadhak.isOnline) primaryColor else if (isDark) colorScheme.surfaceVariant else SoftContainer,
                    border = if (sadhak.isOnline) null else BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenSheet)
                        .testTag("sadhak_connect_pill_${sadhak.id}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (sadhak.isOnline) {
                                if (isHindi) "संपर्क करें" else "Connect"
                            } else {
                                if (isHindi) "स्लॉट बुक करें" else "Book slot"
                            },
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sadhak.isOnline) {
                                if (isDark) colorScheme.onPrimary else Color.White
                            } else {
                                inkPrimary
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SadhakProfileSheetContent(
    sadhak: SadhakItem,
    walletBalance: Double?,
    isHindi: Boolean,
    permissionNotice: String?,
    onAddBalance: () -> Unit,
    onChat: () -> Unit,
    onCall: () -> Unit,
    onBookSlot: () -> Unit,
    onReviewsClick: () -> Unit
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val accentColor = if (isDark) colorScheme.primary else DeepSaffronAccent
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk
    val softBg = if (isDark) colorScheme.surfaceVariant else SoftContainer
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder

    val name = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
    val specialty = if (isHindi) sadhak.titleHi.ifBlank { sadhak.titleEn } else sadhak.titleEn.ifBlank { sadhak.titleHi }
    val exp = if (isHindi) sadhak.experienceHi.ifBlank { sadhak.experienceEn } else sadhak.experienceEn.ifBlank { sadhak.experienceHi }
    val chatRate = Pricing.clampPerMinRate(sadhak.chatPricePerMin)
    val callRate = Pricing.clampPerMinRate(sadhak.callPricePerMin)
    val minRequired = if (sadhak.isOnline) minOf(chatRate, callRate).toDouble() else Pricing.MIN_SESSION_30_RUPEES.toDouble()
    val balanceVal = walletBalance ?: 0.0
    val isBalanceLow = balanceVal < minRequired
    val languagesText = if (sadhak.titleHi.isNotBlank() && sadhak.titleEn.isNotBlank()) "Hindi, English" else "Hindi"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Avatar + identity + KYC verified badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SadhakAvatar(
                sadhak = sadhak,
                isHindi = isHindi,
                size = 64.dp,
                borderColor = if (sadhak.isOnline) StatusOnlineDot else borderColor,
                borderWidth = 2.dp,
                backgroundColor = if (isDark) colorScheme.primaryContainer else SaffronTint,
                initialTextColor = primaryColor,
                initialFontSize = 22.sp,
                showOnlineBadge = true,
                onlineBadgeSize = 15.dp,
                onlineBadgeColor = StatusOnlineDot,
                onlineBadgeBorderWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 20.sp,
                        letterSpacing = 0.sp,
                        color = inkPrimary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = specialty.ifBlank { if (isHindi) "वैदिक मार्गदर्शन" else "Vedic Guidance" },
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 13.sp,
                    color = inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (sadhak.isVerified) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) colorScheme.secondaryContainer else StatusGreenPill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isHindi) "KYC सत्यापित साधक" else "KYC Verified Sadhak",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText
                            )
                        }
                    }
                }
            }
        }

        // Quick Stats Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SheetMetricChip(
                label = if (isHindi) "अनुभव" else "Experience",
                value = exp,
                softBg = softBg,
                inkPrimary = inkPrimary,
                inkMuted = inkMuted,
                modifier = Modifier.weight(1f)
            )
            SheetMetricChip(
                label = if (isHindi) "रेटिंग" else "Rating",
                value = formatSadhakRating(sadhak.rating, isHindi),
                softBg = softBg,
                inkPrimary = inkPrimary,
                inkMuted = inkMuted,
                onClick = onReviewsClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sadhak_sheet_rating_chip")
            )
            SheetMetricChip(
                label = if (isHindi) "भाषाएं" else "Languages",
                value = languagesText,
                softBg = softBg,
                inkPrimary = inkPrimary,
                inkMuted = inkMuted,
                modifier = Modifier.weight(1f)
            )
        }

        // Bio
        if (sadhak.bio.isNotBlank()) {
            Text(
                text = sadhak.bio,
                fontFamily = ManropeHindFontFamily,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = inkPrimary
            )
        }

        // Reassurance line
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isDark) colorScheme.secondaryContainer.copy(alpha = 0.4f) else StatusGreenPill,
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
                    tint = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isHindi) "कोई भय नहीं, कोई अनावश्यक बिक्री नहीं" else "No fear, no upsell — calm spiritual guidance only",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText
                )
            }
        }

        // Live Wallet Balance Strip with inline Add CTA when low
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = softBg,
            border = BorderStroke(1.dp, if (isBalanceLow) primaryColor.copy(alpha = 0.4f) else borderColor),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = if (isHindi) "वॉलेट बैलेंस" else "Wallet Balance",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.sp,
                            color = inkMuted
                        )
                        Text(
                            text = walletBalance?.let { "₹${it.toInt()}" } ?: "—",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary
                        )
                    }
                }
                if (isBalanceLow) {
                    OutlinedButton(
                        onClick = onAddBalance,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, primaryColor),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("sadhak_sheet_add_balance")
                    ) {
                        Text(
                            text = if (isHindi) "जोड़ें" else "Add",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (!permissionNotice.isNullOrBlank()) {
            Text(
                text = permissionNotice,
                fontFamily = ManropeHindFontFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error
            )
        }

        // Primary Actions: Chat & Call if online, else Book Next Available Slot
        if (sadhak.isOnline) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onChat,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.2.dp, primaryColor),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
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
                        text = if (isHindi) "चैट · ₹$chatRate/m" else "Chat · ₹$chatRate/m",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onCall,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = if (isDark) colorScheme.onPrimary else Color.White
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
                        text = if (isHindi) "कॉल · ₹$callRate/m" else "Call · ₹$callRate/m",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        } else {
            Button(
                onClick = onBookSlot,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = if (isDark) colorScheme.onPrimary else Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("sadhak_sheet_book_slot_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isHindi) "अगला उपलब्ध स्लॉट बुक करें" else "Book Next Available Slot",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SheetMetricChip(
    label: String,
    value: String,
    softBg: Color,
    inkPrimary: Color,
    inkMuted: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = softBg,
        modifier = if (onClick != null) {
            modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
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
                fontFamily = ManropeHindFontFamily,
                fontSize = 11.sp,
                color = inkMuted,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontFamily = ManropeHindFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SadhakLoadingSkeletonCard(
    cardBg: Color,
    softBg: Color,
    borderColor: Color
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(softBg)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(softBg)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.4f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(softBg)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(softBg)
                )
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(softBg)
                )
            }
        }
    }
}

@Composable
private fun SadhakDirectoryStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    cardBg: Color,
    borderColor: Color,
    primaryColor: Color,
    inkPrimary: Color,
    inkMuted: Color
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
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
                tint = primaryColor,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                fontFamily = ManropeHindFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = inkPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                fontFamily = ManropeHindFontFamily,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = inkMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(
                onClick = onAction,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = actionLabel,
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }
        }
    }
}
