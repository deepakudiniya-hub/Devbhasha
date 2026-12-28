package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.online
import com.example.utils.AppLocaleManager
import com.example.utils.HapticFeedbackHelper
import com.example.utils.localizedString

private data class DockTabSpec(
    val id: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val isCenterAction: Boolean = false
)

/**
 * 5-tab Floating Bottom Navigation Bar:
 * 1. Home  2. Sadhak  3. Poocha (elevated center circular medallion)  4. Dreams  5. Upay
 * Includes a subtle bottom background scrim and navigationBarsPadding() so scrolling content
 * never collides with gesture bars or the floating dock.
 */
@Composable
fun BentoEditorialDock(
    currentTab: String,
    onTabSelect: (String) -> Unit,
    hasUnreadSadhak: Boolean = false,
    onlineSadhakCount: Int = if (hasUnreadSadhak) 1 else 0,
    isHindi: Boolean = false,
    language: String = if (isHindi) "hi" else "en",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val normalizedLang = AppLocaleManager.normalize(
        if (language.isNotBlank() && language != AppLocaleManager.LANG_EN) {
            language
        } else if (isHindi) {
            AppLocaleManager.LANG_HI
        } else {
            language
        }
    )
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    val baseBg = colorScheme.background
    val dockBg = colorScheme.surfaceContainerLow.copy(alpha = 0.97f)
    val dockBorder = colorScheme.outlineVariant
    val activePillBg = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.85f)
    val primaryColor = colorScheme.primary
    val primaryDeep = colorScheme.secondary
    val onPrimaryColor = colorScheme.onPrimary
    val inactiveColor = colorScheme.onSurfaceVariant
    val centerLabelColor = colorScheme.onSurface
    val onlineDotColor = colorScheme.online

    val tabs = remember(normalizedLang) {
        listOf(
            DockTabSpec(
                id = "today",
                label = context.localizedString(R.string.dock_home, normalizedLang),
                activeIcon = Icons.Filled.Home,
                inactiveIcon = Icons.Outlined.Home
            ),
            DockTabSpec(
                id = "sadhak",
                label = context.localizedString(R.string.dock_sadhak, normalizedLang),
                activeIcon = Icons.Filled.SelfImprovement,
                inactiveIcon = Icons.Outlined.SelfImprovement
            ),
            DockTabSpec(
                id = "poocha",
                label = context.localizedString(R.string.dock_poocha, normalizedLang),
                activeIcon = Icons.Rounded.Forum,
                inactiveIcon = Icons.Rounded.Forum,
                isCenterAction = true
            ),
            DockTabSpec(
                id = "dreams",
                label = context.localizedString(R.string.dock_dreams, normalizedLang),
                activeIcon = Icons.Filled.Bedtime,
                inactiveIcon = Icons.Outlined.Bedtime
            ),
            DockTabSpec(
                id = "remedy",
                label = context.localizedString(R.string.dock_remedy, normalizedLang),
                activeIcon = Icons.Filled.Spa,
                inactiveIcon = Icons.Outlined.Spa
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        baseBg.copy(alpha = 0f),
                        baseBg.copy(alpha = 0.85f),
                        baseBg
                    )
                )
            )
            .navigationBarsPadding()
            .padding(top = 18.dp, bottom = 10.dp, start = 14.dp, end = 14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Floating sanctuary pill dock container
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = dockBg,
                border = BorderStroke(1.dp, dockBorder),
                shadowElevation = if (isDark) 12.dp else 10.dp,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    tabs.forEach { tab ->
                        if (tab.isCenterAction) {
                            Spacer(modifier = Modifier.weight(1.12f))
                        } else {
                            val isSelected = currentTab == tab.id
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val pressScale by animateFloatAsState(
                                targetValue = if (isPressed) 0.92f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "dock_scale_${tab.id}"
                            )
                            val fgColor by animateColorAsState(
                                targetValue = if (isSelected) primaryColor else inactiveColor,
                                animationSpec = tween(durationMillis = 200),
                                label = "dock_fg_${tab.id}"
                            )
                            val pillColor by animateColorAsState(
                                targetValue = if (isSelected) activePillBg else Color.Transparent,
                                animationSpec = tween(durationMillis = 220),
                                label = "dock_pill_${tab.id}"
                            )
                            val showLiveDot = tab.id == "sadhak" && onlineSadhakCount > 0

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = pressScale
                                        scaleY = pressScale
                                    }
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 54.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        role = Role.Tab,
                                        onClick = {
                                            HapticFeedbackHelper.playLightTap(haptic)
                                            onTabSelect(tab.id)
                                        }
                                    )
                                    .semantics {
                                        selected = isSelected
                                        contentDescription = if (showLiveDot) {
                                            context.localizedString(
                                                R.string.dock_online_cd,
                                                normalizedLang,
                                                tab.label,
                                                onlineSadhakCount
                                            )
                                        } else {
                                            tab.label
                                        }
                                    }
                                    .padding(vertical = 4.dp)
                                    .testTag("nav_tab_${tab.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(pillColor)
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    Box {
                                        Icon(
                                            imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                                            contentDescription = null,
                                            tint = fgColor,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        if (showLiveDot) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 4.dp, y = (-2).dp)
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(dockBg)
                                                    .padding(1.5.dp)
                                                    .clip(CircleShape)
                                                    .background(onlineDotColor)
                                                    .testTag("nav_tab_sadhak_unread_dot")
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = fgColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Elevated center Poocha sacred medallion rising above the floating dock
            val centerTab = tabs.first { it.isCenterAction }
            val centerInteraction = remember { MutableInteractionSource() }
            val centerPressed by centerInteraction.collectIsPressedAsState()
            val centerScale by animateFloatAsState(
                targetValue = if (centerPressed) 0.92f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "dock_scale_poocha"
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .graphicsLayer {
                        scaleX = centerScale
                        scaleY = centerScale
                    }
                    .minimumInteractiveComponentSize()
                    .clickable(
                        interactionSource = centerInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            HapticFeedbackHelper.playLightTap(haptic)
                            onTabSelect(centerTab.id)
                        }
                    )
                    .semantics {
                        contentDescription = centerTab.label
                    }
                    .testTag("nav_tab_poocha")
            ) {
                // Soft outer halo ring + gradient sacred medallion
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(primaryColor.copy(alpha = if (isDark) 0.22f else 0.14f))
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(3.dp, dockBg),
                        shadowElevation = 9.dp,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.background(
                                Brush.linearGradient(
                                    colors = listOf(primaryColor, primaryDeep)
                                )
                            )
                        ) {
                            Icon(
                                imageVector = centerTab.activeIcon,
                                contentDescription = null,
                                tint = onPrimaryColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = centerTab.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor.takeIf { currentTab == "poocha" } ?: centerLabelColor,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
