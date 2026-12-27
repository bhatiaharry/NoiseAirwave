package com.yoyoh.noiseairwave.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yoyoh.noiseairwave.ui.design.NoiseColors
import com.yoyoh.noiseairwave.ui.design.NoiseShapes
import com.yoyoh.noiseairwave.ui.design.NoiseSpacing
import com.yoyoh.noiseairwave.ui.design.NoiseTypography
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// ========================================================================
// CONNECTION CARD - Hero Status Display (Audio Gear Style)
// ========================================================================

@Composable
fun ConnectionCard(
    deviceName: String?,
    isConnected: Boolean,
    batteryPercent: Int?,
    batterySource: String?,
    lastEvent: String?,
) {
    val bgColor = animateColorAsState(
        targetValue = if (isConnected) NoiseColors.SurfaceRaised else NoiseColors.SurfaceBase,
        animationSpec = tween<Color>(300),
    )
    val borderColor = animateColorAsState(
        targetValue = if (isConnected) NoiseColors.AccentGreen else NoiseColors.SurfaceBorder,
        animationSpec = tween<Color>(300),
    )
    val glowAlpha = mutableStateOf(if (isConnected) 0.12f else 0f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(NoiseSpacing.ScreenPadding)
            .background(bgColor.value, RoundedCornerShape(NoiseShapes.RadiusCard))
            .border(1.dp, borderColor.value, RoundedCornerShape(NoiseShapes.RadiusCard))
    ) {
        if (glowAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        NoiseColors.AccentGreen.copy(alpha = glowAlpha.value),
                        RoundedCornerShape(NoiseShapes.RadiusCard),
                    )
            )
        }

        Column(
            modifier = Modifier.padding(NoiseSpacing.CardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ConnectionDot(isConnected = isConnected)
                    androidx.compose.foundation.layout.Spacer(Modifier.width(NoiseSpacing.M))
                    Column {
                        Text(
                            text = deviceName ?: "Noise Airwave Max 5",
                            style = MaterialTheme.typography.headlineSmall,
                            color = NoiseColors.TextPrimary,
                        )
                        Text(
                            text = if (isConnected) "CONNECTED" else "DISCONNECTED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConnected) NoiseColors.AccentGreen else NoiseColors.TextTertiary,
                        )
                    }
                }

                batteryPercent?.let { percent ->
                    BatteryIndicator(percent = percent)
                }
            }

            (batterySource ?: lastEvent)?.let { source ->
                androidx.compose.foundation.layout.Spacer(Modifier.height(NoiseSpacing.S))
                Text(
                    text = source,
                    style = MaterialTheme.typography.labelSmall,
                    color = NoiseColors.TextTertiary,
                )
            }
        }
    }
}

@Composable
fun ConnectionDot(isConnected: Boolean) {
    val color by animateColorAsState(
        targetValue = if (isConnected) NoiseColors.AccentGreen else NoiseColors.TextTertiary,
        animationSpec = tween<Color>(300),
    )
    val scale = remember { mutableStateOf(if (isConnected) 1f else 0.7f) }
    LaunchedEffect(isConnected) {
        scale.value = if (isConnected) 1f else 0.7f
    }

    Box(
        modifier = Modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .size(10.dp)
            .background(color, RoundedCornerShape(5.dp))
    )
}

@Composable
fun BatteryIndicator(percent: Int) {
    val fillColor = when {
        percent <= 15 -> NoiseColors.AccentRed
        percent <= 40 -> NoiseColors.AccentAmber
        else -> NoiseColors.AccentGreen
    }
    val fillWidth = (percent / 100f).coerceIn(0f, 1f)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(22.dp)
                .background(NoiseColors.SurfaceBorder, RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(fillWidth.dp)
                    .background(fillColor, RoundedCornerShape(3.dp))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(4.dp)
                    .height(12.dp)
                    .background(NoiseColors.SurfaceBorder, RoundedCornerShape(2.dp))
                    .offset(x = 2.dp)
            )
        }
        androidx.compose.foundation.layout.Spacer(Modifier.width(NoiseSpacing.S))
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FontFamily.Monospace,
            color = fillColor,
        )
    }
}

// ========================================================================
// VERTICAL EQ BAND SLIDER - Precision Audio Control
// ========================================================================

