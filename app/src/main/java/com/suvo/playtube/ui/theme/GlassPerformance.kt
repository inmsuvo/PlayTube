package com.suvo.playtube.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos

/**
 * Lightweight runtime performance coordinator for Liquid Glass surfaces.
 *
 * - Tracks active list/grid scroll sessions (ref-counted across nested/multiple lists)
 *   so heavy live backdrop shaders downgrade to cheap translucent glass during flings.
 * - Monitors frame pacing via [withFrameNanos] and automatically enables [reducedGlassMode]
 *   if sustained slow frames (> 24ms) are detected, recovering once frames are smooth again.
 */
@Stable
class GlassPerfController {
    private var activeScrollCount by mutableIntStateOf(0)

    val isScrolling: Boolean
        get() = activeScrollCount > 0

    var reducedGlassMode by mutableStateOf(false)
        internal set

    /** True when heavy GPU backdrop blur/refraction should step down to lightweight glass. */
    val useLightweightGlass: Boolean
        get() = isScrolling || reducedGlassMode

    fun onScrollStart() {
        activeScrollCount += 1
    }

    fun onScrollEnd() {
        activeScrollCount = (activeScrollCount - 1).coerceAtLeast(0)
    }

    internal fun recordFrameDurationMs(frameMs: Double) {
        // Ignore idle gaps (> 120ms means no animation/scroll was happening)
        if (frameMs > 120.0) {
            slowStreak = 0
            smoothStreak = 0
            return
        }
        if (frameMs > 24.0) {
            slowStreak += 1
            smoothStreak = 0
            if (!reducedGlassMode && slowStreak >= 6) {
                reducedGlassMode = true
            }
        } else if (frameMs < 18.0) {
            smoothStreak += 1
            if (slowStreak > 0) slowStreak -= 1
            if (reducedGlassMode && smoothStreak >= 45) {
                reducedGlassMode = false
            }
        }
    }

    private var slowStreak: Int = 0
    private var smoothStreak: Int = 0
}

val LocalGlassPerf = staticCompositionLocalOf<GlassPerfController?> { null }

/**
 * Monitors frame intervals while scrolling is active and automatically steps down
 * glass effects if the device experiences sustained jank. Costs nothing when idle.
 */
@Composable
fun GlassFrameMonitor(controller: GlassPerfController) {
    val active = controller.isScrolling || controller.reducedGlassMode
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (lastNanos != 0L) {
                val frameMs = (now - lastNanos) / 1_000_000.0
                controller.recordFrameDurationMs(frameMs)
            }
            lastNanos = now
        }
    }
}
