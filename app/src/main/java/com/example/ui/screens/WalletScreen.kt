package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.BuildConfig
import com.example.R
import com.example.security.BiometricSecurityManager
import com.example.security.DeviceIntegrityManager
import com.example.security.RaspManager
import com.example.security.RootDetection
import com.example.security.SecureScreenEffect
import com.example.ui.components.DevEmptyState
import com.example.ui.components.DevWalletTransactionSkeleton
import com.example.ui.components.WalletSecurityRestrictionDialog
import com.example.ui.models.WalletTransaction
import com.example.utils.localizedString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Data model for recharge packs.
 */
data class WalletRechargePack(
    val amount: Int,
    val bonusCoins: Int = 0,
    val tag: String? = null,
    val isBestValue: Boolean = false
) {
    val totalCoins: Int get() = amount + bonusCoins
}

/**
 * Wallet Screen — M3-aligned fintech layout preserving FLAG_SECURE, RASP,
 * DeviceIntegrityManager, RootDetection, and Biometric Authentication guards.
 */
@Composable
fun BentoEditorialWalletScreen(
    balanceAmount: Double?,
    onBackClick: () -> Unit,
    onAddMoneyClick: () -> Unit,
    onGiftClick: (() -> Unit)? = null,
    isHindi: Boolean = false,
    language: String = if (isHindi) "hi" else "en",
    transactions: List<WalletTransaction>? = null,
    onRechargeWithAmount: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    val isHi = language.lowercase() in listOf("hi", "hindi") || isHindi
    val fragmentActivity = context as? FragmentActivity
    val colorScheme = MaterialTheme.colorScheme

    val packs = remember {
        listOf(
            WalletRechargePack(amount = 100, bonusCoins = 0, tag = null),
            WalletRechargePack(amount = 250, bonusCoins = 0, tag = null),
            WalletRechargePack(amount = 500, bonusCoins = 0, tag = "POPULAR", isBestValue = true),
            WalletRechargePack(amount = 1000, bonusCoins = 0, tag = null),
            WalletRechargePack(amount = 2000, bonusCoins = 0, tag = null),
            WalletRechargePack(amount = 5000, bonusCoins = 0, tag = null)
        )
    }

    var selectedPack by remember { mutableStateOf(packs[2]) }
    var activeFilter by remember { mutableStateOf("all") }
    var txSearchQuery by remember { mutableStateOf("") }
    var selectedTransaction by remember { mutableStateOf<WalletTransaction?>(null) }

    val resolvedTransactions = remember(transactions) { transactions ?: emptyList() }
    val filteredTransactions = remember(resolvedTransactions, activeFilter, txSearchQuery) {
        filterWalletTransactions(resolvedTransactions, activeFilter, txSearchQuery)
    }

    SecureScreenEffect(enabled = true)

    var isDeviceRestricted by remember { mutableStateOf(false) }
    var detectedFlags by remember { mutableStateOf<List<String>>(emptyList()) }
    var showRestrictionDialog by remember { mutableStateOf(false) }
    var isCheckingIntegrity by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val (raspStatus, deviceEval, rootResult) = withContext(Dispatchers.IO) {
            Triple(
                RaspManager.evaluateRaspSecurity(),
                DeviceIntegrityManager.evaluateDeviceIntegrity(context),
                RootDetection.checkDeviceIntegrity(context)
            )
        }

        val flags = mutableListOf<String>()
        flags.addAll(rootResult.detectedIndicators)
        flags.addAll(deviceEval.rootIndicators)
        if (raspStatus.isFridaDetected) flags.add("Frida dynamic instrumentation hook detected")
        if (raspStatus.isXposedDetected) flags.add("Xposed framework signature detected")
        if (raspStatus.isDebuggerConnected && !BuildConfig.DEBUG) flags.add("Active debugger attached")
        if (raspStatus.isPtraceAttached && !BuildConfig.DEBUG) flags.add("Process ptrace attachment detected")

        val instrumentationFlagged = raspStatus.isFridaDetected || raspStatus.isXposedDetected
        if (RootDetection.simulateCompromisedForTesting || instrumentationFlagged) {
            isDeviceRestricted = true
            detectedFlags = flags.distinct()
            showRestrictionDialog = true
        }
    }

    if (showRestrictionDialog) {
        WalletSecurityRestrictionDialog(
            isHindi = isHi,
            indicators = detectedFlags,
            onDismiss = {
                showRestrictionDialog = false
                onBackClick()
            },
            onToggleSimulation = if (BuildConfig.DEBUG) {
                {
                    RootDetection.simulateCompromisedForTesting = !RootDetection.simulateCompromisedForTesting
                    isDeviceRestricted = RootDetection.isWalletRestricted(context)
                    showRestrictionDialog = isDeviceRestricted
                }
            } else null
        )
    }

    selectedTransaction?.let { tx ->
        WalletTransactionDetailSheet(
            transaction = tx,
            isHi = isHi,
            onDismiss = { selectedTransaction = null }
        )
    }

    val proceedToPayment: () -> Unit = {
        if (onRechargeWithAmount != null) {
            onRechargeWithAmount(selectedPack.amount)
        } else {
            onAddMoneyClick()
        }
    }

    val handleCheckout: () -> Unit = {
        if (!isCheckingIntegrity) {
            coroutineScope.launch {
                isCheckingIntegrity = true
                try {
                    val (liveRasp, liveDevice, isWalletRestrictedNow, bioStatus) = withContext(Dispatchers.IO) {
                        val rasp = RaspManager.evaluateRaspSecurity()
                        val device = DeviceIntegrityManager.evaluateDeviceIntegrity(context)
                        val restricted = RootDetection.isWalletRestricted(context)
                        val bio = if (fragmentActivity != null) {
                            BiometricSecurityManager.checkBiometricAvailability(context)
                        } else {
                            BiometricSecurityManager.BiometricStatus.UNAVAILABLE
                        }
                        Quad(rasp, device, restricted, bio)
                    }

                    val tamperingFlags = mutableListOf<String>()
                    if (liveRasp.isDebuggerConnected && !BuildConfig.DEBUG) {
                        tamperingFlags.add("Active debugger attached")
                    }
                    if (liveRasp.isPtraceAttached && !BuildConfig.DEBUG) {
                        tamperingFlags.add("Process ptrace attachment detected")
                    }
                    if (liveRasp.isFridaDetected) {
                        tamperingFlags.add("Frida dynamic instrumentation hook detected")
                    }
                    if (liveRasp.isXposedDetected) {
                        tamperingFlags.add("Xposed framework signature detected")
                    }
                    tamperingFlags.addAll(
                        liveDevice.rootIndicators.filter {
                            it.contains("su", ignoreCase = true) || it.contains("test-keys", ignoreCase = true)
                        }
                    )

                    val isTampered = RootDetection.simulateCompromisedForTesting ||
                        liveRasp.isFridaDetected ||
                        liveRasp.isXposedDetected

                    if (isTampered || isDeviceRestricted || isWalletRestrictedNow) {
                        isDeviceRestricted = true
                        detectedFlags = (tamperingFlags + detectedFlags).distinct()
                        showRestrictionDialog = true
                    } else if (fragmentActivity != null &&
                        bioStatus == BiometricSecurityManager.BiometricStatus.AVAILABLE
                    ) {
                        BiometricSecurityManager.authenticate(
                            activity = fragmentActivity,
                            title = context.localizedString(R.string.wallet_biometric_title, isHi),
                            subtitle = context.localizedString(R.string.wallet_biometric_subtitle, isHi, selectedPack.amount)
                        ) { result ->
                            if (result is BiometricSecurityManager.AuthResult.Success) {
                                proceedToPayment()
                            }
                        }
                    } else {
                        proceedToPayment()
                    }
                } finally {
                    isCheckingIntegrity = false
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colorScheme.background,
        bottomBar = {
            WalletCheckoutFooter(
                selectedPack = selectedPack,
                isHi = isHi,
                isDeviceRestricted = isDeviceRestricted,
                isCheckingIntegrity = isCheckingIntegrity,
                onCheckoutClick = handleCheckout
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "wallet_header") {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outline),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onBackClick() }
                            .testTag("wallet_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = context.localizedString(R.string.wallet_back_cd, isHi),
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = context.localizedString(R.string.wallet_title, isHi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onBackground
                        )
                        Text(
                            text = context.localizedString(R.string.wallet_subtitle, isHi),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (BuildConfig.DEBUG) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDeviceRestricted) colorScheme.errorContainer else colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (isDeviceRestricted) colorScheme.error else colorScheme.outline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                RootDetection.simulateCompromisedForTesting = !RootDetection.simulateCompromisedForTesting
                                isDeviceRestricted = RootDetection.isWalletRestricted(context)
                                showRestrictionDialog = isDeviceRestricted
                            }
                            .testTag("debug_integrity_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isDeviceRestricted) Icons.Default.GppBad else Icons.Default.Security,
                                contentDescription = null,
                                tint = if (isDeviceRestricted) colorScheme.error else colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isDeviceRestricted) {
                                    "Play Integrity: RESTRICTED (Tap to reset)"
                                } else {
                                    "Play Integrity / Root Detection Active (Tap to test restriction)"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isDeviceRestricted) colorScheme.onErrorContainer else colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (isDeviceRestricted) {
                item(key = "wallet_restriction_banner") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.errorContainer,
                        border = BorderStroke(1.dp, colorScheme.error),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRestrictionDialog = true }
                            .testTag("wallet_restriction_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.error.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GppBad,
                                    contentDescription = null,
                                    tint = colorScheme.error,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = context.localizedString(R.string.wallet_restriction_title, isHi),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colorScheme.onErrorContainer
                                )
                                Text(
                                    text = context.localizedString(R.string.wallet_restriction_subtitle, isHi),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            item(key = "wallet_hero_card") {
                WalletHeroBalanceCard(
                    balanceAmount = balanceAmount,
                    selectedPack = selectedPack,
                    packs = packs,
                    isHi = isHi,
                    onSelectPack = { selectedPack = it },
                    onAddMoneyClick = proceedToPayment,
                    onGiftClick = onGiftClick
                )
            }

            item(key = "wallet_recharge_packs") {
                WalletRechargePackGrid(
                    packs = packs,
                    selectedPack = selectedPack,
                    isHi = isHi,
                    onSelectPack = { selectedPack = it }
                )
            }

            item(key = "wallet_history_header") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column {
                        Text(
                            text = context.localizedString(R.string.wallet_history_title, isHi),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = context.localizedString(R.string.wallet_history_subtitle, isHi),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    val walletTotals = remember(resolvedTransactions) {
                        computeWalletTotals(resolvedTransactions)
                    }
                    if (resolvedTransactions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_totals_summary_strip")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = context.localizedString(R.string.wallet_summary_credits_label, isHi),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "+₹${walletTotals.totalCredits.toInt()}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colorScheme.secondary,
                                        modifier = Modifier.testTag("wallet_total_credits_value")
                                    )
                                    Text(
                                        text = context.localizedString(R.string.wallet_summary_tx_count, isHi, walletTotals.creditCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(44.dp)
                                        .background(colorScheme.outline)
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = context.localizedString(R.string.wallet_summary_debits_label, isHi),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "−₹${walletTotals.totalDebits.toInt()}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.testTag("wallet_total_debits_value")
                                    )
                                    Text(
                                        text = context.localizedString(R.string.wallet_summary_tx_count, isHi, walletTotals.debitCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        val allLabel = if (resolvedTransactions.isNotEmpty()) {
                            context.localizedString(R.string.wallet_filter_all_count, isHi, resolvedTransactions.size)
                        } else {
                            context.localizedString(R.string.wallet_filter_all, isHi)
                        }
                        val creditsLabel = if (resolvedTransactions.isNotEmpty()) {
                            context.localizedString(R.string.wallet_filter_credits_count, isHi, walletTotals.creditCount)
                        } else {
                            context.localizedString(R.string.wallet_filter_credits, isHi)
                        }
                        val debitsLabel = if (resolvedTransactions.isNotEmpty()) {
                            context.localizedString(R.string.wallet_filter_debits_count, isHi, walletTotals.debitCount)
                        } else {
                            context.localizedString(R.string.wallet_filter_debits, isHi)
                        }

                        listOf(
                            "all" to allLabel,
                            "credits" to creditsLabel,
                            "debits" to debitsLabel
                        ).forEach { (key, label) ->
                            val isActive = activeFilter == key
                            Surface(
                                shape = CircleShape,
                                color = if (isActive) colorScheme.primary else colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) colorScheme.primary else colorScheme.outline
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { activeFilter = key }
                                    .testTag("wallet_filter_$key")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isActive) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    if (resolvedTransactions.isNotEmpty()) {
                        OutlinedTextField(
                            value = txSearchQuery,
                            onValueChange = { txSearchQuery = it },
                            placeholder = {
                                Text(
                                    text = context.localizedString(R.string.wallet_search_hint, isHi),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = if (txSearchQuery.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { txSearchQuery = "" },
                                        modifier = Modifier.testTag("wallet_search_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = context.localizedString(R.string.wallet_search_clear_cd, isHi),
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colorScheme.primary,
                                unfocusedBorderColor = colorScheme.outline,
                                focusedContainerColor = colorScheme.surfaceContainerLowest,
                                unfocusedContainerColor = colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_search_input")
                        )
                    }
                }
            }

            if (transactions == null) {
                items(count = 4, key = { "wallet_tx_skeleton_$it" }) {
                    DevWalletTransactionSkeleton()
                }
            } else if (filteredTransactions.isEmpty()) {
                item(key = "wallet_empty_history") {
                    val hasActiveSearch = txSearchQuery.isNotBlank()
                    if (activeFilter != "all" || hasActiveSearch) {
                        DevEmptyState(
                            title = context.localizedString(R.string.wallet_empty_filtered_title, isHi),
                            description = if (hasActiveSearch) {
                                context.localizedString(R.string.wallet_empty_search_subtitle, isHi, txSearchQuery.trim())
                            } else {
                                context.localizedString(R.string.wallet_empty_filtered_subtitle, isHi)
                            },
                            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                            actionText = context.localizedString(R.string.wallet_clear_filter_cta, isHi),
                            onActionClick = {
                                activeFilter = "all"
                                txSearchQuery = ""
                            },
                            modifier = Modifier.testTag("wallet_empty_filtered_state")
                        )
                    } else {
                        DevEmptyState(
                            title = context.localizedString(R.string.wallet_empty_title, isHi),
                            description = context.localizedString(R.string.wallet_empty_subtitle, isHi),
                            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                            actionText = context.localizedString(R.string.wallet_add_money, isHi),
                            onActionClick = proceedToPayment
                        )
                    }
                }
            } else {
                items(filteredTransactions, key = { it.id }) { tx ->
                    WalletTransactionRow(
                        tx = tx,
                        isHi = isHi,
                        onClick = { selectedTransaction = tx }
                    )
                }
            }

            item(key = "wallet_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
