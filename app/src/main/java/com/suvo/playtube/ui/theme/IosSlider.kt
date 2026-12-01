package com.suvo.playtube.ui.theme

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.unit.lerp as lerpDp
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * iOS 26 style slider: thin track with an accent fill and a white pill thumb. While touched the
 * thumb turns into a translucent glass lens that grows, and stretches with finger speed
 * (squash & stretch), then springs back when released.
 *
 * Use this for settings-type sliders (Equalizer, etc). The video seek bar keeps SuvoLiquidSlider.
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
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(0.62f, 380f), label = "iosPress")

    val insetPx = with(density) { INSET.toPx() }
    val trackW = (widthPx - insetPx * 2f).coerceAtLeast(1f)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val targetX = insetPx + fraction * trackW

    // The thumb trails the finger slightly with a spring; the lag becomes the stretch.
    val thumbX = remember { Animatable(targetX) }
    LaunchedEffect(targetX, pressed) {
        thumbX.animateTo(
            targetX,
            if (pressed) spring(dampingRatio = 0.72f, stiffness = 1100f) else spring(dampingRatio = 0.8f, stiffness = 520f)
        )
    }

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
    val stretchPx = abs(targetX - thumbX.value)
    val stretchDp = with(density) { (stretchPx * 0.9f).toDp() }.coerceAtMost(30.dp)
    val thumbW = lerpDp(38.dp, 58.dp, press) + stretchDp * press
    val thumbH = lerpDp(24.dp, 34.dp, press)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .alpha(if (enabled) 1f else 0.4f)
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
                        // Plain tap (finger lifted without moving): jump to that spot.
                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                        if (up != null && !up.pressed && !up.isConsumed) commit(up.position.x)
                    }
                    pressed = false
                    currentOnFinished?.invoke()
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = INSET)
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
        )
        // Fill (ends at the thumb center)
        Box(
            modifier = Modifier
                .offset(x = INSET)
                .height(6.dp)
                .width(with(density) { (thumbX.value - insetPx).coerceAtLeast(0f).toDp() })
                .clip(CircleShape)
                .background(accent)
        )
        // Thumb: white pill at rest, glass lens while pressed
        Box(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset((thumbX.value - with(density) { thumbW.toPx() } / 2f).roundToInt(), 0) }
                .size(thumbW, thumbH)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .alpha(1f - press)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color(0xFFF2F2F5))
            )
            if (press > 0.01f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(press)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.08f))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.25f))
                            ),
                            CircleShape
                        )
                )
            }
        }
    }
}

private val INSET = 22.dp
