package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DevRemedyCardSkeleton
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.SageGreenContainerDark
import com.example.ui.theme.SageGreenContainerLight
import com.example.ui.theme.SageGreenDark
import com.example.ui.theme.SageGreenLight
import com.example.ui.theme.online
import com.example.utils.HapticFeedbackHelper
import com.example.utils.localizedString
import com.google.firebase.auth.FirebaseAuth
import java.util.Locale

/**
 * Sadhak Remedy (Remedies Tab) — Live Sadhak-updated remedies from Firestore.
 * Accepts optional hoisted [remedyState] so HomeScreen maintains a single snapshot listener.
 */
@Composable
fun BentoEditorialRemedyScreen(
    isHindi: Boolean = false,
    language: String = if (isHindi) "hi" else "en",
    modifier: Modifier = Modifier,
    userName: String = "",
    walletBalance: Double? = null,
    onWalletClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    remedyState: RemedyFeedState? = null,
    onRetry: (() -> Unit)? = null,
    onConsultSadhakClick: (() -> Unit)? = null,
    onFollowUpClick: ((SadhakRemedyItem) -> Unit)? = null,
    onShowMessage: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isHi = language.lowercase() in listOf("hi", "hindi") || isHindi
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineColor = colorScheme.online

    var localRetryKey by remember { mutableIntStateOf(0) }
    var checkInRevision by remember { mutableIntStateOf(0) }
    var currentUid by remember {
        mutableStateOf(
            runCatching { FirebaseAuth.getInstance().currentUser?.takeIf { !it.isAnonymous }?.uid }.getOrNull()
        )
    }
    DisposableEffect(Unit) {
        val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUid = firebaseAuth.currentUser?.takeIf { !it.isAnonymous }?.uid
        }
        auth?.addAuthStateListener(listener)
        onDispose {
            auth?.removeAuthStateListener(listener)
        }
    }
    val checkInUserKey = currentUid ?: "guest"
    val effectiveState = remedyState ?: rememberLiveSadhakRemedies(
        context = context,
        userId = currentUid,
        retryKey = localRetryKey
    )
    val handleRetry: () -> Unit = onRetry ?: { localRetryKey++ }

    var selectedFilter by rememberSaveable { mutableStateOf("all") }

    val activeRemedies = remember(effectiveState.items) {
        effectiveState.items.filter { it.status.trim().equals("Active", ignoreCase = true) }
    }
    val activeCount = activeRemedies.size
    val completedCount = remember(effectiveState.items) {
        countCompletedRemedies(effectiveState.items)
    }
    val doneTodayCount = remember(activeRemedies, checkInUserKey, checkInRevision) {
        activeRemedies.count { RemedyCheckInStore.isDoneToday(context, checkInUserKey, it.id) }
    }
    val filteredRemedies = remember(effectiveState.items, selectedFilter) {
        filterRemedies(effectiveState.items, selectedFilter)
    }

    val disclaimerText = context.localizedString(R.string.remedy_disclaimer, isHi)
    val dateLocale = remember(isHi) {
        if (isHi) Locale.forLanguageTag("hi-IN") else Locale.getDefault()
    }
    val isGuest = currentUid.isNullOrBlank()
    val cardSurface = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        EditorialHomeHeader(
            userName = userName,
            balanceAmount = walletBalance,
            isHindi = isHi,
            onWalletClick = onWalletClick,
            onProfileClick = onProfileClick
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(top = 4.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "remedy_summary_strip") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = context.localizedString(R.string.remedy_live_subtitle, isHi),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) SageGreenContainerDark else SageGreenContainerLight,
                            border = BorderStroke(1.dp, onlineColor.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("remedy_active_count_pill")
                        ) {
                            Text(
                                text = context.localizedString(R.string.remedy_active_count_badge, isHi, activeCount),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) SageGreenDark else SageGreenLight,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (activeCount > 0) {
                        val allDoneToday = doneTodayCount >= activeCount
                        val progress = (doneTodayCount.toFloat() / activeCount.toFloat()).coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardSurface,
                            border = BorderStroke(1.dp, colorScheme.outline),
                            shadowElevation = if (isDark) 0.dp else 1.5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("remedy_today_progress_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (allDoneToday) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = if (isDark) SageGreenDark else SageGreenLight,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = if (allDoneToday) {
                                                context.localizedString(R.string.remedy_today_all_done, isHi)
                                            } else {
                                                context.localizedString(
                                                    R.string.remedy_today_progress_label,
                                                    isHi,
                                                    doneTodayCount,
                                                    activeCount
                                                )
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (allDoneToday) {
                                                if (isDark) SageGreenDark else SageGreenLight
                                            } else {
                                                colorScheme.onSurface
                                            }
                                        )
                                    }
                                    Text(
                                        text = "${(progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (allDoneToday) {
                                            if (isDark) SageGreenDark else SageGreenLight
                                        } else {
                                            colorScheme.primary
                                        }
                                    )
                                }
                                val progressLabel = if (allDoneToday) {
                                    context.localizedString(R.string.remedy_today_all_done, isHi)
                                } else {
                                    context.localizedString(
                                        R.string.remedy_today_progress_label,
                                        isHi,
                                        doneTodayCount,
                                        activeCount
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = if (allDoneToday) {
                                        if (isDark) SageGreenDark else SageGreenLight
                                    } else {
                                        colorScheme.primary
                                    },
                                    trackColor = colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .semantics {
                                            contentDescription = "$progressLabel, ${(progress * 100).toInt()}%"
                                        }
                                )
                            }
                        }
                    }
                }
            }

            item(key = "remedy_filters") {
                val totalCount = effectiveState.items.size
                val filters = listOf(
                    Triple("all", context.localizedString(R.string.remedy_cat_all, isHi), totalCount),
                    Triple("active", context.localizedString(R.string.remedy_filter_active, isHi), activeCount),
                    Triple("completed", context.localizedString(R.string.remedy_filter_completed, isHi), completedCount)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    items(filters, key = { it.first }) { (key, label, count) ->
                        val isSelected = selectedFilter == key
                        val displayLabel = if (totalCount > 0) "$label ($count)" else label
                        Surface(
                            onClick = {
                                HapticFeedbackHelper.playLightTap(haptic)
                                selectedFilter = key
                            },
                            shape = CircleShape,
                            color = if (isSelected) colorScheme.primary else cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) colorScheme.primary else colorScheme.outline
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .semantics {
                                    selected = isSelected
                                    role = Role.Tab
                                }
                                .testTag("remedy_filter_$key")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = displayLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            when {
                effectiveState.isLoading && effectiveState.items.isEmpty() -> {
                    val loadingDesc = context.localizedString(R.string.remedy_loading_text, isHi)
                    items(3, key = { "remedy_skeleton_$it" }) { idx ->
                        DevRemedyCardSkeleton(
                            modifier = Modifier
                                .then(
                                    if (idx == 0) {
                                        Modifier.semantics { contentDescription = loadingDesc }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag(
                                    if (idx == 0) "remedy_loading_state" else "remedy_loading_skeleton_$idx"
                                )
                        )
                    }
                }

                effectiveState.loadError && effectiveState.items.isEmpty() -> {
                    item(key = "remedy_error_state") {
                        RemedyStateCard(
                            testTag = "remedy_error_state",
                            borderColor = colorScheme.error.copy(alpha = 0.4f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = colorScheme.error,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = context.localizedString(R.string.remedy_error_title, isHi),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = context.localizedString(R.string.remedy_error_subtitle, isHi),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    HapticFeedbackHelper.playLightTap(haptic)
                                    handleRetry()
                                },
                                shape = RoundedCornerShape(15.dp),
                                border = BorderStroke(1.dp, colorScheme.primary),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("remedy_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = context.localizedString(R.string.remedy_retry_cta, isHi),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colorScheme.primary
                                )
                            }
                        }
                    }
                }

                effectiveState.items.isEmpty() -> {
                    item(key = "remedy_empty_state") {
                        RemedyStateCard(testTag = "remedy_empty_state") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primaryContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Spa,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = context.localizedString(R.string.remedy_empty_sadhak_title, isHi),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = context.localizedString(
                                    if (isGuest) R.string.remedy_guest_subtitle else R.string.remedy_empty_sadhak_subtitle,
                                    isHi
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (onConsultSadhakClick != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        HapticFeedbackHelper.playLightTap(haptic)
                                        onConsultSadhakClick()
                                    },
                                    shape = RoundedCornerShape(15.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colorScheme.primary,
                                        contentColor = colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("remedy_consult_sadhak_cta")
                                ) {
                                    Text(
                                        text = context.localizedString(R.string.remedy_consult_sadhak_cta, isHi),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                filteredRemedies.isEmpty() -> {
                    item(key = "remedy_empty_filtered_state") {
                        RemedyStateCard(testTag = "remedy_empty_filtered_state", verticalPadding = 24) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.surfaceVariant)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FilterListOff,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = context.localizedString(R.string.remedy_empty_filtered_title, isHi),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = context.localizedString(R.string.remedy_empty_filtered_subtitle, isHi),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    HapticFeedbackHelper.playLightTap(haptic)
                                    selectedFilter = "all"
                                },
                                shape = RoundedCornerShape(15.dp),
                                border = BorderStroke(1.dp, colorScheme.outline),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("remedy_show_all_button")
                            ) {
                                Text(
                                    text = context.localizedString(R.string.remedy_show_all_cta, isHi),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colorScheme.primary
                                )
                            }
                        }
                    }
                }

                else -> {
                    items(filteredRemedies, key = { it.id }) { remedy ->
                        val isDoneToday = remember(remedy.id, checkInUserKey, checkInRevision) {
                            RemedyCheckInStore.isDoneToday(context, checkInUserKey, remedy.id)
                        }
                        val streakDays = remember(remedy.id, checkInUserKey, checkInRevision) {
                            RemedyCheckInStore.currentStreak(context, checkInUserKey, remedy.id)
                        }
                        val followUpHandler = onFollowUpClick?.let { callback -> { callback(remedy) } }
                            ?: onConsultSadhakClick
                        SadhakRemedyCard(
                            remedy = remedy,
                            isHi = isHi,
                            isDark = isDark,
                            dateLocale = dateLocale,
                            isDoneToday = isDoneToday,
                            streakDays = streakDays,
                            onToggleCheckIn = {
                                RemedyCheckInStore.toggleToday(context, checkInUserKey, remedy.id)
                                checkInRevision++
                            },
                            onCopyClick = { copySadhakRemedy(context, remedy, isHi, onShowMessage) },
                            onShareClick = { shareSadhakRemedy(context, remedy, isHi) },
                            onFollowUpClick = followUpHandler
                        )
                    }
                }
            }

            item(key = "remedy_disclaimer_footer") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardSurface,
                    border = BorderStroke(1.dp, colorScheme.outline),
                    shadowElevation = if (isDark) 0.dp else 1.5.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("remedy_disclaimer_footer")
                ) {
                    Text(
                        text = disclaimerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
