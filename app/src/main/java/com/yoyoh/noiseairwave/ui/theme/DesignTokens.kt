package com.yoyoh.noiseairwave.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Noise Airwave Max 5 - Design Tokens
 *
 * Inspired by professional audio equipment: dark anodized aluminum surfaces,
 * electric cyan LED indicators, warm tube-amber accents, precision typography.
 */
object DesignTokens {

    // ===== COLOR =====
    // Base surfaces - dark anodized aluminum
    val SurfaceDeep = Color(0xFF0A0A0C)
    val SurfaceBase = Color(0xFF121214)
    val SurfaceRaised = Color(0xFF1A1A1D)
    val SurfaceOverlay = Color(0xFF222226)

    // Accent colors - audio gear LED palette
    val AccentCyan = Color(0xFF00E5FF)
    val AccentCyanDim = Color(0x3300E5FF)
    val AccentAmber = Color(0xFFF5A623)
    val AccentAmberDim = Color(0x33F5A623)
    val AccentGreen = Color(0xFF00FF88)
    val AccentRed = Color(0xFFFF3B30)

    // Text hierarchy
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB8B8BC)
    val TextTertiary = Color(0xFF7A7A80)
    val TextDisabled = Color(0xFF4A4A50)

    // Borders / dividers
    val BorderSubtle = Color(0xFF2A2A2E)
    val BorderAccent = Color(0xFF00E5FF)

    // State colors
    val ConnectedGreen = AccentGreen
    val DisconnectedGrey = TextTertiary
    val WarningAmber = AccentAmber

    // ===== TYPOGRAPHY =====
    // Font family names (must match files in res/font/)
    val FontMono = "jetbrains_mono"
    val FontMonoMedium = "jetbrains_mono_medium"
    val FontMonoBold = "jetbrains_mono_bold"
    val FontUI = "space_grotesk"
    val FontUIMedium = "space_grotesk_medium"
    val FontUISemiBold = "space_grotesk_semibold"
    val FontUIBold = "space_grotesk_bold"
    val FontDisplay = "syne_bold"

    // Type scale
    val SizeDisplay = 36.sp
    val SizeHeadline = 24.sp
    val SizeTitle = 18.sp
    val SizeBody = 15.sp
    val SizeLabel = 13.sp
    val SizeCaption = 11.sp
    val SizeMicro = 9.sp

    // ===== SPACING =====
    val SpaceXS = 4.dp
    val SpaceS = 8.dp
    val SpaceM = 16.dp
    val SpaceL = 24.dp
    val SpaceXL = 32.dp
    val Space2XL = 48.dp

    // ===== SHAPE =====
    val RadiusS = 8.dp
    val RadiusM = 12.dp
    val RadiusL = 16.dp
    val RadiusPill = 999.dp

    // ===== ELEVATION / GLOW =====
    val ElevationCard = 0.dp
    val ElevationModal = 8.dp
    val GlowCyan = AccentCyanDim
    val GlowAmber = AccentAmberDim

    // ===== MOTION =====
    val DurationFast = 120
    val DurationNormal = 220
    val DurationSlow = 350
}
