package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.Constants
import com.example.utils.CrashlyticsUtils
import com.example.utils.UserManager
import com.example.utils.UserSession
import com.example.utils.localizedString
import com.google.firebase.analytics.FirebaseAnalytics

@Composable
fun ConsentScreen(
    userId: String,
    userSession: UserSession,
    onConsentAccepted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effectiveUserId = userId.ifBlank { userSession.getUserId() }
    var isHindi by rememberSaveable { mutableStateOf(userSession.isHindi()) }
    var isAccountConsentChecked by rememberSaveable { mutableStateOf(false) }
    var isAnalyticsOptIn by rememberSaveable { mutableStateOf(false) }
    var isNotificationsOptIn by rememberSaveable { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val canvasBg = colorScheme.background
    val cardBg = colorScheme.surfaceContainerLowest
    val cardBorder = colorScheme.outlineVariant
    val bannerBg = if (isDark) colorScheme.primaryContainer.copy(alpha = 0.28f) else colorScheme.primaryContainer
    val titleInk = colorScheme.onSurface
    val mutedInk = colorScheme.onSurfaceVariant
    val primarySaffron = colorScheme.primary

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("consent_screen"),
        color = canvasBg
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Header Bar with Language Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = primarySaffron.copy(alpha = 0.12f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PrivacyTip,
                                    contentDescription = null,
                                    tint = primarySaffron,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = context.localizedString(R.string.consent_title, isHindi),
                            style = MaterialTheme.typography.titleLarge,
                            color = titleInk
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = isHindi,
                                onClick = { isHindi = true },
                                shape = CircleShape,
                                label = {
                                    Text(
                                        text = "हिंदी",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primarySaffron,
                                    selectedLabelColor = colorScheme.onPrimary,
                                    containerColor = Color.Transparent,
                                    labelColor = mutedInk
                                ),
                                border = null,
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            FilterChip(
                                selected = !isHindi,
                                onClick = { isHindi = false },
                                shape = CircleShape,
                                label = {
                                    Text(
                                        text = "English",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primarySaffron,
                                    selectedLabelColor = colorScheme.onPrimary,
                                    containerColor = Color.Transparent,
                                    labelColor = mutedInk
                                ),
                                border = null,
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            )
                        }
                    }
                }

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Short merged DPDP + Disclaimer summary
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = bannerBg),
                        border = BorderStroke(1.dp, primarySaffron.copy(alpha = if (isDark) 0.35f else 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = context.localizedString(R.string.consent_dpdp_summary_title, isHindi),
                                style = MaterialTheme.typography.titleMedium,
                                color = primarySaffron
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = context.localizedString(R.string.consent_dpdp_summary_body, isHindi),
                                style = MaterialTheme.typography.bodyMedium,
                                color = mutedInk
                            )
                        }
                    }

                    // Withdrawal & Grievance note
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Gavel,
                                    contentDescription = null,
                                    tint = primarySaffron,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = context.localizedString(R.string.consent_withdrawal_title, isHindi),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = titleInk
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = context.localizedString(
                                    R.string.consent_withdrawal_body,
                                    isHindi,
                                    Constants.GRIEVANCE_EMAIL
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedInk
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = context.localizedString(R.string.consent_read_policy, isHindi),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = TextDecoration.Underline
                                ),
                                color = primarySaffron,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showPrivacyPolicyDialog = true }
                                    .padding(vertical = 4.dp)
                                    .testTag("consent_privacy_policy_link")
                            )
                        }
                    }

                    // Checkboxes section
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = context.localizedString(R.string.consent_prefs_title, isHindi),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = titleInk
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // (a) Required: account & consultation service
                            ConsentCheckboxRow(
                                checked = isAccountConsentChecked,
                                onCheckedChange = { isAccountConsentChecked = it },
                                title = context.localizedString(R.string.consent_req_title, isHindi),
                                subtitle = context.localizedString(R.string.consent_req_sub, isHindi),
                                titleColor = titleInk,
                                subtitleColor = mutedInk,
                                primaryColor = primarySaffron,
                                onPrimaryColor = colorScheme.onPrimary,
                                testTag = "consent_checkbox_required"
                            )

                            HorizontalDivider(color = cardBorder)

                            // (b) Optional: analytics / crash reports
                            ConsentCheckboxRow(
                                checked = isAnalyticsOptIn,
                                onCheckedChange = { isAnalyticsOptIn = it },
                                title = context.localizedString(R.string.consent_analytics_title, isHindi),
                                subtitle = context.localizedString(R.string.consent_analytics_sub, isHindi),
                                titleColor = titleInk,
                                subtitleColor = mutedInk,
                                primaryColor = primarySaffron,
                                onPrimaryColor = colorScheme.onPrimary,
                                testTag = "consent_checkbox_analytics"
                            )

                            HorizontalDivider(color = cardBorder)

                            // (c) Optional: notifications / offers
                            ConsentCheckboxRow(
                                checked = isNotificationsOptIn,
                                onCheckedChange = { isNotificationsOptIn = it },
                                title = context.localizedString(R.string.consent_notif_title, isHindi),
                                subtitle = context.localizedString(R.string.consent_notif_sub, isHindi),
                                titleColor = titleInk,
                                subtitleColor = mutedInk,
                                primaryColor = primarySaffron,
                                onPrimaryColor = colorScheme.onPrimary,
                                testTag = "consent_checkbox_notifications"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                submitError?.let { errText ->
                    Text(
                        text = errText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                }

                Button(
                    onClick = {
                        if (isAccountConsentChecked && !isSubmitting) {
                            isSubmitting = true
                            submitError = null
                            userSession.setAnalyticsConsentEnabled(isAnalyticsOptIn)
                            userSession.setNotificationsConsentEnabled(isNotificationsOptIn)
                            runCatching {
                                FirebaseAnalytics.getInstance(context)
                                    .setAnalyticsCollectionEnabled(isAnalyticsOptIn)
                            }
                            runCatching {
                                CrashlyticsUtils.setCrashlyticsCollectionEnabled(isAnalyticsOptIn && !BuildConfig.DEBUG)
                            }
                            runCatching {
                                com.example.utils.PerformanceMonitor.setPerformanceCollectionEnabled(isAnalyticsOptIn)
                            }
                            UserManager.recordConsent(effectiveUserId, Constants.CONSENT_VERSION) { ok ->
                                isSubmitting = false
                                if (ok) {
                                    userSession.setGivenConsent(effectiveUserId, true)
                                    userSession.setAcceptedDisclaimer(
                                        effectiveUserId,
                                        Constants.DISCLAIMER_VERSION,
                                        true
                                    )
                                    onConsentAccepted()
                                } else {
                                    submitError = context.localizedString(R.string.consent_save_error, isHindi)
                                }
                            }
                        }
                    },
                    enabled = isAccountConsentChecked && !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("consent_continue_button"),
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
                            modifier = Modifier.size(22.dp),
                            color = colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = context.localizedString(R.string.consent_continue, isHindi),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }

    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = cardBg,
            title = {
                Text(
                    text = context.localizedString(R.string.consent_policy_dialog_title, isHindi),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = titleInk
                )
            },
            text = {
                Text(
                    text = context.localizedString(
                        R.string.consent_policy_dialog_body,
                        isHindi,
                        Constants.GRIEVANCE_EMAIL
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedInk
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showPrivacyPolicyDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = context.localizedString(R.string.consent_got_it, isHindi),
                        color = primarySaffron,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }
}

@Composable
private fun ConsentCheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String,
    titleColor: Color,
    subtitleColor: Color,
    primaryColor: Color,
    onPrimaryColor: Color,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange
            )
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = primaryColor,
                checkmarkColor = onPrimaryColor
            ),
            modifier = Modifier.padding(top = 2.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = titleColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor
            )
        }
    }
}
