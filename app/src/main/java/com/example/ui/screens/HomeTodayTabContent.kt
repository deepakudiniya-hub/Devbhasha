package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.models.SadhakItem
import com.example.utils.AnalyticsHelper
import com.example.utils.HapticFeedbackHelper
import com.example.utils.RemoteConfigManager
import com.example.utils.SaralUpayCatalog
import com.example.utils.TopicFaqContent
import com.example.utils.UserSession
import com.example.utils.localizedString

@Composable
internal fun HomeTodayTabContent(
    userSession: UserSession,
    haptic: HapticFeedback,
    userDisplayName: String,
    walletBalance: Double?,
    isHindi: Boolean,
    isFirstRechargeEligible: Boolean,
    activeAnnouncementOverride: String?,
    lastSeenAnnouncement: String,
    searchQuery: String,
    homeInlineTopicId: String?,
    saadhakList: List<SadhakItem>,
    dreamCount: Int,
    completedRemedyIds: Set<String>,
    onSearchQueryChange: (String) -> Unit,
    onLastSeenAnnouncementChange: (String) -> Unit,
    onHomeInlineTopicChange: (String?) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onNavigateView: (String) -> Unit,
    onOpenCard: (cardId: String, targetView: String) -> Unit,
    onOpenDreamComposer: () -> Unit,
    onStartConsultation: (SadhakItem, String) -> Unit
) {
    val context = LocalContext.current
    val remoteConfig by RemoteConfigManager.configState.collectAsStateWithLifecycle()
    val activeAnnouncement = activeAnnouncementOverride?.takeIf { it.isNotBlank() }
        ?: remoteConfig.announcementBannerText.takeIf { it.isNotBlank() }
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
    val matchedMantras = remember(trimmedQuery, context) {
        if (trimmedQuery.isBlank()) emptyList()
        else DEFAULT_VEDIC_MANTRAS.filter { mantra ->
            context.localizedString(mantra.titleRes, isHindi = true).contains(trimmedQuery, ignoreCase = true) ||
                context.localizedString(mantra.titleRes, isHindi = false).contains(trimmedQuery, ignoreCase = true) ||
                context.localizedString(mantra.deityRes, isHindi = true).contains(trimmedQuery, ignoreCase = true) ||
                context.localizedString(mantra.deityRes, isHindi = false).contains(trimmedQuery, ignoreCase = true)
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
    val hasUnreadNotice = !activeAnnouncement.isNullOrBlank() &&
        activeAnnouncement != lastSeenAnnouncement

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
            onNotificationClick = {
                HapticFeedbackHelper.playClick(haptic)
                if (!activeAnnouncement.isNullOrBlank()) {
                    userSession.setLastSeenAnnouncement(activeAnnouncement)
                    onLastSeenAnnouncementChange(activeAnnouncement)
                }
                onOpenNotifications()
            },
            onProfileClick = {
                HapticFeedbackHelper.playClick(haptic)
                onOpenProfile()
            },
            hasUnreadNotifications = hasUnreadNotice
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("home_lazy_column"),
            contentPadding = PaddingValues(top = 4.dp, bottom = 128.dp)
        ) {
            item(key = "home_search_pill") {
                EditorialSearchPill(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    isHindi = isHindi
                )
            }

            if (trimmedQuery.isNotBlank()) {
                item(key = "home_search_results") {
                    HomeInlineSearchResultsCard(
                        trimmedQuery = trimmedQuery,
                        isHindi = isHindi,
                        matchedTopics = matchedTopics,
                        matchedCards = matchedCards,
                        matchedMantras = matchedMantras,
                        matchedSadhaks = matchedSadhaks,
                        onClearSearch = { onSearchQueryChange("") },
                        onTopicClick = { topic ->
                            userSession.addRecentSearch(trimmedQuery)
                            onSearchQueryChange("")
                            val targetView = if (topic.id in TopicFaqContent.topicIds) "topic_faq" else "firestore_card"
                            onOpenCard(topic.id, targetView)
                        },
                        onCardClick = { cardId ->
                            userSession.addRecentSearch(trimmedQuery)
                            onSearchQueryChange("")
                            onOpenCard(cardId, "firestore_card")
                        },
                        onMantraClick = {
                            userSession.addRecentSearch(trimmedQuery)
                            onSearchQueryChange("")
                            onNavigateView("remedy")
                        },
                        onSadhakClick = { sadhak ->
                            userSession.addRecentSearch(trimmedQuery)
                            onSearchQueryChange("")
                            onStartConsultation(sadhak, "chat")
                        }
                    )
                }
            }

            item(key = "home_life_topics") {
                Spacer(modifier = Modifier.height(18.dp))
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
                    Spacer(modifier = Modifier.height(20.dp))
                    FeaturedOfferAndAdSlot(
                        isHindi = isHindi,
                        onClaimClick = onOpenWallet,
                        adState = NativeAdSlotState.Collapsed
                    )
                }
            }

            if (!activeAnnouncement.isNullOrBlank()) {
                item(key = "home_announcement_strip") {
                    Spacer(modifier = Modifier.height(14.dp))
                    AnnouncementStrip(activeAnnouncement)
                }
            }

            item(key = "home_verified_sadhaks") {
                Spacer(modifier = Modifier.height(22.dp))
                EditorialOnlineSadhaksSection(
                    sadhaks = saadhakList,
                    isHindi = isHindi,
                    onChatClick = { sadhak -> onStartConsultation(sadhak, "chat") },
                    onCallClick = { sadhak -> onStartConsultation(sadhak, "call") },
                    onSeeAllClick = {
                        HapticFeedbackHelper.playClick(haptic)
                        onNavigateView("sadhak")
                    }
                )
            }

            item(key = "home_bento_pillars") {
                Spacer(modifier = Modifier.height(22.dp))
                EditorialBentoPillars(
                    dreamCount = dreamCount,
                    remedyDoneCount = SaralUpayCatalog.items.count { it.id in completedRemedyIds },
                    remedyTotalCount = SaralUpayCatalog.items.size,
                    isHindi = isHindi,
                    onDreamsClick = {
                        HapticFeedbackHelper.playClick(haptic)
                        onNavigateView("dreams")
                    },
                    onRemediesClick = {
                        HapticFeedbackHelper.playClick(haptic)
                        onNavigateView("remedy")
                    }
                )
            }

            item(key = "home_daily_guidance") {
                Spacer(modifier = Modifier.height(22.dp))
                DailyGuidanceHeroCard(
                    isHindi = isHindi,
                    onShareDreamClick = {
                        HapticFeedbackHelper.playClick(haptic)
                        onOpenDreamComposer()
                    },
                    onTodaysUpayClick = {
                        HapticFeedbackHelper.playClick(haptic)
                        onNavigateView("remedy")
                    }
                )
            }
        }
    }
}
