package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font as PlatformFont
import android.graphics.fonts.FontFamily as PlatformFontFamily
import android.graphics.fonts.FontStyle as PlatformFontStyle
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.example.R

// ============================================================================
// DEVBHASHA SWISS TYPOGRAPHY SYSTEM (Inter + Noto Sans Devanagari)
//   Weights bundled ONLY: 400 (Normal), 500 (Medium), 600 (SemiBold), 700 (Bold)
//   API 29+: Per-glyph CustomFallbackBuilder (Inter -> Noto Sans Devanagari)
//            so mixed Hinglish renders each script natively at exact weight.
//   API 24-28 fallback: Noto Sans Devanagari (contains both Latin + Devanagari).
//   Hindi line height: ~1.6x to guarantee matras never clip at any scale.
// ============================================================================

val InterFontFamily = FontFamily(
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_600, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold)
)

val NotoSansDevanagariFontFamily = FontFamily(
    Font(R.font.noto_sans_devanagari_400, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari_500, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari_600, FontWeight.SemiBold),
    Font(R.font.noto_sans_devanagari_700, FontWeight.Bold)
)

// Backward-compatible aliases (all unified on Inter + Noto Sans Devanagari)
val InterNotoFontFamily: FontFamily = NotoSansDevanagariFontFamily
val BodyFontFamily: FontFamily = InterNotoFontFamily
val DisplayFontFamily: FontFamily = InterNotoFontFamily
val ShlokaFontFamily: FontFamily = InterNotoFontFamily
val NotoSansDevanagari: FontFamily = InterNotoFontFamily
val AppFontFamily: FontFamily = InterNotoFontFamily
val PoppinsFontFamily: FontFamily = InterNotoFontFamily
val TiroDevanagariHindi: FontFamily = InterNotoFontFamily

// Preserve vertical font padding and avoid line-box trimming so Hindi matras
// never clip in dark mode or under large accessibility font scales.
@Suppress("DEPRECATION")
private val DevbhashaPlatformTextStyle = PlatformTextStyle(
    includeFontPadding = true
)

private val DevbhashaLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

val ShlokaTextStyle: TextStyle = TextStyle(
    fontFamily = InterNotoFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 24.sp,
    letterSpacing = (-0.1).sp,
    platformStyle = DevbhashaPlatformTextStyle,
    lineHeightStyle = DevbhashaLineHeightStyle
)

@RequiresApi(Build.VERSION_CODES.Q)
private fun buildInterNotoFamilySetApi29(context: Context): InterNotoFamilies {
    return runCatching {
        val res = context.resources

        fun loadFont(resId: Int, weight: Int): PlatformFont =
            PlatformFont.Builder(res, resId)
                .setWeight(weight)
                .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
                .build()

        val interFamily = PlatformFontFamily.Builder(loadFont(R.font.inter_400, 400))
            .addFont(loadFont(R.font.inter_500, 500))
            .addFont(loadFont(R.font.inter_600, 600))
            .addFont(loadFont(R.font.inter_700, 700))
            .build()

        val notoFamily = PlatformFontFamily.Builder(loadFont(R.font.noto_sans_devanagari_400, 400))
            .addFont(loadFont(R.font.noto_sans_devanagari_500, 500))
            .addFont(loadFont(R.font.noto_sans_devanagari_600, 600))
            .addFont(loadFont(R.font.noto_sans_devanagari_700, 700))
            .build()

        fun familyForWeight(weight: Int): FontFamily {
            val combined = Typeface.CustomFallbackBuilder(interFamily)
                .addCustomFallback(notoFamily)
                .setStyle(PlatformFontStyle(weight, PlatformFontStyle.FONT_SLANT_UPRIGHT))
                .build()
            return FontFamily(combined)
        }

        InterNotoFamilies(
            w400 = familyForWeight(400),
            w500 = familyForWeight(500),
            w600 = familyForWeight(600),
            w700 = familyForWeight(700)
        )
    }.getOrElse {
        InterNotoFamilies(
            w400 = NotoSansDevanagariFontFamily,
            w500 = NotoSansDevanagariFontFamily,
            w600 = NotoSansDevanagariFontFamily,
            w700 = NotoSansDevanagariFontFamily
        )
    }
}

