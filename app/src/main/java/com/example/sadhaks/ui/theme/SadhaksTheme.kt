package com.example.sadhaks.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFC2410C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCB),
    onPrimaryContainer = Color(0xFF3A0B00),
    secondary = Color(0xFF2F6F4E),
    secondaryContainer = Color(0xFFCFE9D8),
    tertiary = Color(0xFF8A6D1F),
    tertiaryContainer = Color(0xFFF6E7B8),
    onTertiaryContainer = Color(0xFF2A2000),
    background = Color(0xFFFDF8F3),
    onBackground = Color(0xFF1F1B17),
    surface = Color(0xFFFDF8F3),
    onSurface = Color(0xFF1F1B17),
    surfaceVariant = Color(0xFFF1E5DB),
    onSurfaceVariant = Color(0xFF52443B),
    surfaceContainerLow = Color(0xFFFFFBF7),
    surfaceContainerHigh = Color(0xFFF2E8DF),
    surfaceContainerHighest = Color(0xFFECE1D7),
    outline = Color(0xFF857369),
    outlineVariant = Color(0xFFD7C6BB),
    error = Color(0xFFB3261E),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB59B),
    onPrimary = Color(0xFF5A1B00),
    primaryContainer = Color(0xFF7E2F0B),
    onPrimaryContainer = Color(0xFFFFDBCB),
    secondary = Color(0xFFA5D6B8),
    onSecondary = Color(0xFF0B3826),
    secondaryContainer = Color(0xFF23503A),
    tertiary = Color(0xFFE8C97A),
    tertiaryContainer = Color(0xFF5C4600),
    onTertiaryContainer = Color(0xFFF6E7B8),
    background = Color(0xFF17120E),
    onBackground = Color(0xFFEFE0D6),
    surface = Color(0xFF17120E),
    onSurface = Color(0xFFEFE0D6),
    surfaceVariant = Color(0xFF52443B),
    onSurfaceVariant = Color(0xFFD7C6BB),
    surfaceContainerLow = Color(0xFF211A15),
    surfaceContainerHigh = Color(0xFF312720),
    surfaceContainerHighest = Color(0xFF3C312A),
    outline = Color(0xFF9F8D82),
    outlineVariant = Color(0xFF52443B),
)

@Composable
fun SadhaksTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography(),
        content = content,
    )
}
