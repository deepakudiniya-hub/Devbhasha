package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DevLogoIcon

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsPreferencesCard(
    isDarkTheme: Boolean,
    currentLanguage: String,
    dailyNotificationsEnabled: Boolean,
    dreamReminderEnabled: Boolean,
    dreamReminderTimeFormatted: String,
    onThemeToggle: (Boolean) -> Unit,
    onLanguageSelect: (String, Int) -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onDreamReminderToggle: (Boolean) -> Unit,
    onDreamReminderTimeClick: () -> Unit,
    onOpenSupportDialog: () -> Unit,
    onOpenTermsDialog: () -> Unit,
    onOpenHelpFaq: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_support_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DevLogoIcon(size = 36.dp, elevation = 2.dp, showGlow = false)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.settings_support_section_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_support_section_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(4.dp))

            // Theme toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Filled.DarkMode else Icons.Outlined.LightMode,
                        contentDescription = stringResource(R.string.cd_theme_mode),
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_theme_mode_title),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                if (isDarkTheme) R.string.settings_theme_dark_active
                                else R.string.settings_theme_light_active
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = isDarkTheme,
                    onCheckedChange = onThemeToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colorScheme.onPrimary,
                        checkedTrackColor = colorScheme.primary
                    )
                )
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Language picker (English, हिन्दी, Hinglish)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = stringResource(R.string.settings_language_title),
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 32.dp)
                ) {
                    listOf(
                        Triple(com.example.utils.AppLocaleManager.LANG_EN, R.string.language_name_en, "English"),
                        Triple(com.example.utils.AppLocaleManager.LANG_HI, R.string.language_name_hi, "हिन्दी"),
                        Triple(com.example.utils.AppLocaleManager.LANG_HINGLISH, R.string.language_name_hinglish, "Hinglish")
                    ).forEach { (code, labelRes, nativeLabel) ->
                        val selected = com.example.utils.AppLocaleManager.normalize(currentLanguage) == code
                        FilterChip(
                            selected = selected,
                            onClick = { onLanguageSelect(code, labelRes) },
                            label = {
                                Text(
                                    text = nativeLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_language_chip_$code")
                        )
                    }
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Daily Notifications toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = stringResource(R.string.cd_notifications),
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_notifications_title),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_notifications_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = dailyNotificationsEnabled,
                    onCheckedChange = onNotificationsToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colorScheme.onPrimary,
                        checkedTrackColor = colorScheme.primary
                    )
                )
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Morning Dream Reminder (opt-in, default 7:00 AM, OFF by default)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bedtime,
                            contentDescription = stringResource(R.string.dream_reminder_title),
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.dream_reminder_title),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.dream_reminder_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = dreamReminderEnabled,
                        onCheckedChange = onDreamReminderToggle,
                        modifier = Modifier.testTag("settings_dream_reminder_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colorScheme.onPrimary,
                            checkedTrackColor = colorScheme.primary
                        )
                    )
                }

                Surface(
                    onClick = onDreamReminderTimeClick,
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    modifier = Modifier
                        .padding(start = 32.dp, top = 4.dp, bottom = 4.dp)
                        .testTag("settings_dream_reminder_time_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.dream_reminder_time_label, dreamReminderTimeFormatted),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.dream_reminder_change_time),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary
                        )
                    }
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

            SettingsNavigationRow(
                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                iconCd = stringResource(R.string.cd_help),
                title = stringResource(R.string.settings_help_center_title),
                subtitle = stringResource(R.string.settings_help_center_subtitle),
                onClick = onOpenSupportDialog
            )

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

            SettingsNavigationRow(
                icon = Icons.Outlined.Security,
                iconCd = stringResource(R.string.cd_security),
                title = stringResource(R.string.settings_terms_row_title),
                subtitle = stringResource(R.string.settings_terms_row_subtitle),
                onClick = onOpenTermsDialog
            )

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

            SettingsNavigationRow(
                icon = Icons.AutoMirrored.Filled.Help,
                iconCd = stringResource(R.string.cd_help),
                title = stringResource(R.string.settings_faq_row_title),
                subtitle = stringResource(R.string.settings_faq_row_subtitle),
                onClick = onOpenHelpFaq
            )
        }
    }
}

