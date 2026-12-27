package com.yoyoh.noiseairwave.ui.design

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.spring
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// ========================================================================
// NOISE AIRWAVE DESIGN SYSTEM - Audio Gear Identity
// ========================================================================

/**
 * Color Palette - Dark Anodized Aluminum + Electric Accents
 *
 * Base: Deep charcoal/anodized aluminum surfaces
 * Primary: Electric Cyan #00E5FF (LED indicator)
 * Secondary: Warm Amber #FFB800 (tube glow)
 * Tertiary: Signal Green #00FF88 (active/connected)
 * Danger: Clip Red #FF3B30 (clipping/warning)
 */
object NoiseColors {
    // === SURFACES (Anodized Aluminum Scale) ===
    val SurfaceDeep = Color(0xFF08080A)       // Deepest - app background
    val SurfaceBase = Color(0xFF0E0E10)       // Primary surface
    val SurfaceRaised = Color(0xFF141416)     // Cards, elevated
    val SurfaceOverlay = Color(0xFF1A1A1D)    // Modals, sheets
    val SurfaceBorder = Color(0xFF242428)     // Subtle borders
    val SurfaceBorderHighlight = Color(0xFF2E2E34) // Focused/active borders

    // === ACCENTS (Electric LED Palette) ===
    val AccentCyan = Color(0xFF00E5FF)        // Primary - power/connected
    val AccentCyanDim = Color(0x1A00E5FF)     // 10% - glows, backgrounds
    val AccentCyanGlow = Color(0x3300E5FF)    // 20% - stronger glows

    val AccentAmber = Color(0xFFFFB800)       // Secondary - tube warmth
    val AccentAmberDim = Color(0x1AFFB800)    // 10% - glows
    val AccentAmberGlow = Color(0x33FFB800)   // 20% - stronger glows

    val AccentGreen = Color(0xFF00FF88)       // Success/signal present
    val AccentGreenDim = Color(0x1A00FF88)

    val AccentRed = Color(0xFFFF3B30)         // Clip/warning
    val AccentRedDim = Color(0x1AFF3B30)

    // === TEXT HIERARCHY ===
    val TextPrimary = Color(0xFFFFFFFF)       // Pure white - headlines
    val TextSecondary = Color(0xFFB8B8BC)     // Body text
    val TextTertiary = Color(0xFF7A7A80)      // Labels, units, metadata
    val TextDisabled = Color(0xFF4A4A50)      // Disabled state
    val TextOnAccent = Color(0xFF000000)      // Black - on cyan/amber

    // === STATE COLORS ===
    val Connected = AccentGreen
    val Disconnected = TextTertiary
    val Warning = AccentAmber
    val Danger = AccentRed
    val Recording = AccentRed
    val Processing = AccentCyan

    // === EQ VISUALIZATION ===
    val EqLow = Color(0xFF00E5FF)     // 31-125Hz - Cyan (sub)
    val EqLowMid = Color(0xFF00FF88)  // 250-500Hz - Green (low-mid)
    val EqMid = Color(0xFFFFB800)     // 1k-2kHz - Amber (presence)
    val EqHighMid = Color(0xFFFF6B00) // 4k-8kHz - Orange (brilliance)
    val EqHigh = Color(0xFFFF3B30)    // 16kHz - Red (air)
}

/**
 * Typography - Technical Precision
 *
 * Display: Syne (distinctive, wide, technical)
 * UI: Space Grotesk (clean, monospace-like but human)
 * Mono: JetBrains Mono (data, frequencies, dB values)
 */
object NoiseTypography {
    // Font family names (must match res/font/ files)
    val FontDisplay = "syne_bold"
    val FontUI = "space_grotesk"
    val FontUIMedium = "space_grotesk_medium"
    val FontUISemiBold = "space_grotesk_semibold"
    val FontUIBold = "space_grotesk_bold"
    val FontMono = "jetbrains_mono"
    val FontMonoMedium = "jetbrains_mono_medium"
    val FontMonoBold = "jetbrains_mono_bold"

    // Type Scale
    val SizeDisplay = 40.sp
    val SizeDisplaySmall = 28.sp
    val SizeHeadline = 22.sp
    val SizeTitle = 16.sp
    val SizeBody = 14.sp
    val SizeLabel = 12.sp
    val SizeCaption = 11.sp
    val SizeMicro = 9.sp
    val SizeData = 13.sp // Technical data (dB, Hz, %)

    // Weights
    val WeightRegular = FontWeight.Normal
    val WeightMedium = FontWeight.Medium
    val WeightSemiBold = FontWeight.SemiBold
    val WeightBold = FontWeight.Bold
    val WeightBlack = FontWeight.Black

    // Line Heights
    val LineHeightTight = 1.1f
    val LineHeightNormal = 1.4f
    val LineHeightRelaxed = 1.6f

    // Letter Spacing
    val LetterSpacingTight = -0.5.sp
    val LetterSpacingNormal = 0.sp
    val LetterSpacingWide = 0.5.sp
    val LetterSpacingData = 0.3.sp // Technical data
}

/**
 * Spacing System - 4dp Base Unit
 */
