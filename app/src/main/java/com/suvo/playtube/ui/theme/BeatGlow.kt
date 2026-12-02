package com.suvo.playtube.ui.theme

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.suvo.playtube.player.BeatAnalyzer
import com.suvo.playtube.player.BeatLevels
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/** Smoothed, frame-rate independent beat values. Only read inside draw lambdas. */
@Stable
class BeatGlowState {
    var bass by mutableFloatStateOf(0f)
    var mid by mutableFloatStateOf(0f)
    var high by mutableFloatStateOf(0f)
    /** Master fade 0..1 (fades in/out when the feature starts/stops). */
    var intensity by mutableFloatStateOf(0f)
    /** Drift clock; advances faster with mids/highs. */
    var phase by mutableFloatStateOf(0f)
}

val LocalBeatGlow = staticCompositionLocalOf<BeatGlowState?> { null }

/**
 * Shared audio-reactive BeatGlow controller reused by both MainActivity and EqualizerActivity.
 * Registers this screen as an independent consumer of [beatAnalyzer] so transitioning between
 * activities never stops the shared FFT capture.
 */
@Composable
fun rememberAudioBeatGlowState(
    owner: String,
    beatSyncEnabled: Boolean,
    isPlaying: Boolean,
    currentVideoId: String?,
    audioSessionId: Int,
    beatAnalyzer: BeatAnalyzer,
    onPermissionMissing: (() -> Unit)? = null
): BeatGlowState {
    val context = LocalContext.current
    val state = remember { BeatGlowState() }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val micGranted = ContextCompat.checkSelfPermission(
        context, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
    val beatActive = beatSyncEnabled && micGranted && isPlaying &&
        lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    LaunchedEffect(beatSyncEnabled, micGranted) {
        if (beatSyncEnabled && !micGranted) {
            onPermissionMissing?.invoke()
        }
    }
    LaunchedEffect(owner, beatActive, currentVideoId, audioSessionId) {
        beatAnalyzer.setConsumerActive(owner, beatActive, audioSessionId)
    }
    DisposableEffect(owner) {
        onDispose {
            beatAnalyzer.setConsumerActive(owner, false, 0)
        }
    }
    BeatGlowDriver(
        state = state,
        levels = beatAnalyzer.levels,
        active = beatActive
    )
    return state
}

/**
 * Runs the 60fps smoothing loop. The loop only runs while [active] or while fading out,
 * so it costs nothing when Beat Sync is off.
 */
@Composable
fun BeatGlowDriver(
    state: BeatGlowState,
    levels: StateFlow<BeatLevels>,
    active: Boolean
) {
    LaunchedEffect(active, levels) {
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f).coerceIn(0.001f, 0.1f)
            last = now

            val target = if (active) levels.value else BeatLevels()
            state.bass = follow(state.bass, target.bass, dt, attackTau = 0.045f, decayTau = 0.24f)
            state.mid = follow(state.mid, target.mid, dt, attackTau = 0.08f, decayTau = 0.30f)
            state.high = follow(state.high, target.high, dt, attackTau = 0.08f, decayTau = 0.30f)
            state.intensity = follow(state.intensity, if (active) 1f else 0f, dt, attackTau = 0.7f, decayTau = 0.5f)
            state.phase += dt * (0.10f + state.mid * 0.35f + state.high * 0.25f)

            if (!active && state.intensity < 0.003f) {
                state.intensity = 0f
                state.bass = 0f; state.mid = 0f; state.high = 0f
                break
            }
        }
    }
}

private fun follow(current: Float, target: Float, dt: Float, attackTau: Float, decayTau: Float): Float {
    val tau = if (target > current) attackTau else decayTau
    val k = 1f - exp(-dt / tau)
    return current + (target - current) * k
}

private class Blob(
    val x: Float, val y: Float, val radius: Float,
    val colorIndex: Int, val speedX: Float, val speedY: Float, val offset: Float, val weight: Float
)

private val blobs = listOf(
    Blob(x = 0.18f, y = 0.02f, radius = 0.78f, colorIndex = 0, speedX = 0.9f, speedY = 0.7f, offset = 0.0f, weight = 1.00f),
    Blob(x = 0.80f, y = 0.00f, radius = 0.72f, colorIndex = 1, speedX = 0.7f, speedY = 0.9f, offset = 1.9f, weight = 0.95f),
    Blob(x = 0.50f, y = 0.08f, radius = 0.66f, colorIndex = 2, speedX = 1.1f, speedY = 0.6f, offset = 3.7f, weight = 0.85f),
    Blob(x = 0.32f, y = 0.16f, radius = 0.55f, colorIndex = 3, speedX = 0.6f, speedY = 1.0f, offset = 5.2f, weight = 0.70f)
)

