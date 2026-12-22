package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import android.app.Activity
import com.example.utils.RazorpayPaymentManager
import com.example.utils.Pricing
import com.example.utils.DreamSubmitter
import com.example.utils.DreamSubmitResult
import com.example.utils.PriceLabels
import com.example.utils.DisclaimerContent
import com.example.utils.SessionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.fragment.app.FragmentActivity
import com.example.BuildConfig
import com.example.security.SecureScreenEffect
import com.example.security.BiometricSecurityManager
import com.example.security.RootDetection
import com.example.security.RaspManager
import com.example.security.DeviceIntegrityManager
import com.example.ui.components.WalletSecurityRestrictionDialog
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import com.example.R
import com.example.ui.models.*
import com.example.ui.theme.*

/**
 * Saral Upay (Remedies Tab) — Warm Editorial Ivory & Deep Saffron design system.
 * Backed by SaralUpayCatalog and date-scoped RemedyProgressStore synced with Home.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BentoEditorialRemedyScreen(
    isHindi: Boolean = false,
    language: String = if (isHindi) "hi" else "en",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isHi = language.lowercase() in listOf("hi", "hindi") || isHindi
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    val bgColor = if (isDark) colorScheme.background else IvoryBg
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else CardSurface
    val softBg = if (isDark) colorScheme.surfaceVariant else SoftContainer
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val accentColor = if (isDark) colorScheme.primary else DeepSaffronAccent
    val saffronBg = if (isDark) colorScheme.primaryContainer else SaffronTint
    val greenPill = if (isDark) colorScheme.secondaryContainer else StatusGreenPill
    val greenText = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText
    val inkPrimary = if (isDark) colorScheme.onBackground else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk
    val trackColor = if (isDark) colorScheme.surfaceVariant else RemedyProgressTrack

    LaunchedEffect(Unit) {
        com.example.utils.RemedyProgressStore.ensureLoaded(context)
    }

    val completedIds by com.example.utils.RemedyProgressStore.completedIds.collectAsStateWithLifecycle()
    val allItems = com.example.utils.SaralUpayCatalog.items
    val totalCount = allItems.size
    val doneCount = remember(completedIds, allItems) {
        allItems.count { it.id in completedIds }
    }
    val progressTarget = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 360),
        label = "saral_upay_progress"
    )

    var selectedCategory by remember { mutableStateOf("all") }
    var activeUpay by remember { mutableStateOf<com.example.utils.SaralUpayItem?>(null) }

    val categories = remember(isHi) {
        listOf(
            "all" to if (isHi) "सभी" else "All",
            "morning" to if (isHi) "प्रातः" else "Morning",
            "evening" to if (isHi) "संध्या" else "Evening",
            "family" to if (isHi) "परिवार" else "Family"
        )
    }

    val filteredItems = remember(selectedCategory, allItems) {
        if (selectedCategory == "all") allItems else allItems.filter { it.categoryKey == selectedCategory }
    }

    val disclaimerText = if (isHi) {
        "यह आध्यात्मिक मार्गदर्शन है, मेडिकल या कानूनी सलाह नहीं।"
    } else {
        "This is spiritual guidance, not medical or legal advice."
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with display title and X / Y Done pill
        item(key = "remedy_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isHi) "सरल उपाय" else "Saral Upay",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            letterSpacing = 0.sp,
                            color = inkPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                            .testTag("remedy_screen_title")
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = greenPill,
                        border = BorderStroke(1.dp, StatusOnlineDot.copy(alpha = 0.25f)),
                        modifier = Modifier.testTag("remedy_done_count_pill")
                    ) {
                        Text(
                            text = if (isHi) "$doneCount / $totalCount पूर्ण" else "$doneCount / $totalCount Done",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = greenText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isHi) {
                        "दैनिक जीवन में शांति और स्थिरता के लिए सरल वैदिक अभ्यास।"
                    } else {
                        "Calm, practical daily practices rooted in tradition."
                    },
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = inkMuted
                )
            }
        }

        // Rounded animated progress bar (10.dp height, #C2410C fill on #EDE2D2 track)
        item(key = "remedy_progress_bar") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(trackColor)
                    .testTag("remedy_progress_track")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(primaryColor)
                )
            }
        }

        // Category chips (All, Morning, Evening, Family)
        item(key = "remedy_category_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                items(categories, key = { it.first }) { (catKey, label) ->
                    val isSelected = selectedCategory == catKey
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) primaryColor else cardBg,
                        border = BorderStroke(1.dp, if (isSelected) primaryColor else borderColor),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selectedCategory = catKey }
                            .testTag("remedy_filter_$catKey")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = label,
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    if (isDark) colorScheme.onPrimary else Color.White
                                } else {
                                    inkPrimary
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Keyed Saral Upay Cards (22.dp radius)
        items(filteredItems, key = { it.id }) { item ->
            val isDone = item.id in completedIds
            val title = if (isHi) item.titleHi else item.titleEn
            val subtitle = if (isHi) item.subtitleHi else item.subtitleEn
            val duration = if (isHi) item.durationHi else item.durationEn
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.98f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "remedy_card_scale"
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isDone) StatusOnlineDot.copy(alpha = 0.4f) else borderColor
                ),
                shadowElevation = if (isDone) 0.dp else 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { activeUpay = item }
                    )
                    .testTag("remedy_card_${item.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 48.dp accessible completion check button
                    IconButton(
                        onClick = {
                            com.example.utils.RemedyProgressStore.toggle(context, item.id)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("remedy_toggle_${item.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (isDone) StatusOnlineDot else Color.Transparent)
                                .border(
                                    width = if (isDone) 0.dp else 1.8.dp,
                                    color = if (isDone) StatusOnlineDot else borderColor,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = if (isHi) "पूर्ण" else "Completed",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 15.5.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDone) inkMuted else inkPrimary,
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = subtitle,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = inkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDone) greenPill else saffronBg
                            ) {
                                Text(
                                    text = duration,
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDone) greenText else accentColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = if (isHi) "विधि देखें" else "View steps",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = inkMuted.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Mandatory Disclaimer Footer in active language
        item(key = "remedy_disclaimer_footer") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = softBg,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .testTag("remedy_disclaimer_footer")
            ) {
                Text(
                    text = disclaimerText,
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }

    // Saral Upay Steps ModalBottomSheet
    val currentSheetItem = activeUpay
    if (currentSheetItem != null) {
        val isDone = currentSheetItem.id in completedIds
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sheetTitle = if (isHi) currentSheetItem.titleHi else currentSheetItem.titleEn
        val sheetWhy = if (isHi) currentSheetItem.whyItHelpsHi else currentSheetItem.whyItHelpsEn
        val sheetSteps = if (isHi) currentSheetItem.stepsHi else currentSheetItem.stepsEn
        val sheetDuration = if (isHi) currentSheetItem.durationHi else currentSheetItem.durationEn
        val categoryLabel = when (currentSheetItem.categoryKey) {
            "morning" -> if (isHi) "प्रातः" else "Morning"
            "evening" -> if (isHi) "संध्या" else "Evening"
            else -> if (isHi) "परिवार" else "Family"
        }

        ModalBottomSheet(
            onDismissRequest = { activeUpay = null },
            sheetState = sheetState,
            containerColor = cardBg,
            dragHandle = { BottomSheetDefaults.DragHandle(color = borderColor) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = saffronBg
                    ) {
                        Text(
                            text = categoryLabel,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = softBg
                    ) {
                        Text(
                            text = sheetDuration,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = inkMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = sheetTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        letterSpacing = 0.sp,
                        color = inkPrimary
                    )
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = softBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (isHi) "यह कैसे सहायक है" else "Why it helps",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = sheetWhy,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = inkPrimary
                        )
                    }
                }

                Text(
                    text = if (isHi) "सरल चरण" else "Steps",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    sheetSteps.forEachIndexed { idx, stepText ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(saffronBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                            Text(
                                text = stepText,
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                color = inkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        com.example.utils.RemedyProgressStore.toggle(context, currentSheetItem.id)
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDone) greenPill else primaryColor,
                        contentColor = if (isDone) greenText else {
                            if (isDark) colorScheme.onPrimary else Color.White
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("remedy_sheet_mark_done_button")
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = when {
                            isDone && isHi -> "आज के लिए पूर्ण"
                            isDone -> "Completed Today"
                            isHi -> "आज पूर्ण के रूप में चिह्नित करें"
                            else -> "Mark as Done Today"
                        },
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = disclaimerText,
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 11.5.sp,
                    color = inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}


/**
 * Data model for recharge packs
 */
