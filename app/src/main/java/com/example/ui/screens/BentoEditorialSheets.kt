package com.example.ui.screens

import com.example.utils.PriceLabels
import com.example.utils.Pricing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.models.ALL_AVATAR_OPTIONS
import com.example.ui.models.AVATAR_PACKAGES
import com.example.ui.models.AvatarOption
import com.example.ui.models.SadhakItem
import com.example.ui.models.getAvatarById
import com.example.utils.HapticFeedbackHelper
import com.example.utils.UserSession
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 1. Bento Editorial Recharge Bottom Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BentoEditorialRechargeSheet(
    currentBalance: Double?,
    language: String = "en",
    isFirstRechargeEligible: Boolean = true,
    isSyncingBalance: Boolean = false,
    syncStatusMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirmRecharge: (Int) -> Unit,
    onConfirmRechargeWithMethod: ((Int, com.example.utils.PreferredPaymentMethod) -> Unit)? = null
) {
    var selectedAmount by remember { mutableIntStateOf(199) }
    val amounts = listOf(199, 299, 499)
    val isHi = language == "hi"

    val bonusAmount = if (isFirstRechargeEligible && selectedAmount >= 199) 100 else 0
    val totalWalletCredit = selectedAmount + bonusAmount

    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val sheetBg = if (isDark) colorScheme.surface else CardSurface
    val softBg = if (isDark) colorScheme.surfaceVariant else SoftContainer
    val insetBg = if (isDark) colorScheme.surfaceContainerLow else IvoryBg
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val accentColor = if (isDark) colorScheme.primary else DeepSaffronAccent
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk
    val statusBg = if (isDark) colorScheme.secondaryContainer else StatusGreenPill
    val statusFg = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText

    val triggerRecharge: (com.example.utils.PreferredPaymentMethod) -> Unit = { method ->
        if (onConfirmRechargeWithMethod != null) {
            onConfirmRechargeWithMethod(selectedAmount, method)
        } else {
            onConfirmRecharge(selectedAmount)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = borderColor,
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 36.dp, height = 4.dp)
            ) {}
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 26.dp)
        ) {
            // Header row (clean editorial Warm Ivory theme — no harsh orange bar)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isHi) "वॉलेट रिचार्ज करें" else "Add Wallet Balance",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 21.sp,
                        letterSpacing = 0.sp,
                        color = inkPrimary
                    ),
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusBg
                ) {
                    Text(
                        text = if (isHi) "सुरक्षित भुगतान" else "Secure Razorpay",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isHi) "वर्तमान बैलेंस:" else "Current balance:",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 13.sp,
                    color = inkMuted
                )
                Text(
                    text = currentBalance?.let { "₹${it.toInt()}" } ?: "—",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkPrimary
                )
                if (isSyncingBalance) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        strokeWidth = 1.8.dp,
                        color = primaryColor
                    )
                    Text(
                        text = syncStatusMessage?.takeIf { it.isNotBlank() }
                            ?: if (isHi) "अपडेट हो रहा है" else "Syncing",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isFirstRechargeEligible) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) colorScheme.primaryContainer.copy(alpha = 0.45f) else SaffronTint,
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                        Text(
                            text = if (isHi) "पहला रिचार्ज ऑफ़र: ₹100 कैशबैक" else "First Recharge Offer: ₹100 Cashback",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = if (isHi) "न्यूनतम रिचार्ज ₹199 · पहले सत्र पर मान्य" else "Min. recharge ₹199 · Valid on first session",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.5.sp,
                            color = inkMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Amount slabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                amounts.forEach { amt ->
                    val isSel = selectedAmount == amt
                    val slabBonus = if (isFirstRechargeEligible && amt >= 199) 100 else 0
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSel) primaryColor else softBg,
                        border = BorderStroke(
                            1.2.dp,
                            if (isSel) primaryColor else borderColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedAmount = amt }
                            .testTag("wallet_preset_$amt")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = "₹$amt",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) Color.White else inkPrimary,
                                textAlign = TextAlign.Center
                            )
                            if (slabBonus > 0) {
                                Text(
                                    text = if (isHi) "+₹$slabBonus बोनस" else "+₹$slabBonus bonus",
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSel) Color(0xFFFDEEE6) else statusFg,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Accurate Cashback & Credit Breakdown Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = insetBg,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_credit_breakdown_card")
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
                            text = if (isHi) "रिचार्ज राशि" else "Recharge Amount",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.5.sp,
                            color = inkMuted
                        )
                        Text(
                            text = "₹$selectedAmount",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = inkPrimary
                        )
                    }
                    if (bonusAmount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isHi) "पहला रिचार्ज बोनस" else "First Recharge Bonus",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 12.5.sp,
                                color = statusFg,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isHi) "+₹$bonusAmount कैशबैक" else "+₹$bonusAmount Cashback",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusFg
                            )
                        }
                    }
                    HorizontalDivider(color = borderColor)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isHi) "कुल वॉलेट क्रेडिट" else "Total Wallet Credit",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusBg
                        ) {
                            Text(
                                text = "₹$totalWalletCredit",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusFg,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                                    .testTag("wallet_total_credit_value")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isHi) "आप भुगतान करेंगे" else "You Pay",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.5.sp,
                            color = inkMuted
                        )
                        Text(
                            text = "₹$selectedAmount",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1-Tap Primary CTA
            Button(
                onClick = { triggerRecharge(com.example.utils.PreferredPaymentMethod.UPI_INTENT) },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("wallet_confirm_recharge_button")
            ) {
                Text(
                    text = if (bonusAmount > 0) {
                        if (isHi) "₹$selectedAmount दें और ₹$totalWalletCredit पाएं" else "Pay ₹$selectedAmount & Get ₹$totalWalletCredit"
                    } else {
                        if (isHi) "₹$selectedAmount का भुगतान करें" else "Pay ₹$selectedAmount"
                    },
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 1-Tap UPI Shortcuts (Google Pay & PhonePe)
            Text(
                text = if (isHi) "1-टैप UPI भुगतान" else "1-Tap UPI Shortcuts",
                fontFamily = ManropeHindFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = inkMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { triggerRecharge(com.example.utils.PreferredPaymentMethod.UPI_GPAY) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, borderColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = insetBg,
                        contentColor = inkPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wallet_upi_gpay_button")
                ) {
                    Text(
                        text = "Google Pay",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = { triggerRecharge(com.example.utils.PreferredPaymentMethod.UPI_PHONEPE) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, borderColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = insetBg,
                        contentColor = inkPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wallet_upi_phonepe_button")
                ) {
                    Text(
                        text = "PhonePe",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Secondary option for Cards, Netbanking, UPI ID
            TextButton(
                onClick = { triggerRecharge(com.example.utils.PreferredPaymentMethod.OTHER) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("wallet_other_methods_button")
            ) {
                Text(
                    text = if (isHi) "अन्य भुगतान विकल्प (कार्ड, नेटबैंकिंग, UPI आईडी)" else "Other Payment Methods (Cards, Netbanking, UPI ID)",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * 2. Bento Editorial Profile Bottom Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BentoEditorialProfileSheet(
    userName: String,
    userEmail: String,
    balanceAmount: Double?,
    freeMins: Int,
    language: String = "en",
    onDismiss: () -> Unit,
    onEditProfile: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onHelpClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onBalanceClick: () -> Unit = {}
) {
    val isEn = language != "hi"
    val isHi = language == "hi"
    
    val langLabel = when(language) {
        "hi" -> "भाषा · हिंदी"
        else -> "Language · English"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 36.dp, height = 4.dp)
            ) {}
        }
    ) {
        val context = LocalContext.current
        val haptic = LocalHapticFeedback.current
        val sheetCoroutineScope = rememberCoroutineScope()
        val sheetSnackbarHostState = remember { SnackbarHostState() }
        fun showSheetSnack(msg: String) {
            sheetCoroutineScope.launch {
                sheetSnackbarHostState.showSnackbar(msg)
            }
        }
        val userSession = remember { UserSession(context) }
        val isAuthenticated = userSession.isAuthenticatedUser()
        val globalAvatarId by com.example.utils.UserSessionViewModel.globalAvatarIdFlow.collectAsStateWithLifecycle()
        var currentAvatarId by remember(globalAvatarId, isAuthenticated) {
            mutableStateOf(if (isAuthenticated) globalAvatarId.ifBlank { userSession.getAvatarId() } else "")
        }
        val hasSelectedAvatar = isAuthenticated && currentAvatarId.startsWith("avatar_")
        val avatar = remember(currentAvatarId) { getAvatarById(currentAvatarId) }
        var showAvatarModalDialog by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
        ) {
            SnackbarHost(hostState = sheetSnackbarHostState)
            val fallbackDisplayName = if (isHi) "साधक" else "Seeker"
            val cleanDisplayName = userName.trim().takeUnless {
                it.isBlank() || it.equals("Sadhak", ignoreCase = true) || it.equals("Devotee", ignoreCase = true)
            } ?: fallbackDisplayName
            val cleanInitial = cleanDisplayName.take(1).uppercase()

            // Profile Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clickable {
                            HapticFeedbackHelper.playClick(haptic)
                            if (userSession.isAuthenticatedUser()) {
                                showAvatarModalDialog = true
                            } else {
                                showSheetSnack(
                                    if (isHi) "अवतार सेट करने के लिए कृपया पहले लॉगिन करें"
                                    else "Please sign in first to set an avatar"
                                )
                            }
                        }
                        .testTag("profile_header_avatar_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (hasSelectedAvatar) avatar.bgColor else AvatarBgSoftSaffron,
                        border = BorderStroke(2.dp, AvatarRingSaffron),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(58.dp)
                    ) {
                        if (hasSelectedAvatar) {
                            Image(
                                painter = painterResource(id = avatar.drawableRes),
                                contentDescription = if (isHi) avatar.nameHi else avatar.nameEn,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = cleanInitial,
                                    fontFamily = AppFontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AvatarRingSaffron
                                )
                            }
                        }
                    }
                    // Clean Material Rounded Edit pencil badge at the corner
                    Surface(
                        shape = CircleShape,
                        color = AvatarRingSaffron,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = if (isHi) "अवतार बदलें" else "Edit avatar",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = cleanDisplayName,
                            fontFamily = AppFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val authUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                    val resolvedEmail = userEmail.trim().ifBlank { authUser?.email?.trim().orEmpty() }
                    val resolvedPhone = userSession.getPhoneNumber().trim().ifBlank { authUser?.phoneNumber?.trim().orEmpty() }
                    val subtitleDefault = if (isHi) "देवभाषा साधक" else "Devbhasha Seeker"
                    val profileSubtitle = when {
                        resolvedEmail.isNotBlank() -> resolvedEmail
                        resolvedPhone.isNotBlank() -> resolvedPhone
                        else -> subtitleDefault
                    }
                    Text(
                        text = profileSubtitle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("profile_sheet_subtitle")
                    )
                }
            }

            // Quick 1-Tap Avatar Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isHi) "अवतार चुनें" else "Choose Avatar",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    HapticFeedbackHelper.playClick(haptic)
                                    if (userSession.isAuthenticatedUser()) {
                                        showAvatarModalDialog = true
                                    } else {
                                        showSheetSnack(
                                            if (isHi) "अवतार सेट करने के लिए कृपया पहले लॉगिन करें"
                                            else "Please sign in first to set an avatar"
                                        )
                                    }
                                }
                                .padding(horizontal = 8.dp)
                                .testTag("profile_avatar_see_all")
                        ) {
                            Text(
                                text = if (isHi) "सभी देखें ›" else "See all ›",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AvatarRingSaffron
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Default Monogram / Initials option
                        item(key = "avatar_monogram_default") {
                            val isMonogramSelected = !hasSelectedAvatar
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        HapticFeedbackHelper.playClick(haptic)
                                        if (userSession.setAvatarId("")) {
                                            currentAvatarId = ""
                                            showSheetSnack(
                                                if (isHi) "प्रारंभिक अक्षर चुना गया"
                                                else "Using initials avatar"
                                            )
                                        } else {
                                            showSheetSnack(
                                                if (isHi) "अवतार सेट करने के लिए कृपया पहले लॉगिन करें"
                                                else "Please sign in first to set an avatar"
                                            )
                                        }
                                    }
                                    .testTag("profile_avatar_monogram")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AvatarBgSoftSaffron,
                                    border = BorderStroke(
                                        width = if (isMonogramSelected) 2.5.dp else 1.dp,
                                        color = if (isMonogramSelected) AvatarRingSaffron else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            text = cleanInitial,
                                            fontFamily = AppFontFamily,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AvatarRingSaffron
                                        )
                                    }
                                }
                                if (isMonogramSelected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = AvatarRingSaffron,
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(16.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = if (isHi) "चयनित" else "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Compact circular avatar thumbnails (no raw "Avatar N" text labels)
                        items(ALL_AVATAR_OPTIONS, key = { it.id }) { opt ->
                            val isSelected = hasSelectedAvatar && (opt.id == currentAvatarId)
                            val optDescription = if (isHi) opt.nameHi else opt.nameEn
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        HapticFeedbackHelper.playClick(haptic)
                                        if (userSession.setAvatarId(opt.id)) {
                                            currentAvatarId = opt.id
                                            showSheetSnack(
                                                if (isHi) "अवतार अपडेट किया गया"
                                                else "Avatar updated"
                                            )
                                        } else {
                                            showSheetSnack(
                                                if (isHi) "अवतार सेट करने के लिए कृपया पहले लॉगिन करें"
                                                else "Please sign in first to set an avatar"
                                            )
                                        }
                                    }
                                    .testTag("profile_avatar_${opt.id}")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = opt.bgColor,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) AvatarRingSaffron else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = opt.drawableRes),
                                        contentDescription = optDescription,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                if (isSelected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = AvatarRingSaffron,
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(16.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = if (isHi) "चयनित" else "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Stats Grid (matching height via IntrinsicSize.Min + fillMaxHeight)
            val isDark = LocalDarkTheme.current
            val verifiedPillBg = if (isAuthenticated) {
                if (isDark) VerifiedSageContainerDark else VerifiedSageContainerLight
            } else {
                if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else AvatarBgWarmSand
            }
            val verifiedPillText = if (isAuthenticated) {
                if (isDark) SageGreenDark else SageGreenLight
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatBox(
                    label = if (isHi) "बैलेंस" else "BALANCE",
                    value = balanceAmount?.let { "₹${it.toInt()}" } ?: "—",
                    onClick = onBalanceClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                ProfileStatBox(
                    label = if (isHi) "फ्री मिनट" else "FREE MINS",
                    value = "$freeMins",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                ProfileStatBox(
                    label = if (isHi) "सत्यापन" else "VERIFIED",
                    value = if (isAuthenticated) {
                        if (isHi) "सत्यापित" else "Verified"
                    } else {
                        if (isHi) "लंबित" else "Pending"
                    },
                    badgeContainerColor = verifiedPillBg,
                    badgeContentColor = verifiedPillText,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("profile_verified_kpi_card")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Settings Rows
            val colorScheme = MaterialTheme.colorScheme
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    ProfileMenuRow(
                        icon = Icons.Outlined.Edit,
                        title = if (isHi) "प्रोफ़ाइल एवं जन्म विवरण बदलें" else "Edit profile & details",
                        onClick = onEditProfile
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant)
                    
                    // Language Selection
                    var showLanguageOptions by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable { showLanguageOptions = !showLanguageOptions }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.surfaceVariant,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = null,
                                    tint = colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = langLabel,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showLanguageOptions) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    // Toggle Buttons
                    AnimatedVisibility(visible = showLanguageOptions) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .padding(bottom = 11.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val languages = listOf("en" to "English", "hi" to "हिंदी")
                            languages.forEach { (code, label) ->
                                val isSelected = language == code
                                OutlinedButton(
                                    onClick = { onLanguageChange(code) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isSelected) colorScheme.primaryContainer else Color.Transparent,
                                        contentColor = if (isSelected) colorScheme.primary else colorScheme.onSurface
                                    ),
                                    border = BorderStroke(1.dp, if (isSelected) colorScheme.primary else colorScheme.outlineVariant),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = colorScheme.outlineVariant)
                    // Dark Mode Toggle Row using DataStore
                    val scope = rememberCoroutineScope()
                    val themePrefs = remember { com.example.utils.ThemePreferencesManager.getInstance(context) }
                    val isDarkTheme by themePrefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = LocalDarkTheme.current)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable {
                                HapticFeedbackHelper.playClick(haptic)
                                scope.launch {
                                    themePrefs.setDarkMode(!isDarkTheme)
                                }
                            }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.secondaryContainer,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                    contentDescription = null,
                                    tint = colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHi) "डार्क मोड (Dark Mode)" else "Appearance • ${if (isDarkTheme) "Dark" else "Light"}",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurface
                            )
                        }
                        Switch(
                            checked = isDarkTheme,
                            onCheckedChange = { checked ->
                                HapticFeedbackHelper.playClick(haptic)
                                scope.launch {
                                    themePrefs.setDarkMode(checked)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colorScheme.onPrimary,
                                checkedTrackColor = colorScheme.primary,
                                uncheckedThumbColor = colorScheme.outline,
                                uncheckedTrackColor = colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.testTag("profile_dark_mode_switch")
                        )
                    }
                    HorizontalDivider(color = colorScheme.outlineVariant)
                    ProfileMenuRow(icon = Icons.AutoMirrored.Outlined.HelpOutline, title = if (isHi) "सहायता एवं समर्थन" else "Help & support", onClick = onHelpClick)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Log Out Button (Distinct, full-width pill-shaped outlined button with soft error border)
            OutlinedButton(
                onClick = onLogoutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.5.dp, colorScheme.error.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colorScheme.error
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isHi) "लॉग आउट" else "Log out",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // =========================================================================
        // Full Sadhak Avatar Picker Dialog (12+ Spiritual & Devotional Avatars)
        // =========================================================================
        if (showAvatarModalDialog) {
            val modalInitial = userName.trim().takeUnless {
                it.isBlank() || it.equals("Sadhak", ignoreCase = true) || it.equals("Devotee", ignoreCase = true)
            }?.take(1)?.uppercase() ?: if (isHi) "सा" else "S"
            DevbhashaAvatarPickerSheet(
                currentAvatarId = currentAvatarId,
                onDismiss = { showAvatarModalDialog = false },
                onAvatarSelected = { newAvatarId ->
                    if (userSession.setAvatarId(newAvatarId)) {
                        currentAvatarId = newAvatarId
                        showAvatarModalDialog = false
                        showSheetSnack(
                            if (newAvatarId.isBlank()) {
                                if (isHi) "प्रारंभिक अक्षर सहेजा गया" else "Initials avatar saved"
                            } else {
                                if (isHi) "अवतार सफलतापूर्वक सहेजा गया" else "Avatar saved successfully"
                            }
                        )
                    } else {
                        showAvatarModalDialog = false
                        showSheetSnack(
                            if (isHi) "अवतार सेट करने के लिए कृपया पहले लॉगिन करें"
                            else "Please sign in first to set an avatar"
                        )
                    }
                },
                isHindi = isHi,
                userInitial = modalInitial
            )
        }
    }
}

@Composable
private fun ProfileStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    badgeContainerColor: Color? = null,
    badgeContentColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val isBadgeValue = badgeContainerColor != null && badgeContentColor != null
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surfaceVariant,
        modifier = modifier.then(
            if (onClick != null) {
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onClick() }
            } else {
                Modifier
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isBadgeValue) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeContainerColor,
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    Text(
                        text = value,
                        fontFamily = com.example.ui.theme.ManropeHindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            } else {
                Text(
                    text = value,
                    fontFamily = com.example.ui.theme.ManropeHindFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                letterSpacing = 0.5.sp,
                color = colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = colorScheme.surfaceVariant,
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isDestructive) colorScheme.error else colorScheme.onSurface,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDestructive) colorScheme.error else colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        if (!isDestructive) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}


/**
 * 3. Book a Pro Bottom Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BentoEditorialBookingSheet(
    sadhaks: List<SadhakItem>,
    onDismiss: () -> Unit,
    onRequestBooking: (SadhakItem) -> Unit
) {
    var selectedSadhak by remember { mutableStateOf(sadhaks.firstOrNull()) }

    val colorScheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = colorScheme.outlineVariant,
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 36.dp, height = 4.dp)
            ) {}
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
        ) {
            Text(
                text = "Book a pro",
                fontFamily = AppFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            val displayList = sadhaks

            if (displayList.isEmpty()) {
                Text(
                    text = "No Sadhaks are currently available",
                    fontSize = 12.sp,
                    fontStyle = FontStyle.Italic,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                )
            } else {
                if (selectedSadhak == null && displayList.isNotEmpty()) {
                    selectedSadhak = displayList.first()
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayList.take(3).forEach { sadhak ->
                        val isSel = selectedSadhak?.id == sadhak.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) colorScheme.primaryContainer.copy(alpha = 0.35f) else colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (isSel) colorScheme.primary else colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedSadhak = sadhak }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                com.example.ui.components.SadhakAvatar(
                                    sadhak = sadhak,
                                    isHindi = false,
                                    size = 38.dp,
                                    borderColor = null,
                                    borderWidth = 0.dp,
                                    backgroundColor = colorScheme.tertiary,
                                    initialTextColor = Color.White,
                                    initialFontSize = 14.sp,
                                    showOnlineBadge = false
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sadhak.nameEn,
                                        fontFamily = AppFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = sadhak.titleEn,
                                        fontSize = 11.sp,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }

                                val rateStr = if (sadhak.chatPricePerMin > 0) "₹${sadhak.chatPricePerMin}/m" else if (sadhak.callPricePerMin > 0) "₹${sadhak.callPricePerMin}/m" else ""
                                if (rateStr.isNotEmpty()) {
                                    Text(
                                        text = rateStr,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface
                                    )
                                }

                                // Tick
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSel) colorScheme.primary else Color.Transparent,
                                    border = BorderStroke(1.5.dp, if (isSel) colorScheme.primary else colorScheme.outline),
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isSel) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = colorScheme.onPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        selectedSadhak?.let { onRequestBooking(it) }
                    }
            ) {
                Text(
                    text = "Request booking",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 13.dp)
                )
            }
        }
    }
}

/**
 * Poochho Consultation Sheet (Tile 01):
 * User can explain any kind of problem (typed or spoken) and consult with a Sadhak via Chat or Voice Call.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoochhoProblemConsultSheet(
    sadhaks: List<SadhakItem>,
    onStartChat: (SadhakItem, String) -> Unit,
    onStartCall: (SadhakItem, String) -> Unit,
    onDismiss: () -> Unit,
    initialCategory: String? = null,
    isHindi: Boolean = false,
    language: String = if (isHindi) "hi" else "en"
) {
    var problemText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(initialCategory ?: "करियर / व्यापार") }
    var selectedSadhak by remember(sadhaks) { mutableStateOf<SadhakItem?>(sadhaks.firstOrNull()) }
    val poochhoScope = rememberCoroutineScope()
    val poochhoSnackbarHostState = remember { SnackbarHostState() }
    fun showPoochhoSnack(msg: String) {
        poochhoScope.launch {
            poochhoSnackbarHostState.showSnackbar(msg)
        }
    }

    val quickProblems = listOf(
        "करियर / व्यापार",
        "विवाह / संबंध",
        "स्वास्थ्य / शांति",
        "मार्गदर्शन / ग्रह दोष",
        "पारिवारिक क्लेश",
        "साधना / मंत्र"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = BorderMedium,
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 36.dp, height = 4.dp)
            ) {}
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            SnackbarHost(hostState = poochhoSnackbarHostState)
            // Header: "Poochho · 01"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isHindi) "पूछा (Poocha)" else "Poocha",
                            fontFamily = AppFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "01 · पूछा",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "अपनी किसी भी समस्या का समाधान पाएं — Sadhak से चैट अथवा वॉइस कॉल द्वारा",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Category Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(quickProblems, key = { it }) { cat ->
                    val isSelected = selectedCategory == cat
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.onSurface else BorderLight),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                selectedCategory = cat
                                if (problemText.isBlank()) {
                                    problemText = "$cat से संबंधित समस्या का परामर्श चाहिए..."
                                }
                            }
                    ) {
                        Text(
                            text = cat,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Problem Input Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    OutlinedTextField(
                        value = problemText,
                        onValueChange = { problemText = it },
                        placeholder = {
                            Text(
                                text = "अपनी समस्या या प्रश्न यहाँ लिखें या माइक दबाकर बोलें...",
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                    )

                    if (problemText.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = "मिटाएं",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable { problemText = "" }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sadhak Selection Row
            Text(
                text = "परामर्श हेतु Sadhak चुनें:",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(sadhaks, key = { it.id }) { sadhak ->
                    val isSelected = selectedSadhak?.id == sadhak.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, if (isSelected) MaterialTheme.colorScheme.onSurface else BorderLight),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedSadhak = sadhak }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            com.example.ui.components.SadhakAvatar(
                                sadhak = sadhak,
                                isHindi = isHindi,
                                size = 36.dp,
                                borderColor = if (sadhak.isOnline) Saffron else null,
                                borderWidth = if (sadhak.isOnline) 2.dp else 0.dp,
                                backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                                initialTextColor = MaterialTheme.colorScheme.onSurface,
                                initialFontSize = 13.sp,
                                showOnlineBadge = true,
                                onlineBadgeSize = 9.dp,
                                onlineBadgeColor = Saffron,
                                onlineBadgeBorderWidth = 1.5.dp
                            )

                            Column {
                                Text(
                                    text = sadhak.nameEn,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val sadhakRate = if (sadhak.chatPricePerMin > 0) "₹${sadhak.chatPricePerMin}/min" else if (sadhak.callPricePerMin > 0) "₹${sadhak.callPricePerMin}/min" else ""
                                Text(
                                    text = if (sadhakRate.isNotEmpty()) "$sadhakRate · ${sadhak.rating}" else "${sadhak.rating}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Dual CTA Buttons: Chat & Voice Call
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Primary: Chat (Solid Saffron)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Saffron,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val active = selectedSadhak ?: sadhaks.firstOrNull()
                            if (active != null) {
                                onStartChat(active, problemText)
                                onDismiss()
                            } else {
                                showPoochhoSnack(
                                    if (isHindi) "अभी कोई साधक ऑनलाइन नहीं है, कृपया थोड़ी देर बाद प्रयास करें" else "No Sadhak is currently online. Please try again shortly."
                                )
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Chat,
                            contentDescription = "Chat",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val activeForChat = selectedSadhak ?: sadhaks.firstOrNull()
                        val chatPrice = activeForChat?.chatPricePerMin ?: 0
                        val chatLabel = if (isHindi) {
                            if (chatPrice > 0) "चैट (₹$chatPrice/मि)" else "चैट"
                        } else {
                            if (chatPrice > 0) "Chat (₹$chatPrice/min)" else "Chat"
                        }
                        Text(
                            text = chatLabel,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // Secondary: Call (Surface + OnSurface border)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            val active = selectedSadhak ?: sadhaks.firstOrNull()
                            if (active != null) {
                                onStartCall(active, problemText)
                                onDismiss()
                            } else {
                                showPoochhoSnack(
                                    if (isHindi) "अभी कोई साधक ऑनलाइन नहीं है, कृपया थोड़ी देर बाद प्रयास करें" else "No Sadhak is currently online. Please try again shortly."
                                )
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Phone,
                            contentDescription = "Call",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val active = selectedSadhak ?: sadhaks.firstOrNull()
                        val callPrice = active?.callPricePerMin ?: 0
                        val callLabel = if (isHindi) {
                            if (callPrice > 0) "कॉल (₹$callPrice/मि)" else "कॉल"
                        } else {
                            if (callPrice > 0) "Call (₹$callPrice/min)" else "Call"
                        }
                        Text(
                            text = callLabel,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * Dream Quick Recorder Sheet (Tile 02):
 * User can save dream (written or voice recorder) and ask a sadhak for interpretation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DreamQuickRecorderSheet(
    userId: String,
    userName: String,
    onSaveDream: (String, String) -> Unit,
    onAskSadhak: (String) -> Unit,
    onOpenJournal: () -> Unit,
    onDismiss: () -> Unit,
    isHindi: Boolean = false,
    language: String = if (isHindi) "hi" else "en"
) {
    var mode by remember { mutableStateOf("write") } // "write" or "voice"
    var dreamText by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("शुभ (Shubh)") }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var isSaving by remember { mutableStateOf(false) }
    var toastNote by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    // Voice record timer
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording && recordingSeconds < 120) {
                delay(1000L)
                recordingSeconds += 1
            }
        }
    }

    val moodTags = listOf(
        "शुभ (Shubh)",
        "चेतावनी (Warning)",
        "मुक्ति (Peace)",
        "रहस्यमय (Mystic)",
        "नदी / प्रकृति"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = BorderMedium,
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 36.dp, height = 4.dp)
            ) {}
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Header: "Dreams · 02"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Dreams",
                            fontFamily = AppFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "02 · Interpret messages",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "सपना दर्ज करें और Sadhak से उसका आध्यात्मिक अर्थ व फल जानें",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(48.dp).clickable { onDismiss() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Write Input Field
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    OutlinedTextField(
                        value = dreamText,
                        onValueChange = { dreamText = it },
                        placeholder = {
                            Text(
                                text = "सपने में क्या देखा? (उदा. पावन नदी, मंदिर के शिखर, सफेद अश्व अथवा उड़ते हुए दृश्य)...",
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(95.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${dreamText.length} अक्षर",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (dreamText.isNotBlank()) {
                            Text(
                                text = "हटाएं (Clear)",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable { dreamText = "" }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mood Tags
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(moodTags, key = { it }) { tag ->
                    val isSelected = selectedTag == tag
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.onSurface else BorderLight),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selectedTag = tag }
                    ) {
                        Text(
                            text = tag,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Two Action Buttons:
            // 1. Save Dream (Secondary)
            // 2. Ask Sadhak for Meaning (Primary - Solid Saffron)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Secondary: Save Dream
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            val textToSave = dreamText.trim().ifBlank { "शुभ स्वप्न" }
                            onSaveDream(textToSave, selectedTag)
                            onDismiss()
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "सपना सहेजें",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Primary: Ask Sadhak (Solid Saffron)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Saffron,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val textToAsk = dreamText.trim().ifBlank { "सपने का अर्थ व समाधान बताएं" }
                            onAskSadhak(textToAsk)
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Chat,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sadhak से अर्थ पूछें",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Open Community Dreams Shortcut
            TextButton(
                onClick = {
                    onOpenJournal()
                    onDismiss()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "सामुदायिक स्वप्न देखें (Community Dreams) →",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