/**
 * Gemini-style aurora glow: 2 pre-rendered cached blob layers whose radial gradients are built
 * ONCE per palette/size change via drawWithCache, and animated per beat purely in graphicsLayer
 * (alpha, scale, translation) — zero per-frame Brush allocations, zero Canvas re-recording,
 * zero recomposition.
 */
@Composable
fun BeatGlowLayer(
    modifier: Modifier = Modifier,
    paused: Boolean = false
) {
    if (paused) return
    val state = LocalBeatGlow.current ?: return
    val visible by remember(state) { derivedStateOf { state.intensity > 0.003f } }
    if (!visible) return

    val palette = LocalDynamicPalette.current
    val c0 = palette.glow1
    val c1 = palette.glow2
    val c2 = palette.glow3
    val c3 = palette.glow4

    Box(modifier = modifier.fillMaxSize()) {
        // Layer A: left + center aurora pair (glow1, glow3)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val bass = state.bass
                    val ph = state.phase
                    val master = state.intensity
                    alpha = (master * (0.36f + 0.60f * bass)).coerceIn(0f, 0.95f)
                    val sScale = 1f + 0.06f * sin(ph * 1.4f) + 0.18f * bass
                    scaleX = sScale
                    scaleY = sScale
                    translationX = size.width * 0.09f * sin(ph * 1.98f)
                    translationY = size.height * (0.025f * cos(ph * 1.4f) + 0.040f * bass)
                }
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val drawSize = Size(w, h * 0.78f)
                    val b0 = blobs[0]
                    val b2 = blobs[2]
                    val brush0 = Brush.radialGradient(
                        0f to c0.copy(alpha = b0.weight),
                        0.40f to c0.copy(alpha = b0.weight * 0.55f),
                        0.75f to c0.copy(alpha = b0.weight * 0.16f),
                        1f to c0.copy(alpha = 0f),
                        center = Offset(w * b0.x, h * b0.y),
                        radius = (w * b0.radius).coerceAtLeast(1f)
                    )
                    val brush2 = Brush.radialGradient(
                        0f to c2.copy(alpha = b2.weight),
                        0.40f to c2.copy(alpha = b2.weight * 0.55f),
                        0.75f to c2.copy(alpha = b2.weight * 0.16f),
                        1f to c2.copy(alpha = 0f),
                        center = Offset(w * b2.x, h * b2.y),
                        radius = (w * b2.radius).coerceAtLeast(1f)
                    )
                    onDrawBehind {
                        drawRect(brush = brush0, size = drawSize)
                        drawRect(brush = brush2, size = drawSize)
                    }
                }
        )

        // Layer B: right + lower-left aurora pair (glow2, glow4)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val bass = state.bass
                    val ph = state.phase
                    val master = state.intensity
                    alpha = (master * (0.32f + 0.62f * bass)).coerceIn(0f, 0.95f)
                    val sScale = 1f + 0.07f * sin(ph * 1.4f + 1.9f) + 0.20f * bass
                    scaleX = sScale
                    scaleY = sScale
                    translationX = size.width * 0.09f * sin(ph * 1.54f + 1.9f)
                    translationY = size.height * (0.025f * cos(ph * 1.8f + 3.2f) + 0.045f * bass)
                }
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val drawSize = Size(w, h * 0.78f)
                    val b1 = blobs[1]
                    val b3 = blobs[3]
                    val brush1 = Brush.radialGradient(
                        0f to c1.copy(alpha = b1.weight),
                        0.40f to c1.copy(alpha = b1.weight * 0.55f),
                        0.75f to c1.copy(alpha = b1.weight * 0.16f),
                        1f to c1.copy(alpha = 0f),
                        center = Offset(w * b1.x, h * b1.y),
                        radius = (w * b1.radius).coerceAtLeast(1f)
                    )
                    val brush3 = Brush.radialGradient(
                        0f to c3.copy(alpha = b3.weight),
                        0.40f to c3.copy(alpha = b3.weight * 0.55f),
                        0.75f to c3.copy(alpha = b3.weight * 0.16f),
                        1f to c3.copy(alpha = 0f),
                        center = Offset(w * b3.x, h * b3.y),
                        radius = (w * b3.radius).coerceAtLeast(1f)
                    )
                    onDrawBehind {
                        drawRect(brush = brush1, size = drawSize)
                        drawRect(brush = brush3, size = drawSize)
                    }
                }
        )
    }
}
