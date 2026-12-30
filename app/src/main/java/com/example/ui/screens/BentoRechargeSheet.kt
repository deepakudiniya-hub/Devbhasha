package com.example.ui.screens

import com.example.ui.components.DevSheetDragHandle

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.online
import com.example.utils.Constants
import com.example.utils.PreferredPaymentMethod
import com.example.utils.RazorpayPaymentManager
import com.example.utils.WalletRepository
import com.example.utils.localizedString

/**
 * Editorial wallet recharge bottom sheet aligned with Devbhasha M3 light & dark tokens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BentoEditorialRechargeSheet(
    currentBalance: Double?,
    language: String = "en",
    isFirstRechargeEligible: Boolean = true,
    isSyncingBalance: Boolean = false,
    syncStatusMessage: String? = null,
    isCreatingOrder: Boolean = false,
    onDismiss: () -> Unit,
    onConfirmRecharge: (Int) -> Unit,
    onConfirmRechargeWithMethod: ((Int, PreferredPaymentMethod) -> Unit)? = null
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val sheetBg = cs.surfaceContainerLow
    val surfaceInset = cs.surfaceContainer
    val softChipBg = cs.surfaceContainerHigh
    val borderCol = cs.outlineVariant
    val primaryCol = cs.primary
    val onPrimaryCol = cs.onPrimary
    val primaryTintBg = cs.primaryContainer.copy(alpha = 0.45f)
    val inkPrimary = cs.onSurface
    val inkMuted = cs.onSurfaceVariant
    val bonusInk = cs.online
    val bonusBg = cs.online.copy(alpha = 0.12f)

    var selectedAmount by remember { mutableIntStateOf(WalletRepository.FIRST_RECHARGE_MIN_RUPEES) }
    var isOtherSelected by remember { mutableStateOf(false) }
    var customAmountText by remember { mutableStateOf(WalletRepository.FIRST_RECHARGE_MIN_RUPEES.toString()) }
    var pendingMethod by remember { mutableStateOf<PreferredPaymentMethod?>(null) }
    var showRefundPolicyDialog by remember { mutableStateOf(false) }
    val isHi = language == "hi"

    LaunchedEffect(Unit) {
        RazorpayPaymentManager.preloadCheckout(context)
    }

    val hasGpay = remember(context) { RazorpayPaymentManager.isGpayInstalled(context) }
    val hasPhonePe = remember(context) { RazorpayPaymentManager.isPhonePeInstalled(context) }
    val hasAnyUpi = remember(context) { RazorpayPaymentManager.hasAnyUpiAppInstalled(context) }

    val activeAmount = if (isOtherSelected) {
        customAmountText.toIntOrNull() ?: 0
    } else {
        selectedAmount
    }
    val isAmountValid = activeAmount in 10..10000

    val bonusAmount = if (isFirstRechargeEligible && activeAmount >= WalletRepository.FIRST_RECHARGE_MIN_RUPEES) {
        WalletRepository.FIRST_RECHARGE_BONUS_RUPEES
    } else {
        0
    }
    val totalCredit = activeAmount + bonusAmount
    val gstBreakdown = computeRechargeGstBreakdown(
        activeAmountRupees = activeAmount,
        gstEnabled = Constants.GST_ENABLED
    )
    val formattedGst = formatPaiseAmount(gstBreakdown.gstPaise)
    val formattedPayable = formatPaiseAmount(gstBreakdown.payablePaise)

    fun triggerPay(method: PreferredPaymentMethod) {
        if (isCreatingOrder || !isAmountValid) return
        pendingMethod = method
        if (onConfirmRechargeWithMethod != null) {
            onConfirmRechargeWithMethod(activeAmount, method)
        } else {
            onConfirmRecharge(activeAmount)
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isCreatingOrder) onDismiss() },
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { DevSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = context.localizedString(R.string.recharge_title, isHi),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = inkPrimary
                    )
                    Text(
                        text = currentBalance?.let {
                            context.localizedString(R.string.recharge_balance_value, isHi, it.toInt())
                        } ?: context.localizedString(R.string.recharge_balance_loading, isHi),
                        style = MaterialTheme.typography.bodySmall,
                        color = inkMuted
                    )
                }
                IconButton(
                    onClick = { if (!isCreatingOrder) onDismiss() },
                    enabled = !isCreatingOrder
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = context.localizedString(R.string.recharge_close_cd, isHi),
                        tint = inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Sync banner when a previous payment verification is syncing
            if (isSyncingBalance || !syncStatusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = primaryTintBg,
                    border = BorderStroke(1.dp, primaryCol.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_sync_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sync,
                            contentDescription = null,
                            tint = primaryCol,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = syncStatusMessage?.takeIf { it.isNotBlank() }
                                ?: context.localizedString(R.string.recharge_sync_fallback, isHi),
                            style = MaterialTheme.typography.bodySmall,
                            color = inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // First-recharge bonus card
            if (isFirstRechargeEligible) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bonusBg,
                    border = BorderStroke(1.dp, bonusInk.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_first_recharge_bonus_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CardGiftcard,
                            contentDescription = null,
                            tint = bonusInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = context.localizedString(R.string.recharge_bonus_title, isHi),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = bonusInk
                            )
                            Text(
                                text = context.localizedString(R.string.recharge_bonus_subtitle, isHi),
                                style = MaterialTheme.typography.labelSmall,
                                color = inkMuted
                            )
                        }
                    }
                }
            }

            // Choose amount label
            Text(
                text = context.localizedString(R.string.recharge_choose_amount, isHi),
                style = MaterialTheme.typography.labelLarge,
                color = inkMuted
            )

            // Preset chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chips = listOf(100, 299, 499)
                chips.forEach { amt ->
                    val isSel = !isOtherSelected && selectedAmount == amt
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSel) primaryCol else softChipBg,
                        border = if (isSel) null else BorderStroke(1.dp, borderCol),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isCreatingOrder) {
                                isOtherSelected = false
                                selectedAmount = amt
                                customAmountText = amt.toString()
                            }
                            .testTag("wallet_preset_$amt")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "₹$amt",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSel) onPrimaryCol else inkPrimary
                                )
                                if (isFirstRechargeEligible && amt >= WalletRepository.FIRST_RECHARGE_MIN_RUPEES) {
                                    Text(
                                        text = "+₹100",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) onPrimaryCol.copy(alpha = 0.9f) else bonusInk
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isOtherSelected) primaryCol else softChipBg,
                    border = if (isOtherSelected) null else BorderStroke(1.dp, borderCol),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !isCreatingOrder) {
                            isOtherSelected = true
                        }
                        .testTag("wallet_preset_other")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = context.localizedString(R.string.recharge_other_chip, isHi),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isOtherSelected) onPrimaryCol else inkPrimary
                        )
                    }
                }
            }

            if (isOtherSelected) {
                OutlinedTextField(
                    value = customAmountText,
                    onValueChange = {
                        if (it.all { ch -> ch.isDigit() } && it.length <= 5) {
                            customAmountText = it
                        }
                    },
                    enabled = !isCreatingOrder,
                    prefix = { Text("₹ ", color = inkPrimary, fontWeight = FontWeight.Medium) },
                    placeholder = {
                        Text(
                            text = context.localizedString(R.string.recharge_custom_hint, isHi),
                            color = inkMuted
                        )
                    },
                    singleLine = true,
                    isError = customAmountText.isNotBlank() && !isAmountValid,
                    supportingText = if (customAmountText.isNotBlank() && !isAmountValid) {
                        {
                            Text(
                                text = context.localizedString(R.string.recharge_custom_error, isHi)
                            )
                        }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryCol,
                        unfocusedBorderColor = borderCol,
                        focusedContainerColor = surfaceInset,
                        unfocusedContainerColor = surfaceInset,
                        focusedTextColor = inkPrimary,
                        unfocusedTextColor = inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_custom_input")
                )
            }

            RechargeSummaryCard(
                activeAmount = activeAmount,
                bonusAmount = bonusAmount,
                totalCredit = totalCredit,
                formattedGst = formattedGst,
                formattedPayable = formattedPayable,
                isHi = isHi,
                surfaceInset = surfaceInset,
                borderCol = borderCol,
                inkPrimary = inkPrimary,
                inkMuted = inkMuted,
                bonusInk = bonusInk,
                showGst = Constants.GST_ENABLED
            )

            // Payment method buttons: dynamically show only installed UPI apps
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val isGpayLoading = isCreatingOrder && pendingMethod == PreferredPaymentMethod.UPI_GPAY
                val isPhonePeLoading = isCreatingOrder && pendingMethod == PreferredPaymentMethod.UPI_PHONEPE
                val isOtherLoading = isCreatingOrder &&
                    (pendingMethod == PreferredPaymentMethod.OTHER ||
                        pendingMethod == PreferredPaymentMethod.UPI_INTENT ||
                        pendingMethod == null)

                when {
                    hasGpay -> {
                        Button(
                            onClick = { triggerPay(PreferredPaymentMethod.UPI_GPAY) },
                            enabled = isAmountValid && !isCreatingOrder,
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryCol,
                                contentColor = onPrimaryCol
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .alpha(if (isCreatingOrder && !isGpayLoading) 0.45f else 1f)
                                .testTag("wallet_pay_gpay_button")
                        ) {
                            if (isGpayLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = onPrimaryCol,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = context.localizedString(R.string.recharge_preparing, isHi),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = context.localizedString(R.string.recharge_pay_gpay, isHi, formattedPayable),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (hasPhonePe) {
                            OutlinedButton(
                                onClick = { triggerPay(PreferredPaymentMethod.UPI_PHONEPE) },
                                enabled = isAmountValid && !isCreatingOrder,
                                shape = RoundedCornerShape(15.dp),
                                border = BorderStroke(1.dp, borderCol),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = surfaceInset,
                                    contentColor = inkPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .alpha(if (isCreatingOrder && !isPhonePeLoading) 0.45f else 1f)
                                    .testTag("wallet_pay_phonepe_button")
                            ) {
                                if (isPhonePeLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = primaryCol,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = context.localizedString(R.string.recharge_preparing, isHi),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                } else {
                                    Text(
                                        text = context.localizedString(R.string.recharge_pay_phonepe, isHi, formattedPayable),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { triggerPay(PreferredPaymentMethod.OTHER) },
                            enabled = isAmountValid && !isCreatingOrder,
                            shape = RoundedCornerShape(15.dp),
                            border = BorderStroke(1.dp, borderCol),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = sheetBg,
                                contentColor = inkPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .alpha(if (isCreatingOrder && !isOtherLoading) 0.45f else 1f)
                                .testTag("wallet_confirm_recharge_button")
                        ) {
                            if (isOtherLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = primaryCol,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = context.localizedString(R.string.recharge_preparing, isHi),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Text(
                                    text = context.localizedString(R.string.recharge_pay_other, isHi),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    hasPhonePe -> {
                        // Promote PhonePe to primary saffron CTA when GPay is not installed
                        Button(
                            onClick = { triggerPay(PreferredPaymentMethod.UPI_PHONEPE) },
                            enabled = isAmountValid && !isCreatingOrder,
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryCol,
                                contentColor = onPrimaryCol
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .alpha(if (isCreatingOrder && !isPhonePeLoading) 0.45f else 1f)
                                .testTag("wallet_pay_phonepe_button")
                        ) {
                            if (isPhonePeLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = onPrimaryCol,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = context.localizedString(R.string.recharge_preparing, isHi),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = context.localizedString(R.string.recharge_pay_phonepe, isHi, formattedPayable),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { triggerPay(PreferredPaymentMethod.OTHER) },
                            enabled = isAmountValid && !isCreatingOrder,
                            shape = RoundedCornerShape(15.dp),
                            border = BorderStroke(1.dp, borderCol),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = sheetBg,
                                contentColor = inkPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .alpha(if (isCreatingOrder && !isOtherLoading) 0.45f else 1f)
                                .testTag("wallet_confirm_recharge_button")
                        ) {
                            if (isOtherLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = primaryCol,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = context.localizedString(R.string.recharge_preparing, isHi),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Text(
                                    text = context.localizedString(R.string.recharge_pay_other, isHi),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    else -> {
                        val fallbackMethod = if (hasAnyUpi) {
                            PreferredPaymentMethod.UPI_INTENT
                        } else {
                            PreferredPaymentMethod.OTHER
                        }
                        Button(
                            onClick = { triggerPay(fallbackMethod) },
                            enabled = isAmountValid && !isCreatingOrder,
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryCol,
                                contentColor = onPrimaryCol
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("wallet_confirm_recharge_button")
                        ) {
                            if (isCreatingOrder) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = onPrimaryCol,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = context.localizedString(R.string.recharge_preparing, isHi),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = context.localizedString(R.string.recharge_pay_all_methods, isHi, formattedPayable),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            RechargeTrustFooter(
                isHi = isHi,
                primaryCol = primaryCol,
                inkMuted = inkMuted,
                onOpenRefundPolicy = { showRefundPolicyDialog = true }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showRefundPolicyDialog) {
        RechargeRefundPolicyDialog(
            isHi = isHi,
            sheetBg = sheetBg,
            primaryCol = primaryCol,
            inkPrimary = inkPrimary,
            inkMuted = inkMuted,
            onDismiss = { showRefundPolicyDialog = false }
        )
    }
}