private data class InterNotoFamilies(
    val w400: FontFamily = NotoSansDevanagariFontFamily,
    val w500: FontFamily = NotoSansDevanagariFontFamily,
    val w600: FontFamily = NotoSansDevanagariFontFamily,
    val w700: FontFamily = NotoSansDevanagariFontFamily
)

private fun buildDevbhashaTypography(
    families: InterNotoFamilies = InterNotoFamilies(),
    isHindi: Boolean = false
): Typography = Typography(
    // Large headings: 28sp, Bold (700), -0.5sp (1.6x line height for Hindi)
    displayLarge = TextStyle(
        fontFamily = families.w700,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = if (isHindi) 45.sp else 36.sp,
        letterSpacing = (-0.5).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    displayMedium = TextStyle(
        fontFamily = families.w700,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = if (isHindi) 45.sp else 36.sp,
        letterSpacing = (-0.5).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    displaySmall = TextStyle(
        fontFamily = families.w700,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = if (isHindi) 45.sp else 36.sp,
        letterSpacing = (-0.5).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    headlineLarge = TextStyle(
        fontFamily = families.w700,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = if (isHindi) 45.sp else 36.sp,
        letterSpacing = (-0.5).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    // Sub-headings: 24sp, Bold (700), -0.4sp
    headlineMedium = TextStyle(
        fontFamily = families.w700,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = if (isHindi) 39.sp else 32.sp,
        letterSpacing = (-0.4).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    // Titles: 20sp, SemiBold (600), -0.3sp
    headlineSmall = TextStyle(
        fontFamily = families.w600,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = if (isHindi) 32.sp else 28.sp,
        letterSpacing = (-0.3).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    titleLarge = TextStyle(
        fontFamily = families.w600,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = if (isHindi) 32.sp else 28.sp,
        letterSpacing = (-0.3).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    titleMedium = TextStyle(
        fontFamily = families.w600,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = if (isHindi) 28.sp else 24.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    titleSmall = TextStyle(
        fontFamily = families.w600,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = if (isHindi) 24.sp else 22.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    // Body text: 16sp, Normal (400), lineHeight 24sp (26sp = 1.625x for Hindi), -0.1sp
    bodyLarge = TextStyle(
        fontFamily = families.w400,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = if (isHindi) 26.sp else 24.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = families.w400,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = if (isHindi) 24.sp else 22.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    // Secondary / Caption: 13sp, Normal (400)
    bodySmall = TextStyle(
        fontFamily = families.w400,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = if (isHindi) 21.sp else 19.sp,
        letterSpacing = 0.sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    // Buttons: 15sp, SemiBold (600)
    labelLarge = TextStyle(
        fontFamily = families.w600,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = if (isHindi) 24.sp else 22.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    labelMedium = TextStyle(
        fontFamily = families.w500,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = if (isHindi) 21.sp else 18.sp,
        letterSpacing = 0.sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    ),
    labelSmall = TextStyle(
        fontFamily = families.w400,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = if (isHindi) 21.sp else 18.sp,
        letterSpacing = 0.sp,
        platformStyle = DevbhashaPlatformTextStyle,
        lineHeightStyle = DevbhashaLineHeightStyle
    )
)

val DevbhashaTypography: Typography = buildDevbhashaTypography()

val AppTypography: Typography = DevbhashaTypography

@Composable
fun rememberDevbhashaTypography(): Typography {
    val configuration = LocalConfiguration.current
    val isHindi = remember(configuration) {
        val locale = configuration.locales.takeIf { !it.isEmpty }?.get(0)
        locale?.language?.equals("hi", ignoreCase = true) == true
    }
    val view = LocalView.current
    if (view.isInEditMode || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        return remember(isHindi) { buildDevbhashaTypography(isHindi = isHindi) }
    }
    val context = LocalContext.current
    val families = remember(context) { buildInterNotoFamilySetApi29(context) }
    return remember(families, isHindi) {
        buildDevbhashaTypography(families = families, isHindi = isHindi)
    }
}
