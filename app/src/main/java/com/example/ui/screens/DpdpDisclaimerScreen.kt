package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.Constants
import com.example.utils.UserManager
import com.example.utils.UserSession
import com.example.utils.localizedString

/**
 * Unified DPDP (Data Protection & Privacy) Policy and Disclaimer Screen.
 * Combines Indian Digital Personal Data Protection Act 2023 compliance details,
 * user privacy rights, data storage details, and spiritual platform disclaimers
 * into a modern tabbed/scrollable UI with bilingual support.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DpdpDisclaimerScreen(
    userId: String,
    userSession: UserSession,
    onDisclaimerAccepted: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = onBackClick != null) {
        onBackClick?.invoke()
    }

    val context = LocalContext.current
    val effectiveUserId = userId.ifBlank { userSession.getUserId() }
    var isHindi by rememberSaveable { mutableStateOf(userSession.isHindi()) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: All, 1: DPDP Privacy, 2: Disclaimer, 3: Grievance
    var isAcknowledgedChecked by rememberSaveable { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val canvasBg = colorScheme.background
    val cardBg = colorScheme.surfaceContainerLowest
    val cardBorder = colorScheme.outlineVariant
    val insetBg = colorScheme.surfaceContainerLow
    val titleInk = colorScheme.onSurface
    val mutedInk = colorScheme.onSurfaceVariant
    val primarySaffron = colorScheme.primary
    val bannerContainer = if (isDark) colorScheme.primaryContainer.copy(alpha = 0.28f) else colorScheme.primaryContainer

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("dpdp_disclaimer_screen"),
        color = canvasBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Header Bar
            Surface(
                color = cardBg,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (onBackClick != null) {
                                    IconButton(
                                        onClick = onBackClick,
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("dpdp_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = context.localizedString(R.string.dpdp_back_cd, isHindi),
                                            tint = titleInk
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = primarySaffron.copy(alpha = 0.12f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Security,
                                                contentDescription = null,
                                                tint = primarySaffron,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                }

                                Column {
                                    Text(
                                        text = context.localizedString(R.string.dpdp_title, isHindi),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = titleInk
                                    )
                                    Text(
                                        text = context.localizedString(R.string.dpdp_subtitle, isHindi),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mutedInk
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Language Switcher Pill
                            Surface(
                                shape = CircleShape,
                                color = insetBg,
                                border = BorderStroke(1.dp, cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isHindi) primarySaffron else Color.Transparent,
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .clip(CircleShape)
                                            .clickable { isHindi = true }
                                            .testTag("dpdp_lang_hi")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "हिंदी",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isHindi) colorScheme.onPrimary else mutedInk
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (!isHindi) primarySaffron else Color.Transparent,
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .clip(CircleShape)
                                            .clickable { isHindi = false }
                                            .testTag("dpdp_lang_en")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "EN",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (!isHindi) colorScheme.onPrimary else mutedInk
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val tabs = listOf(
                            context.localizedString(R.string.dpdp_tab_all, isHindi),
                            context.localizedString(R.string.dpdp_tab_rights, isHindi),
                            context.localizedString(R.string.dpdp_tab_disclaimer, isHindi),
                            context.localizedString(R.string.dpdp_tab_grievance, isHindi)
                        )
                        ScrollableTabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = Color.Transparent,
                            contentColor = primarySaffron,
                            edgePadding = 0.dp,
                            divider = {},
                            indicator = { tabPositions ->
                                if (selectedTab < tabPositions.size) {
                                    TabRowDefaults.SecondaryIndicator(
                                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                        color = primarySaffron,
                                        height = 2.5.dp
                                    )
                                }
                            }
                        ) {
                            tabs.forEachIndexed { index, title ->
                                val isSelected = selectedTab == index
                                Tab(
                                    selected = isSelected,
                                    onClick = { selectedTab = index },
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("dpdp_tab_$index"),
                                    text = {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) primarySaffron else mutedInk,
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = cardBorder)
                }
            }

            // Scrollable Body Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    // Intro Banner Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = bannerContainer),
                        border = BorderStroke(1.dp, primarySaffron.copy(alpha = if (isDark) 0.35f else 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = primarySaffron.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.PrivacyTip,
                                        contentDescription = null,
                                        tint = primarySaffron,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = context.localizedString(R.string.dpdp_banner_title, isHindi),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = primarySaffron
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = context.localizedString(R.string.dpdp_banner_body, isHindi),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mutedInk
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // SECTION 1: DPDP Act 2023 & User Data Rights
                    if (selectedTab == 0 || selectedTab == 1) {
                        DpdpPrivacyRightsSection(
                            isHindi = isHindi,
                            accentColor = primarySaffron,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleInk = titleInk,
                            mutedInk = mutedInk,
                            isDark = isDark
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // SECTION 2: Spiritual & Platform Service Disclaimer
                    if (selectedTab == 0 || selectedTab == 2) {
                        SpiritualDisclaimerSection(
                            isHindi = isHindi,
                            accentColor = primarySaffron,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleInk = titleInk,
                            mutedInk = mutedInk,
                            isDark = isDark
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // SECTION 3: Grievance Officer & Contact
                    if (selectedTab == 0 || selectedTab == 3) {
                        GrievanceOfficerSection(
                            isHindi = isHindi,
                            context = context,
                            userId = effectiveUserId,
                            accentColor = primarySaffron,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            insetBg = insetBg,
                            mutedInk = mutedInk,
                            isDark = isDark
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }

            // Bottom Action Bar
            Surface(
                color = cardBg,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = cardBorder)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        if (onDisclaimerAccepted != null) {
                            // Checkbox agreement requirement for onboarding / mandatory consent
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = insetBg,
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { isAcknowledgedChecked = !isAcknowledgedChecked }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Checkbox(
                                        checked = isAcknowledgedChecked,
                                        onCheckedChange = { isAcknowledgedChecked = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = primarySaffron,
                                            checkmarkColor = colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("dpdp_age_checkbox")
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = context.localizedString(R.string.dpdp_age_checkbox, isHindi),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = titleInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    if (isAcknowledgedChecked && !isSubmitting) {
                                        isSubmitting = true
                                        UserManager.recordDisclaimerAcceptance(effectiveUserId, Constants.DISCLAIMER_VERSION) { ok ->
                                            isSubmitting = false
                                            if (ok) {
                                                userSession.setAcceptedDisclaimer(effectiveUserId, Constants.DISCLAIMER_VERSION, true)
                                                onDisclaimerAccepted()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    context.localizedString(R.string.dpdp_acceptance_save_failed, isHindi),
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                enabled = isAcknowledgedChecked && !isSubmitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sizeIn(minWidth = 48.dp, minHeight = 52.dp)
                                    .testTag("dpdp_agree_button"),
                                shape = RoundedCornerShape(15.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primarySaffron,
                                    contentColor = colorScheme.onPrimary,
                                    disabledContainerColor = primarySaffron.copy(alpha = 0.35f),
                                    disabledContentColor = colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = context.localizedString(R.string.dpdp_agree_cta, isHindi),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        } else if (onBackClick != null) {
                            Button(
                                onClick = onBackClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sizeIn(minWidth = 48.dp, minHeight = 52.dp)
                                    .testTag("dpdp_close_button"),
                                shape = RoundedCornerShape(15.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primarySaffron,
                                    contentColor = colorScheme.onPrimary
                                )
                            ) {
                                Text(
                                    text = context.localizedString(R.string.dpdp_close_cta, isHindi),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colorScheme.onPrimary
                                )
                            }
                        } else {
                            // Standard display notice
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = primarySaffron,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = context.localizedString(R.string.dpdp_compliant_badge, isHindi),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = primarySaffron
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
