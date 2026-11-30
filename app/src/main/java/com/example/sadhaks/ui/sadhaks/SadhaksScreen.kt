package com.example.sadhaks.ui.sadhaks

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.sadhaks.ui.theme.SadhaksTheme

data class Sadhak(
    val id: String,
    val name: String,
    val isVerified: Boolean,
    val isOnline: Boolean,
    val rating: Float?,
    val specialties: List<String>,
    val experienceYears: Int,
    val chatPricePerMin: Int,
    val callPricePerMin: Int,
    val sessionPrice: Int,
)

enum class SadhakFilter {
    All,
    OnlineNow,
    TopRated,
    Vastu,
    Tarot,
}

enum class SadhakTab {
    Home,
    Sadhaks,
    Dreams,
    Remedy,
}

sealed interface SadhaksContentState {
    data object Loading : SadhaksContentState
    data object Empty : SadhaksContentState
    data object Error : SadhaksContentState
    data class Content(val sadhaks: List<Sadhak>) : SadhaksContentState
}

data class SadhaksUiState(
    val content: SadhaksContentState,
    val selectedFilter: SadhakFilter = SadhakFilter.All,
    val selectedTab: SadhakTab = SadhakTab.Sadhaks,
    val offerVisible: Boolean = true,
)

sealed interface SadhaksEvent {
    data class FilterSelected(val filter: SadhakFilter) : SadhaksEvent
    data class TabSelected(val tab: SadhakTab) : SadhaksEvent
    data class Chat(val id: String) : SadhaksEvent
    data class Call(val id: String) : SadhaksEvent
    data class BookSession(val id: String) : SadhaksEvent
    data object ClearFilters : SadhaksEvent
    data object OfferOpened : SadhaksEvent
    data object OfferDismissed : SadhaksEvent
    data object Retry : SadhaksEvent
}

@Composable
fun SadhaksRoute(
    content: SadhaksContentState,
    onChat: (String) -> Unit,
    onCall: (String) -> Unit,
    onBookSession: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    showBottomBar: Boolean = true,
    onOfferOpened: (() -> Unit)? = null,
    onTabSelected: ((SadhakTab) -> Unit)? = null,
) {
    var selectedFilter by rememberSaveable { mutableStateOf(SadhakFilter.All) }
    var selectedTab by rememberSaveable { mutableStateOf(SadhakTab.Sadhaks) }
    var offerVisible by rememberSaveable { mutableStateOf(true) }

    val state = SadhaksUiState(
        content = content,
        selectedFilter = selectedFilter,
        selectedTab = selectedTab,
        offerVisible = offerVisible,
    )

    SadhaksScreen(
        state = state,
        onEvent = { event ->
            when (event) {
                is SadhaksEvent.FilterSelected -> selectedFilter = event.filter
                is SadhaksEvent.TabSelected -> {
                    selectedTab = event.tab
                    onTabSelected?.invoke(event.tab)
                }
                is SadhaksEvent.Chat -> onChat(event.id)
                is SadhaksEvent.Call -> onCall(event.id)
                is SadhaksEvent.BookSession -> onBookSession(event.id)
                SadhaksEvent.ClearFilters -> selectedFilter = SadhakFilter.All
                SadhaksEvent.OfferOpened -> onOfferOpened?.invoke()
                SadhaksEvent.OfferDismissed -> offerVisible = false
                SadhaksEvent.Retry -> onRetry()
            }
        },
        modifier = modifier,
        showBottomBar = showBottomBar,
    )
}

