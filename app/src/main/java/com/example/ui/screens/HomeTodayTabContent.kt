package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.models.SadhakItem
import com.example.utils.AnalyticsHelper
import com.example.utils.HapticFeedbackHelper
import com.example.utils.RemoteConfigManager
import com.example.utils.TopicFaqContent
import com.example.utils.UserSession

@Composable
internal fun HomeTodayTabContent(
    userSession: UserSession,
    haptic: HapticFeedback,
    userDisplayName: String,
    walletBalance: Double?,
    isHindi: Boolean,
    isFirstRechargeEligible: Boolean,
    activeAnnouncementOverride: String?,
    searchQuery: String,
    homeInlineTopicId: String?,
    saadhakList: List<SadhakItem>,
    dreamCount: Int,
    activeRemedyCount: Int,
    totalRemedyCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onHomeInlineTopicChange: (String?) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenProfile: () -> Unit,
    onNavigateView: (String) -> Unit,
    onOpenCard: (cardId: String, targetView: String) -> Unit,
    onOpenDreamComposer: () -> Unit,
    onClaimFirstRecharge: () -> Unit = onOpenWallet,
    onStartConsultation: (SadhakItem, String) -> Unit,
    isSadhaksLoading: Boolean = false,
    sadhaksLoadError: String? = null,
    onRetrySadhaks: () -> Unit = {}
) {
    val context = LocalContext.current
    val remoteConfig by RemoteConfigManager.configState.collectAsStateWithLifecycle()
    val activeAnnouncement = activeAnnouncementOverride?.takeIf { it.isNotBlank() }
        ?: remoteConfig.announcementBannerText.takeIf { it.isNotBlank() }
    var recentSearches by remember { mutableStateOf(userSession.getRecentSearches().reversed()) }
    val trimmedQuery = searchQuery.trim()
    val matchedTopics = remember(trimmedQuery, isHindi) {
        if (trimmedQuery.isBlank()) emptyList()
        else HomeLifeTopics.filter { topic ->
            topic.labelEn.contains(trimmedQuery, ignoreCase = true) ||
                topic.labelHi.contains(trimmedQuery, ignoreCase = true) ||
                topic.id.contains(trimmedQuery, ignoreCase = true)
        }
    }
    val matchedCards = remember(trimmedQuery, context) {
        if (trimmedQuery.isBlank()) emptyList()
        else listOf("family", "career", "marriage", "wealth", "negativity", "pitrdosh", "health")
            .map { cardId -> cardId to getDefaultCardContent(context, cardId) }
            .filter { (cardId, content) ->
                cardId.contains(trimmedQuery, ignoreCase = true) ||
                    content.titleHi.contains(trimmedQuery, ignoreCase = true) ||
                    content.titleEn.contains(trimmedQuery, ignoreCase = true)
            }
    }
    val matchedSadhaks = remember(trimmedQuery, saadhakList) {
        if (trimmedQuery.isBlank()) emptyList()
        else saadhakList.filter { sadhak ->
            sadhak.nameEn.contains(trimmedQuery, ignoreCase = true) ||
                sadhak.nameHi.contains(trimmedQuery, ignoreCase = true) ||
                sadhak.titleEn.contains(trimmedQuery, ignoreCase = true) ||
                sadhak.titleHi.contains(trimmedQuery, ignoreCase = true)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EditorialHomeHeader(
            userName = userDisplayName,
            balanceAmount = walletBalance,
            isHindi = isHindi,
            onWalletClick = onOpenWallet,
            onProfileClick = {
                HapticFeedbackHelper.playClick(haptic)
                onOpenProfile()
            }
        )

        val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("home_lazy_column"),
            contentPadding = PaddingValues(top = 10.dp, bottom = 116.dp + navBarBottomPadding)
        ) {
            item(key = "home_search_pill") {
                EditorialSearchPill(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    isHindi = isHindi
                )
            }

            if (trimmedQuery.isBlank() && recentSearches.isNotEmpty()) {
                item(key = "home_recent_searches") {
                    Spacer(modifier = Modifier.height(8.dp))
                    HomeRecentSearchesRow(
                        recentSearches = recentSearches,
                        isHindi = isHindi,
                        onSelectSearch = { saved ->
                            HapticFeedbackHelper.playLightTap(haptic)
                            onSearchQueryChange(saved)
                        },
                        onClearAll = {
                            HapticFeedbackHelper.playLightTap(haptic)
                            userSession.clearRecentSearches()
                            recentSearches = emptyList()
                        }
                    )
                }
            }

            if (trimmedQuery.isNotBlank()) {
                item(key = "home_search_results") {
                    HomeInlineSearchResultsCard(
                        trimmedQuery = trimmedQuery,
                        isHindi = isHindi,
                        matchedTopics = matchedTopics,
                        matchedCards = matchedCards,
                        matchedSadhaks = matchedSadhaks,
                        onClearSearch = { onSearchQueryChange("") },
                        onTopicClick = { topic ->
                            userSession.addRecentSearch(trimmedQuery)
                            recentSearches = userSession.getRecentSearches().reversed()
                            onSearchQueryChange("")
                            val targetView = if (topic.id in TopicFaqContent.topicIds) "topic_faq" else "firestore_card"
                            onOpenCard(topic.id, targetView)
                        },
                        onCardClick = { cardId ->
                            userSession.addRecentSearch(trimmedQuery)
                            recentSearches = userSession.getRecentSearches().reversed()
                            onSearchQueryChange("")
                            onOpenCard(cardId, "firestore_card")
                        },
                        onSadhakClick = { sadhak ->
                            userSession.addRecentSearch(trimmedQuery)
                            recentSearches = userSession.getRecentSearches().reversed()
                            onSearchQueryChange("")
                            onStartConsultation(sadhak, "chat")
                        },
                        onBrowseSadhaks = {
                            HapticFeedbackHelper.playLightTap(haptic)
                            onSearchQueryChange("")
                            onNavigateView("sadhak")
                        }
                    )
                }
            }

            item(key = "home_life_topics") {
                Spacer(modifier = Modifier.height(10.dp))
                EditorialLifeTopicsSection(
                    topics = HomeLifeTopics,
                    selectedTopicId = homeInlineTopicId,
                    isHindi = isHindi,
                    onSelectTopic = { topicId ->
                        HapticFeedbackHelper.playClick(haptic)
                        onHomeInlineTopicChange(topicId)
                    },
                    onOpenFullTopic = { topicId ->
                        HapticFeedbackHelper.playClick(haptic)
                        AnalyticsHelper.logScriptureExploration(
                            featureName = "scripture_topic_selected",
                            topicOrId = topicId
                        )
                        val targetView = if (topicId in TopicFaqContent.topicIds) "topic_faq" else "firestore_card"
                        onOpenCard(topicId, targetView)
                    }
                )
            }

            if (isFirstRechargeEligible || !userSession.isAuthenticatedUser()) {
                item(key = "home_featured_offer") {
                    Spacer(modifier = Modifier.height(10.dp))
                    HomeFirstRechargeImageBanner(
                        onClaimClick = onClaimFirstRecharge,
                        modifier = Modifier.testTag("home_featured_offer_banner")
                    )
                }
            }

            if (!activeAnnouncement.isNullOrBlank()) {
                item(key = "home_announcement_strip") {
                    Spacer(modifier = Modifier.height(10.dp))
                    AnnouncementStrip(activeAnnouncement)
                }
            }

            item(key = "home_verified_sadhaks") {
                Spacer(modifier = Modifier.height(12.dp))
                EditorialOnlineSadhaksSection(
                    sadhaks = saadhakList,
                    isHindi = isHindi,
                    isLoading = isSadhaksLoading,
                    loadError = sadhaksLoadError,
                    onRetryClick = onRetrySadhaks,
                    onChatClick = { sadhak -> onStartConsultation(sadhak, "chat") },
                    onCallClick = { sadhak -> onStartConsultation(sadhak, "call") },
                    onSeeAllClick = {
                        HapticFeedbackHelper.playClick(haptic)
                        onNavigateView("sadhak")
                    }
                )
            }

            item(key = "home_bento_pillars") {
                Spacer(modifier = Modifier.height(12.dp))
                EditorialBentoPillars(
                    dreamCount = dreamCount,
                    remedyActiveCount = activeRemedyCount,
                    remedyTotalCount = totalRemedyCount,
                    isHindi = isHindi,
                    onDreamsClick = {
                        HapticFeedbackHelper.playClick(haptic)
                        onNavigateView("dreams")
                    },
                    onShareDreamClick = {
                        HapticFeedbackHelper.playClick(haptic)
                        onOpenDreamComposer()
                    },
                    onRemediesClick = {
                        HapticFeedbackHelper.playClick(haptic)
                        onNavigateView("remedy")
                    }
                )
            }

            item(key = "home_trust_privacy_strip") {
                Spacer(modifier = Modifier.height(10.dp))
                TrustPrivacyStrip(isHindi = isHindi)
            }

        }
    }
}

@Composable
private fun HomeFirstRechargeImageBanner(
    onClaimClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentDesc = "${stringResource(R.string.sadhak_offer_badge)}. " +
        "${stringResource(R.string.sadhak_offer_title)}. " +
        stringResource(R.string.sadhak_offer_subtitle)
    val shape = RoundedCornerShape(18.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .then(modifier)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClaimClick),
        shape = shape,
        color = Color(0xFFFDF7EE),
        border = BorderStroke(1.dp, Color(0xFFEBD6BC)),
        shadowElevation = 2.dp
    ) {
        Image(
            painter = painterResource(R.drawable.banner_first_recharge_offer),
            contentDescription = contentDesc,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
