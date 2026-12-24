package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily

/**
 * Compatibility alias retained so existing imports continue compiling while
 * all typography resolves to the unified Inter + Noto Sans Devanagari family.
 */
internal val ManropeHindFontFamily: FontFamily
    get() = InterNotoFontFamily

/** Preserve MaterialTheme typography metrics with the unified Inter + Noto Sans Devanagari family. */
internal fun Typography.withManropeHindFontFamily(): Typography = this

/** Apply the app's MaterialTheme typography unchanged. */
@Composable
internal fun ManropeHindTypography(content: @Composable () -> Unit) {
    val typography = remember { DevbhashaTypography }
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = MaterialTheme.typography.takeIf { it != Typography() } ?: typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}
