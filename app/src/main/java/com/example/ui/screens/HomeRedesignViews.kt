package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.models.getAvatarDrawableRes
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.UserSession
import com.example.utils.UserSessionViewModel
import com.example.utils.localizedString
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
internal fun rememberPressScaleModifier(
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
 * 1. Compact Editorial Header: sacred emblem + greeting / user first name,
 * right-aligned Wallet chip, Notification bell icon, and Profile avatar (48.dp touch targets).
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
    val authUser = remember { runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() }
    val isAuthenticated = userSession.isAuthenticatedUser() ||
        (authUser != null && authUser.uid.isNotBlank() && authUser.uid != "guest_explorer")

    val cleanFirstName = if (isAuthenticated) {
        userName.trim().takeUnless {
            it.isBlank() || it.equals("Devotee", ignoreCase = true) ||
                it.equals("Sadhak", ignoreCase = true) || it.equals("Guest", ignoreCase = true) ||
                it == "अतिथि"
        }?.substringBefore(" ")?.trim().orEmpty()
    } else ""

    val greetingLabel = context.localizedString(R.string.home_redesign_greeting, isHindi)
    val displayUserLabel = if (!isAuthenticated) {
        context.localizedString(R.string.home_redesign_guest, isHindi)
    } else {
        cleanFirstName.ifBlank { context.localizedString(R.string.home_redesign_seeker, isHindi) }
    }

    val currentAvatarId by UserSessionViewModel.globalAvatarIdFlow.collectAsStateWithLifecycle()
    val hasSelectedAvatar = isAuthenticated && currentAvatarId.startsWith("avatar_")

    val primaryColor = colorScheme.primary
    val headerBg = colorScheme.background
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val borderColor = colorScheme.outlineVariant
    val inkPrimary = colorScheme.onBackground
    val inkMuted = colorScheme.onSurfaceVariant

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(primaryColor.copy(alpha = if (isDark) 0.16f else 0.09f))
                    )
                    Surface(
                        shape = CircleShape,
                        color = cardBg,
                        border = BorderStroke(1.25.dp, primaryColor.copy(alpha = 0.25f)),
                        shadowElevation = if (isDark) 0.dp else 2.dp,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_devbhasha_new_logo),
                            contentDescription = context.localizedString(R.string.home_redesign_brand_cd, isHindi),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = greetingLabel,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = inkMuted,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = displayUserLabel,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_brand_title")
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .then(rememberPressScaleModifier(onClick = onWalletClick))
                        .testTag("home_wallet_chip"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        shadowElevation = if (isDark) 0.dp else 1.dp,
                        modifier = Modifier.height(36.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = context.localizedString(R.string.home_redesign_wallet_cd, isHindi),
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = balanceAmount?.let { "₹${it.toInt()}" } ?: if (!isAuthenticated) "₹0" else "—",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = inkPrimary
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onNotificationClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_notification_button")
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = context.localizedString(R.string.home_redesign_notifications_cd, isHindi),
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
                        color = colorScheme.primaryContainer,
                        border = BorderStroke(1.5.dp, primaryColor),
                        modifier = Modifier.size(36.dp)
                    ) {
                        if (hasSelectedAvatar) {
                            val avatarRes = remember(currentAvatarId) { getAvatarDrawableRes(currentAvatarId) }
                            Image(
                                painter = painterResource(id = avatarRes),
                                contentDescription = context.localizedString(R.string.home_redesign_profile_cd, isHindi),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = displayUserLabel.take(1).uppercase(Locale.ENGLISH),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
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
 * 2. Search Pill filtering topics & live Sadhaks with Clear control.
 */
@Composable
fun EditorialSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val inkPrimary = colorScheme.onSurface
    val inkMuted = colorScheme.onSurfaceVariant
    val primaryColor = colorScheme.primary
    val borderColor = colorScheme.outlineVariant

    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        border = BorderStroke(
            1.dp,
            if (query.isNotBlank()) primaryColor.copy(alpha = 0.55f) else borderColor
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .heightIn(min = 52.dp)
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
                contentDescription = context.localizedString(R.string.home_redesign_search_cd, isHindi),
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
                        text = context.localizedString(R.string.home_redesign_search_hint, isHindi),
                        style = MaterialTheme.typography.bodyMedium.copy(color = inkMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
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
                        contentDescription = context.localizedString(R.string.home_redesign_clear_search_cd, isHindi),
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

