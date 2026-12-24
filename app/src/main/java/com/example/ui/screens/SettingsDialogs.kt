package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import java.util.Locale

@Composable
internal fun SettingsBlockedUsersDialog(
    blockedUserIds: Set<String>,
    onUnblockUser: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.settings_blocked_users_title),
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )
        },
        text = {
            if (blockedUserIds.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_blocked_users_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    blockedUserIds.toList().sorted().forEach { blockedId ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.settings_blocked_user_masked, blockedId.takeLast(6)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { onUnblockUser(blockedId) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("unblock_user_btn_$blockedId")
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_unblock),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colorScheme.primary
                                )
                            }
                        }
                        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.7f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_close),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.primary
                )
            }
        }
    )
}

@Composable
internal fun SettingsDeleteAccountStep1Dialog(
    onContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.settings_delete_step1_title),
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = stringResource(R.string.settings_delete_step1_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.error,
                    contentColor = colorScheme.onError
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("delete_confirm1_continue_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_continue),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("delete_confirm1_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@Composable
internal fun SettingsDeleteAccountStep2Dialog(
    deleteWalletBalance: Double,
    isDeletingAccount: Boolean,
    acknowledgeRefund: Boolean,
    deleteErrorMessage: String?,
    onAcknowledgeChange: (Boolean) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val requiresRefundAck = deleteWalletBalance > 0.0
    val formattedBalance = if (deleteWalletBalance % 1.0 == 0.0) {
        deleteWalletBalance.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", deleteWalletBalance)
    }

    AlertDialog(
        onDismissRequest = { if (!isDeletingAccount) onDismiss() },
        shape = RoundedCornerShape(24.dp),
        containerColor = colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.settings_delete_step2_title),
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.error
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_delete_step2_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
                if (requiresRefundAck) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(enabled = !isDeletingAccount) { onAcknowledgeChange(!acknowledgeRefund) }
                            .testTag("delete_refund_ack_row")
                    ) {
                        Checkbox(
                            checked = acknowledgeRefund,
                            onCheckedChange = { if (!isDeletingAccount) onAcknowledgeChange(it) },
                            modifier = Modifier.testTag("delete_refund_ack_checkbox")
                        )
                        Text(
                            text = stringResource(R.string.settings_delete_refund_ack, formattedBalance),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurface
                        )
                    }
                }
                if (isDeletingAccount) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = colorScheme.error,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = stringResource(R.string.settings_delete_in_progress),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
                deleteErrorMessage?.let { errMsg ->
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isDeletingAccount && (!requiresRefundAck || acknowledgeRefund),
                onClick = onConfirmDelete,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.error,
                    contentColor = colorScheme.onError
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("delete_confirm2_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_delete_permanently),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isDeletingAccount,
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("delete_confirm2_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@Composable
internal fun SettingsReauthRequiredDialog(
    onReverify: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.settings_reauth_title),
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = stringResource(R.string.settings_reauth_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onReverify,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reauth_signout_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_reauth_cta),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onRetry,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reauth_retry_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_retry),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@Composable
internal fun SettingsWithdrawConsentDialog(
    isWithdrawingConsent: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = { if (!isWithdrawingConsent) onDismiss() },
        shape = RoundedCornerShape(24.dp),
        containerColor = colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.settings_withdraw_title),
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_withdraw_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
                if (isWithdrawingConsent) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = colorScheme.primary,
                        strokeWidth = 2.dp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isWithdrawingConsent,
                onClick = onConfirm,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.error,
                    contentColor = colorScheme.onError
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("withdraw_consent_confirm_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_withdraw_consent),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isWithdrawingConsent,
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("withdraw_consent_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@Composable
internal fun SettingsMeraDataDialog(
    userName: String,
    phone: String,
    email: String,
    dob: String,
    birthTime: String,
    birthPlace: String,
    gotra: String,
    gender: String,
    effectiveUserId: String,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val notSet = stringResource(R.string.settings_not_set)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.settings_my_personal_data),
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(stringResource(R.string.settings_data_label_name, userName.ifBlank { notSet }), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.settings_data_label_phone, phone.ifBlank { notSet }), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.settings_data_label_email, email.ifBlank { notSet }), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.settings_data_label_dob, dob.ifBlank { notSet }), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.settings_data_label_birth_time, birthTime.ifBlank { notSet }), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.settings_data_label_birth_place, birthPlace.ifBlank { notSet }), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.settings_data_label_gotra, gotra.ifBlank { notSet }), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.settings_data_label_gender, gender.ifBlank { notSet }), style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_data_label_user_id, effectiveUserId.ifBlank { notSet }),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mera_data_close_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_ok),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onEdit,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mera_data_edit_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_edit),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}
