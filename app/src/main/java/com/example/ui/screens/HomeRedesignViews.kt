package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.SadhakAvatar
import com.example.ui.models.SadhakItem
import com.example.ui.models.getAvatarDrawableRes
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DeepSaffron
import com.example.ui.theme.DeepSaffronAccent
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HeroGradientEnd
import com.example.ui.theme.IvoryBg
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.ManropeHindFontFamily
import com.example.ui.theme.MutedInk
import com.example.ui.theme.OfferGradientEnd
import com.example.ui.theme.OfferGradientStart
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SaffronTint
import com.example.ui.theme.SoftContainer
import com.example.ui.theme.StatusGreenPill
import com.example.ui.theme.StatusGreenText
import com.example.ui.theme.StatusOnlineDot
import com.example.utils.TopicFaqContent
import com.example.utils.UserSession
import com.example.utils.UserSessionViewModel
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class HomeTopicChip(
    val id: String,
    val labelEn: String,
    val labelHi: String,
    val icon: ImageVector
)

val HomeLifeTopics = listOf(
    HomeTopicChip("family", "Family", "पारिवारिक", Icons.Outlined.People),
    HomeTopicChip("wealth", "Wealth", "धन-समृद्धि", Icons.Outlined.AccountBalanceWallet),
    HomeTopicChip("health", "Health", "स्वास्थ्य", Icons.Outlined.FavoriteBorder),
    HomeTopicChip("negativity", "Peace", "मानसिक शांति", Icons.Outlined.SelfImprovement),
    HomeTopicChip("pitrdosh", "Ancestors", "पितृ शांति", Icons.Outlined.LocalFireDepartment)
)

sealed interface NativeAdSlotState {
    data object Collapsed : NativeAdSlotState
    data class Loaded(
        val headline: String,
        val body: String,
        val advertiser: String,
        val ctaLabel: String,
        val onClick: () -> Unit
    ) : NativeAdSlotState
}

@Composable
private fun rememberPressScaleModifier(
    onClick: () -> Unit,
    pressedScale: Float = 0.97f,
    role: Role = Role.Button
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "editorial_press_scale"
    )
    return Modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            role = role,
            onClick = onClick
        )
}

/**
 * 1. Compact Editorial Header: small sacred emblem + "Namaste," / user first name,
 * right-aligned Wallet chip, Notification bell icon, and Profile avatar (48.dp touch targets).
 * Solid background + statusBarsPadding() protects status bar icons/clock when scrolling.
 */
