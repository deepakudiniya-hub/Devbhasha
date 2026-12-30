package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DevSheetDragHandle
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.localizedString

private fun Modifier.chatSheetTopBorder(color: Color, cornerRadiusDp: Float = 20f): Modifier =
    this.drawWithContent {
        drawContent()
        val strokePx = 1.dp.toPx()
        val half = strokePx / 2f
        val radius = cornerRadiusDp.dp.toPx()
        val path = Path().apply {
            moveTo(half, size.height)
            lineTo(half, radius + half)
            quadraticTo(half, half, radius + half, half)
            lineTo(size.width - radius - half, half)
            quadraticTo(size.width - half, half, size.width - half, radius + half)
            lineTo(size.width - half, size.height)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokePx)
        )
    }

@Composable
internal fun ChatEndConfirmDialog(
    isHindi: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val dialogShape = RoundedCornerShape(20.dp)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = dialogShape,
        containerColor = colorScheme.background,
        tonalElevation = 0.dp,
        modifier = Modifier.border(1.dp, colorScheme.outline, dialogShape),
        title = {
            Text(
                text = context.localizedString(R.string.chat_end_dialog_title, isHindi),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onBackground
            )
        },
        text = {
            Text(
                text = context.localizedString(R.string.chat_end_dialog_body, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chat_end_confirm_button")
            ) {
                Text(
                    text = context.localizedString(R.string.chat_end_dialog_confirm, isHindi),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = context.localizedString(R.string.chat_end_dialog_continue, isHindi),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
internal fun ChatSwitchToCallDialog(
    callRate: Int,
    isHindi: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val dialogShape = RoundedCornerShape(20.dp)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = dialogShape,
        containerColor = colorScheme.background,
        tonalElevation = 0.dp,
        modifier = Modifier.border(1.dp, colorScheme.outline, dialogShape),
        title = {
            Text(
                text = context.localizedString(R.string.chat_switch_call_title, isHindi),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onBackground
            )
        },
        text = {
            Text(
                text = context.localizedString(R.string.chat_switch_call_body, isHindi, callRate),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chat_switch_call_confirm_button")
            ) {
                Text(
                    text = context.localizedString(R.string.chat_switch_call_confirm, isHindi),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = context.localizedString(R.string.settings_cancel, isHindi),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatSessionDetailsSheet(
    walletBalance: Double,
    activeChatRate: Int,
    isHindi: Boolean,
    onDismiss: () -> Unit,
    onAddBalance: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val cardColor = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val approxMinsLeft = if (activeChatRate > 0) (walletBalance / activeChatRate).toInt().coerceAtLeast(0) else 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.background,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = { DevSheetDragHandle() },
        modifier = Modifier.chatSheetTopBorder(colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = context.localizedString(R.string.chat_details_title, isHindi),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onBackground,
                modifier = Modifier.semantics { heading() }
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                border = BorderStroke(1.dp, colorScheme.outline),
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = context.localizedString(R.string.chat_details_wallet_balance, isHindi),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "₹${walletBalance.toInt()}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onSurface
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = context.localizedString(R.string.chat_details_rate_label, isHindi),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = context.localizedString(R.string.chat_details_rate_value, isHindi, activeChatRate),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary
                        )
                    }
                }
            }
            Text(
                text = context.localizedString(R.string.chat_details_mins_remaining, isHindi, approxMinsLeft),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = context.localizedString(R.string.settings_close, isHindi),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurface
                    )
                }
                Button(
                    onClick = {
                        onDismiss()
                        onAddBalance()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("chat_session_add_money_button")
                ) {
                    Text(
                        text = context.localizedString(R.string.chat_details_add_money, isHindi),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
