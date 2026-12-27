package com.yoyoh.noiseairwave.ui.audio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yoyoh.noiseairwave.MainViewModel
import com.yoyoh.noiseairwave.audio.EqBands
import com.yoyoh.noiseairwave.audio.EqPreset
import com.yoyoh.noiseairwave.data.AppSettings
import com.yoyoh.noiseairwave.ui.components.AutomationToggle
import com.yoyoh.noiseairwave.ui.components.BassBoostSlider
import com.yoyoh.noiseairwave.ui.components.ConnectionCard
import com.yoyoh.noiseairwave.ui.components.PresetChip
import com.yoyoh.noiseairwave.ui.components.VerticalEqSlider
import com.yoyoh.noiseairwave.ui.design.NoiseColors
import com.yoyoh.noiseairwave.ui.design.NoiseShapes
import com.yoyoh.noiseairwave.ui.design.NoiseSpacing
import com.yoyoh.noiseairwave.ui.design.NoiseTypography

@Composable
fun AudioScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val eqState by viewModel.eqState.collectAsStateWithLifecycle()
    val headphone by viewModel.headphone.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()

    var showAppPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(NoiseSpacing.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(NoiseSpacing.SectionGap),
    ) {
        ConnectionCard(
            deviceName = headphone.deviceName,
            isConnected = headphone.connected,
            batteryPercent = headphone.batteryPercent,
            batterySource = headphone.batterySource,
            lastEvent = headphone.lastEvent,
        )

        EqualizerSection(
            settings = settings,
            eqDetail = eqState.detail,
            eqError = eqState.error,
            onToggle = viewModel::setEqEnabled,
            onPresetSelected = viewModel::selectPreset,
            onBandChange = viewModel::setBandGain,
            onBassChange = viewModel::setBassBoost,
        )

        AutomationSection(
            settings = settings,
            onAutoApplyChange = viewModel::setAutoApplyPreset,
            onAutoLaunchChange = viewModel::setAutoLaunchApp,
            onPickApp = { showAppPicker = true },
            onKeepServiceChange = viewModel::setKeepServiceRunning,
        )
    }

    if (showAppPicker) {
        AppPickerDialog(
            apps = apps,
            selectedPackage = settings.launchAppPackage,
            onSelect = {
                viewModel.setLaunchApp(it)
                showAppPicker = false
            },
            onDismiss = { showAppPicker = false },
        )
    }
}

private val SectionTitleStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = NoiseTypography.WeightBold,
    fontSize = NoiseTypography.SizeHeadline,
    lineHeight = 30.sp,
    letterSpacing = NoiseTypography.LetterSpacingTight,
)

private val BodyStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = NoiseTypography.WeightRegular,
    fontSize = NoiseTypography.SizeBody,
    lineHeight = 22.sp,
)

private val LabelStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = NoiseTypography.WeightMedium,
    fontSize = NoiseTypography.SizeLabel,
    lineHeight = 16.sp,
)

@Composable
private fun EqualizerSection(
    settings: AppSettings,
    eqDetail: String,
    eqError: String?,
    onToggle: (Boolean) -> Unit,
    onPresetSelected: (EqPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassChange: (Int) -> Unit,
) {
    SectionCard(title = "10 band equalizer") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = null,
                tint = NoiseColors.AccentCyan,
            )
            Spacer(modifier = Modifier.width(NoiseSpacing.M))
            Spacer(modifier = Modifier.weight(1f))
            Switch(checked = settings.eqEnabled, onCheckedChange = onToggle)
        }

        Spacer(modifier = Modifier.height(NoiseSpacing.ElementGap))

        Text(
            text = eqDetail,
            style = BodyStyle,
            color = NoiseColors.TextSecondary,
        )
        if (eqError != null) {
            Spacer(modifier = Modifier.height(NoiseSpacing.ElementGapSmall))
            Text(
                text = eqError,
                style = BodyStyle,
                color = NoiseColors.AccentRed,
            )
        }

        Spacer(modifier = Modifier.height(NoiseSpacing.ElementGap))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(NoiseSpacing.ElementGapSmall),
        ) {
            EqPreset.entries.forEach { preset ->
                PresetChip(
                    label = preset.label,
                    isSelected = settings.presetId == preset.id,
                    onClick = { onPresetSelected(preset) },
                )
            }
        }

        Spacer(modifier = Modifier.height(NoiseSpacing.ElementGap))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(NoiseSpacing.ElementGapSmall),
        ) {
            settings.bandGains.forEachIndexed { index, gain ->
                Column(
                    modifier = Modifier.width(64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    VerticalEqSlider(
                        label = EqBands.LABELS[index],
                        frequencyHz = EqBands.FREQUENCIES[index],
                        value = gain,
                        onValueChange = { onBandChange(index, it) },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(NoiseSpacing.ElementGap))
        BassBoostSlider(
            value = settings.bassBoost,
            onValueChange = { onBassChange(it) },
        )
    }
}

@Composable
private fun AutomationSection(
    settings: AppSettings,
    onAutoApplyChange: (Boolean) -> Unit,
    onAutoLaunchChange: (Boolean) -> Unit,
    onPickApp: () -> Unit,
    onKeepServiceChange: (Boolean) -> Unit,
) {
    SectionCard(title = "Automation") {
        AutomationToggle(
            title = "Apply preset on connect",
            subtitle = EqPreset.fromId(settings.presetId).label,
            checked = settings.autoApplyPreset,
            onCheckedChange = onAutoApplyChange,
        )

        Spacer(modifier = Modifier.height(NoiseSpacing.ElementGapSmall))

        AutomationToggle(
            title = "Launch app on connect",
            subtitle = settings.launchAppLabel ?: "No app selected",
            checked = settings.autoLaunchApp,
            onCheckedChange = onAutoLaunchChange,
        )

        Spacer(modifier = Modifier.height(NoiseSpacing.ElementGap))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NoiseSpacing.ElementGapSmall),
        ) {
            OutlinedButton(onClick = onPickApp) {
                Text("Choose media app")
            }
            if (settings.launchAppPackage != null) {
                TextButton(onClick = { onPickApp() }) {
                    Text("Change")
                }
            }
        }

        Spacer(modifier = Modifier.height(NoiseSpacing.ElementGapSmall))
        SectionDivider()
        Spacer(modifier = Modifier.height(NoiseSpacing.ElementGapSmall))

        AutomationToggle(
            title = "Keep service running",
            subtitle = "Keeps the EQ active while the app is closed",
            checked = settings.keepServiceRunning,
            onCheckedChange = onKeepServiceChange,
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(NoiseColors.SurfaceRaised, RoundedCornerShape(NoiseShapes.RadiusCard))
            .border(1.dp, NoiseColors.SurfaceBorder, RoundedCornerShape(NoiseShapes.RadiusCard)),
    ) {
        Column(modifier = Modifier.padding(NoiseSpacing.CardPadding)) {
            Text(text = title, style = SectionTitleStyle, color = NoiseColors.TextPrimary)
            Spacer(modifier = Modifier.height(NoiseSpacing.ElementGap))
            content()
        }
    }
}

@Composable
private fun SectionDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(NoiseColors.SurfaceBorder),
    )
}
