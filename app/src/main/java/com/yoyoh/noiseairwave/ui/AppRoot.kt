package com.yoyoh.noiseairwave.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yoyoh.noiseairwave.BleViewModel
import com.yoyoh.noiseairwave.MainViewModel
import com.yoyoh.noiseairwave.ui.audio.AudioScreen
import com.yoyoh.noiseairwave.ui.components.ConnectionCard
import com.yoyoh.noiseairwave.ui.design.NoiseColors
import com.yoyoh.noiseairwave.ui.design.NoiseEffects
import com.yoyoh.noiseairwave.ui.design.NoiseSpacing
import com.yoyoh.noiseairwave.ui.design.NoiseShapes
import com.yoyoh.noiseairwave.ui.design.NoiseTypography
import com.yoyoh.noiseairwave.ui.hardware.HardwareScreen

private val BottomBarHeight = 80.dp

@Composable
fun AppRoot() {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val mainViewModel: MainViewModel = viewModel()
    val bleViewModel: BleViewModel = viewModel()

    val headphone by mainViewModel.headphone.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = NoiseColors.SurfaceDeep,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = NoiseSpacing.L) // status-bar buffer under edge-to-edge
            ) {
                ConnectionCard(
                    deviceName = headphone.deviceName,
                    isConnected = headphone.connected,
                    batteryPercent = headphone.batteryPercent,
                    batterySource = headphone.batterySource,
                    lastEvent = headphone.lastEvent,
                )
            }
        },
        bottomBar = {
            BottomNavigation(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
            )
        },
    ) { innerPadding ->
        when (selectedTab) {
            0 -> AudioScreen(
                viewModel = mainViewModel,
                modifier = Modifier.padding(innerPadding),
            )
            else -> HardwareScreen(
                viewModel = bleViewModel,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun BottomNavigation(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(BottomBarHeight)
            .background(NoiseColors.SurfaceBase.copy(alpha = 0.85f))
            .border(
                1.dp,
                NoiseColors.SurfaceBorder.copy(alpha = 0.4f),
                RoundedCornerShape(NoiseShapes.RadiusL),
            ),
    ) {
        val tabWidthDp = maxWidth / 2

        val indicatorX = remember { Animatable(if (selectedTab == 0) 0f else tabWidthDp.value) }
        LaunchedEffect(selectedTab) {
            val target = if (selectedTab == 0) 0f else tabWidthDp.value
            indicatorX.animateTo(
                targetValue = target,
                animationSpec = spring(stiffness = 400f, dampingRatio = 18f),
            )
        }

        // Glass top-edge highlight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            NoiseColors.AccentCyan.copy(alpha = 0.4f),
                            Color.Transparent,
                        ),
                    ),
                )
                .align(Alignment.TopCenter),
        )

        // Jumping active indicator
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp)
                .background(NoiseColors.AccentCyan)
                .offset(x = indicatorX.value.dp, y = 0.dp)
                .align(Alignment.BottomCenter),
        )

        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(NoiseColors.SurfaceBorder.copy(alpha = 0.3f)),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NoiseSpacing.M, vertical = NoiseSpacing.XS),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BottomTab(
                    modifier = Modifier.weight(1f),
                    selected = selectedTab == 0,
                    onClick = { onTabSelected(0) },
                    icon = Icons.Filled.GraphicEq,
                    label = "Audio",
                )
                BottomTab(
                    modifier = Modifier.weight(1f),
                    selected = selectedTab == 1,
                    onClick = { onTabSelected(1) },
                    icon = Icons.Filled.Bluetooth,
                    label = "Hardware",
                )
            }
        }
    }
}

@Composable
private fun BottomTab(
    modifier: Modifier = Modifier,
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
) {
    val glow by animateColorAsState(
        targetValue = if (selected) NoiseEffects.GlowCyan else Color.Transparent,
        animationSpec = tween<Color>(durationMillis = 200),
    )

    Box(
        modifier = modifier
            .clickable { onClick() }
            .background(glow, RoundedCornerShape(NoiseShapes.RadiusPill)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) NoiseColors.AccentCyan else NoiseColors.TextTertiary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.height(NoiseSpacing.XS))
            Text(
                text = label,
                style = TabStyle(selected),
                color = if (selected) NoiseColors.AccentCyan else NoiseColors.TextTertiary,
            )
        }
    }
}

private fun TabStyle(selected: Boolean): TextStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = if (selected) NoiseTypography.WeightBold else NoiseTypography.WeightMedium,
    fontSize = NoiseTypography.SizeCaption,
    lineHeight = 16.sp,
    letterSpacing = NoiseTypography.LetterSpacingNormal,
)
