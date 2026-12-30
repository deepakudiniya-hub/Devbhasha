package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.utils.Constants
import com.example.utils.localizedString

internal data class RechargeGstBreakdown(
    val basePaise: Long,
    val gstPaise: Long,
    val payablePaise: Long
)

internal fun computeRechargeGstBreakdown(
    activeAmountRupees: Int,
    gstEnabled: Boolean = Constants.GST_ENABLED
): RechargeGstBreakdown {
    val safeRupees = activeAmountRupees.coerceAtLeast(0)
    val basePaise = safeRupees * 100L
    val gstPaise = if (gstEnabled) kotlin.math.round(basePaise * 0.18).toLong() else 0L
    val payablePaise = basePaise + gstPaise
    return RechargeGstBreakdown(
        basePaise = basePaise,
        gstPaise = gstPaise,
        payablePaise = payablePaise
    )
}

internal fun formatPaiseAmount(paise: Long): String {
    val safePaise = paise.coerceAtLeast(0L)
    val rupees = safePaise / 100L
    val remPaise = safePaise % 100L
    return if (remPaise == 0L) {
        rupees.toString()
    } else {
        String.format(java.util.Locale.US, "%d.%02d", rupees, remPaise)
    }
}

@Composable
internal fun RechargeSummaryCard(
    activeAmount: Int,
    bonusAmount: Int,
    totalCredit: Int,
    formattedGst: String,
    formattedPayable: String,
    isHi: Boolean,
    surfaceInset: Color,
    borderCol: Color,
    inkPrimary: Color,
    inkMuted: Color,
    bonusInk: Color,
    showGst: Boolean = Constants.GST_ENABLED
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = surfaceInset,
        border = BorderStroke(1.dp, borderCol),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = context.localizedString(R.string.recharge_summary_amount, isHi),
                    style = MaterialTheme.typography.bodyMedium,
                    color = inkMuted
                )
                Text(
                    text = "₹$activeAmount",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = inkPrimary
                )
            }
            if (showGst) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = context.localizedString(R.string.recharge_summary_gst, isHi),
                        style = MaterialTheme.typography.bodyMedium,
                        color = inkMuted
                    )
                    Text(
                        text = "+₹$formattedGst",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = inkPrimary,
                        modifier = Modifier.testTag("recharge_summary_gst_value")
                    )
                }
            }
            if (bonusAmount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = context.localizedString(R.string.recharge_summary_bonus, isHi),
                        style = MaterialTheme.typography.bodyMedium,
                        color = inkMuted
                    )
                    Text(
                        text = "+₹$bonusAmount",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = bonusInk
                    )
                }
            }
            HorizontalDivider(color = borderCol, thickness = 1.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = context.localizedString(R.string.recharge_summary_you_pay, isHi),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = inkPrimary
                    )
                    if (totalCredit > 0) {
                        Text(
                            text = context.localizedString(R.string.recharge_summary_total_credit, isHi, totalCredit),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (bonusAmount > 0) bonusInk else inkMuted
                        )
                    }
                }
                Text(
                    text = "₹$formattedPayable",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = inkPrimary,
                    modifier = Modifier.testTag("recharge_summary_payable_value")
                )
            }
        }
    }
}

@Composable
internal fun RechargeTrustFooter(
    isHi: Boolean,
    primaryCol: Color,
    inkMuted: Color,
    onOpenRefundPolicy: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = null,
                tint = inkMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = context.localizedString(R.string.recharge_trust_note, isHi),
                style = MaterialTheme.typography.labelSmall,
                color = inkMuted
            )
        }

        TextButton(
            onClick = onOpenRefundPolicy,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("wallet_refund_policy_link")
        ) {
            Text(
                text = context.localizedString(R.string.recharge_refund_policy, isHi),
                style = MaterialTheme.typography.labelMedium,
                color = primaryCol,
                textDecoration = TextDecoration.Underline
            )
        }
    }
}

@Composable
internal fun RechargeRefundPolicyDialog(
    isHi: Boolean,
    sheetBg: Color,
    primaryCol: Color,
    inkPrimary: Color,
    inkMuted: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = sheetBg,
        title = {
            Text(
                text = context.localizedString(R.string.recharge_refund_policy, isHi),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = inkPrimary
            )
        },
        text = {
            Text(
                text = context.localizedString(
                    R.string.recharge_refund_policy_body,
                    isHi,
                    Constants.GRIEVANCE_EMAIL
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = inkMuted
            )
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = context.localizedString(R.string.recharge_got_it, isHi),
                    style = MaterialTheme.typography.labelLarge,
                    color = primaryCol,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}
