package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

// ============================================================================
// 1. Primary Palette — Burnished Temple Saffron
// ============================================================================
val SaffronPrimary = Color(0xFFC2410C)
val SaffronContainer = Color(0xFFFDF0E6)
val SaffronDeep = Color(0xFF8F2B08)
val SaffronDark = Color(0xFF6E2006)
val SaffronSurface = Color(0xFFFFFDFB)
val SaffronSoft = Color(0xFFF1E2CF)
// Decorative accent only — never use for text or behind white text
val AccentOrange = Color(0xFFE86A33)

val PrimaryLight = Color(0xFFC2410C)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFFDF0E6)
val OnPrimaryContainerLight = Color(0xFF6E2006)

val PrimaryDark = Color(0xFFFFB091)
val OnPrimaryDark = Color(0xFF4D1A00)
val PrimaryContainerDark = Color(0xFF6B260D)
val OnPrimaryContainerDark = Color(0xFFFFE6DA)

// ============================================================================
// 2. Secondary Palette — Brushed Brass Gold & Vedic Sandalwood
// ============================================================================
val SandalwoodSecondary = Color(0xFF966927)
val SandalwoodContainer = Color(0xFFF2E4CE)
val SandalwoodDeep = Color(0xFF5A3B10)

val SecondaryLight = SandalwoodSecondary
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFE5C496)
val OnSecondaryContainerLight = Color(0xFF2B1800)

val SecondaryDark = Color(0xFFE6BE7C)
val OnSecondaryDark = Color(0xFF3E2904)
val SecondaryContainerDark = Color(0xFF4D3818)
val OnSecondaryContainerDark = Color(0xFFFFE2B5)

// ============================================================================
// 3. Tertiary Palette — Warm Terracotta & Spiced Copper Accents
// ============================================================================
val TerracottaTertiary = Color(0xFF8F2B08)
val TerracottaContainer = Color(0xFFFCEEE4)
val TerracottaDeep = Color(0xFF6E2006)

val TertiaryLight = TerracottaTertiary
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = TerracottaContainer
val OnTertiaryContainerLight = Color(0xFF3E1205)

val TertiaryDark = Color(0xFFF0B892)
val OnTertiaryDark = Color(0xFF481E00)
val TertiaryContainerDark = Color(0xFF5E2B0A)
val OnTertiaryContainerDark = TerracottaContainer

// ============================================================================
// 4. Neutral, Surface, Outline & Semantic Palettes (Warm Parchment & Obsidian Sandalwood)
// ============================================================================
val SlateDark = Color(0xFF1F1916)
val SlateLight = Color(0xFF645A52)
val SurfaceWhite = Color(0xFFFFFDFB)
val OutlineGray = Color(0xFFE4D9CA)
val MainText = Color(0xFF1F1916)
val SecondaryText = Color(0xFF645A52)
val ErrorRed = Color(0xFFB3261E)
val SuccessGreen = Color(0xFF236B48)
val VerifiedGreen = SuccessGreen
val OnlineGreen = SuccessGreen

// Editorial Sunlit Parchment & Burnished Saffron explicit design tokens
val IvoryBg = Color(0xFFFAF7F2)
val CardSurface = Color(0xFFFFFDFB)
val SoftContainer = Color(0xFFEFE7DA)
val HairlineBorder = Color(0xFFE4D9CA)
val DeepSaffron = Color(0xFFC2410C)
val DeepSaffronAccent = Color(0xFF8F2B08)
val SaffronTint = Color(0xFFFDF0E6)
val PeachContainer = SaffronTint
val PrimaryInk = Color(0xFF1F1916)
val MutedInk = Color(0xFF645A52)
val StatusGreenText = SuccessGreen
val StatusGreenPill = Color(0xFFE3F1EA)
val StatusOnlineDot = SuccessGreen
val DrishtiInsetBg = Color(0xFFFAF0E4)
val RemedyProgressTrack = Color(0xFFE6D9C7)
val HeroGradientEnd = Color(0xFFEFE0C9)
val OfferGradientStart = Color(0xFF6E2006)
val OfferGradientEnd = Color(0xFFC24614)

val BackgroundLight = IvoryBg
val OnBackgroundLight = PrimaryInk
val SurfaceLight = IvoryBg
val OnSurfaceLight = PrimaryInk
val SurfaceVariantLight = SoftContainer
val OnSurfaceVariantLight = MutedInk
val SurfaceContainerLowestLight = CardSurface
val SurfaceContainerLowLight = Color(0xFFFBF7F1)
val SurfaceContainerLight = SoftContainer
val SurfaceContainerHighLight = Color(0xFFE8DECE)
val SurfaceContainerHighestLight = Color(0xFFDFD2BF)
val OutlineLight = HairlineBorder
val OutlineVariantLight = Color(0xFFECE2D4)
val ErrorLight = ErrorRed
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFF9DEDC)
val OnErrorContainerLight = Color(0xFF410E0B)

