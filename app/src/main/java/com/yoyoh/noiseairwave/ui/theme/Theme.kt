package com.yoyoh.noiseairwave.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yoyoh.noiseairwave.ui.design.NoiseColors
import com.yoyoh.noiseairwave.ui.design.NoiseEffects
import com.yoyoh.noiseairwave.ui.design.NoiseSpacing
import com.yoyoh.noiseairwave.ui.design.NoiseShapes
import com.yoyoh.noiseairwave.ui.design.NoiseTypography
import com.yoyoh.noiseairwave.ui.design.noiseDarkColorScheme
import com.yoyoh.noiseairwave.ui.design.noiseLightColorScheme

// No font files ship with the app, so display/UI text falls back to the system
// sans-serif and technical data (dB, Hz, %) to the system monospace. Sizes,
// weights and tracking follow the approved design plan.
private val DisplayFontFamily = FontFamily.Default
private val UIFontFamily = FontFamily.Default
private val MonoFontFamily = FontFamily.Monospace

/**
 * Type scale per the design plan:
 * Display 40sp/48sp · Display small 28sp/36sp · Headline 22sp/30sp ·
 * Title 16sp/24sp · Body 14sp/22sp · Label 12sp/16sp · Caption 11sp/16sp ·
 * Data 9sp/13sp mono with 0.3sp tracking.
 *
 * Material3 roles that share a plan size are deliberately identical; the roles
 * screens and components actually read (headlineSmall, title*, body*, label*)
 * land on the plan sizes above.
 */
private val AppTypography = Typography(
    // Display - Syne intended; Default fallback. Wide, technical, tight tracking.
    displayLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = NoiseTypography.WeightBold,
        fontSize = NoiseTypography.SizeDisplay, // 40.sp
        lineHeight = 48.sp,
        letterSpacing = NoiseTypography.LetterSpacingTight, // -0.5.sp
    ),
    displayMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = NoiseTypography.WeightBold,
        fontSize = NoiseTypography.SizeDisplaySmall, // 28.sp
        lineHeight = 36.sp,
        letterSpacing = -0.3.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightBold,
        fontSize = NoiseTypography.SizeHeadline, // 22.sp
        lineHeight = 30.sp,
    ),
    // Headline
    headlineLarge = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightBold,
        fontSize = NoiseTypography.SizeHeadline, // 22.sp
        lineHeight = 30.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightSemiBold,
        fontSize = NoiseTypography.SizeTitle, // 16.sp
        lineHeight = 24.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightRegular,
        fontSize = NoiseTypography.SizeBody, // 14.sp
        lineHeight = 22.sp,
    ),
    // Title
    titleLarge = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightMedium,
        fontSize = NoiseTypography.SizeTitle, // 16.sp
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightRegular,
        fontSize = NoiseTypography.SizeBody, // 14.sp
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightMedium,
        fontSize = NoiseTypography.SizeLabel, // 12.sp
        lineHeight = 16.sp,
    ),
    // Body
    bodyLarge = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightRegular,
        fontSize = NoiseTypography.SizeBody, // 14.sp
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightRegular,
        fontSize = NoiseTypography.SizeBody, // 14.sp
        lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightMedium,
        fontSize = NoiseTypography.SizeLabel, // 12.sp
        lineHeight = 16.sp,
    ),
    // Label
    labelLarge = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightMedium,
        fontSize = NoiseTypography.SizeLabel, // 12.sp
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = UIFontFamily,
        fontWeight = NoiseTypography.WeightRegular,
        fontSize = NoiseTypography.SizeCaption, // 11.sp
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = MonoFontFamily,
        fontWeight = NoiseTypography.WeightMedium,
        fontSize = NoiseTypography.SizeCaption, // 11.sp
        lineHeight = 16.sp,
        letterSpacing = NoiseTypography.LetterSpacingData, // 0.3.sp
    ),
)

/**
 * Noise Airwave Max 5 theme - dark anodized + electric LED.
 *
 * Dark theme first: [noiseDarkColorScheme] (built from [NoiseColors]) applies
 * when [darkTheme] is true; [noiseLightColorScheme] remains the light fallback.
 * Wallpaper dynamic color is honored on Android 12+ only when explicitly
 * requested, preserving existing behavior.
 *
 * The typography and shapes above feed MaterialTheme, so the design system's
 * modern components (ConnectionCard, BatteryIndicator, VerticalEqSlider,
 * PresetChip, AutomationToggle, BassBoostSlider) render in the anodized + LED
 * voice whenever screens adopt them.
 */
@Composable
fun NoiseAirwaveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> noiseDarkColorScheme()
        else -> noiseLightColorScheme()
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
