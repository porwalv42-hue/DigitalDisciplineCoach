package com.digitaldiscipline.coach.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// --- Alpine Dawn (Light Palette) ---
val AlpinePine = Color(0xFF1E5645)
val AlpinePineDark = Color(0xFF072B20)
val MorningMoss = Color(0xFFCFEAE0)

val MeadowSage = Color(0xFF4C6459)
val MeadowSageDark = Color(0xFF0F261D)
val MistySage = Color(0xFFD2E7DC)

val SunriseAmber = Color(0xFF96621C)
val SunriseAmberDark = Color(0xFF321D00)
val GoldenDawn = Color(0xFFFCE2BE)

val SunlitLimestone = Color(0xFFF6F8F5)
val DeepSlateMoss = Color(0xFF161E1B)
val SoftLichen = Color(0xFFDDE5DF)
val MutedCedar = Color(0xFF404D47)
val SoftPebble = Color(0xFF707D76)
val WhisperMist = Color(0xFFC0CCC5)

val SurfaceLowestLight = Color(0xFFFFFFFF)
val SurfaceLowLight = Color(0xFFEFF4F0)
val SurfaceDefaultLight = Color(0xFFE9F0EB)
val SurfaceHighLight = Color(0xFFE3EBE5)
val SurfaceHighestLight = Color(0xFFDCE5DF)
val SurfaceDimLight = Color(0xFFD6DFD9)

val CalmTerracotta = Color(0xFFAD3D33)
val CalmTerracottaContainer = Color(0xFFFCDCD8)
val CalmTerracottaDark = Color(0xFF410E0B)

// --- Quiet Forest Night (Dark Palette) ---
val SoftEucalyptus = Color(0xFF8FD4BC)
val DeepCanopy = Color(0xFF0F4C3C)
val DeepCanopyOn = Color(0xFF03372A)
val EucalyptusMist = Color(0xFFB7F1DC)

val MoonlitSage = Color(0xFFB3CCC0)
val MoonlitSageOn = Color(0xFF1F352C)
val PineShadow = Color(0xFF354C42)

val WarmHearthGold = Color(0xFFF0C27B)
val WarmHearthOn = Color(0xFF492C00)
val DuskAmber = Color(0xFF694408)

val DeepForestNight = Color(0xFF0F1613)
val SoftMist = Color(0xFFE1E9E4)
val PineSlate = Color(0xFF3B4942)
val SilverLichen = Color(0xFFBCCAC2)
val NightOutline = Color(0xFF87958D)
val NightOutlineVariant = Color(0xFF3D4B44)

val SurfaceLowestDark = Color(0xFF0A100D)
val SurfaceLowDark = Color(0xFF161F1B)
val SurfaceDefaultDark = Color(0xFF1B2520)
val SurfaceHighDark = Color(0xFF25302B)
val SurfaceHighestDark = Color(0xFF303B36)
val SurfaceBrightDark = Color(0xFF34413B)

val SoftClay = Color(0xFFF2B8B0)
val SoftClayOn = Color(0xFF5C1813)
val SoftClayContainer = Color(0xFF7D2A23)

val LightColorScheme = lightColorScheme(
    primary = AlpinePine,
    onPrimary = Color.White,
    primaryContainer = MorningMoss,
    onPrimaryContainer = AlpinePineDark,
    secondary = MeadowSage,
    onSecondary = Color.White,
    secondaryContainer = MistySage,
    onSecondaryContainer = MeadowSageDark,
    tertiary = SunriseAmber,
    onTertiary = Color.White,
    tertiaryContainer = GoldenDawn,
    onTertiaryContainer = SunriseAmberDark,
    error = CalmTerracotta,
    onError = Color.White,
    errorContainer = CalmTerracottaContainer,
    onErrorContainer = CalmTerracottaDark,
    background = SunlitLimestone,
    onBackground = DeepSlateMoss,
    surface = SunlitLimestone,
    onSurface = DeepSlateMoss,
    surfaceVariant = SoftLichen,
    onSurfaceVariant = MutedCedar,
    outline = SoftPebble,
    outlineVariant = WhisperMist,
    scrim = Color.Black,
    inverseSurface = Color(0xFF2B3430),
    inverseOnSurface = Color(0xFFECF2EE),
    inversePrimary = SoftEucalyptus,
    surfaceDim = SurfaceDimLight,
    surfaceBright = SunlitLimestone,
    surfaceContainerLowest = SurfaceLowestLight,
    surfaceContainerLow = SurfaceLowLight,
    surfaceContainer = SurfaceDefaultLight,
    surfaceContainerHigh = SurfaceHighLight,
    surfaceContainerHighest = SurfaceHighestLight,
)

