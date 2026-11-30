package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.pressFeedback
import com.example.ui.models.SadhakItem
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

internal object HomeV2Colors {
    val Saffron: Color = com.example.ui.theme.SaffronPrimary
    val SaffronDark: Color = com.example.ui.theme.SaffronDark
    val SaffronDeep: Color = com.example.ui.theme.SaffronDeep
    val SaffronLight: Color = com.example.ui.theme.SaffronSurface
    val Gold: Color = Color(0xFFD4A84F)
    val Cream: Color = Color(0xFFFAF6EA)
    val TextDark: Color = com.example.ui.theme.SlateDark
    val TextSoft: Color = com.example.ui.theme.SlateLight
    val PillTint: Color = com.example.ui.theme.SaffronContainer
    val PillText: Color = com.example.ui.theme.SaffronDeep
    val Online: Color = Color(0xFF1F9D55)
}

private fun homeLangCode(language: String, isHindi: Boolean): String {
    return if (isHindi || language.equals("hi", ignoreCase = true)) "hi" else "en"
}

private fun tr(code: String, hi: String, hgl: String, en: String): String {
    return when (code) {
        "hi" -> hi
        "hgl" -> hgl
        else -> en
    }
}

private data class HomeTodayInfo(
    val dayNumber: String,
    val monthYear: String,
    val weekday: String,
    val tithi: String,
    val nakshatra: String,
    val muhurat: String,
    val tag: String
)

private fun homeTodayInfo(code: String): HomeTodayInfo {
    val cal = Calendar.getInstance()
    val locale = if (code == "hi") Locale.forLanguageTag("hi-IN") else Locale.ENGLISH
    val dayNumber = java.text.SimpleDateFormat("dd", Locale.ENGLISH).format(cal.time)
    val monthYear = java.text.SimpleDateFormat("MMM yyyy", locale).format(cal.time)
    val weekday = java.text.SimpleDateFormat("EEEE", locale).format(cal.time)

    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH)
    val d = cal.get(Calendar.DAY_OF_MONTH)

    return if (y == 2026 && m == Calendar.OCTOBER && d in 11..20) {
        val navDay = d - 10
        HomeTodayInfo(
            dayNumber = dayNumber,
            monthYear = monthYear,
            weekday = weekday,
            tithi = tr(code, "नवरात्रि • दिवस $navDay", "Navratri • Day $navDay", "Navratri • Day $navDay"),
            nakshatra = tr(code, "माँ शैलपुत्री पूजा", "Maa Shailputri Puja", "Maa Shailputri Puja"),
            muhurat = tr(code, "अभिजीत: 11:45 - 12:35", "Abhijit: 11:45 - 12:35", "Abhijit: 11:45 - 12:35"),
            tag = tr(code, "पवित्र पर्व", "Pavitra Parva", "Auspicious Festival")
        )
    } else {
        HomeTodayInfo(
            dayNumber = dayNumber,
            monthYear = monthYear,
            weekday = weekday,
            tithi = tr(code, "शुक्ल दशमी", "Shukla Dashami", "Shukla Dashami"),
            nakshatra = tr(code, "अनुराधा नक्षत्र", "Anuradha Nakshatra", "Anuradha Nakshatra"),
            muhurat = tr(code, "अभिजीत: 11:48 - 12:36", "Abhijit: 11:48 - 12:36", "Abhijit: 11:48 - 12:36"),
            tag = tr(code, "दैनिक पंचांग", "Dainik Panchang", "Daily Panchang")
        )
    }
}

/**
 * Redesigned Sacred Editorial Home Header:
 * - Atmospheric solar-mandala radial canvas backdrop with warm parchment fade
 * - Editorial Masthead with Greeting / Brand crest, Wallet Capsule, Theme Toggle, and Profile Avatar
 * - Integrated Search Slot + Manuscript Today's Panchang Banner
 */
