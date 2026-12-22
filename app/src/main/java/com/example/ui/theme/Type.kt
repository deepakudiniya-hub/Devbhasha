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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// ==========================================
// DEVBHASHA TYPOGRAPHY SYSTEM
// Unified with devbhasha.com:
//   Display / Headlines -> Lora (Latin) + Tiro Devanagari Hindi (Devanagari)
//   Body / UI / Labels  -> Hind (ManropeHindFontFamily)
// ==========================================

val LoraFontFamily = FontFamily(
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.Medium),
    Font(R.font.lora, FontWeight.SemiBold),
    Font(R.font.lora, FontWeight.Bold)
)

val TiroDevanagariHindi = FontFamily(
    Font(R.font.tiro_devanagari_hindi, FontWeight.Normal),
    Font(R.font.tiro_devanagari_hindi, FontWeight.Medium),
    Font(R.font.tiro_devanagari_hindi, FontWeight.SemiBold),
    Font(R.font.tiro_devanagari_hindi, FontWeight.Bold)
)

// Display / Headline serif family (Tiro Devanagari Hindi paired with Lora at runtime on API 29+)
val TiroFontFamily: FontFamily = TiroDevanagariHindi
val DisplayFontFamily: FontFamily = TiroFontFamily

// Body / UI / Label sans family (Hind-based bilingual sans)
val BodyFontFamily: FontFamily = ManropeHindFontFamily
val NotoSansDevanagari: FontFamily = BodyFontFamily
val AppFontFamily: FontFamily = BodyFontFamily

@RequiresApi(Build.VERSION_CODES.Q)
private fun buildLoraTiroDisplayFamilyApi29(context: Context, weight: Int): FontFamily {
    return runCatching {
        val loraFont = PlatformFont.Builder(context.resources, R.font.lora)
            .setWeight(PlatformFontStyle.FONT_WEIGHT_NORMAL)
            .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
            .build()
        val tiroFont = PlatformFont.Builder(context.resources, R.font.tiro_devanagari_hindi)
            .setWeight(PlatformFontStyle.FONT_WEIGHT_NORMAL)
            .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
            .build()
        val primaryFamily = PlatformFontFamily.Builder(loraFont).build()
        val devanagariFallback = PlatformFontFamily.Builder(tiroFont).build()
        val combined = Typeface.CustomFallbackBuilder(primaryFamily)
            .addCustomFallback(devanagariFallback)
            .setStyle(PlatformFontStyle(PlatformFontStyle.FONT_WEIGHT_NORMAL, PlatformFontStyle.FONT_SLANT_UPRIGHT))
            .build()
        val weighted = if (weight != PlatformFontStyle.FONT_WEIGHT_NORMAL) {
            Typeface.create(combined, weight, false)
        } else {
            combined
        }
        FontFamily(weighted)
    }.getOrElse { TiroFontFamily }
}

private fun buildDevbhashaTypography(
    displayBoldFamily: FontFamily = TiroFontFamily,
    displaySemiBoldFamily: FontFamily = TiroFontFamily
): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = displayBoldFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp
    ),
    displayMedium = TextStyle(
        fontFamily = displayBoldFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = TextStyle(
        fontFamily = displayBoldFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = displayBoldFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = displayBoldFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = displaySemiBoldFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 24.sp
    ),
    titleSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    )
)

val DevbhashaTypography: Typography = buildDevbhashaTypography()

val AppTypography: Typography = DevbhashaTypography

@Composable
fun rememberDevbhashaTypography(): Typography {
    val view = LocalView.current
    if (view.isInEditMode || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        return DevbhashaTypography
    }
    val context = LocalContext.current
    return remember(context) {
        buildDevbhashaTypography(
            displayBoldFamily = buildLoraTiroDisplayFamilyApi29(context, 700),
            displaySemiBoldFamily = buildLoraTiroDisplayFamilyApi29(context, 600)
        )
    }
}