@Composable
internal fun SettingsDpdpPrivacyCard(
    blockedUserCount: Int,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenDisclaimer: () -> Unit,
    onOpenMeraData: () -> Unit,
    onOpenBlockedUsers: () -> Unit,
    onOpenWithdrawConsent: () -> Unit,
    onOpenDeleteAccount: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dpdp_privacy_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.PrivacyTip,
                    contentDescription = stringResource(R.string.cd_privacy),
                    tint = colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.settings_dpdp_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_dpdp_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.7f))

            SettingsNavigationRow(
                icon = Icons.Default.Security,
                iconCd = stringResource(R.string.cd_security),
                title = stringResource(R.string.settings_privacy_policy),
                onClick = onOpenPrivacyPolicy
            )
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

            SettingsNavigationRow(
                icon = Icons.Default.Warning,
                iconCd = stringResource(R.string.cd_warning),
                title = stringResource(R.string.settings_disclaimer),
                onClick = onOpenDisclaimer,
                modifier = Modifier.testTag("settings_disclaimer_row")
            )
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

            SettingsNavigationRow(
                icon = Icons.Default.FolderShared,
                iconCd = stringResource(R.string.cd_my_data),
                title = stringResource(R.string.settings_my_personal_data),
                onClick = onOpenMeraData
            )
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

            SettingsNavigationRow(
                icon = Icons.Default.Block,
                iconCd = stringResource(R.string.settings_blocked_users_title),
                title = if (blockedUserCount == 0) {
                    stringResource(R.string.settings_blocked_users_title)
                } else {
                    stringResource(R.string.settings_blocked_users_count, blockedUserCount)
                },
                onClick = onOpenBlockedUsers,
                modifier = Modifier.testTag("settings_blocked_users_row")
            )
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

            SettingsNavigationRow(
                icon = Icons.AutoMirrored.Filled.Undo,
                iconCd = stringResource(R.string.cd_withdraw_consent),
                title = stringResource(R.string.settings_withdraw_consent),
                tint = colorScheme.error,
                titleColor = colorScheme.error,
                onClick = onOpenWithdrawConsent
            )
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))

            SettingsNavigationRow(
                icon = Icons.Default.Delete,
                iconCd = stringResource(R.string.cd_delete_account),
                title = stringResource(R.string.settings_delete_account),
                tint = colorScheme.error,
                titleColor = colorScheme.error,
                boldTitle = true,
                onClick = onOpenDeleteAccount
            )
        }
    }
}

@Composable
internal fun SettingsLegalSectionCard(
    privacyUrl: String,
    termsUrl: String,
    refundUrl: String,
    grievanceUrl: String,
    onFallbackOpenPrivacy: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val legalItems = listOf(
        stringResource(R.string.settings_legal_privacy) to privacyUrl.ifBlank { "https://devbhasha.com/privacy/" },
        stringResource(R.string.settings_legal_terms) to termsUrl.ifBlank { "https://devbhasha.com/terms/" },
        stringResource(R.string.settings_legal_refund) to refundUrl.ifBlank { "https://devbhasha.com/refund-policy/" },
        stringResource(R.string.settings_legal_grievance) to grievanceUrl.ifBlank { "https://devbhasha.com/grievance/" }
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("legal_section_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.settings_legal_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))

            legalItems.forEachIndexed { index, (label, url) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (_: Exception) {
                                onFallbackOpenPrivacy()
                            }
                        }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = stringResource(R.string.cd_open_section),
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (index < legalItems.size - 1) {
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
internal fun SettingsIconBadge(
    icon: ImageVector,
    contentDescription: String,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun SettingsNavigationRow(
    icon: ImageVector,
    iconCd: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    boldTitle: Boolean = false
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = iconCd,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (boldTitle) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = titleColor
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = stringResource(R.string.cd_open_section),
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
