package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AskCardGradientDarkEnd
import com.example.ui.theme.AskCardGradientDarkMid
import com.example.ui.theme.AskCardGradientDarkStart
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.OfferGradientEnd
import com.example.ui.theme.OfferGradientStart
import com.example.ui.theme.online
import com.example.utils.localizedString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun formatWalletTimestamp(context: Context, timestamp: Long, isHindi: Boolean): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val locale = if (isHindi) Locale.forLanguageTag("hi-IN") else Locale.getDefault()
    val timeFormat = SimpleDateFormat("hh:mm a", locale)
    val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", locale)
    val date = Date(timestamp)
    return when {
        diff in 0..(24 * 60 * 60 * 1000L) -> context.localizedString(R.string.wallet_time_today, isHindi, timeFormat.format(date))
        diff in (24 * 60 * 60 * 1000L)..(48 * 60 * 60 * 1000L) -> context.localizedString(R.string.wallet_time_yesterday, isHindi, timeFormat.format(date))
        else -> dateFormat.format(date)
    }
}

@Composable
internal fun WalletHeroBalanceCard(
    balanceAmount: Double?,
    selectedPack: WalletRechargePack,
    packs: List<WalletRechargePack>,
    isHi: Boolean,
    onSelectPack: (WalletRechargePack) -> Unit,
    onAddMoneyClick: () -> Unit,
    onGiftClick: (() -> Unit)?
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val heroFg = Color.White
    val heroFgMuted = Color.White.copy(alpha = 0.86f)

    val heroInteraction = remember { MutableInteractionSource() }
    val isHeroPressed by heroInteraction.collectIsPressedAsState()
    val heroScale by animateFloatAsState(
        targetValue = if (isHeroPressed) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "hero_balance_card_spring_scale"
    )

    val addMoneyInteraction = remember { MutableInteractionSource() }
    val isAddMoneyPressed by addMoneyInteraction.collectIsPressedAsState()
    val addMoneyScale by animateFloatAsState(
        targetValue = if (isAddMoneyPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "add_money_scale"
    )

    val giftInteraction = remember { MutableInteractionSource() }
    val isGiftPressed by giftInteraction.collectIsPressedAsState()
    val giftScale by animateFloatAsState(
        targetValue = if (isGiftPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "gift_scale"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        shadowElevation = if (isDark) 4.dp else 8.dp,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.35f),
                    colorScheme.primary.copy(alpha = 0.25f),
                    Color.White.copy(alpha = 0.10f)
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = heroScale
                scaleY = heroScale
            }
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = heroInteraction,
                indication = null,
                onClick = onAddMoneyClick
            )
            .testTag("wallet_hero_balance_card")
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(AskCardGradientDarkEnd, AskCardGradientDarkMid, AskCardGradientDarkStart)
                    } else {
                        listOf(OfferGradientStart, OfferGradientEnd)
                    },
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val center = Offset(size.width * 0.92f, size.height * 0.2f)
                val ringColor = Color.White.copy(alpha = 0.08f)
                listOf(52f, 88f, 126f, 168f).forEach { radiusFactor ->
                    drawCircle(
                        color = ringColor,
                        radius = radiusFactor * density,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = 72.dp.toPx(),
                    center = Offset(size.width * 0.08f, size.height * 0.9f)
                )
            }
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = heroFgMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = context.localizedString(R.string.wallet_available_label, isHi),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = heroFgMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.online)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = heroFgMuted,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = context.localizedString(R.string.wallet_secure_badge, isHi),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = heroFgMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "₹",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                        color = heroFgMuted
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = balanceAmount?.let { String.format(Locale.getDefault(), "%,d", it.toInt()) } ?: "—",
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = heroFg
                    )
                }

                Text(
                    text = context.localizedString(R.string.wallet_active_account, isHi),
                    style = MaterialTheme.typography.bodySmall,
                    color = heroFgMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                val estMinutes = balanceAmount?.let { estimateTalkMinutes(it) }
                val estTalkCd = estMinutes?.let {
                    context.localizedString(R.string.wallet_est_talk_cd, isHi, it)
                } ?: ""

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Outlined.MonetizationOn,
                                    contentDescription = null,
                                    tint = heroFgMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                val balanceLabel = balanceAmount?.toInt()?.toString() ?: "—"
                                Text(
                                    text = context.localizedString(R.string.wallet_coins_available, isHi, balanceLabel),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = heroFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = context.localizedString(R.string.wallet_coin_rate_badge, isHi),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = heroFg,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (estMinutes != null) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = Color.White.copy(alpha = 0.14f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .semantics { contentDescription = estTalkCd }
                                    .testTag("wallet_est_talk_time"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = heroFgMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = context.localizedString(R.string.wallet_est_talk_time, isHi, estMinutes),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = heroFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = context.localizedString(
                                        R.string.wallet_est_talk_hint,
                                        isHi,
                                        WALLET_BASE_CHAT_RATE_RUPEES
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = heroFgMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = context.localizedString(R.string.wallet_quick_select, isHi),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = heroFgMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(100, 250, 500, 1000).forEach { amt ->
                        val isChosen = selectedPack.amount == amt
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isChosen) Color.White else Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(
                                1.dp,
                                if (isChosen) Color.White else Color.White.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val target = packs.firstOrNull { it.amount == amt }
                                        ?: WalletRechargePack(amount = amt, bonusCoins = 0)
                                    onSelectPack(target)
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = "+₹$amt",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isChosen) OfferGradientStart else Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddMoneyClick,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .graphicsLayer {
                                scaleX = addMoneyScale
                                scaleY = addMoneyScale
                            }
                            .testTag("wallet_add_money_button"),
                        shape = RoundedCornerShape(15.dp),
                        interactionSource = addMoneyInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = OfferGradientStart
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = context.localizedString(R.string.wallet_add_money, isHi),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (onGiftClick != null) {
                        OutlinedButton(
                            onClick = onGiftClick,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .graphicsLayer {
                                    scaleX = giftScale
                                    scaleY = giftScale
                                }
                                .testTag("wallet_gift_button"),
                            shape = RoundedCornerShape(15.dp),
                            interactionSource = giftInteraction,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White.copy(alpha = 0.10f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CardGiftcard,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = context.localizedString(R.string.wallet_gift_dakshina, isHi),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