data class WalletRechargePack(
    val amount: Int,
    val bonusCoins: Int = 0,
    val tag: String? = null,
    val isBestValue: Boolean = false
) {
    val totalCoins: Int get() = amount + bonusCoins
}

private fun formatWalletTimestamp(timestamp: Long, isHindi: Boolean): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    val date = Date(timestamp)
    return when {
        diff in 0..(24 * 60 * 60 * 1000L) -> {
            val prefix = if (isHindi) "आज" else "Today"
            "$prefix, ${timeFormat.format(date)}"
        }
        diff in (24 * 60 * 60 * 1000L)..(48 * 60 * 60 * 1000L) -> {
            val prefix = if (isHindi) "कल" else "Yesterday"
            "$prefix, ${timeFormat.format(date)}"
        }
        else -> dateFormat.format(date)
    }
}

/**
 * 4. Wallet Screen — Modern High-End Fintech Redesign
 * 1. Hero Balance Card: Premium glowing gradient card with clear typography, secure shield badge, and smooth quick-add coin breakdown.
 * 2. Recharge Packs & Grid: Interactive tactile elevation cards (₹100, ₹250, ₹500, ₹1000, ₹2000, ₹5000) with active selection states.
 * 3. Transaction History Section: Structured row items backed by live Firestore walletLedger records.
 * 4. Secure Checkout Footer: Prominent secure payment button, localized text support, and proper padding to prevent overflow.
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

    val currentLangCode = when {
        language.lowercase() in listOf("hgl", "hinglish") -> "hgl"
        language.lowercase() in listOf("hi", "hindi") || isHindi -> "hi"
        else -> "en"
    }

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

    var selectedPack by remember { mutableStateOf(packs[2]) } // Default to ₹500 Popular pack
    var activeFilter by remember { mutableStateOf("all") } // "all", "credits", "debits"

    val resolvedTransactions = remember(transactions) {
        transactions ?: emptyList()
    }

    val filteredTransactions = remember(resolvedTransactions, activeFilter) {
        when (activeFilter) {
            "credits" -> resolvedTransactions.filter { it.isCredit }
            "debits" -> resolvedTransactions.filter { !it.isCredit }
            else -> resolvedTransactions
        }
    }

    // 3. Screen Protector: Apply FLAG_SECURE on sensitive wallet & balance screens
    SecureScreenEffect(enabled = true)

    val context = LocalContext.current
    val fragmentActivity = context as? FragmentActivity

    // Dual-layered local integrity scan via RaspManager and DeviceIntegrityManager
    var isDeviceRestricted by remember { mutableStateOf(false) }
    var detectedFlags by remember { mutableStateOf<List<String>>(emptyList()) }
    var showRestrictionDialog by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    var isCheckingIntegrity by remember { mutableStateOf(false) }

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
            isHindi = isHindi,
            indicators = detectedFlags,
            onDismiss = {
                showRestrictionDialog = false
                onBackClick() // restricts access and returns user to safety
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

    // Tactile spring scale for checkout CTA button
    val checkoutInteraction = remember { MutableInteractionSource() }
    val isCheckoutPressed by checkoutInteraction.collectIsPressedAsState()
    val checkoutScale by animateFloatAsState(
        targetValue = if (isCheckoutPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkout_button_scale"
    )

    // Secure checkout handler with Biometric Authentication and Root Restriction Guard
    val handleCheckout: () -> Unit = {
        if (isDeviceRestricted || RootDetection.isWalletRestricted(context)) {
            showRestrictionDialog = true
        } else if (fragmentActivity != null &&
            BiometricSecurityManager.checkBiometricAvailability(context) == BiometricSecurityManager.BiometricStatus.AVAILABLE
        ) {
            BiometricSecurityManager.authenticate(
                activity = fragmentActivity,
                title = if (currentLangCode == "hi") "वॉलेट भुगतान सत्यापन" else "Confirm Wallet Recharge",
                subtitle = if (currentLangCode == "hi") "₹${selectedPack.amount} के सुरक्षित रिचार्ज हेतु बायोमेट्रिक सत्यापन करें" else "Authenticate biometrics to proceed with ₹${selectedPack.amount} recharge"
            ) { result ->
                if (result is BiometricSecurityManager.AuthResult.Success) {
                    if (onRechargeWithAmount != null) {
                        onRechargeWithAmount(selectedPack.amount)
                    } else {
                        onAddMoneyClick()
                    }
                }
            }
        } else {
            if (onRechargeWithAmount != null) {
                onRechargeWithAmount(selectedPack.amount)
            } else {
                onAddMoneyClick()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PaperBg,
        bottomBar = {
            // 4. Secure Checkout Footer: Pinned elevated bottom CTA bar with safe area padding
            Surface(
                color = SurfaceWhite,
                shadowElevation = 14.dp,
                border = BorderStroke(1.dp, OutlineGray.copy(alpha = 0.85f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    // Summary row: Amount & Coins breakdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = when (currentLangCode) {
                                    "hi" -> "देय कुल राशि"
                                    "hgl" -> "Payable Amount"
                                    else -> "Payable Amount"
                                },
                                fontSize = 11.sp,
                                color = SecondaryText,
                                fontWeight = FontWeight.Medium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "₹",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SaffronPrimary
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "${selectedPack.amount}",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MainText
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SaffronContainer,
                            border = BorderStroke(1.dp, SaffronPrimary.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MonetizationOn,
                                    contentDescription = null,
                                    tint = SaffronPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = when (currentLangCode) {
                                        "hi" -> "${selectedPack.totalCoins} सिक्के प्राप्त होंगे"
                                        "hgl" -> "Get ${selectedPack.totalCoins} Coins"
                                        else -> "Get ${selectedPack.totalCoins} Dev Coins"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SaffronPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Trust security line
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = SecondaryText,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (currentLangCode) {
                                "hi" -> "256-बिट सुरक्षित भुगतान • रेज़रपे (UPI / कार्ड्स / नेटबैंकिंग)"
                                "hgl" -> "256-Bit Secure Payment • Razorpay (UPI, Cards, NetBanking)"
                                else -> "256-Bit SSL Secured • Razorpay (UPI, Cards, NetBanking)"
                            },
                            fontSize = 11.sp,
                            color = SecondaryText
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Prominent Checkout Button with tactile spring feedback, biometric auth & RASP shield
                    Button(
                        onClick = {
                            if (!isCheckingIntegrity) {
                                coroutineScope.launch {
                                    isCheckingIntegrity = true
                                    try {
                                        val (liveRasp, liveDevice, isWalletRestrictedNow) = withContext(Dispatchers.IO) {
                                            Triple(
                                                RaspManager.evaluateRaspSecurity(),
                                                DeviceIntegrityManager.evaluateDeviceIntegrity(context),
                                                RootDetection.isWalletRestricted(context)
                                            )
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

                                        val maliciousRootIndicators = liveDevice.rootIndicators.filter {
                                            it.contains("su", ignoreCase = true) || it.contains("test-keys", ignoreCase = true)
                                        }
                                        tamperingFlags.addAll(maliciousRootIndicators)

                                        val isTampered = RootDetection.simulateCompromisedForTesting ||
                                            liveRasp.isFridaDetected ||
                                            liveRasp.isXposedDetected

                                        if (isTampered || isDeviceRestricted || isWalletRestrictedNow) {
                                            isDeviceRestricted = true
                                            detectedFlags = (tamperingFlags + detectedFlags).distinct()
                                            showRestrictionDialog = true
                                        } else {
                                            handleCheckout()
                                        }
                                    } finally {
                                        isCheckingIntegrity = false
                                    }
                                }
                            }
                        },
                        enabled = !isDeviceRestricted && !isCheckingIntegrity,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .graphicsLayer {
                                scaleX = checkoutScale
                                scaleY = checkoutScale
                            }
                            .testTag("wallet_checkout_button"),
                        shape = RoundedCornerShape(14.dp),
                        interactionSource = checkoutInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDeviceRestricted) MaterialTheme.colorScheme.error else SaffronPrimary,
                            contentColor = Color.White,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isDeviceRestricted) Icons.Default.GppBad else Icons.Default.Security,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isDeviceRestricted) {
                                    if (currentLangCode == "hi") "सुरक्षा कारणों से वॉलेट लॉक है" else "Wallet Restricted (Untrusted Device)"
                                } else {
                                    when (currentLangCode) {
                                        "hi" -> "₹${selectedPack.amount} का सुरक्षित भुगतान करें"
                                        "hgl" -> "Proceed to Pay ₹${selectedPack.amount}"
                                        else -> "Proceed to Pay ₹${selectedPack.amount}"
                                    }
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (!isDeviceRestricted) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(6.dp))

                // Header with Back Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, EditorialLineStrong),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onBackClick() }
                            .testTag("wallet_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (currentLangCode) {
                                "hi" -> "देव वॉलेट"
                                "hgl" -> "Dev Wallet"
                                else -> "Dev Wallet"
                            },
                            fontFamily = com.example.ui.theme.ManropeHindFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        )
                        Text(
                            text = when (currentLangCode) {
                                "hi" -> "सिक्के, शेष राशि व लेन-देन का विवरण"
                                "hgl" -> "Coins, Balance & Transaction Logs"
                                else -> "Coins, Balance & Transaction Logs"
                            },
                            fontSize = 11.5.sp,
                            color = SecondaryText
                        )
                    }
                }

                if (BuildConfig.DEBUG) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDeviceRestricted) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (isDeviceRestricted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                RootDetection.simulateCompromisedForTesting = !RootDetection.simulateCompromisedForTesting
                                isDeviceRestricted = RootDetection.isWalletRestricted(context)
                                showRestrictionDialog = isDeviceRestricted
                            }
                            .testTag("debug_integrity_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isDeviceRestricted) Icons.Default.GppBad else Icons.Default.Security,
                                contentDescription = null,
                                tint = if (isDeviceRestricted) MaterialTheme.colorScheme.error else SaffronDeep,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isDeviceRestricted)
                                    "Play Integrity: RESTRICTED (Tap to reset)"
                                else
                                    "Play Integrity / Root Detection Active (Tap to test restriction)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDeviceRestricted) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Warning Banner if Device is Rooted / Restricted
            if (isDeviceRestricted) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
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
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GppBad,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindi) "सुरक्षा चेतावनी: वॉलेट प्रतिबंधित है" else "Security Restriction: Wallet Restricted",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = if (isHindi) "रूटेड या असुरक्षित डिवाइस पर वित्तीय लेन-देन अवरुद्ध हैं। विवरण देखें >" else "Financial transactions blocked on rooted/untrusted device. Tap for details >",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            // 1. Hero Balance Card: Premium glowing gradient card with subtle tactile spring animation
            item {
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

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 10.dp,
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                SaffronSoft.copy(alpha = 0.55f),
                                SaffronPrimary.copy(alpha = 0.28f),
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
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = heroInteraction,
                            indication = null
                        ) { onAddMoneyClick() }
                        .testTag("wallet_hero_balance_card")
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        SaffronDark,
                                        SaffronDeep,
                                        SaffronPrimary
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                                )
                            )
                            .padding(22.dp)
                    ) {
                        Column {
                            // Top Row: Label & Subtle Secure Shield Badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = SaffronSoft,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when (currentLangCode) {
                                            "hi" -> "उपलब्ध देव बैलेंस"
                                            "hgl" -> "AVAILABLE WALLET BALANCE"
                                            else -> "AVAILABLE WALLET BALANCE"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.3.sp,
                                        color = SaffronSoft
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.12f),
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
                                                .background(MaterialTheme.colorScheme.online)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Default.Security,
                                            contentDescription = null,
                                            tint = SaffronSoft,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = when (currentLangCode) {
                                                "hi" -> "100% सुरक्षित"
                                                "hgl" -> "256-BIT SECURE"
                                                else -> "256-BIT SECURE"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                            color = SaffronSoft
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Large Balance Display
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "₹",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SaffronSoft.copy(alpha = 0.85f)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = balanceAmount?.let { String.format(Locale.getDefault(), "%,d", it.toInt()) } ?: "—",
                                    fontSize = 42.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }

                            Text(
                                text = when (currentLangCode) {
                                    "hi" -> "सक्रिय खाता • तत्काल उपयोग हेतु उपलब्ध"
                                    else -> "Active Account • Instant 1:1 Coins"
                                },
                                fontSize = 11.sp,
                                color = SaffronSoft.copy(alpha = 0.8f),
                                modifier = Modifier.padding(top = 2.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Smooth Quick-Add Coin Breakdown Capsule
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.MonetizationOn,
                                            contentDescription = null,
                                            tint = SaffronSoft,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(7.dp))
                                        val balanceLabel = balanceAmount?.toInt()?.toString() ?: "—"
                                        Text(
                                            text = when (currentLangCode) {
                                                "hi" -> "$balanceLabel देव सिक्के उपलब्ध"
                                                else -> "$balanceLabel Dev Coins Available"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color.White.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "1 Coin = ₹1.00",
                                            fontSize = 11.sp,
                                            color = SaffronSoft,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Quick Top-up Shortcuts row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = when (currentLangCode) {
                                        "hi" -> "त्वरित चयन (Quick Add):"
                                        "hgl" -> "Quick Select:"
                                        else -> "Quick Select:"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SaffronSoft.copy(alpha = 0.9f)
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(100, 250, 500, 1000).forEach { amt ->
                                        val isChosen = selectedPack.amount == amt
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isChosen) SaffronPrimary else Color.White.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, if (isChosen) Color.White else Color.White.copy(alpha = 0.25f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    selectedPack = packs.firstOrNull { it.amount == amt }
                                                        ?: WalletRechargePack(amount = amt, bonusCoins = 0)
                                                }
                                        ) {
                                            Text(
                                                text = "+₹$amt",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Dual Action Buttons with subtle spring animations: Add Money & Gift a Sadhak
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onAddMoneyClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .graphicsLayer {
                                            scaleX = addMoneyScale
                                            scaleY = addMoneyScale
                                        }
                                        .testTag("wallet_add_money_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    interactionSource = addMoneyInteraction,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SaffronPrimary,
                                        contentColor = Color.White
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when (currentLangCode) {
                                            "hi" -> "पैसे जोड़ें"
                                            "hgl" -> "Paise Jodein"
                                            else -> "Add Money"
                                        },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (onGiftClick != null) {
                                    OutlinedButton(
                                        onClick = onGiftClick,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .graphicsLayer {
                                                scaleX = giftScale
                                                scaleY = giftScale
                                            }
                                            .testTag("wallet_gift_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        interactionSource = giftInteraction,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CardGiftcard,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = when (currentLangCode) {
                                                "hi" -> "दक्षिणा भेजें"
                                                "hgl" -> "Dakshina Bhejein"
                                                else -> "Gift Dakshina"
                                            },
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Recharge Packs & Grid: Interactive tactile elevation cards with active selection states
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = when (currentLangCode) {
                                    "hi" -> "रिचार्ज पैक चुनें"
                                    "hgl" -> "RECHARGE PACKS"
                                    else -> "RECHARGE PACKS"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = SecondaryText
                            )
                            Text(
                                text = when (currentLangCode) {
                                    "hi" -> "1 देव सिक्का = ₹1.00 • तत्काल क्रेडिट"
                                    "hgl" -> "1 Dev Coin = ₹1.00 • Instant credit"
                                    else -> "1 Dev Coin = ₹1.00 • Instant credit"
                                },
                                fontSize = 11.5.sp,
                                color = InkSoft
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SaffronContainer,
                            border = BorderStroke(1.dp, SaffronPrimary.copy(alpha = 0.2f))
                        ) {
                            Text(
                                text = "1 Coin = ₹1",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SaffronPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 3-Column Grid for Recharge Packs with tactile spring-based scale feedback
                    val rows = packs.chunked(3)
                    rows.forEach { rowPacks ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                        isSelected -> 6.dp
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
                                    color = if (isSelected) SaffronSurface else SurfaceWhite,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) SaffronPrimary else OutlineGray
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
                                        ) { selectedPack = pack }
                                        .testTag("wallet_pack_card_${pack.amount}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 11.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        // Bonus or Best Value Tag
                                        if (pack.isBestValue) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = SaffronPrimary
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.StarOutline,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                    Text(
                                                        text = when (currentLangCode) {
                                                            "hi" -> "श्रेष्ठ"
                                                            else -> "BEST"
                                                        },
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        } else if (pack.tag != null) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = SaffronContainer
                                            ) {
                                                Text(
                                                    text = pack.tag,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SaffronPrimary,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.height(14.dp))
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Amount
                                        Text(
                                            text = "₹${pack.amount}",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) SaffronPrimary else MainText
                                        )

                                        Spacer(modifier = Modifier.height(2.dp))

                                        // Total Coins
                                        Text(
                                            text = "${pack.totalCoins} Coins",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) VerifiedGreen else SecondaryText
                                        )

                                        if (pack.bonusCoins > 0) {
                                            Text(
                                                text = "+${pack.bonusCoins} Bonus",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SaffronPrimary
                                            )
                                        } else {
                                            Text(
                                                text = "Standard",
                                                fontSize = 11.sp,
                                                color = SecondaryText.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Active Selection Summary Strip
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SaffronContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, SaffronPrimary.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = SaffronPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when (currentLangCode) {
                                        "hi" -> "चयनित: ₹${selectedPack.amount} पैक"
                                        "hgl" -> "Selected: ₹${selectedPack.amount} Pack"
                                        else -> "Selected: ₹${selectedPack.amount} Pack"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MainText
                                )
                            }

                            Text(
                                text = when (currentLangCode) {
                                    "hi" -> "कुल ${selectedPack.totalCoins} देव सिक्के प्राप्त होंगे"
                                    "hgl" -> "Receive ${selectedPack.totalCoins} Dev Coins"
                                    else -> "Total ${selectedPack.totalCoins} Dev Coins"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SaffronPrimary
                            )
                        }
                    }
                }
            }

            // 3. Transaction History Section: Cleaned up transaction logs list
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = when (currentLangCode) {
                                    "hi" -> "लेन-देन का इतिहास"
                                    "hgl" -> "TRANSACTION HISTORY"
                                    else -> "TRANSACTION HISTORY"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = SecondaryText
                            )
                            Text(
                                text = when (currentLangCode) {
                                    "hi" -> "हाल की सभी गतिविधियां एवं रसीदें"
                                    "hgl" -> "Recent activities and invoices"
                                    else -> "Recent activities & invoices"
                                },
                                fontSize = 11.5.sp,
                                color = InkSoft
                            )
                        }

                        // Filter Chips Row
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "all" to if (currentLangCode == "hi") "सभी" else "All",
                                "credits" to if (currentLangCode == "hi") "जमा (+)" else "Credits (+)",
                                "debits" to if (currentLangCode == "hi") "खर्च (-)" else "Debits (-)"
                            ).forEach { (key, label) ->
                                val isActive = activeFilter == key
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isActive) SaffronPrimary else SurfaceWhite,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isActive) SaffronPrimary else OutlineGray
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { activeFilter = key }
                                        .testTag("wallet_filter_$key")
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) Color.White else SecondaryText,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Transaction items or Empty State
            if (filteredTransactions.isEmpty()) {
                item {
                    com.example.ui.components.DevEmptyState(
                        title = when (currentLangCode) {
                            "hi" -> "इस श्रेणी में कोई लेन-देन नहीं है"
                            "hgl" -> "Is category mein koi transaction nahi mila"
                            else -> "No transactions in this category"
                        },
                        description = when (currentLangCode) {
                            "hi" -> "अपने वॉलेट में राशि जोड़ें और परामर्श व उपायों का इतिहास यहाँ देखें।"
                            "hgl" -> "Apne wallet mein balance add karein aur history dekhein."
                            else -> "Recharge your dev wallet to start consultations and track receipts."
                        },
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        actionText = when (currentLangCode) {
                            "hi" -> "राशि जोड़ें (Add Money)"
                            "hgl" -> "Paise jodein (Add Money)"
                            else -> "Add Money"
                        },
                        onActionClick = onAddMoneyClick
                    )
                }
            } else {
                items(filteredTransactions, key = { it.id }) { tx ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, OutlineGray.copy(alpha = 0.7f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_transaction_item_${tx.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Distinct Avatar for Credit vs Debit
                            Surface(
                                shape = CircleShape,
                                color = if (tx.isCredit) VerifiedGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (tx.isCredit) Icons.Filled.Add else Icons.Filled.Remove,
                                        contentDescription = if (tx.isCredit) "Credit" else "Debit",
                                        tint = if (tx.isCredit) VerifiedGreen else ErrorRed,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            // Title, Subtitle, and Formatted Timestamp
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MainText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tx.subtitle,
                                    fontSize = 11.sp,
                                    color = SecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = formatWalletTimestamp(tx.timestamp, isHindi),
                                    fontSize = 11.sp,
                                    color = SecondaryText.copy(alpha = 0.8f)
                                )
                            }

                            // Amount & Status Chip
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${if (tx.isCredit) "+" else "−"}₹${tx.amount.toInt()}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tx.isCredit) VerifiedGreen else MainText
                                )

                                Spacer(modifier = Modifier.height(3.dp))

                                // Status Chip: Success / Pending-Hold / Failed
                                val statusLower = tx.status.lowercase()
                                val isPendingOrHold = statusLower == "pending" || statusLower == "hold" || statusLower == "on_hold"
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = when {
                                        statusLower == "success" -> VerifiedGreen.copy(alpha = 0.14f)
                                        isPendingOrHold -> SaffronContainer
                                        else -> MaterialTheme.colorScheme.errorContainer
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (statusLower == "success") {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = VerifiedGreen,
                                                modifier = Modifier.size(9.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                        } else if (isPendingOrHold) {
                                            Icon(
                                                imageVector = Icons.Default.Schedule,
                                                contentDescription = null,
                                                tint = SaffronDeep,
                                                modifier = Modifier.size(9.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = when {
                                                statusLower == "success" -> if (isHindi) "सफल" else "Success"
                                                isPendingOrHold -> if (isHindi) "होल्ड पर • कनेक्ट न होने पर ₹0" else "On Hold • ₹0 if unconnected"
                                                else -> if (isHindi) "असफल" else "Failed"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                statusLower == "success" -> VerifiedGreen
                                                isPendingOrHold -> SaffronDeep
                                                else -> MaterialTheme.colorScheme.onErrorContainer
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Spacer to prevent cutoff
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
