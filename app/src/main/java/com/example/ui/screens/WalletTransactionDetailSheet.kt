package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DevSheetDragHandle
import com.example.ui.models.WalletTransaction
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.localizedString
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WalletTransactionDetailSheet(
    transaction: WalletTransaction,
    isHi: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var copiedId by remember(transaction.id) { mutableStateOf(false) }

    LaunchedEffect(copiedId) {
        if (copiedId) {
            delay(2000L)
            copiedId = false
        }
    }

    val statusLower = transaction.status.lowercase(Locale.ROOT)
    val isPendingOrHold = statusLower == "pending" || statusLower == "hold" || statusLower == "on_hold"
    val statusBg = when {
        statusLower == "success" -> colorScheme.secondaryContainer
        isPendingOrHold -> colorScheme.primaryContainer
        else -> colorScheme.errorContainer
    }
    val statusFg = when {
        statusLower == "success" -> colorScheme.onSecondaryContainer
        isPendingOrHold -> colorScheme.onPrimaryContainer
        else -> colorScheme.onErrorContainer
    }
    val statusLabel = when {
        statusLower == "success" -> context.localizedString(R.string.wallet_status_success, isHi)
        isPendingOrHold -> context.localizedString(R.string.wallet_status_hold, isHi)
        else -> context.localizedString(R.string.wallet_status_failed, isHi)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surface,
        dragHandle = { DevSheetDragHandle() },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("wallet_tx_detail_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.localizedString(R.string.wallet_tx_detail_title, isHi),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface
                )

                Surface(
                    shape = CircleShape,
                    color = if (transaction.isCredit) colorScheme.secondaryContainer else colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (transaction.isCredit) Icons.Filled.Add else Icons.Filled.Remove,
                            contentDescription = null,
                            tint = if (transaction.isCredit) colorScheme.onSecondaryContainer else colorScheme.onErrorContainer,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = context.localizedString(
                                if (transaction.isCredit) R.string.wallet_tx_type_credit else R.string.wallet_tx_type_debit,
                                isHi
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (transaction.isCredit) colorScheme.onSecondaryContainer else colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "${if (transaction.isCredit) "+" else "−"}₹${transaction.amount.toInt()}",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (transaction.isCredit) colorScheme.secondary else colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = transaction.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurface
            )
            if (transaction.subtitle.isNotBlank()) {
                Text(
                    text = transaction.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(shape = CircleShape, color = statusBg) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (statusLower == "success") {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = statusFg,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    } else if (isPendingOrHold) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = statusFg,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusFg
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) colorScheme.surfaceContainer else colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TxDetailInfoRow(
                        label = context.localizedString(R.string.wallet_tx_date_label, isHi),
                        value = formatWalletTimestamp(context, transaction.timestamp, isHi)
                    )
                    if (transaction.purpose.isNotBlank()) {
                        HorizontalDivider(color = colorScheme.outline.copy(alpha = 0.5f))
                        TxDetailInfoRow(
                            label = context.localizedString(R.string.wallet_tx_purpose_label, isHi),
                            value = transaction.purpose.replace('_', ' ')
                                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                        )
                    }
                    HorizontalDivider(color = colorScheme.outline.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = context.localizedString(R.string.wallet_tx_id_label, isHi),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = transaction.id,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (copiedId) colorScheme.secondaryContainer else colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                if (copiedId) colorScheme.secondary.copy(alpha = 0.4f) else colorScheme.outline
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Transaction ID", transaction.id))
                                    copiedId = true
                                }
                                .testTag("wallet_tx_copy_id_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (copiedId) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = context.localizedString(
                                            if (copiedId) R.string.wallet_tx_id_copied else R.string.wallet_tx_copy_id,
                                            isHi
                                        ),
                                        tint = if (copiedId) colorScheme.onSecondaryContainer else colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = context.localizedString(
                                            if (copiedId) R.string.wallet_tx_id_copied else R.string.wallet_tx_copy_id,
                                            isHi
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (copiedId) colorScheme.onSecondaryContainer else colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("wallet_tx_detail_close_button")
            ) {
                Text(
                    text = context.localizedString(R.string.wallet_tx_close, isHi),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun TxDetailInfoRow(label: String, value: String) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
