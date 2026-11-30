package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

// ============================================================================
// 1. Primary Palette — Sacred Sindoor Saffron & Solar Amber
// ============================================================================
val SaffronPrimary = Color(0xFFE86F24)
val SaffronContainer = Color(0xFFFFECD2)
val SaffronDeep = Color(0xFFC25412)
val SaffronDark = Color(0xFF6E2E06)
val SaffronSurface = Color(0xFFFFF8EE)
val SaffronSoft = Color(0xFFFCD29F)

val PrimaryLight = Color(0xFFC2410C)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFFFE0CD)
val OnPrimaryContainerLight = Color(0xFF3E1600)

val PrimaryDark = Color(0xFFFFB68A)
val OnPrimaryDark = Color(0xFF4F2000)
val PrimaryContainerDark = Color(0xFF703105)
val OnPrimaryContainerDark = Color(0xFFFFDBC7)

// ============================================================================
// 2. Secondary Palette — Royal Brass Gold & Vedic Sandalwood
// ============================================================================
val SandalwoodSecondary = Color(0xFF946627)
val SandalwoodContainer = Color(0xFFFCE3BA)
val SandalwoodDeep = Color(0xFF5A3B10)

val SecondaryLight = SandalwoodSecondary
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFDEB47E)
val OnSecondaryContainerLight = Color(0xFF2C1900)

val SecondaryDark = Color(0xFFEAC388)
val OnSecondaryDark = Color(0xFF422C05)
val SecondaryContainerDark = Color(0xFF5B4116)
val OnSecondaryContainerDark = Color(0xFFFFDFB0)

// ============================================================================
// 3. Tertiary Palette — Sacred Peacock Teal & Tulsi Emerald
// ============================================================================
val PeacockTertiary = Color(0xFF1A6D5A)
val PeacockContainer = Color(0xFFC2F0E2)
val PeacockDeep = Color(0xFF0C4A3B)

val TertiaryLight = PeacockTertiary
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = PeacockContainer
val OnTertiaryContainerLight = Color(0xFF002118)

val TertiaryDark = Color(0xFF86D8C1)
val OnTertiaryDark = Color(0xFF00382B)
val TertiaryContainerDark = Color(0xFF005140)
val OnTertiaryContainerDark = Color(0xFFA2F4DC)

// ============================================================================
// 4. Neutral, Surface, Outline & Semantic Palettes (Light & Dark)
// ============================================================================
val SlateDark = Color(0xFF1C1917)
val SlateLight = Color(0xFF655E57)
val SurfaceWhite = Color(0xFFFFFFFF)
val OutlineGray = Color(0xFFE4DDD3)
val MainText = Color(0xFF1C1917)
val SecondaryText = Color(0xFF655E57)
val ErrorRed = Color(0xFFB3261E)
val VerifiedGreen = Color(0xFF1B6B43)
val OnlineGreen = Color(0xFF1F9D55)

val BackgroundLight = Color(0xFFFFFBF7)
val OnBackgroundLight = MainText
val SurfaceLight = Color(0xFFFFFBF7)
val OnSurfaceLight = MainText
val SurfaceVariantLight = Color(0xFFF3ECE1)
val OnSurfaceVariantLight = SecondaryText
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF8F3EB)
val SurfaceContainerLight = Color(0xFFF2ECE1)
val SurfaceContainerHighLight = Color(0xFFECE3D5)
val SurfaceContainerHighestLight = Color(0xFFE5DAC9)
val OutlineLight = Color(0xFFDFD6C7)
val OutlineVariantLight = Color(0xFFEBE4D8)
val ErrorLight = ErrorRed
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFF9DEDC)
val OnErrorContainerLight = Color(0xFF410E0B)

val BackgroundDark = Color(0xFF110F0C)
val SurfaceDark = Color(0xFF1A1613)
val OnBackgroundDark = Color(0xFFF6EFE6)
val OnSurfaceDark = Color(0xFFF6EFE6)
val SurfaceVariantDark = Color(0xFF27211C)
val OnSurfaceVariantDark = Color(0xFFD2C6B8)
val SurfaceContainerLowestDark = Color(0xFF0C0A08)
val SurfaceContainerLowDark = Color(0xFF161310)
val SurfaceContainerDark = Color(0xFF201B17)
val SurfaceContainerHighDark = Color(0xFF2B251F)
val SurfaceContainerHighestDark = Color(0xFF362E27)
val OutlineDark = Color(0xFF494036)
val OutlineVariantDark = Color(0xFF332C24)
val ErrorDark = Color(0xFFF2B8B5)
val OnErrorDark = Color(0xFF601410)
val ErrorContainerDark = Color(0xFF8C1D18)
val OnErrorContainerDark = Color(0xFFF9DEDC)

// Extension for online status
val ColorScheme.online: Color
    get() = if (this.background == BackgroundDark || this.surface == SurfaceDark) Color(0xFF34D399) else OnlineGreen

// ============================================================================
// 5. Existing Design System Aliases (Preserved for Backward Compatibility)
// ============================================================================
val PrimarySaffron = SaffronPrimary
val PrimaryContainerSaffron = SaffronContainer
val SpiritualOrange = SaffronPrimary

val BorderLight = Color(0xFFEDE8DF)
val BorderMedium = Color(0xFFE2DCD0)
val BorderSoft = Color(0xFFF1EDE4)
val BorderBeige = Color(0xFFF3E8D6)
val EditorialLine = Color(0xFFEDE8DF)
val EditorialLineStrong = Color(0xFFE2DCD0)
val Saffron = SaffronPrimary
val SaffronPrimaryAlias = SaffronPrimary
val SaffronDeepAlias = SaffronDeep
val SaffronGold = SaffronPrimary
val SaffronSoftBg = Color(0xFFFFF3E0)
val SaffronLight = SurfaceWhite
val Ink = MainText
val InkSoft = SecondaryText
val InkSecondary = SecondaryText
val InkFaint = SecondaryText.copy(alpha = 0.6f)
val Terra = SaffronPrimary
val TerraDeep = SaffronDeep
val GoldStamp = SaffronPrimary
val GoldStampSoft = SaffronContainer
val PaperCard = SurfaceWhite
val PaperBg = Color(0xFFFDFBF7)
val PaperDeep = Color(0xFFF8F5EE)
val SurfaceAlt = Color(0xFFF8FAFC)
val TextDark = MainText
val TextSecondary = SecondaryText
val TextTertiary = SecondaryText
val TextSub = SecondaryText
val TextMuted = SecondaryText
val OnlineGreenAlias = OnlineGreen
val GreenPrimary = OnlineGreen
val Green700 = VerifiedGreen
val WarningAmberDeep = Color(0xFFB45309)
val Neutral50 = SurfaceWhite
val Neutral100 = Color(0xFFF1F5F9)
val Neutral500 = SecondaryText
val PrimaryPeacock = PeacockTertiary
val Sage = VerifiedGreen
val SageDeep = PeacockDeep

// ============================================================================
// 6. Edit Profile — Minimalist Saffron & White Palette
// ============================================================================
val ProfileCanvasIvory = Color(0xFFFAF8F5)
val ProfileSaffron = Color(0xFFD9631A)
val ProfileSaffronPressed = Color(0xFFB84E0E)
val ProfileLabelMuted = Color(0xFF44403C)
val ProfilePlaceholderMuted = Color(0xFF78716C)
val ProfileDivider = Color(0xFFE7E0D8)
val ProfileButtonDisabled = Color(0xFFD6D3D1)