@Composable
fun VerticalEqSlider(
    label: String,
    frequencyHz: Int,
    value: Float,
    onValueChange: (Float) -> Unit,
    enabled: Boolean = true,
) {
    val activeColor = when {
        value > 6 -> NoiseColors.AccentRed
        value > 3 -> NoiseColors.AccentAmber
        value > 0 -> NoiseColors.AccentAmber
        value > -3 -> NoiseColors.AccentGreen
        value > -6 -> NoiseColors.AccentCyan
        else -> NoiseColors.AccentCyan
    }
    val thumbColor = if (enabled) activeColor else NoiseColors.TextDisabled

    var dragValue by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        if (dragValue != value) dragValue = value
    }

    Column(
        modifier = Modifier
            .width(64.dp)
            .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "${frequencyHz} Hz",
            style = MaterialTheme.typography.labelSmall,
            color = NoiseColors.TextTertiary,
        )

        Text(
            text = if (value >= 0) "+${String.format("%.1f", value)}" else String.format("%.1f", value),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            color = if (enabled) activeColor else NoiseColors.TextDisabled,
        )

        androidx.compose.foundation.layout.Spacer(Modifier.height(NoiseSpacing.S))

        var dragValue by remember { mutableStateOf(value) }
        LaunchedEffect(value) { dragValue = value }

        Box(
            modifier = Modifier
                .width(12.dp)
                .height(200.dp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val heightPx = 200.dp.roundToPx() - 28.dp.roundToPx()
                            val deltaY = change.position.y - change.previousPosition.y
                            val delta = -deltaY / heightPx
                            dragValue = (dragValue + delta * 24f).coerceIn(-12f, 12f)
                            onValueChange(dragValue)
                        },
                    )
                    detectTapGestures { offset ->
                        val heightPx = 200.dp.roundToPx() - 28.dp.roundToPx()
                        val fraction = 1f - ((offset.y - 14.dp.roundToPx()) / heightPx).coerceIn(0f, 1f)
                        dragValue = (fraction * 24f - 12f).coerceIn(-12f, 12f)
                        onValueChange(dragValue)
                    }
                },
        ) {
            Canvas(
                modifier = Modifier
                    .width(12.dp)
                    .height(200.dp)
            ) {
                val heightPx = size.height
                val widthPx = size.width
                val cx = widthPx / 2f
                val thumbRadiusPx = 14.dp.toPx()
                val usableHeight = heightPx - 2f * thumbRadiusPx
                val topY = thumbRadiusPx
                val centerY = topY + usableHeight * 0.5f
                val thumbY = topY + usableHeight * (1f - ((dragValue + 12f) / 24f).coerceIn(0f, 1f))

                val activeColor = when {
                    dragValue > 6 -> NoiseColors.AccentRed
                    dragValue > 3 -> NoiseColors.AccentAmber
                    dragValue > 0 -> NoiseColors.AccentAmber
                    dragValue > -3 -> NoiseColors.AccentGreen
                    dragValue > -6 -> NoiseColors.AccentCyan
                    else -> NoiseColors.AccentCyan
                }
                val thumbColor = if (enabled) activeColor else NoiseColors.TextDisabled

                drawRoundRect(
                    color = NoiseColors.SurfaceBorder,
                    topLeft = Offset(cx - 4.dp.toPx(), topY),
                    size = Size(8.dp.toPx(), usableHeight),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )

                val activeTop = minOf(thumbY, centerY)
                val activeHeight = abs(thumbY - centerY)
                if (activeHeight > 1f) {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(cx - 4.dp.toPx(), activeTop),
                        size = Size(8.dp.toPx(), activeHeight),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                }

                drawRoundRect(
                    color = NoiseColors.TextTertiary.copy(alpha = 0.3f),
                    topLeft = Offset(cx - 4.dp.toPx(), centerY - 1.dp.toPx()),
                    size = Size(8.dp.toPx(), 2.dp.toPx()),
                    cornerRadius = CornerRadius(1.dp.toPx()),
                )

                drawCircle(
                    color = thumbColor,
                    radius = 14.dp.toPx(),
                    center = Offset(cx, thumbY),
                )

                if (enabled) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.9f),
                        radius = thumbRadiusPx * 0.3f,
                        center = Offset(cx, thumbY),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .width(36.dp)
                .height(200.dp)
                .padding(start = NoiseSpacing.S),
        ) {
            listOf(12, 6, 0, -6, -12).forEach { db ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Text(
                        text = if (db >= 0) "+$db" else "$db",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                        ),
                        color = NoiseColors.TextTertiary.copy(alpha = 0.4f),
                    )
                }
            }
        }
    }
}

// ========================================================================
// PRESET CHIP - Styled filter chip for EQ presets
// ========================================================================

