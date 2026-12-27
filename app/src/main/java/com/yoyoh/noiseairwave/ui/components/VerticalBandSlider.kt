package com.yoyoh.noiseairwave.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * A vertical slider for the equalizer bands. Material 3 only ships a horizontal [Slider], and
 * rotating one collapses the track because the layout constraints are applied before the
 * rotation, so this draws and handles the gesture itself.
 */
@Composable
fun VerticalBandSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = -12f..12f,
    trackHeight: Dp = 150.dp,
    activeColor: Color = Color.Unspecified,
    inactiveColor: Color = Color.Unspecified,
    thumbColor: Color = Color.Unspecified,
) {
    val density = LocalDensity.current
    val trackHeightPx = with(density) { trackHeight.toPx() }
    val thumbRadiusPx = with(density) { 8.dp.toPx() }
    val trackWidthPx = with(density) { 5.dp.toPx() }

    val range = valueRange.endInclusive - valueRange.start
    // The draggable area is the track without the thumb radius at either end.
    val usable = trackHeightPx - 2f * thumbRadiusPx
    val bottom = trackHeightPx - thumbRadiusPx

    fun valueFor(y: Float): Float {
        if (range <= 0f || usable <= 0f) return valueRange.start
        val normalized = ((bottom - y) / usable).coerceIn(0f, 1f)
        return valueRange.start + normalized * range
    }

    var dragValue by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        if (dragValue != value) dragValue = value
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragValue = value },
                    onDragEnd = { },
                    onDragCancel = { },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val deltaY = change.position.y - change.previousPosition.y
                        val delta = -deltaY / usable * range
                        dragValue = (dragValue + delta).coerceIn(valueRange.start, valueRange.endInclusive)
                        onValueChange(dragValue)
                    },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    dragValue = valueFor(offset.y)
                    onValueChange(dragValue)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(trackHeight)) {
            val centerX = size.width / 2f
            val top = thumbRadiusPx
            val fraction = ((dragValue - valueRange.start) / range).coerceIn(0f, 1f)
            val thumbY = bottom - fraction * usable

            // Inactive track.
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(centerX - trackWidthPx / 2f, top),
                size = Size(trackWidthPx, usable),
                cornerRadius = CornerRadius(trackWidthPx / 2f),
            )
            // Active part, growing from the centre towards the thumb.
            val activeTop = minOf(thumbY, size.height / 2f)
            val activeHeight = abs(thumbY - size.height / 2f)
            if (activeHeight > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(centerX - trackWidthPx / 2f, activeTop),
                    size = Size(trackWidthPx, activeHeight),
                    cornerRadius = CornerRadius(trackWidthPx / 2f),
                )
            }
            // Thumb.
            drawCircle(color = thumbColor, radius = thumbRadiusPx, center = Offset(centerX, thumbY))
        }
    }
}
