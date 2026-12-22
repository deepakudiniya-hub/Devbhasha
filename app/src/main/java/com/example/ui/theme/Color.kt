package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

// ============================================================================
// 1. Primary Palette — Warm Editorial Deep Saffron
// ============================================================================
val SaffronPrimary = Color(0xFFC2410C)
val SaffronContainer = Color(0xFFFDEEE6)
val SaffronDeep = Color(0xFF9A3412)
val SaffronDark = Color(0xFF7C2D12)
val SaffronSurface = Color(0xFFFFFDF9)
val SaffronSoft = Color(0xFFF3E4D2)

val PrimaryLight = Color(0xFFC2410C)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFFDEEE6)
val OnPrimaryContainerLight = Color(0xFF7C2D12)

val PrimaryDark = Color(0xFFFFB59B)
val OnPrimaryDark = Color(0xFF4F2000)
val PrimaryContainerDark = Color(0xFF703105)
val OnPrimaryContainerDark = Color(0xFFFFDBC7)

// ============================================================================
// 2. Secondary Palette — Royal Brass Gold & Vedic Sandalwood
// ============================================================================
val SandalwoodSecondary = Color(0xFF946627)
val SandalwoodContainer = Color(0xFFF3E4D2)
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
// 3. Tertiary Palette — Warm Terracotta & Deep Saffron Accents
// ============================================================================
val TerracottaTertiary = Color(0xFF9A3412)
val TerracottaContainer = Color(0xFFFDEEE6)
val TerracottaDeep = Color(0xFF7C2D12)

val TertiaryLight = TerracottaTertiary
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = TerracottaContainer
val OnTertiaryContainerLight = Color(0xFF431407)

val TertiaryDark = Color(0xFFF0BA96)
val OnTertiaryDark = Color(0xFF4C2100)
val TertiaryContainerDark = Color(0xFF693106)
val OnTertiaryContainerDark = TerracottaContainer

// ============================================================================
// 4. Neutral, Surface, Outline & Semantic Palettes (Light & Dark)
// ============================================================================
val SlateDark = Color(0xFF1C1917)
val SlateLight = Color(0xFF57534E)
val SurfaceWhite = Color(0xFFFFFDF9)
val OutlineGray = Color(0xFFE5DACB)
val MainText = Color(0xFF1C1917)
val SecondaryText = Color(0xFF57534E)
val ErrorRed = Color(0xFFB3261E)
val VerifiedGreen = Color(0xFF1F5D3B)
val OnlineGreen = Color(0xFF2E7D52)

// Editorial Warm Ivory & Deep Saffron explicit design tokens
val IvoryBg = Color(0xFFFAF7F2)
val CardSurface = Color(0xFFFFFDF9)
val SoftContainer = Color(0xFFF3ECE0)
val HairlineBorder = Color(0xFFE5DACB)
val DeepSaffron = Color(0xFFC2410C)
val DeepSaffronAccent = Color(0xFF9A3412)
val SaffronTint = Color(0xFFFDEEE6)
val PrimaryInk = Color(0xFF1C1917)
val MutedInk = Color(0xFF57534E)
val StatusGreenText = Color(0xFF1F5D3B)
val StatusGreenPill = Color(0xFFE8F4ED)
val StatusOnlineDot = Color(0xFF2E7D52)
val DrishtiInsetBg = Color(0xFFFAF1E6)
val RemedyProgressTrack = Color(0xFFEDE2D2)
val HeroGradientEnd = Color(0xFFF3E4D2)
val OfferGradientStart = Color(0xFF7C2D12)
val OfferGradientEnd = Color(0xFFD9531E)

val BackgroundLight = IvoryBg
val OnBackgroundLight = PrimaryInk
val SurfaceLight = IvoryBg
val OnSurfaceLight = PrimaryInk
val SurfaceVariantLight = SoftContainer
val OnSurfaceVariantLight = MutedInk
val SurfaceContainerLowestLight = CardSurface
val SurfaceContainerLowLight = Color(0xFFF8F3EB)
val SurfaceContainerLight = SoftContainer
val SurfaceContainerHighLight = Color(0xFFEDE2D2)
val SurfaceContainerHighestLight = Color(0xFFE5DACB)
val OutlineLight = HairlineBorder
val OutlineVariantLight = HairlineBorder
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
val SurfaceContainerLowestDark = Color(0xFF14110E)
val SurfaceContainerLowDark = Color(0xFF1A1613)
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
    get() = if (this.background == BackgroundDark || this.surface == SurfaceDark) Color(0xFF4FA876) else StatusOnlineDot

