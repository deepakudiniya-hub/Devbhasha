package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.LocalDarkTheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.models.WalletTransaction
import com.example.utils.localizedString
import java.util.Locale

internal data class WalletTransactionTotals(
    val totalCredits: Double,
    val totalDebits: Double,
    val creditCount: Int,
    val debitCount: Int
)

internal const val WALLET_BASE_CHAT_RATE_RUPEES: Int = 15

internal fun estimateTalkMinutes(
    amountRupees: Double?,
    ratePerMin: Int = WALLET_BASE_CHAT_RATE_RUPEES
): Int {
    if (amountRupees == null || amountRupees <= 0.0 || ratePerMin <= 0) return 0
    return (amountRupees / ratePerMin).toInt().coerceAtLeast(0)
}

internal fun filterWalletTransactions(
    transactions: List<WalletTransaction>,
    filterKey: String,
    searchQuery: String = ""
): List<WalletTransaction> {
    val byType = when (filterKey) {
        "credits" -> transactions.filter { it.isCredit }
        "debits" -> transactions.filter { !it.isCredit }
        else -> transactions
    }
    val q = searchQuery.trim().lowercase(Locale.ROOT)
    if (q.isEmpty()) return byType
    return byType.filter { tx ->
        tx.title.lowercase(Locale.ROOT).contains(q) ||
            tx.subtitle.lowercase(Locale.ROOT).contains(q) ||
            tx.purpose.lowercase(Locale.ROOT).contains(q) ||
            tx.id.lowercase(Locale.ROOT).contains(q)
    }
}

internal fun computeWalletTotals(
    transactions: List<WalletTransaction>
): WalletTransactionTotals {
    var credits = 0.0
    var debits = 0.0
    var creditCount = 0
    var debitCount = 0
    for (tx in transactions) {
        if (tx.isCredit) {
            credits += tx.amount
            creditCount += 1
        } else {
            debits += tx.amount
            debitCount += 1
        }
    }
    return WalletTransactionTotals(
        totalCredits = credits,
        totalDebits = debits,
        creditCount = creditCount,
        debitCount = debitCount
    )
}

@Composable
internal fun WalletRechargePackGrid(
    packs: List<WalletRechargePack>,
    selectedPack: WalletRechargePack,
    isHi: Boolean,
    onSelectPack: (WalletRechargePack) -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = context.localizedString(R.string.wallet_packs_title, isHi),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface
                )
                Text(
                    text = context.localizedString(R.string.wallet_packs_subtitle, isHi),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = CircleShape,
                color = colorScheme.primaryContainer,
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.22f))
            ) {
                Text(
                    text = context.localizedString(R.string.wallet_coin_rate_badge, isHi),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        packs.chunked(3).forEach { rowPacks ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowPacks.forEach { pack ->
                    val isSelected = selectedPack.amount == pack.amount
                    val packInteraction = remember { MutableInteractionSource() }
                    val isPackPressed by packInteraction.collectIsPressedAsState()
                    val packScale by animateFloatAsState(
                        targetValue = when {
                            isPackPressed -> 0.94f
                            isSelected -> 1.02f
                            else -> 1.0f
                        },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "pack_scale_${pack.amount}"
                    )
                    val packElevation by animateDpAsState(
                        targetValue = when {
                            isPackPressed -> 1.dp
                            isSelected -> 5.dp
                            else -> 1.dp
                        },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "pack_elevation_${pack.amount}"
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) colorScheme.primaryContainer.copy(alpha = 0.55f) else colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) colorScheme.primary else colorScheme.outline
                        ),
                        shadowElevation = packElevation,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = packScale
                                scaleY = packScale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = packInteraction,
                                indication = null
                            ) { onSelectPack(pack) }
                            .testTag("wallet_pack_card_${pack.amount}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (pack.isBestValue) {
                                Surface(shape = CircleShape, color = colorScheme.primary) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.StarOutline,
                                            contentDescription = null,
                                            tint = colorScheme.onPrimary,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = context.localizedString(R.string.wallet_pack_best, isHi),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colorScheme.onPrimary
                                        )
                                    }
                                }
                            } else if (pack.tag != null) {
                                Surface(shape = CircleShape, color = colorScheme.primaryContainer) {
                                    Text(
                                        text = if (pack.tag == "POPULAR") context.localizedString(R.string.wallet_pack_popular, isHi) else pack.tag,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.height(16.dp))
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "₹${pack.amount}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) colorScheme.primary else colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = context.localizedString(R.string.wallet_pack_coins, isHi, pack.totalCoins),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSelected) colorScheme.secondary else colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )

                            if (pack.bonusCoins > 0) {
                                Text(
                                    text = context.localizedString(R.string.wallet_pack_bonus, isHi, pack.bonusCoins),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colorScheme.primary
                                )
                            } else {
                                Text(
                                    text = context.localizedString(R.string.wallet_pack_standard, isHi),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        val packEstMins = estimateTalkMinutes(selectedPack.totalCoins.toDouble())
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colorScheme.primaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = context.localizedString(R.string.wallet_selected_pack, isHi, selectedPack.amount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = context.localizedString(R.string.wallet_total_coins, isHi, selectedPack.totalCoins),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.primary,
                        maxLines = 1
                    )
                    Text(
                        text = context.localizedString(R.string.wallet_est_talk_time, isHi, packEstMins),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun WalletTransactionRow(
    tx: WalletTransaction,
    isHi: Boolean,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val statusLower = tx.status.lowercase(Locale.ROOT)
    val isPendingOrHold = statusLower == "pending" || statusLower == "hold" || statusLower == "on_hold"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = if (isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag("wallet_transaction_item_${tx.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (tx.isCredit) colorScheme.secondaryContainer else colorScheme.errorContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (tx.isCredit) Icons.Filled.Add else Icons.Filled.Remove,
                        contentDescription = context.localizedString(
                            if (tx.isCredit) R.string.wallet_credit_cd else R.string.wallet_debit_cd,
                            isHi
                        ),
                        tint = if (tx.isCredit) colorScheme.onSecondaryContainer else colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tx.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatWalletTimestamp(context, tx.timestamp, isHi),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (tx.isCredit) "+" else "−"}₹${tx.amount.toInt()}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (tx.isCredit) colorScheme.secondary else colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = CircleShape,
                    color = when {
                        statusLower == "success" -> colorScheme.secondaryContainer
                        isPendingOrHold -> colorScheme.primaryContainer
                        else -> colorScheme.errorContainer
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (statusLower == "success") {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        } else if (isPendingOrHold) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = when {
                                statusLower == "success" -> context.localizedString(R.string.wallet_status_success, isHi)
                                isPendingOrHold -> context.localizedString(R.string.wallet_status_hold, isHi)
                                else -> context.localizedString(R.string.wallet_status_failed, isHi)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                statusLower == "success" -> colorScheme.onSecondaryContainer
                                isPendingOrHold -> colorScheme.onPrimaryContainer
                                else -> colorScheme.onErrorContainer
                            }
                        )
                    }
                }
            }
        }
    }
}
