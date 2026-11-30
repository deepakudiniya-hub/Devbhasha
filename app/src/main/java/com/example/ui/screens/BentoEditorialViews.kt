package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ManropeHindFontFamily

/**
 * 4 Navigation Tabs Dock: होम, साधक, सपने, उपाय
 * White bar; the active tab sits in a light-saffron pill (home v2 design).
 */
@Composable
fun BentoEditorialDock(
    currentTab: String,
    onTabSelect: (String) -> Unit,
    hasUnreadSadhak: Boolean = true,
    isHindi: Boolean = false,
    language: String = if (isHindi) "hi" else "en",
    modifier: Modifier = Modifier
) {
    val currentLangCode = when {
        language == "hi" || isHindi -> "hi"
        language == "hgl" -> "hgl"
        else -> "en"
    }

    val colorScheme = MaterialTheme.colorScheme
    val topBorderColor = colorScheme.primary.copy(alpha = 0.22f)

    NavigationBar(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawLine(
                    color = topBorderColor,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.2.dp.toPx()
                )
            },
        containerColor = colorScheme.surfaceContainerLowest,
        tonalElevation = 2.dp
    ) {
        val tabs = listOf(
            Triple(
                "today",
                when (currentLangCode) {
                    "hi" -> "होम"
                    else -> "Home"
                },
                Pair(Icons.Filled.Home, Icons.Outlined.Home)
            ),
            Triple(
                "sadhak",
                when (currentLangCode) {
                    "hi" -> "साधक"
                    else -> "Sadhaks"
                },
                Pair(Icons.Filled.SelfImprovement, Icons.Outlined.SelfImprovement)
            ),
            Triple(
                "dreams",
                when (currentLangCode) {
                    "hi" -> "सपने"
                    "hgl" -> "Sapne"
                    else -> "Dreams"
                },
                Pair(Icons.Filled.Bedtime, Icons.Outlined.Bedtime)
            ),
            Triple(
                "remedy",
                when (currentLangCode) {
                    "hi" -> "उपाय"
                    "hgl" -> "Upaay"
                    else -> "Remedy"
                },
                Pair(Icons.Filled.AutoFixHigh, Icons.Outlined.AutoFixHigh)
            )
        )

        tabs.forEach { (tab, label, iconsPair) ->
            val isSelected = currentTab == tab
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelect(tab) },
                modifier = Modifier.testTag("nav_tab_$tab"),
                icon = {
                    Icon(
                        imageVector = if (isSelected) iconsPair.first else iconsPair.second,
                        contentDescription = label,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = ManropeHindFontFamily
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = colorScheme.primaryContainer,
                    selectedIconColor = colorScheme.onPrimaryContainer,
                    selectedTextColor = colorScheme.primary,
                    unselectedIconColor = colorScheme.onSurfaceVariant,
                    unselectedTextColor = colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