// ============================================================================
// 5. Existing Design System Aliases (Preserved for Backward Compatibility)
// ============================================================================
val PrimarySaffron = DeepSaffron
val PrimaryContainerSaffron = SaffronTint
val SpiritualOrange = DeepSaffron

val BorderLight = HairlineBorder
val BorderMedium = HairlineBorder
val BorderSoft = Color(0xFFEDE2D2)
val BorderBeige = HeroGradientEnd
val EditorialLine = HairlineBorder
val EditorialLineStrong = HairlineBorder
val Saffron = DeepSaffron
val SaffronPrimaryAlias = DeepSaffron
val SaffronDeepAlias = DeepSaffronAccent
val SaffronGold = DeepSaffron
val SaffronSoftBg = SaffronTint
val SaffronLight = CardSurface
val Ink = PrimaryInk
val InkSoft = MutedInk
val InkSecondary = MutedInk
val InkFaint = MutedInk.copy(alpha = 0.72f)
val Terra = DeepSaffron
val TerraDeep = DeepSaffronAccent
val GoldStamp = DeepSaffron
val GoldStampSoft = SaffronTint
val PaperCard = CardSurface
val PaperBg = IvoryBg
val PaperDeep = SoftContainer
val SurfaceAlt = SoftContainer
val TextDark = PrimaryInk
val TextSecondary = MutedInk
val TextTertiary = MutedInk
val TextSub = MutedInk
val TextMuted = MutedInk
val OnlineGreenAlias = StatusOnlineDot
val GreenPrimary = StatusOnlineDot
val Green700 = StatusGreenText
val WarningAmberDeep = Color(0xFF9A3412)
val Neutral50 = CardSurface
val Neutral100 = SoftContainer
val Neutral500 = MutedInk
val Sage = StatusGreenText
val SageDeep = StatusGreenText

// ============================================================================
// 6. Edit Profile — Minimalist Saffron & White Palette
// ============================================================================
val ProfileCanvasIvory = IvoryBg
val ProfileSaffron = DeepSaffron
val ProfileSaffronPressed = DeepSaffronAccent
val ProfileLabelMuted = Color(0xFF44403C)
val ProfilePlaceholderMuted = MutedInk
val ProfileDivider = HairlineBorder
val ProfileButtonDisabled = Color(0xFFD6D3D1)

// ============================================================================
// 7. Home Redesign Semantic Tokens (Header, Hero Ask Card, Daily Sadhana, Life Topics)
// ============================================================================
val NamasteSaffronLight = DeepSaffron
val NamasteSaffronDark = Color(0xFFEA7A47)
val AvatarRingSaffron = DeepSaffron
val AvatarInnerIvory = IvoryBg
val AskCardSurfaceBase = DeepSaffron
val AskCardGradientLightStart = Color(0xFFD9531E)
val AskCardGradientLightMid = Color(0xFFC2410C)
val AskCardGradientLightEnd = Color(0xFF9A3412)
val AskCardGradientDarkStart = Color(0xFF9A3412)
val AskCardGradientDarkMid = Color(0xFF7C2D12)
val AskCardGradientDarkEnd = Color(0xFF5A1F0A)
val SageGreenLight = StatusGreenText
val SageGreenDark = Color(0xFF4FA876)
val SageGreenContainerLight = StatusGreenPill
val SageGreenContainerDark = Color(0xFF1A3A28)

// ============================================================================
// 8. Profile & Avatar Preset Warm Palette Tokens
// ============================================================================
val AvatarBgWarmIvory = IvoryBg
val AvatarBgSoftSaffron = SaffronTint
val AvatarBgWarmSand = SoftContainer
val AvatarBgSoftSage = StatusGreenPill
val VerifiedSageContainerLight = StatusGreenPill
val VerifiedSageContainerDark = Color(0xFF1A3A28)

// ============================================================================
// 9. Sapna Vichar (Dream Feed) Editorial Consultation Palette
// ============================================================================
val DreamCardIvory = CardSurface
val DeepSaffronCta = DeepSaffron
val SageAccentGreen = StatusOnlineDot


