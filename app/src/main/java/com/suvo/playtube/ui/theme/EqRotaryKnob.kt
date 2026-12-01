package com.suvo.playtube.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Circular rotary knob for equalizer effects. Drag around the ring to change value.
 * Not a slider — a real knob with working angular drag.
 */
@Composable
fun EqRotaryKnob(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalDynamicPalette.current
    val view = LocalView.current
    val currentOnChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    // Sweep from ~225° to ~-45° (270° travel), classic EQ knob arc
    val startAngle = 135f
    val sweepTotal = 270f
    val activeSweep = sweepTotal * fraction

    var lastAngle by remember { mutableFloatStateOf(Float.NaN) }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .size(88.dp)
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    detectDragGestures(
                        onDragStart = { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            lastAngle = atan2(offset.y - cy, offset.x - cx)
                        },
                        onDragEnd = { lastAngle = Float.NaN },
                        onDragCancel = { lastAngle = Float.NaN },
                        onDrag = { change, _ ->
                            change.consume()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val ang = atan2(change.position.y - cy, change.position.x - cx)
                            if (!lastAngle.isNaN()) {
                                var delta = ang - lastAngle
                                // unwrap to [-PI, PI]
                                while (delta > PI) delta -= (2.0 * PI).toFloat()
                                while (delta < -PI) delta += (2.0 * PI).toFloat()
                                // positive delta = clockwise = increase
                                val deltaFrac = (delta / ((2.0 * PI).toFloat())) * (360f / sweepTotal)
                                val newFrac = (fraction + deltaFrac).coerceIn(0f, 1f)
                                val newVal = valueRange.start + newFrac * span
                                if (newVal != value) {
                                    view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                                    currentOnChange(newVal)
                                }
                            }
                            lastAngle = ang
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val accent = lerp(palette.primary, Color.White, 0.12f)
            Canvas(modifier = Modifier.size(88.dp)) {
                val stroke = 7.dp.toPx()
                val pad = stroke / 2f + 2.dp.toPx()
                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                val topLeft = Offset(pad, pad)

                // Track
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                // Active arc
                if (activeSweep > 0.5f) {
                    drawArc(
                        color = accent,
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                // Knob body
                val r = size.minDimension * 0.32f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF3A3A42), Color(0xFF1A1A20))
                    ),
                    radius = r
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = r,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                // Indicator notch
                val angleRad = Math.toRadians((startAngle + activeSweep).toDouble())
                val nx = center.x + cos(angleRad).toFloat() * (r * 0.62f)
                val ny = center.y + sin(angleRad).toFloat() * (r * 0.62f)
                drawCircle(color = Color.White.copy(alpha = 0.92f), radius = 3.5.dp.toPx(), center = Offset(nx, ny))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            valueText,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = palette.primary,
            textAlign = TextAlign.Center
        )
    }
}