@Composable
fun HomeV2Header(
    userName: String,
    balanceAmount: Double?,
    language: String,
    isHindi: Boolean,
    onBalanceClick: () -> Unit,
    onAddMoneyClick: () -> Unit,
    onProfileClick: () -> Unit,
    onTodayClick: () -> Unit,
    modifier: Modifier = Modifier,
    searchBar: (@Composable () -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val themePrefs = remember { com.example.utils.ThemePreferencesManager.getInstance(context) }
    val isDarkTheme by themePrefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = LocalDarkTheme.current)
    val colorScheme = MaterialTheme.colorScheme

    val userSession = remember { com.example.utils.UserSession(context) }
    val authUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
    val isAuthenticated = userSession.isAuthenticatedUser() ||
        (authUser != null && authUser.uid.isNotBlank() && authUser.uid != "guest_explorer")
    val code = homeLangCode(language, isHindi)
    val cleanUserName = if (isAuthenticated) {
        userName.trim().takeUnless {
            it.isBlank() ||
                it.equals("Devotee", ignoreCase = true) ||
                it.equals("Sadhak", ignoreCase = true) ||
                it.equals("Guest", ignoreCase = true) ||
                it == "अतिथि"
        }
            ?: authUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: authUser?.email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }
            ?: authUser?.phoneNumber?.trim()?.takeIf { it.isNotBlank() }
            ?: ""
    } else {
        ""
    }

    val haloRingColor = colorScheme.primary.copy(alpha = if (isDarkTheme) 0.14f else 0.12f)
    val goldAccentColor = HomeV2Colors.Gold.copy(alpha = if (isDarkTheme) 0.18f else 0.22f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colorScheme.primaryContainer.copy(alpha = if (isDarkTheme) 0.48f else 0.72f),
                        colorScheme.surfaceContainerLow,
                        colorScheme.background
                    )
                )
            )
            .drawBehind {
                // Sacred geometry solar rings in top-right corner for depth
                val center = Offset(size.width * 0.88f, size.height * 0.14f)
                drawCircle(
                    color = haloRingColor,
                    radius = size.width * 0.36f,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawCircle(
                    color = goldAccentColor,
                    radius = size.width * 0.24f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            .padding(bottom = 12.dp)
    ) {
        // Editorial Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isAuthenticated && cleanUserName.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colorScheme.primary)
                        )
                        Text(
                            text = tr(code, "हरि ॐ • शुभ दर्शन", "Hari Om • Namaste", "HARI OM • NAMASTE"),
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = cleanUserName,
                        fontFamily = AppFontFamily,
                        fontSize = 21.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_user_name")
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colorScheme.primary)
                        )
                        Text(
                            text = "Devbhasha",
                            fontFamily = AppFontFamily,
                            fontSize = 21.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onBackground
                        )
                    }
                    Text(
                        text = tr(code, "वैदिक ज्ञान एवं आध्यात्मिक संवाद", "Vedic Wisdom & Guidance", "Vedic Wisdom & Spiritual Guidance"),
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sculpted Wallet Capsule
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.28f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .height(42.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .pressFeedback(onClick = onBalanceClick)
                        .testTag("home_wallet_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = balanceAmount?.let { "₹${it.toInt()}" } ?: "—",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(colorScheme.primary, HomeV2Colors.SaffronDeep)
                                    )
                                )
                                .clickable { onAddMoneyClick() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add money",
                                tint = colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // Light / Dark Theme Quick Toggle Button
                Surface(
                    shape = CircleShape,
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .pressFeedback(
                            onClick = {
                                com.example.utils.HapticFeedbackHelper.playClick(haptic)
                                scope.launch {
                                    themePrefs.toggleDarkMode()
                                }
                            }
                        )
                        .testTag("home_theme_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = if (isDarkTheme) "Switch to Light Theme" else "Switch to Dark Theme",
                            tint = if (isDarkTheme) HomeV2Colors.Gold else colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Profile Avatar Button
                val currentAvatarId by com.example.utils.UserSessionViewModel.globalAvatarIdFlow.collectAsState()
                val hasSelectedAvatar = isAuthenticated && currentAvatarId.startsWith("avatar_")
                Surface(
                    shape = CircleShape,
                    color = colorScheme.primaryContainer,
                    border = BorderStroke(1.5.dp, colorScheme.primary),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .pressFeedback(onClick = onProfileClick)
                        .testTag("home_profile_button")
                ) {
                    if (hasSelectedAvatar) {
                        val avatarDrawableRes = remember(currentAvatarId) {
                            com.example.ui.models.getAvatarDrawableRes(currentAvatarId)
                        }
                        Image(
                            painter = painterResource(id = avatarDrawableRes),
                            contentDescription = "Profile Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = (cleanUserName.ifBlank { "U" }).take(1).uppercase(),
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Search Bar Slot
        if (searchBar != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                searchBar()
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Today's Panchang & Puja Hero Card
        HomeV2TodayCard(
            code = code,
            onClick = onTodayClick,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}

@Composable
fun HomeV2TodayBanner(
    language: String,
    isHindi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val code = homeLangCode(language, isHindi)
    HomeV2TodayCard(code = code, onClick = onClick, modifier = modifier)
}

@Composable
fun HomeV2TodayCard(code: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val info = remember(code) { homeTodayInfo(code) }
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surface,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.38f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .pressFeedback(onClick = onClick)
            .testTag("home_today_panchang_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            colorScheme.primaryContainer.copy(alpha = if (isDark) 0.28f else 0.42f),
                            colorScheme.surface,
                            colorScheme.surface
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Editorial Vedic Almanac Date Block
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.2.dp, colorScheme.primary.copy(alpha = 0.35f)),
                shadowElevation = 1.dp,
                modifier = Modifier.width(56.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 7.dp)
                ) {
                    Text(
                        text = info.monthYear.take(3).uppercase(),
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorScheme.primary,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = info.dayNumber,
                        fontFamily = AppFontFamily,
                        fontSize = 21.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = info.weekday.take(3).uppercase(),
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Central Panchang Manuscript Details
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colorScheme.secondaryContainer,
                        border = BorderStroke(0.8.dp, colorScheme.secondary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = info.tag,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = info.tithi,
                        fontFamily = AppFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = info.nakshatra,
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "✦",
                        fontSize = 9.sp,
                        color = colorScheme.primary
                    )
                    Text(
                        text = info.muhurat,
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Action Chevron Pill
            Surface(
                shape = CircleShape,
                color = colorScheme.primary,
                shadowElevation = 2.dp,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "View Panchang",
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Interactive "Ask a Question / Poochho" CTA Banner Card
 * Redesigned with warm copper-saffron depth, sacred concentric arcs, and high-contrast input prompt.
 */
@Composable
fun HomeV2AskCard(
    onAskClick: () -> Unit,
    language: String,
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val code = homeLangCode(language, isHindi)
    val remoteConfig by com.example.utils.RemoteConfigManager.configState.collectAsState()
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFDF5E18),
                        Color(0xFFB33E08),
                        Color(0xFF7D2804)
                    )
                )
            )
            .drawBehind {
                val arcCenter = Offset(size.width * 0.92f, size.height * 0.18f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.09f),
                    radius = size.width * 0.34f,
                    center = arcCenter
                )
                drawCircle(
                    color = Color(0xFFFFD584).copy(alpha = 0.16f),
                    radius = size.width * 0.22f,
                    center = arcCenter,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            .pressFeedback(onClick = onAskClick)
            .testTag("home_poochho_ask_card")
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFFE09E),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tr(code, "पूछो • त्वरित वैदिक मार्गदर्शन", "Poochho • Quick Guidance", remoteConfig.poochhoCardBadge),
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.3.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = tr(code, "मन में कोई प्रश्न या उलझन है?", "Mann mein koi sawaal hai?", remoteConfig.poochhoCardTitle),
                fontFamily = AppFontFamily,
                fontSize = 21.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tr(
                    code,
                    "अपनी समस्या लिखें और अनुभवी साधकों से व्यक्तिगत वैदिक समाधान प्राप्त करें",
                    "Apni samasya likhein aur samadhan paayein",
                    remoteConfig.poochhoCardSubtitle
                ),
                fontFamily = ManropeHindFontFamily,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = Color.White.copy(alpha = 0.92f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(code, "यहाँ अपना प्रश्न लिखें...", "Yahan apna sawaal likhein...", remoteConfig.poochhoCardInputHint),
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(HomeV2Colors.Saffron, HomeV2Colors.SaffronDeep)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = tr(code, "पूछें", "Poochhein", "Ask"),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeV2SectionTitle(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(colorScheme.primary, colorScheme.secondary)
                        )
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    fontFamily = AppFontFamily,
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Normal,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (actionLabel != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colorScheme.primaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .pressFeedback(onClick = onAction)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = actionLabel,
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

/**
 * Life Concern Categories Row ("जीवन के प्रमुख विषय")
 * Preserves testTag("what_about_${item.id}") for all 5 categories.
 */
@Composable
fun HomeV2CategoryRow(
    onCategoryClick: (String) -> Unit,
    language: String,
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val code = homeLangCode(language, isHindi)
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current

    data class CategoryItem(
        val id: String,
        val icon: androidx.compose.ui.graphics.vector.ImageVector,
        val labelHi: String,
        val labelHgl: String,
        val labelEn: String,
        val iconBg: Color,
        val iconTint: Color
    )

    val categories = listOf(
        CategoryItem("family", Icons.Outlined.People, "परिवार", "Family", "Family", colorScheme.tertiaryContainer, colorScheme.tertiary),
        CategoryItem("wealth", Icons.Outlined.AccountBalanceWallet, "धन-संपत्ति", "Wealth", "Wealth", colorScheme.secondaryContainer, colorScheme.secondary),
        CategoryItem("health", Icons.Outlined.FavoriteBorder, "स्वास्थ्य", "Health", "Health", if (isDark) Color(0xFF451A1A) else Color(0xFFFEE2E2), if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)),
        CategoryItem("negativity", Icons.Outlined.Shield, "नकारात्मकता", "Negativity", "Negativity", if (isDark) Color(0xFF2E1E4A) else Color(0xFFEDE9FE), if (isDark) Color(0xFFC4B5FD) else Color(0xFF7C3AED)),
        CategoryItem("pitrdosh", Icons.Outlined.SelfImprovement, "पितृदोष", "Pitra Dosh", "Pitra Dosh", colorScheme.primaryContainer, colorScheme.primary)
    )

    Column(modifier = modifier.fillMaxWidth()) {
        HomeV2SectionTitle(
            title = tr(code, "जीवन के प्रमुख विषय", "Jeevan ke vishay", "Explore by Life Topic"),
            subtitle = tr(code, "विषय चुनें और प्रश्नोत्तर व वैदिक उपाय देखें", "Vishay chunein aur upaay dekhein", "Tap a topic for FAQs, remedies & guidance")
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            categories.forEach { item ->
                val label = tr(code, item.labelHi, item.labelHgl, item.labelEn)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .pressFeedback(
                            onClick = {
                                com.example.utils.HapticFeedbackHelper.playClick(haptic)
                                onCategoryClick(item.id)
                            }
                        )
                        .padding(vertical = 2.dp)
                        .testTag("what_about_${item.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colorScheme.surface,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, item.iconTint.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            item.iconBg.copy(alpha = 0.55f),
                                            colorScheme.surface
                                        )
                                    )
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize(0.64f)
                                    .clip(CircleShape)
                                    .background(item.iconBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = label,
                                    tint = item.iconTint,
                                    modifier = Modifier.fillMaxSize(0.54f)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = label,
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Online Sadhaks Section with Editorial Cards & Empty State
 */
@Composable
fun HomeV2OnlineSadhaks(
    sadhaks: List<SadhakItem>,
    onChatClick: (SadhakItem) -> Unit,
    onCallClick: (SadhakItem) -> Unit,
    onSeeAllClick: () -> Unit,
    language: String,
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val code = homeLangCode(language, isHindi)
    val online = sadhaks.filter { it.isOnline }.ifEmpty { sadhaks }
    Column(modifier = modifier.fillMaxWidth()) {
        HomeV2SectionTitle(
            title = tr(code, "उपलब्ध साधक", "Available Sadhaks", "Available Sadhaks"),
            subtitle = tr(code, "चैट या कॉल पर व्यक्तिगत वैदिक परामर्श", "Chat ya call par paramarsh", "Live 1-on-1 chat or voice consultation"),
            actionLabel = tr(code, "सभी देखें", "Sabhi dekhein", "See all"),
            onAction = onSeeAllClick
        )
        Spacer(modifier = Modifier.height(14.dp))
        if (online.isEmpty()) {
            com.example.ui.components.DevEmptyState(
                title = tr(code, "अभी कोई साधक ऑनलाइन नहीं है", "Abhi koi Sadhak online nahi hai", "No sadhaks online right now"),
                description = tr(
                    code,
                    "आप तब तक पंचांग, जप माला, स्वप्न विचार और दैनिक उपाय एक्सप्लोर कर सकते हैं।",
                    "Aap tab tak Panchang, Japa Mala aur Dreams explore kar sakte hain.",
                    "Meanwhile, explore Daily Panchang, Japa Mala, Dream Insights, or book a slot."
                ),
                modifier = Modifier.padding(horizontal = 20.dp),
                icon = Icons.Default.SelfImprovement,
                actionText = tr(code, "साधक सूची देखें", "Sadhak list dekhein", "Browse All Sadhaks"),
                onActionClick = onSeeAllClick
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(online, key = { it.id }) { sadhak ->
                    HomeV2SadhakCard(
                        sadhak = sadhak,
                        code = code,
                        onChatClick = { onChatClick(sadhak) },
                        onCallClick = { onCallClick(sadhak) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeV2SadhakCard(
    sadhak: SadhakItem,
    code: String,
    onChatClick: () -> Unit,
    onCallClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val name = if (code == "hi") sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
    val specialties = (if (code == "hi") sadhak.titleHi.ifBlank { sadhak.titleEn } else sadhak.titleEn.ifBlank { sadhak.titleHi })
        .replace(" एवं ", " • ")
        .replace(" & ", " • ")
    val expText = if (code == "hi") sadhak.experienceHi.ifBlank { sadhak.experienceEn } else sadhak.experienceEn.ifBlank { sadhak.experienceHi }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.28f)),
        shadowElevation = 3.5.dp,
        modifier = Modifier
            .width(234.dp)
            .clip(RoundedCornerShape(26.dp))
            .pressFeedback(onClick = onChatClick)
            .testTag("home_sadhak_card_${sadhak.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colorScheme.primaryContainer.copy(alpha = if (isDark) 0.24f else 0.36f),
                            colorScheme.surface,
                            colorScheme.surface
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Live Status & Rating Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.online.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, colorScheme.online.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colorScheme.online)
                        )
                        Text(
                            text = tr(code, "ऑनलाइन", "LIVE", "LIVE"),
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.online
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.6f else 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = sadhak.rating.ifBlank { "4.9" },
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            com.example.ui.components.SadhakAvatar(
                sadhak = sadhak,
                isHindi = code == "hi",
                size = 74.dp,
                borderColor = colorScheme.primary,
                borderWidth = 2.2.dp,
                backgroundColor = colorScheme.primaryContainer,
                initialTextColor = colorScheme.onPrimaryContainer,
                initialFontSize = 24.sp,
                showOnlineBadge = true,
                onlineBadgeSize = 16.dp,
                onlineBadgeColor = colorScheme.online,
                onlineBadgeBorderWidth = 2.5.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = name,
                    fontFamily = AppFontFamily,
                    fontSize = 16.5.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (sadhak.isVerified) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Verified",
                        tint = colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = specialties,
                fontFamily = ManropeHindFontFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (expText.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = expText,
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (sadhak.chatPricePerMin > 0) {
                    OutlinedButton(
                        onClick = onChatClick,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, colorScheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.35f else 0.55f),
                            contentColor = colorScheme.primary
                        ),
                        contentPadding = PaddingValues(vertical = 4.dp, horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Chat,
                            contentDescription = "Chat",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = tr(code, "चैट", "Chat", "Chat"),
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "₹${sadhak.chatPricePerMin}/m",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.primary
                            )
                        }
                    }
                }

                if (sadhak.callPricePerMin > 0) {
                    Button(
                        onClick = onCallClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HomeV2Colors.Saffron,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        contentPadding = PaddingValues(vertical = 4.dp, horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Call",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = tr(code, "कॉल", "Call", "Call"),
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "₹${sadhak.callPricePerMin}/m",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFFEF3C7)
                            )
                        }
                    }
                }
            }
        }
    }
}