@Composable
fun SadhaksScreen(
    state: SadhaksUiState,
    onEvent: (SadhaksEvent) -> Unit,
    modifier: Modifier = Modifier,
    showBottomBar: Boolean = true,
) {
    val vastuKeyword = stringResource(R.string.sadhaks_filter_specialty_vastu)
    val tarotKeyword = stringResource(R.string.sadhaks_filter_specialty_tarot)

    val allSadhaks = (state.content as? SadhaksContentState.Content)?.sadhaks.orEmpty()
    val onlineCount = remember(allSadhaks) { allSadhaks.count { it.isOnline } }

    val filteredSadhaks = remember(allSadhaks, state.selectedFilter, vastuKeyword, tarotKeyword) {
        allSadhaks.filter { sadhak ->
            when (state.selectedFilter) {
                SadhakFilter.All -> true
                SadhakFilter.OnlineNow -> sadhak.isOnline
                SadhakFilter.TopRated -> (sadhak.rating ?: 0f) >= 4.5f
                SadhakFilter.Vastu -> sadhak.specialties.any {
                    it.contains(vastuKeyword, ignoreCase = true)
                }
                SadhakFilter.Tarot -> sadhak.specialties.any {
                    it.contains(tarotKeyword, ignoreCase = true)
                }
            }
        }
    }

    // Note: If the host app's top-level navigation shell already provides this 4-tab
    // NavigationBar (Home, Sadhaks, Dreams, Remedy), pass showBottomBar = false to avoid duplicating it.
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                SadhaksBottomNavigation(
                    selectedTab = state.selectedTab,
                    onTabSelected = { onEvent(SadhaksEvent.TabSelected(it)) },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.offerVisible) {
                OfferBanner(
                    onOfferClick = { onEvent(SadhaksEvent.OfferOpened) },
                    onDismissClick = { onEvent(SadhaksEvent.OfferDismissed) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                )
            }

            FilterChipsRow(
                selectedFilter = state.selectedFilter,
                onlineCount = onlineCount,
                onFilterSelected = { onEvent(SadhaksEvent.FilterSelected(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when (val content = state.content) {
                    SadhaksContentState.Loading -> SkeletonGrid()
                    SadhaksContentState.Error -> SadhaksStateMessage(
                        icon = Icons.Filled.WifiOff,
                        title = stringResource(R.string.sadhaks_error_title),
                        body = stringResource(R.string.sadhaks_error_body),
                        actionLabel = stringResource(R.string.sadhaks_error_retry),
                        onAction = { onEvent(SadhaksEvent.Retry) },
                    )
                    SadhaksContentState.Empty -> SadhaksStateMessage(
                        icon = Icons.Filled.Person,
                        title = stringResource(R.string.sadhaks_empty_all_title),
                        body = stringResource(R.string.sadhaks_empty_all_body),
                        actionLabel = null,
                        onAction = null,
                    )
                    is SadhaksContentState.Content -> {
                        when {
                            content.sadhaks.isEmpty() -> SadhaksStateMessage(
                                icon = Icons.Filled.Person,
                                title = stringResource(R.string.sadhaks_empty_all_title),
                                body = stringResource(R.string.sadhaks_empty_all_body),
                                actionLabel = null,
                                onAction = null,
                            )
                            filteredSadhaks.isEmpty() -> SadhaksStateMessage(
                                icon = Icons.Filled.Tune,
                                title = stringResource(R.string.sadhaks_empty_filter_title),
                                body = stringResource(R.string.sadhaks_empty_filter_body),
                                actionLabel = stringResource(R.string.sadhaks_empty_filter_action),
                                onAction = { onEvent(SadhaksEvent.ClearFilters) },
                            )
                            else -> SadhaksGrid(
                                sadhaks = filteredSadhaks,
                                onChat = { onEvent(SadhaksEvent.Chat(it)) },
                                onCall = { onEvent(SadhaksEvent.Call(it)) },
                                onBookSession = { onEvent(SadhaksEvent.BookSession(it)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfferBanner(
    onOfferClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onOfferClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.CardGiftcard,
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.sadhaks_offer_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.sadhaks_offer_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
            IconButton(
                onClick = onDismissClick,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.sadhaks_offer_dismiss_cd),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun FilterChipsRow(
    selectedFilter: SadhakFilter,
    onlineCount: Int,
    onFilterSelected: (SadhakFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filters = remember { SadhakFilter.entries }
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(0.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = filters, key = { it.name }) { filter ->
            val selected = filter == selectedFilter
            val label = when (filter) {
                SadhakFilter.All -> stringResource(R.string.sadhaks_filter_all)
                SadhakFilter.OnlineNow -> if (onlineCount > 0) {
                    stringResource(R.string.sadhaks_filter_online_count, onlineCount)
                } else {
                    stringResource(R.string.sadhaks_filter_online)
                }
                SadhakFilter.TopRated -> stringResource(R.string.sadhaks_filter_top_rated)
                SadhakFilter.Vastu -> stringResource(R.string.sadhaks_filter_vastu)
                SadhakFilter.Tarot -> stringResource(R.string.sadhaks_filter_tarot)
            }

            FilterChip(
                selected = selected,
                onClick = { onFilterSelected(filter) },
                modifier = Modifier.minimumInteractiveComponentSize(),
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                leadingIcon = when {
                    selected -> {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    }
                    filter == SadhakFilter.OnlineNow -> {
                        {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.secondary,
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                    else -> null
                },
            )
        }
    }
}

@Composable
private fun SadhaksGrid(
    sadhaks: List<Sadhak>,
    onChat: (String) -> Unit,
    onCall: (String) -> Unit,
    onBookSession: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = sadhaks, key = { it.id }) { sadhak ->
            SadhakCard(
                sadhak = sadhak,
                onChat = { onChat(sadhak.id) },
                onCall = { onCall(sadhak.id) },
                onBookSession = { onBookSession(sadhak.id) },
            )
        }
    }
}

@Composable
private fun SadhakCard(
    sadhak: Sadhak,
    onChat: () -> Unit,
    onCall: () -> Unit,
    onBookSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SadhakIdentityBlock(
                sadhak = sadhak,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 12.dp),
            )
            SadhakPriceTilesBlock(
                sadhak = sadhak,
                onChat = onChat,
                onCall = onCall,
                onBookSession = onBookSession,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            )
        }
    }
}

@Composable
private fun SadhakIdentityBlock(
    sadhak: Sadhak,
    modifier: Modifier = Modifier,
) {
    val separator = stringResource(R.string.sadhaks_bullet_separator)
    val specialtiesLine = remember(sadhak.specialties, separator) {
        sadhak.specialties.joinToString(separator = separator)
    }
    val metaLine = if (sadhak.isOnline) {
        stringResource(R.string.sadhaks_meta_online, sadhak.experienceYears)
    } else {
        stringResource(R.string.sadhaks_meta_offline, sadhak.experienceYears)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SadhakAvatarWithStatus(
            name = sadhak.name,
            isOnline = sadhak.isOnline,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = sadhak.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .semantics { heading() },
                    )
                    if (sadhak.isVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = stringResource(R.string.sadhaks_verified_cd),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                RatingPill(rating = sadhak.rating)
            }

            Text(
                text = specialtiesLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = metaLine,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SadhakAvatarWithStatus(
    name: String,
    isOnline: Boolean,
    modifier: Modifier = Modifier,
) {
    val initials = remember(name) {
        name.trim()
            .split("\\s+".toRegex())
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
    }
    val borderColor = if (isOnline) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Box(modifier = modifier.size(52.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                .border(2.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )
        }
        if (isOnline) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .align(Alignment.BottomEnd)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, CircleShape)
                    .padding(3.dp)
                    .background(MaterialTheme.colorScheme.secondary, CircleShape),
            )
        }
    }
}

@Composable
private fun RatingPill(
    rating: Float?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (rating != null) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    text = stringResource(R.string.sadhaks_rating_value, rating),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            } else {
                Text(
                    text = stringResource(R.string.sadhaks_rating_new),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}

@Composable
private fun SadhakPriceTilesBlock(
    sadhak: Sadhak,
    onChat: () -> Unit,
    onCall: () -> Unit,
    onBookSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stackVertically = LocalConfiguration.current.fontScale > 1.3f

    val chatLabel = stringResource(R.string.sadhaks_action_chat)
    val chatPrice = stringResource(R.string.sadhaks_price_per_min, sadhak.chatPricePerMin)

    val callLabel = stringResource(R.string.sadhaks_action_call)
    val callPrice = stringResource(R.string.sadhaks_price_per_min, sadhak.callPricePerMin)

    val sessionLabel = stringResource(R.string.sadhaks_action_session)
    val sessionPrice = stringResource(R.string.sadhaks_price_fixed, sadhak.sessionPrice)

    if (stackVertically) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PriceTile(
                label = chatLabel,
                price = chatPrice,
                isPrimaryRecommended = true,
                enabled = sadhak.isOnline,
                onClick = onChat,
                modifier = Modifier.fillMaxWidth(),
            )
            PriceTile(
                label = callLabel,
                price = callPrice,
                isPrimaryRecommended = false,
                enabled = sadhak.isOnline,
                onClick = onCall,
                modifier = Modifier.fillMaxWidth(),
            )
            PriceTile(
                label = sessionLabel,
                price = sessionPrice,
                isPrimaryRecommended = false,
                enabled = true,
                onClick = onBookSession,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PriceTile(
                label = chatLabel,
                price = chatPrice,
                isPrimaryRecommended = true,
                enabled = sadhak.isOnline,
                onClick = onChat,
                modifier = Modifier.weight(1f),
            )
            PriceTile(
                label = callLabel,
                price = callPrice,
                isPrimaryRecommended = false,
                enabled = sadhak.isOnline,
                onClick = onCall,
                modifier = Modifier.weight(1f),
            )
            PriceTile(
                label = sessionLabel,
                price = sessionPrice,
                isPrimaryRecommended = false,
                enabled = true,
                onClick = onBookSession,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PriceTile(
    label: String,
    price: String,
    isPrimaryRecommended: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val a11yDescription = stringResource(R.string.sadhaks_tile_a11y, label, price)

    val containerColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerLow
        isPrimaryRecommended -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    val borderStroke = when {
        !enabled -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f))
        isPrimaryRecommended -> null
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    val labelColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        isPrimaryRecommended -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
        else -> MaterialTheme.colorScheme.onSurface
    }

    val priceColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        isPrimaryRecommended -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    val interactionModifier = if (enabled) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier.semantics {
            role = Role.Button
            disabled()
        }
    }

    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .then(interactionModifier)
            .semantics(mergeDescendants = true) {
                contentDescription = a11yDescription
            },
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = borderStroke,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp)
                .clearAndSetSemantics { },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = price,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = priceColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SkeletonGrid(modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(count = 3) {
            SkeletonCard()
        }
    }
}

@Composable
private fun SkeletonCard(modifier: Modifier = Modifier) {
    val barColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(barColor, CircleShape),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(18.dp)
                            .background(barColor, MaterialTheme.shapes.small),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(14.dp)
                            .background(barColor, MaterialTheme.shapes.small),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .background(barColor, MaterialTheme.shapes.medium),
                    )
                }
            }
        }
    }
}

@Composable
private fun SadhaksStateMessage(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(
                onClick = onAction,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun SadhaksBottomNavigation(
    selectedTab: SadhakTab,
    onTabSelected: (SadhakTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        SadhakTab.entries.forEach { tab ->
            val (icon, labelRes) = when (tab) {
                SadhakTab.Home -> Icons.Filled.Home to R.string.sadhaks_nav_home
                SadhakTab.Sadhaks -> Icons.Filled.Person to R.string.sadhaks_nav_sadhaks
                SadhakTab.Dreams -> Icons.Filled.NightsStay to R.string.sadhaks_nav_dreams
                SadhakTab.Remedy -> Icons.Filled.AutoFixHigh to R.string.sadhaks_nav_remedy
            }
            val label = stringResource(labelRes)
            NavigationBarItem(
                selected = tab == selectedTab,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
            )
        }
    }
}

private val PreviewSadhaks = listOf(
    Sadhak(
        id = "sadhak_1",
        name = "Acharya Vishwanath Shastri",
        isVerified = true,
        isOnline = true,
        rating = 4.9f,
        specialties = listOf("Vedic", "Vastu", "Panchang"),
        experienceYears = 14,
        chatPricePerMin = 15,
        callPricePerMin = 25,
        sessionPrice = 500,
    ),
    Sadhak(
        id = "sadhak_2",
        name = "Meera Devi",
        isVerified = true,
        isOnline = false,
        rating = 4.7f,
        specialties = listOf("Tarot", "Numerology"),
        experienceYears = 8,
        chatPricePerMin = 20,
        callPricePerMin = 30,
        sessionPrice = 650,
    ),
    Sadhak(
        id = "sadhak_3",
        name = "Pandit Raghavendra Joshi",
        isVerified = false,
        isOnline = true,
        rating = null,
        specialties = listOf("Vastu", "Upanishadic Guidance"),
        experienceYears = 5,
        chatPricePerMin = 12,
        callPricePerMin = 18,
        sessionPrice = 400,
    ),
)

@Preview(name = "Sadhaks Content — Light", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun SadhaksScreenLightPreview() {
    SadhaksTheme(darkTheme = false) {
        SadhaksScreen(
            state = SadhaksUiState(
                content = SadhaksContentState.Content(PreviewSadhaks),
                selectedFilter = SadhakFilter.All,
                selectedTab = SadhakTab.Sadhaks,
                offerVisible = true,
            ),
            onEvent = {},
        )
    }
}

@Preview(
    name = "Sadhaks Content — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    widthDp = 360,
    heightDp = 760,
)
@Composable
private fun SadhaksScreenDarkPreview() {
    SadhaksTheme(darkTheme = true) {
        SadhaksScreen(
            state = SadhaksUiState(
                content = SadhaksContentState.Content(PreviewSadhaks),
                selectedFilter = SadhakFilter.All,
                selectedTab = SadhakTab.Sadhaks,
                offerVisible = true,
            ),
            onEvent = {},
        )
    }
}

@Preview(
    name = "Sadhaks Content — Font Scale 2x",
    showBackground = true,
    fontScale = 2.0f,
    widthDp = 360,
    heightDp = 900,
)
@Composable
private fun SadhaksScreenFontScale2xPreview() {
    SadhaksTheme(darkTheme = false) {
        SadhaksScreen(
            state = SadhaksUiState(
                content = SadhaksContentState.Content(PreviewSadhaks),
                selectedFilter = SadhakFilter.OnlineNow,
                selectedTab = SadhakTab.Sadhaks,
                offerVisible = true,
            ),
            onEvent = {},
        )
    }
}
