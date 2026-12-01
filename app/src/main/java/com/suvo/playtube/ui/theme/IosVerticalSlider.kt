package com.suvo.playtube.ui.theme

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * iOS Control-Center style vertical slider. The pill fills from the center line (0 dB) upward for
 * boosts and downward for cuts. Steps of 0.5, snaps to 0 and gives a haptic tick.
 */
@Composable
fun IosVerticalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = -12f..12f,
    enabled: Boolean = true,
    pillWidth: Dp = 24.dp,
    step: Float = 0.5f
) {
    val palette = LocalDynamicPalette.current
    val view = LocalView.current
    var heightPx by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    val grow by animateFloatAsState(if (dragging) 1.14f else 1f, spring(0.6f, 380f), label = "vGrow")

    val span = valueRange.endInclusive - valueRange.start
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val fillColor = if (enabled) lerp(palette.primary, Color.White, 0.70f) else Color.White.copy(alpha = 0.40f)

    fun commit(y: Float) {
        val frac = 1f - (y / heightPx).coerceIn(0f, 1f)
        var v = valueRange.start + frac * span
        v = (v / step).roundToInt() * step
        if (abs(v) < step * 0.8f) v = 0f
        v = v.coerceIn(valueRange.start, valueRange.endInclusive)
        if (v != value) {
            view.performHapticFeedback(
                if (v == 0f) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
            )
            onValueChange(v)
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(pillWidth + 12.dp)
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                detectTapGestures { pos -> commit(pos.y) }
            }
            .pointerInput(valueRange) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> dragging = true; commit(offset.y) },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onVerticalDrag = { change, _ -> commit(change.position.y) }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(pillWidth)
                .graphicsLayer { scaleX = grow; scaleY = 1f }
                .clip(CircleShape)
                .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRect(Color.White.copy(alpha = 0.14f))
                val mid = size.height * 0.5f
                val y = size.height * (1f - fraction)
                if (y < mid) {
                    drawRect(fillColor, topLeft = Offset(0f, y), size = Size(size.width, mid - y))
                } else {
                    drawRect(fillColor, topLeft = Offset(0f, mid), size = Size(size.width, y - mid))
                }
                // 0 dB marker
                drawRect(
                    Color.White.copy(alpha = 0.55f),
                    topLeft = Offset(size.width * 0.28f, mid - 0.75.dp.toPx()),
                    size = Size(size.width * 0.44f, 1.5.dp.toPx())
                )
            }
        }
    }
}
