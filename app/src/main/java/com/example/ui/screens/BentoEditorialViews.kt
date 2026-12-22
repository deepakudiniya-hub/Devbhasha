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
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DeepSaffron
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryBg
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.ManropeHindFontFamily
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.StatusOnlineDot

private data class DockTabSpec(
    val id: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val isCenterAction: Boolean = false
)

/**
 * 5-tab Floating Bottom Navigation Bar:
 * 1. Home  2. Sadhak  3. Poocha (elevated center #C2410C circular button)  4. Dreams  5. Upay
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
    val isHi = language == "hi" || isHindi
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    val baseBg = if (isDark) colorScheme.background else IvoryBg
    val dockBg = if (isDark) {
        colorScheme.surfaceContainerLow.copy(alpha = 0.98f)
    } else {
        CardSurface.copy(alpha = 0.98f)
    }
    val dockBorder = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val onPrimaryColor = if (isDark) colorScheme.onPrimary else Color.White
    val inactiveColor = if (isDark) colorScheme.onSurfaceVariant else MutedInk
    val centerLabelColor = if (isDark) colorScheme.onSurface else PrimaryInk

    val tabs = remember(isHi) {
        listOf(
            DockTabSpec(
                id = "today",
                label = if (isHi) "होम" else "Home",
                activeIcon = Icons.Filled.Home,
                inactiveIcon = Icons.Outlined.Home
            ),
            DockTabSpec(
                id = "sadhak",
                label = if (isHi) "साधक" else "Sadhak",
                activeIcon = Icons.Filled.SelfImprovement,
                inactiveIcon = Icons.Outlined.SelfImprovement
            ),
            DockTabSpec(
                id = "poocha",
                label = if (isHi) "पूछा" else "Poocha",
                activeIcon = Icons.Outlined.LocalFireDepartment,
                inactiveIcon = Icons.Outlined.LocalFireDepartment,
                isCenterAction = true
            ),
            DockTabSpec(
                id = "dreams",
                label = if (isHi) "स्वप्न" else "Dreams",
                activeIcon = Icons.Filled.Bedtime,
                inactiveIcon = Icons.Outlined.Bedtime
            ),
            DockTabSpec(
                id = "remedy",
                label = if (isHi) "उपाय" else "Upay",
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
                        baseBg.copy(alpha = 0.88f),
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
                .widthIn(max = 440.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Floating rounded bar container
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = dockBg,
                border = BorderStroke(1.dp, dockBorder),
                shadowElevation = 10.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    tabs.forEach { tab ->
                        if (tab.isCenterAction) {
                            // Reserve balanced center slot; elevated button renders cleanly above
                            Spacer(modifier = Modifier.weight(1.1f))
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
                                animationSpec = tween(durationMillis = 180),
                                label = "dock_fg_${tab.id}"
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
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        role = Role.Tab,
                                        onClick = { onTabSelect(tab.id) }
                                    )
                                    .semantics {
                                        selected = isSelected
                                        contentDescription = if (showLiveDot) {
                                            "${tab.label}, $onlineSadhakCount online"
                                        } else {
                                            tab.label
                                        }
                                    }
                                    .padding(vertical = 6.dp)
                                    .testTag("nav_tab_${tab.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box {
                                    Icon(
                                        imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = null,
                                        tint = fgColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    if (showLiveDot) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 3.dp, y = (-2).dp)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(dockBg)
                                                .padding(1.dp)
                                                .clip(CircleShape)
                                                .background(StatusOnlineDot)
                                                .testTag("nav_tab_sadhak_unread_dot")
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = tab.label,
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 11.sp,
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

            // Elevated center Poocha action button rising above the floating bar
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
                        onClick = { onTabSelect(centerTab.id) }
                    )
                    .semantics {
                        contentDescription = centerTab.label
                    }
                    .testTag("nav_tab_poocha")
            ) {
                Surface(
                    shape = CircleShape,
                    color = primaryColor,
                    border = BorderStroke(3.dp, dockBg),
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = centerTab.activeIcon,
                            contentDescription = null,
                            tint = onPrimaryColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = centerTab.label,
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor.takeIf { currentTab == "poocha" } ?: centerLabelColor,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