// Warm Obsidian Sandalwood dark theme — replaces cold blue-gray surfaces
val BackgroundDark = Color(0xFF110E0C)
val SurfaceDark = Color(0xFF171310)
val OnBackgroundDark = Color(0xFFF6EFE6)
val OnSurfaceDark = Color(0xFFF6EFE6)
val SurfaceVariantDark = Color(0xFF261E19)
val OnSurfaceVariantDark = Color(0xFFB8A99B)
val SurfaceContainerLowestDark = Color(0xFF0E0B0A)
val SurfaceContainerLowDark = Color(0xFF1A1512)
val SurfaceContainerDark = Color(0xFF221B17)
val SurfaceContainerHighDark = Color(0xFF2C231D)
val SurfaceContainerHighestDark = Color(0xFF372C25)
val OutlineDark = Color(0xFF4B3E35)
val OutlineVariantDark = Color(0xFF322821)
val ErrorDark = Color(0xFFF2B8B5)
val OnErrorDark = Color(0xFF601410)
val ErrorContainerDark = Color(0xFF8C1D18)
val OnErrorContainerDark = Color(0xFFF9DEDC)

// Extension for online status
val ColorScheme.online: Color
    get() = if (this.background == BackgroundDark || this.surface == SurfaceDark) Color(0xFF4ADE80) else StatusOnlineDot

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
val ProfileLabelMuted = Color(0xFF374151)
val ProfilePlaceholderMuted = MutedInk
val ProfileDivider = HairlineBorder
val ProfileButtonDisabled = Color(0xFFD1D5DB)

// ============================================================================
// 7. Home Redesign Semantic Tokens (Header, Hero Ask Card, Daily Sadhana, Life Topics)
// ============================================================================
val NamasteSaffronLight = DeepSaffron
val NamasteSaffronDark = Color(0xFFFFB59B)
val AvatarRingSaffron = DeepSaffron
val AvatarInnerIvory = IvoryBg
val AskCardSurfaceBase = DeepSaffron
val AskCardGradientLightStart = Color(0xFFC2410C)
val AskCardGradientLightMid = Color(0xFFB3390A)
val AskCardGradientLightEnd = Color(0xFF9A3412)
val AskCardGradientDarkStart = Color(0xFF9A3412)
val AskCardGradientDarkMid = Color(0xFF7C2D12)
val AskCardGradientDarkEnd = Color(0xFF5A1F0A)
val SageGreenLight = StatusGreenText
val SageGreenDark = Color(0xFF34D399)
val SageGreenContainerLight = StatusGreenPill
val SageGreenContainerDark = Color(0xFF064E3B)

// ============================================================================
// 8. Profile & Avatar Preset Warm Palette Tokens
// ============================================================================
val AvatarBgWarmIvory = IvoryBg
val AvatarBgSoftSaffron = SaffronTint
val AvatarBgWarmSand = SoftContainer
val AvatarBgSoftSage = StatusGreenPill
val VerifiedSageContainerLight = StatusGreenPill
val VerifiedSageContainerDark = Color(0xFF064E3B)

// ============================================================================
// 9. Sapna Vichar (Dream Feed) Editorial Consultation Palette
// ============================================================================
val DreamCardIvory = CardSurface
val DeepSaffronCta = DeepSaffron
val SageAccentGreen = StatusOnlineDot

// ============================================================================
// 10. Sadhaks First Recharge Offer Luxury Banner Palette
// ============================================================================
val OfferCharcoalStart = Color(0xFF1C1917)
val OfferTerracottaEnd = Color(0xFF3D1F14)
val OfferEspressoStart = Color(0xFF351D13)
val OfferTerracottaWarmMid = Color(0xFF5C2816)
val OfferTerracottaWarmEnd = Color(0xFF452014)
val OfferAntiqueGold = Color(0xFFC9A25B)
val OfferAntiqueGoldBright = Color(0xFFE8CA8A)
val OfferWarmGoldMuted = Color(0xFFD9C398)
val OfferWarmSubtitle = Color(0xFFEAD9BA)
val OfferWarmIvory = Color(0xFFFAF7F2)
val OfferSaffronStart = Color(0xFFC2410C)
val OfferAmberGoldEnd = Color(0xFFD97706)
