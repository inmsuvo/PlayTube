package com.suvo.playtube.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Clean circular-thumb slider for Equalizer effect controls.
 * Thin track + accent fill + solid white circular thumb.
 * Press scales the thumb slightly; no lag / dual-element / stretch ghost circle.
 */
@Composable
fun IosSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    step: Float? = null,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val palette = LocalDynamicPalette.current
    val view = LocalView.current
    val density = LocalDensity.current

    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val currentValue by rememberUpdatedState(value)

    var widthPx by remember { mutableFloatStateOf(1f) }
    var pressed by remember { mutableStateOf(false) }
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "iosPress"
    )

    val insetPx = with(density) { INSET.toPx() }
    val trackW = (widthPx - insetPx * 2f).coerceAtLeast(1f)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val thumbCenterX = insetPx + fraction * trackW

    fun commit(x: Float) {
        val frac = ((x - insetPx) / trackW).coerceIn(0f, 1f)
        var v = valueRange.start + frac * span
        if (step != null && step > 0f) v = (v / step).roundToInt() * step
        v = v.coerceIn(valueRange.start, valueRange.endInclusive)
        if (v != currentValue) {
            if (step != null) view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
            currentOnChange(v)
        }
    }

    val accent = lerp(palette.primary, Color.White, 0.12f)
    val thumbSize = 22.dp + (6.dp * press) // 22 → 28 on press

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, valueRange, step) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                    if (slop != null) {
                        commit(slop.position.x)
                        horizontalDrag(slop.id) { change ->
                            commit(change.position.x)
                            change.consume()
                        }
                    } else {
                        // Tap without drag: jump to that spot
                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                        if (up != null && !up.pressed && !up.isConsumed) commit(up.position.x)
                    }
                    pressed = false
                    currentOnFinished?.invoke()
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Track background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = INSET)
                .height(5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (enabled) 0.14f else 0.08f))
        )
        // Filled portion up to thumb center
        Box(
            modifier = Modifier
                .offset(x = INSET)
                .height(5.dp)
                .width(with(density) { (thumbCenterX - insetPx).coerceAtLeast(0f).toDp() })
                .clip(CircleShape)
                .background(if (enabled) accent else accent.copy(alpha = 0.4f))
        )
        // Single circular thumb — no dual layers, no stretch ghost
        Box(
            modifier = Modifier
                .offset {
                    val half = with(density) { thumbSize.toPx() } / 2f
                    androidx.compose.ui.unit.IntOffset(
                        (thumbCenterX - half).roundToInt(),
                        0
                    )
                }
                .size(thumbSize)
                .shadow(if (pressed) 6.dp else 3.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    if (pressed) {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.95f),
                                Color.White.copy(alpha = 0.82f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(Color(0xFFF8F8FA), Color(0xFFE8E8EC))
                        )
                    }
                )
                .border(
                    width = 0.8.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.9f),
                            Color.White.copy(alpha = 0.35f)
                        )
                    ),
                    shape = CircleShape
                )
        )
    }
}

private val INSET = 14.dp