val DarkColorScheme = darkColorScheme(
    primary = SoftEucalyptus,
    onPrimary = DeepCanopyOn,
    primaryContainer = DeepCanopy,
    onPrimaryContainer = EucalyptusMist,
    secondary = MoonlitSage,
    onSecondary = MoonlitSageOn,
    secondaryContainer = PineShadow,
    onSecondaryContainer = MistySage,
    tertiary = WarmHearthGold,
    onTertiary = WarmHearthOn,
    tertiaryContainer = DuskAmber,
    onTertiaryContainer = GoldenDawn,
    error = SoftClay,
    onError = SoftClayOn,
    errorContainer = SoftClayContainer,
    onErrorContainer = CalmTerracottaContainer,
    background = DeepForestNight,
    onBackground = SoftMist,
    surface = DeepForestNight,
    onSurface = SoftMist,
    surfaceVariant = PineSlate,
    onSurfaceVariant = SilverLichen,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    scrim = Color.Black,
    inverseSurface = SoftMist,
    inverseOnSurface = Color(0xFF1E2723),
    inversePrimary = AlpinePine,
    surfaceDim = DeepForestNight,
    surfaceBright = SurfaceBrightDark,
    surfaceContainerLowest = SurfaceLowestDark,
    surfaceContainerLow = SurfaceLowDark,
    surfaceContainer = SurfaceDefaultDark,
    surfaceContainerHigh = SurfaceHighDark,
    surfaceContainerHighest = SurfaceHighestDark,
)

/**
 * Extended nature-inspired visual tokens supporting atmospheric gradients,
 * layered mountain silhouettes, sunlight accents, and calm positive-reinforcement pills.
 */
@Immutable
data class CoachExtendedColors(
    val heroGradientStart: Color,
    val heroGradientMiddle: Color,
    val heroGradientEnd: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val sunlightAccent: Color,
    val onSunlightAccent: Color,
    val sunlightContainer: Color,
    val onSunlightContainer: Color,
    val calmSuccess: Color,
    val onCalmSuccess: Color,
    val calmSuccessContainer: Color,
    val onCalmSuccessContainer: Color,
    val mountainFar: Color,
    val mountainMid: Color,
    val mountainNear: Color,
)

val LightCoachExtendedColors = CoachExtendedColors(
    heroGradientStart = Color(0xFF1B4D3E),
    heroGradientMiddle = Color(0xFF2B6B56),
    heroGradientEnd = Color(0xFF4C8A70),
    onHero = Color(0xFFF6FAF7),
    onHeroMuted = Color(0xFFD5EBE0),
    sunlightAccent = Color(0xFFE7B354),
    onSunlightAccent = Color(0xFF2F1C00),
    sunlightContainer = Color(0xFFFDF0D5),
    onSunlightContainer = Color(0xFF5D3B06),
    calmSuccess = Color(0xFF1E6E52),
    onCalmSuccess = Color.White,
    calmSuccessContainer = Color(0xFFD3F0E3),
    onCalmSuccessContainer = Color(0xFF0A3828),
    mountainFar = Color(0x33F4D35E),
    mountainMid = Color(0x4012372C),
    mountainNear = Color(0x660D2A21),
)

val DarkCoachExtendedColors = CoachExtendedColors(
    heroGradientStart = Color(0xFF112922),
    heroGradientMiddle = Color(0xFF183B30),
    heroGradientEnd = Color(0xFF245243),
    onHero = Color(0xFFEBF4EF),
    onHeroMuted = Color(0xFFB7D6C8),
    sunlightAccent = Color(0xFFF0C27B),
    onSunlightAccent = Color(0xFF3D2400),
    sunlightContainer = Color(0xFF3E2D12),
    onSunlightContainer = Color(0xFFF7D8A3),
    calmSuccess = Color(0xFF7FD2B4),
    onCalmSuccess = Color(0xFF03372A),
    calmSuccessContainer = Color(0xFF133F32),
    onCalmSuccessContainer = Color(0xFFB9F0DC),
    mountainFar = Color(0x2EF0C27B),
    mountainMid = Color(0x4D0A1B16),
    mountainNear = Color(0x7306110E),
)