@Composable
fun PresetChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val bgColor = if (isSelected) NoiseColors.AccentCyan else NoiseColors.SurfaceRaised
    val textColor = if (isSelected) Color.Black else NoiseColors.TextPrimary
    val borderColor = if (isSelected) NoiseColors.AccentCyan else NoiseColors.SurfaceBorder

    TextButton(
        onClick = onClick,
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(NoiseShapes.RadiusPill))
            .border(1.5.dp, borderColor, RoundedCornerShape(NoiseShapes.RadiusPill))
            .padding(horizontal = NoiseSpacing.L, vertical = NoiseSpacing.XS),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
        )
    }
}

// ========================================================================
// AUTOMATION TOGGLE ROW - Industrial Switch
// ========================================================================

@Composable
fun AutomationToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val animation = remember { Animatable(if (checked) 1f else 0f) }
    LaunchedEffect(checked) {
        animation.animateTo(
            targetValue = if (checked) 1f else 0f,
            animationSpec = tween(durationMillis = 180),
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = NoiseSpacing.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = NoiseColors.TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = NoiseColors.TextTertiary)
        }

        Box(
            modifier = Modifier
                .width(56.dp)
                .height(30.dp)
                .background(if (animation.value > 0.5f) NoiseColors.AccentCyanDim else NoiseColors.SurfaceBorder, RoundedCornerShape(NoiseShapes.RadiusPill))
                .border(
                    if (animation.value > 0.5f) 0.dp else 1.dp,
                    if (animation.value > 0.5f) Color.Transparent else NoiseColors.SurfaceBorder,
                    RoundedCornerShape(NoiseShapes.RadiusPill),
                )
                .pointerInput(checked) {
                    detectTapGestures { onCheckedChange(!checked) }
                }
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = animation.value * 26.dp.toPx() }
                    .width(26.dp)
                    .height(26.dp)
                    .background(if (animation.value > 0.5f) NoiseColors.AccentCyan else NoiseColors.TextDisabled, RoundedCornerShape(13.dp))
                    .offset(x = if (animation.value > 0.5f) 26.dp else 2.dp, y = 2.dp)
            )
        }
    }
}

// ========================================================================
// BASS BOOST SLIDER - Horizontal with value display
// ========================================================================

@Composable
fun BassBoostSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    enabled: Boolean = true,
) {
    val fillColor = if (value > 0) NoiseColors.AccentAmber else NoiseColors.SurfaceBorder

    Column(modifier = Modifier.fillMaxWidth()) {
        var dragValue by remember { mutableStateOf(value) }
        LaunchedEffect(value) {
            if (dragValue != value) dragValue = value
        }

        val fillColor = if (dragValue > 0) NoiseColors.AccentAmber else NoiseColors.SurfaceBorder

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "BASS BOOST", style = MaterialTheme.typography.bodyMedium, color = NoiseColors.TextSecondary)
            Text(
                text = "$dragValue%",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                color = if (enabled) fillColor else NoiseColors.TextDisabled,
            )
        }

        androidx.compose.foundation.layout.Spacer(Modifier.height(NoiseSpacing.XS))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { dragValue = value },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val deltaY = change.position.y - change.previousPosition.y
                            val delta = -deltaY / 200f
                            dragValue = (dragValue + (delta * 100).toInt()).coerceIn(0, 100)
                            onValueChange(dragValue)
                        },
                    )
                    detectTapGestures { offset ->
                        val fraction = (offset.x / 300f).coerceIn(0f, 1f)
                        dragValue = (fraction * 100).toInt()
                        onValueChange(dragValue)
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                val trackY = h / 2f
                val trackH = 6.dp.toPx()
                val fraction = (dragValue / 100f).coerceIn(0f, 1f)
                val fillW = size.width * fraction

                drawRoundRect(
                    color = NoiseColors.SurfaceBorder,
                    topLeft = Offset(0f, trackY - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = CornerRadius(trackH / 2f),
                )

                if (fillW > 0) {
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(0f, trackY - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = CornerRadius(trackH / 2f),
                    )
                }

                val thumbX = fillW
                val thumbR = 14.dp.toPx()
                drawCircle(
                    color = if (enabled) fillColor else NoiseColors.TextDisabled,
                    radius = thumbR,
                    center = Offset(thumbX, trackY),
                )
                if (enabled) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.9f),
                        radius = thumbR * 0.3f,
                        center = Offset(thumbX, trackY),
                    )
                }
            }
        }
    }
}