object NoiseSpacing {
    val XS = 4.dp
    val S = 8.dp
    val M = 16.dp
    val L = 24.dp
    val XL = 32.dp
    val XXL = 48.dp
    val XXXL = 64.dp

    // Component-specific
    val CardPadding = 20.dp
    val ScreenPadding = 20.dp
    val SectionGap = 28.dp
    val ElementGap = 12.dp
    val ElementGapSmall = 8.dp
}

/**
 * Shape System - Industrial Precision
 */
object NoiseShapes {
    val RadiusXS = 4.dp
    val RadiusS = 8.dp
    val RadiusM = 12.dp
    val RadiusL = 16.dp
    val RadiusXL = 24.dp
    val RadiusPill = 999.dp
    val RadiusCard = 16.dp
}

/**
 * Motion - Precision Engineering Feel
 */
object NoiseMotion {
    val DurationFast = 100
    val DurationNormal = 180
    val DurationSlow = 280
    val DurationHero = 400

    val EasingStandard = Easing { fraction ->
        // cubic-bezier(0.2, 0.0, 0.0, 1.0) - Material standard
        val t = fraction
        1f - (1f - t) * (1f - t) * (1f - t)
    }
    val EasingSpring = spring<Float>(dampingRatio = 0.7f, stiffness = 200f)
    val EasingSpringSoft = spring<Float>(dampingRatio = 0.8f, stiffness = 150f)
    val EasingSharp = Easing { fraction ->
        val t = fraction
        t * t * t
    }
}

/**
 * Elevation - Flat Industrial, Border-Defined
 */
object NoiseElevation {
    val None = 0.dp
    val Card = 0.dp // Flat, border-defined
    val Modal = 8.dp
    val Overlay = 12.dp
}

/**
 * Visual Effects - Industrial LED Feel
 */
object NoiseEffects {
    val GlowCyan = NoiseColors.AccentCyanGlow
    val GlowAmber = NoiseColors.AccentAmberGlow
    val GlowGreen = NoiseColors.AccentGreenDim
    val BorderGlow = 0.5.dp // Subtle border glow on active
}

/**
 * Build Material3 ColorScheme from Noise Colors
 */
fun noiseDarkColorScheme() = androidx.compose.material3.darkColorScheme(
    primary = NoiseColors.AccentCyan,
    primaryContainer = NoiseColors.AccentCyanDim,
    secondary = NoiseColors.AccentAmber,
    secondaryContainer = NoiseColors.AccentAmberDim,
    tertiary = NoiseColors.AccentGreen,
    surface = NoiseColors.SurfaceBase,
    surfaceContainerLowest = NoiseColors.SurfaceDeep,
    surfaceContainerLow = NoiseColors.SurfaceBase,
    surfaceContainer = NoiseColors.SurfaceRaised,
    surfaceContainerHigh = NoiseColors.SurfaceOverlay,
    surfaceContainerHighest = NoiseColors.SurfaceOverlay,
    background = NoiseColors.SurfaceDeep,
    onPrimary = NoiseColors.TextOnAccent,
    onPrimaryContainer = NoiseColors.TextOnAccent,
    onSecondary = NoiseColors.TextOnAccent,
    onSecondaryContainer = NoiseColors.TextOnAccent,
    onTertiary = NoiseColors.TextOnAccent,
    onSurface = NoiseColors.TextPrimary,
    onSurfaceVariant = NoiseColors.TextSecondary,
    outline = NoiseColors.SurfaceBorder,
    outlineVariant = NoiseColors.SurfaceBorder.copy(alpha = 0.5f),
    inverseSurface = NoiseColors.SurfaceDeep,
    inverseOnSurface = NoiseColors.TextPrimary,
    inversePrimary = NoiseColors.AccentCyan,
    scrim = Color.Black,
)

/**
 * Light color scheme (fallback)
 */
fun noiseLightColorScheme() = androidx.compose.material3.lightColorScheme(
    primary = NoiseColors.AccentCyan.copy(alpha = 0.6f),
    primaryContainer = NoiseColors.AccentCyanDim,
    secondary = NoiseColors.AccentAmber.copy(alpha = 0.7f),
    secondaryContainer = NoiseColors.AccentAmberDim,
    tertiary = NoiseColors.AccentGreen,
    surface = Color(0xFFF5F5F7),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEAEAED),
    surfaceContainer = Color(0xFFE0E0E5),
    surfaceContainerHigh = Color(0xFFD0D0D8),
    surfaceContainerHighest = Color(0xFFC0C0CC),
    background = Color(0xFFFFFFFF),
    onPrimary = Color.White,
    onPrimaryContainer = Color.Black,
    onSecondary = Color.White,
    onSecondaryContainer = Color.Black,
    onTertiary = Color.White,
    onSurface = NoiseColors.SurfaceDeep,
    onSurfaceVariant = Color(0xFF4A4A50),
    outline = Color(0xFFB0B0B8),
    outlineVariant = Color(0xFFD0D0D8),
    inverseSurface = NoiseColors.SurfaceDeep,
    inverseOnSurface = Color.White,
    inversePrimary = NoiseColors.AccentCyan,
    scrim = Color.Black,
)