@Composable
fun EditorialHomeHeader(
    userName: String,
    balanceAmount: Double?,
    isHindi: Boolean,
    onWalletClick: () -> Unit,
    onNotificationClick: () -> Unit = {},
    onProfileClick: () -> Unit,
    hasUnreadNotifications: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val userSession = remember { UserSession(context) }
    val authUser = FirebaseAuth.getInstance().currentUser
    val isAuthenticated = userSession.isAuthenticatedUser() ||
        (authUser != null && authUser.uid.isNotBlank() && authUser.uid != "guest_explorer")

    val cleanFirstName = if (isAuthenticated) {
        userName.trim().takeUnless {
            it.isBlank() || it.equals("Devotee", ignoreCase = true) ||
                it.equals("Sadhak", ignoreCase = true) || it.equals("Guest", ignoreCase = true) ||
                it == "अतिथि"
        }?.substringBefore(" ")?.trim().orEmpty()
    } else ""

    val greetingLabel = if (isHindi) "नमस्ते," else "Namaste,"
    val displayUserLabel = cleanFirstName.ifBlank { if (isHindi) "साधक" else "Seeker" }

    val currentAvatarId by UserSessionViewModel.globalAvatarIdFlow.collectAsStateWithLifecycle()
    val hasSelectedAvatar = isAuthenticated && currentAvatarId.startsWith("avatar_")

    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val headerBg = if (isDark) colorScheme.background else IvoryBg
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else CardSurface
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val inkPrimary = if (isDark) colorScheme.onBackground else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Small sacred Devbhasha emblem + personalized greeting
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = cardBg,
                    border = BorderStroke(1.dp, borderColor),
                    shadowElevation = 1.dp,
                    modifier = Modifier.size(40.dp)
                ) {
                    Image(
                        painter = painterResource(id = com.example.R.drawable.ic_devbhasha_new_logo),
                        contentDescription = if (isHindi) "देवभाषा" else "Devbhasha",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = greetingLabel,
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Normal,
                        color = inkMuted,
                        maxLines = 1
                    )
                    Text(
                        text = displayUserLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.sp,
                            color = inkPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_brand_title")
                    )
                }
            }

            // Right: Wallet chip + Notification bell + Profile avatar
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rounded wallet chip (48.dp touch target)
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .then(rememberPressScaleModifier(onClick = onWalletClick))
                        .testTag("home_wallet_chip"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        shadowElevation = 1.dp,
                        modifier = Modifier.height(36.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = if (isHindi) "वॉलेट" else "Wallet",
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = balanceAmount?.let { "+ ₹${it.toInt()}" } ?: "—",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = inkPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Notification bell (48.dp touch target)
                IconButton(
                    onClick = onNotificationClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_notification_button")
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = if (isHindi) "सूचनाएं" else "Notifications",
                            tint = inkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        if (hasUnreadNotifications) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor)
                            )
                        }
                    }
                }

                // Profile avatar (48.dp touch target)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .then(rememberPressScaleModifier(onClick = onProfileClick))
                        .testTag("home_profile_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) colorScheme.primaryContainer else SaffronTint,
                        border = BorderStroke(1.5.dp, primaryColor),
                        modifier = Modifier.size(36.dp)
                    ) {
                        if (hasSelectedAvatar) {
                            val avatarRes = remember(currentAvatarId) { getAvatarDrawableRes(currentAvatarId) }
                            Image(
                                painter = painterResource(id = avatarRes),
                                contentDescription = if (isHindi) "प्रोफ़ाइल" else "Profile",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = displayUserLabel.take(1).uppercase(Locale.ENGLISH),
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 2. Search Pill (#F3ECE0 rounded-full) filtering topics & live Sadhaks with Clear on empty match.
 */
@Composable
fun EditorialSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (isDark) colorScheme.surfaceVariant else SoftContainer
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(
            1.dp,
            if (query.isNotBlank()) primaryColor.copy(alpha = 0.45f) else Color.Transparent
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .heightIn(min = 50.dp)
            .testTag("home_search_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = if (isHindi) "खोजें" else "Search",
                tint = if (query.isNotBlank()) primaryColor else inkMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = if (isHindi) "साधक, सपने, या विषय खोजें..." else "Search Sadhaks, dreams, or topics...",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 14.sp,
                        color = inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = inkPrimary
                    ),
                    cursorBrush = SolidColor(primaryColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_search_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = if (isHindi) "साफ़ करें" else "Clear search",
                        tint = inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(10.dp))
            }
        }
    }
}

/**
 * 3. Daily Guidance Hero Card:
 * Warm gradient (#FFFDF9 -> #F3E4D2), subtle circular Canvas line-art accent, Panchang date,
 * expandable reflection quote ("Read full" / "Less"), and two quick CTAs (Share a Dream, Today's Upay).
 */
@Composable
fun DailyGuidanceHeroCard(
    isHindi: Boolean,
    onShareDreamClick: () -> Unit,
    onTodaysUpayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    val dateLabel = remember(isHindi) {
        val locale = if (isHindi) Locale.forLanguageTag("hi-IN") else Locale.ENGLISH
        SimpleDateFormat("EEE, dd MMM", locale).format(Calendar.getInstance().time)
    }

    val dailyQuote = remember(isHindi) {
        val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        if (isHindi) {
            when (dayIndex) {
                Calendar.SUNDAY -> "प्रातः शांत मन से लिया गया छोटा संकल्प पूरे दिन की दिशा को स्थिर करता है। जब भीतर कृतज्ञता होती है, तो बाहरी उतार-चढ़ाव भी सहजता से स्वीकार होते हैं और निर्णय स्पष्ट होते हैं।"
                Calendar.MONDAY -> "मन को शांत रखने के लिए कठिन साधना आवश्यक नहीं; दिन में कुछ क्षण मौन श्वास और विनम्र वाणी ही सबसे सरल अभ्यास हैं। यही स्थिरता घर और कार्य में संतुलन लाती है।"
                Calendar.TUESDAY -> "कठिन परिस्थिति में भय नहीं, धैर्य और स्पष्टता ही सच्चा सहारा है। आज किसी एक अधूरे कार्य को शांत मन से पूरा करें और अनावश्यक तुलना से स्वयं को मुक्त रखें।"
                Calendar.WEDNESDAY -> "सही प्रश्न पूछना समाधान की पहली सीढ़ी है। बोलने से पहले दो क्षण रुकना और ध्यान से सुनना, आपसी रिश्तों और मन की शांति दोनों को गहराई देता है।"
                Calendar.THURSDAY -> "जिन बड़ों और गुरुओं से हमें संस्कार मिले, उनका मौन आभार मन को नम्र और स्थिर बनाता है। आज कृतज्ञता के साथ एक सरल कर्तव्य निभाना ही सबसे सुंदर उपासना है।"
                Calendar.FRIDAY -> "घर में मधुर वाणी और स्वच्छ वातावरण ही सच्ची समृद्धि का आरंभ है। संध्या समय कुछ क्षण दीप प्रकाश में शांत बैठें और दिन भर की अच्छी बातों को स्मरण करें।"
                else -> "विश्राम और स्वाध्याय मन को नई स्पष्टता देते हैं। रात को सोने से पहले अनावश्यक चिंताओं को विराम दें और सरल मंत्र या शांत श्वास के साथ निद्रा का स्वागत करें।"
            }
        } else {
            when (dayIndex) {
                Calendar.SUNDAY -> "A quiet morning intention steadies the entire day. When gratitude anchors the mind, passing ups and downs feel easier to meet with clarity, calm speech, and grounded judgment."
                Calendar.MONDAY -> "Steadiness does not ask for complex rituals. A few quiet breaths before responding and gentle words at home carry more real strength than rushed effort."
                Calendar.TUESDAY -> "In uncertain moments, patience serves better than urgency. Complete one pending responsibility with steady focus today and let go of unnecessary comparison."
                Calendar.WEDNESDAY -> "Good guidance begins with listening. Pausing for two breaths before speaking brings warmth to family conversations and clarity to difficult choices."
                Calendar.THURSDAY -> "Remembering elders and teachers with quiet gratitude softens the heart and strengthens belonging. Honoring one simple duty today is its own form of practice."
                Calendar.FRIDAY -> "Harmony begins with an unhurried tone and a calm home corner. Spend a few quiet minutes beside an evening lamp recalling what went well today."
                else -> "Rest restores discernment. Set screens aside slightly earlier tonight, soften lingering worries, and welcome sleep with calm, even breathing."
            }
        }
    }

    val startBg = if (isDark) colorScheme.surfaceContainerLow else CardSurface
    val endBg = if (isDark) colorScheme.surfaceContainerHigh else HeroGradientEnd
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val accentColor = if (isDark) colorScheme.primary else DeepSaffronAccent
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = startBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("home_daily_guidance_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = listOf(startBg, endBg)))
        ) {
            // Subtle line-art circular accent
            Canvas(modifier = Modifier.matchParentSize()) {
                val center = Offset(size.width * 0.92f, size.height * 0.16f)
                val lineColor = primaryColor.copy(alpha = if (isDark) 0.14f else 0.11f)
                drawCircle(
                    color = lineColor,
                    radius = size.width * 0.28f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = lineColor.copy(alpha = lineColor.alpha * 0.7f),
                    radius = size.width * 0.18f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = lineColor.copy(alpha = lineColor.alpha * 0.5f),
                    radius = size.width * 0.08f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) colorScheme.primaryContainer else SaffronTint,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = if (isHindi) "दैनिक मार्गदर्शन" else "DAILY GUIDANCE",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (isHindi) 0.sp else 0.8.sp,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = dateLabel,
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = inkMuted
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = dailyQuote,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 18.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.Normal,
                        fontStyle = FontStyle.Normal,
                        letterSpacing = 0.sp,
                        color = inkPrimary
                    ),
                    maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )

                TextButton(
                    onClick = { isExpanded = !isExpanded },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("home_quote_expand_button")
                ) {
                    Text(
                        text = when {
                            isExpanded && isHindi -> "कम पढ़ें"
                            isExpanded -> "Less"
                            isHindi -> "पूरा पढ़ें"
                            else -> "Read full"
                        },
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onShareDreamClick,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = if (isDark) colorScheme.onPrimary else Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_cta_share_dream")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bedtime,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isHindi) "सपना लिखें" else "Share a Dream",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onTodaysUpayClick,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDark) colorScheme.surface.copy(alpha = 0.6f) else CardSurface.copy(alpha = 0.85f),
                            contentColor = accentColor
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_cta_todays_upay")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Spa,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isHindi) "आज का उपाय" else "Today's Upay",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * 4. Verified Sadhaks Horizontal Carousel:
 * If online > 0 -> 240.dp cards with green dot, rating, per-min rate, and Chat CTA.
 * If 0 online -> compact single-row card with Browse button routing to Sadhaks tab.
 */
@Composable
fun EditorialOnlineSadhaksSection(
    sadhaks: List<SadhakItem>,
    isHindi: Boolean,
    onChatClick: (SadhakItem) -> Unit,
    onCallClick: (SadhakItem) -> Unit = onChatClick,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val onlineSadhaks = remember(sadhaks) { sadhaks.filter { it.isOnline } }
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val inkPrimary = if (isDark) colorScheme.onBackground else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else CardSurface
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (isHindi) "सत्यापित साधक" else "Verified Sadhaks",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.sp,
                        color = inkPrimary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (onlineSadhaks.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) colorScheme.secondaryContainer else StatusGreenPill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(StatusOnlineDot)
                            )
                            Text(
                                text = if (isHindi) "${onlineSadhaks.size} ऑनलाइन" else "${onlineSadhaks.size} Online",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText
                            )
                        }
                    }
                }
            }
            TextButton(
                onClick = onSeeAllClick,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = if (isHindi) "सभी देखें" else "See all",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (onlineSadhaks.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("home_online_sadhaks_empty_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isDark) colorScheme.surfaceVariant else SoftContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SelfImprovement,
                                contentDescription = null,
                                tint = inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isHindi) "अभी कोई साधक ऑनलाइन नहीं हैं" else "No Sadhaks online right now",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isHindi) "सत्यापित सूची देखें या स्लॉट बुक करें" else "Explore verified Sadhaks or book a slot",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 12.sp,
                                color = inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onSeeAllClick,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, primaryColor),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_sadhaks_browse_button")
                    ) {
                        Text(
                            text = if (isHindi) "देखें" else "Browse",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.testTag("home_online_sadhaks_row")
            ) {
                items(onlineSadhaks, key = { it.id }) { sadhak ->
                    EditorialSadhakCarouselCard(
                        sadhak = sadhak,
                        isHindi = isHindi,
                        onChatClick = { onChatClick(sadhak) },
                        onCallClick = { onCallClick(sadhak) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialSadhakCarouselCard(
    sadhak: SadhakItem,
    isHindi: Boolean,
    onChatClick: () -> Unit,
    onCallClick: () -> Unit
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else CardSurface
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk

    val name = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
    val specialty = if (isHindi) sadhak.titleHi.ifBlank { sadhak.titleEn } else sadhak.titleEn.ifBlank { sadhak.titleHi }
    val chatRate = sadhak.chatPricePerMin.takeIf { it > 0 } ?: 15

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = Modifier
            .width(260.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(rememberPressScaleModifier(onClick = onChatClick))
            .testTag("home_sadhak_card_${sadhak.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                SadhakAvatar(
                    sadhak = sadhak,
                    isHindi = isHindi,
                    size = 48.dp,
                    borderColor = primaryColor.copy(alpha = 0.65f),
                    borderWidth = 1.5.dp,
                    backgroundColor = if (isDark) colorScheme.primaryContainer else SaffronTint,
                    initialTextColor = primaryColor,
                    initialFontSize = 17.sp,
                    showOnlineBadge = true,
                    onlineBadgeSize = 13.dp,
                    onlineBadgeColor = StatusOnlineDot,
                    onlineBadgeBorderWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = name,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (sadhak.isVerified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = if (isHindi) "सत्यापित" else "Verified",
                                tint = StatusOnlineDot,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = specialty.ifBlank { if (isHindi) "वैदिक मार्गदर्शन" else "Vedic Guidance" },
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 12.sp,
                        color = inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) colorScheme.secondaryContainer else StatusGreenPill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = sadhak.rating.ifBlank { "4.9" },
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText
                            )
                        }
                    }
                    Text(
                        text = "₹$chatRate/min",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = primaryColor,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onCallClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Call,
                            contentDescription = null,
                            tint = if (isDark) colorScheme.onPrimary else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isHindi) "कॉल" else "Call",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) colorScheme.onPrimary else Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * 5. Featured Offer Banner (#7C2D12 -> #D9531E gradient) + Fixed-height (100.dp) NativeAd-ready slot
 * that collapses to 0.dp on load failure.
 */
@Composable
fun FeaturedOfferAndAdSlot(
    isHindi: Boolean,
    onClaimClick: () -> Unit,
    adState: NativeAdSlotState = NativeAdSlotState.Collapsed,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DeepSaffron,
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 114.dp)
                .clip(RoundedCornerShape(16.dp))
                .then(rememberPressScaleModifier(onClick = onClaimClick))
                .testTag("home_featured_offer_banner")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(DeepSaffron, Color(0xFF9A3412))
                        )
                    )
            ) {
                // Faint sacred mandala geometric watermark
                Canvas(modifier = Modifier.matchParentSize()) {
                    val center = Offset(size.width * 0.88f, size.height * 0.5f)
                    val wmColor = Color(0xFFFDEEE6).copy(alpha = 0.13f)
                    drawCircle(color = wmColor, radius = size.height * 0.72f, center = center, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = wmColor, radius = size.height * 0.52f, center = center, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = wmColor, radius = size.height * 0.30f, center = center, style = Stroke(width = 1.dp.toPx()))
                    val spokes = 12
                    for (i in 0 until spokes) {
                        val angleRad = Math.toRadians(i * (360.0 / spokes))
                        val outerX = center.x + (size.height * 0.72f * kotlin.math.cos(angleRad)).toFloat()
                        val outerY = center.y + (size.height * 0.72f * kotlin.math.sin(angleRad)).toFloat()
                        drawLine(
                            color = wmColor.copy(alpha = 0.08f),
                            start = center,
                            end = Offset(outerX, outerY),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = if (isHindi) "पहला रिचार्ज ऑफ़र" else "FIRST RECHARGE OFFER",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (isHindi) 0.sp else 1.sp,
                            color = Color(0xFFFDEEE6).copy(alpha = 0.92f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isHindi) "₹100 कैशबैक" else "₹100 Cashback",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 22.sp,
                                lineHeight = 27.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.sp,
                                color = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (isHindi) "पहले रिचार्ज पर • पहले सत्र पर मान्य" else "on your first recharge • valid on first session",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.sp,
                            color = Color(0xFFFDEEE6).copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = CardSurface,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onClaimClick)
                            .testTag("home_offer_claim_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (isHindi) "अभी लें" else "Claim Now",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepSaffron,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Fixed-height 100.dp neutral #FFFFFF NativeAdView slot with Ad badge + AdChoices,
        // collapsing to 0.dp when adState is Collapsed (onAdFailedToLoad / unconfigured).
        if (adState is NativeAdSlotState.Loaded) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clickable(onClick = adState.onClick)
                    .testTag("home_native_ad_slot")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = SoftContainer,
                                border = BorderStroke(0.8.dp, HairlineBorder)
                            ) {
                                Text(
                                    text = "Ad",
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryInk,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                            Text(
                                text = adState.advertiser,
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 11.sp,
                                color = MutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "AdChoices",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 11.sp,
                                color = MutedInk
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = adState.headline,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = adState.body,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.sp,
                            color = MutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SaffronTint,
                        border = BorderStroke(1.dp, DeepSaffron.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = adState.ctaLabel,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepSaffronAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 6. Explore by Life Topic:
 * Horizontal scrollable LazyRow of rounded pills (Hindi labels like स्वास्थ्य never truncate)
 * with inline expandable guidance card backed by TopicFaqContent.
 */
@Composable
fun EditorialLifeTopicsSection(
    topics: List<HomeTopicChip>,
    selectedTopicId: String?,
    isHindi: Boolean,
    onSelectTopic: (String?) -> Unit,
    onOpenFullTopic: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else CardSurface
    val softBg = if (isDark) colorScheme.surfaceVariant else SoftContainer
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val inkPrimary = if (isDark) colorScheme.onBackground else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .testTag("home_topics_lazy_row"),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top
        ) {
            topics.forEach { topic ->
                val isSelected = selectedTopicId == topic.id
                val label = if (isHindi) topic.labelHi else topic.labelEn
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onSelectTopic(if (isSelected) null else topic.id)
                        }
                        .padding(horizontal = 2.dp, vertical = 4.dp)
                        .testTag("what_about_${topic.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) primaryColor else cardBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) primaryColor else borderColor
                        ),
                        shadowElevation = if (isSelected) 2.dp else 1.dp,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = topic.icon,
                                contentDescription = label,
                                tint = if (isSelected) {
                                    if (isDark) colorScheme.onPrimary else Color.White
                                } else {
                                    primaryColor
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = label,
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) primaryColor else inkPrimary,
                        maxLines = 2,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val activeFaq = selectedTopicId?.let { TopicFaqContent.get(it) }
        AnimatedVisibility(
            visible = activeFaq != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            if (activeFaq != null) {
                val previewQa = activeFaq.items.firstOrNull()
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = softBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .testTag("home_topic_inline_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeFaq.titleHi,
                                style = MaterialTheme.typography.titleMedium.copy(color = inkPrimary),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = activeFaq.subtitleHi,
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 11.5.sp,
                                color = inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (previewQa != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = previewQa.question,
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = inkPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = previewQa.answer,
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = inkMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = borderColor)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { onOpenFullTopic(activeFaq.topicId) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = if (isHindi) "सभी ${activeFaq.items.size} प्रश्न देखें" else "Read all ${activeFaq.items.size} Q&As",
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 7. Two-column Bento Pillars: Sapna Vichar (warm saffron tint #FDEEE6 + live count badge)
 * and Saral Upay (sage tint #E8F4ED + done/total badge).
 */
@Composable
fun EditorialBentoPillars(
    dreamCount: Int,
    remedyDoneCount: Int,
    remedyTotalCount: Int,
    isHindi: Boolean,
    onDreamsClick: () -> Unit,
    onRemediesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk
    val saffronBg = if (isDark) colorScheme.primaryContainer.copy(alpha = 0.45f) else SaffronTint
    val saffronAccent = if (isDark) colorScheme.primary else DeepSaffron
    val sageBg = if (isDark) colorScheme.secondaryContainer.copy(alpha = 0.55f) else StatusGreenPill
    val sageAccent = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sapna Vichar Pillar
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = saffronBg,
            border = BorderStroke(1.dp, saffronAccent.copy(alpha = 0.2f)),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(22.dp))
                .then(rememberPressScaleModifier(onClick = onDreamsClick))
                .testTag("home_pillar_sapna_vichar")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (isDark) colorScheme.surface else CardSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bedtime,
                            contentDescription = null,
                            tint = saffronAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) colorScheme.surface else CardSurface
                    ) {
                        Text(
                            text = "$dreamCount",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = saffronAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Column {
                    Text(
                        text = if (isHindi) "स्वप्न विचार" else "Sapna Vichar",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            color = inkPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isHindi) "सत्यापित साधक दृष्टि" else "Verified Sadhak Drishti",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 12.sp,
                        color = inkMuted,
                        maxLines = 2
                    )
                }
            }
        }

        // Saral Upay Pillar
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = sageBg,
            border = BorderStroke(1.dp, sageAccent.copy(alpha = 0.2f)),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(22.dp))
                .then(rememberPressScaleModifier(onClick = onRemediesClick))
                .testTag("home_pillar_saral_upay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (isDark) colorScheme.surface else CardSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Spa,
                            contentDescription = null,
                            tint = sageAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) colorScheme.surface else CardSurface
                    ) {
                        Text(
                            text = "$remedyDoneCount/$remedyTotalCount",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = sageAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Column {
                    Text(
                        text = if (isHindi) "सरल उपाय" else "Saral Upay",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            color = inkPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isHindi) "दैनिक शांत साधना क्रम" else "Daily calm practices",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 12.sp,
                        color = inkMuted,
                        maxLines = 2
                    )
                }
            }
        }
    }
}
