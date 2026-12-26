package com.suvo.playtube.ui.theme

import android.animation.ValueAnimator
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.SweepGradient
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.ViewConfiguration
import android.view.animation.AnimationUtils
import android.view.animation.PathInterpolator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.suvo.playtube.data.model.UiThemeStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/**
 * Animated vector icon kinds for SuvoGlassNavBar.
 */
enum class SuvoNavIconKind {
    HOME,
    SEARCH,
    LIBRARY,   // Library list icon with staggered spring lines animation
    SETTINGS   // Settings sliders icon with opposing wave knobs animation
}

data class SuvoNavTabItem(
    val label: String,
    val iconKind: SuvoNavIconKind
)

/**
 * Procedural Canvas animated vector icons for SuvoGlassNavBar.
 * Renders crisp 24x24 vector-path icons and replays the exact spring/rubber/wave/splash gestures.
 */
class SuvoAnimatedNavIcon(val kind: SuvoNavIconKind) {
    companion object {
        private const val GESTURE_MS = 1400f
        private const val REST = 1e6f
        private val LIST_ROWS = floatArrayOf(9f, 12.5f, 16f)
        private val LIST_ENDS = floatArrayOf(16f, 16f, 12.5f)
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val path = AndroidPath()
    private val gestureMatrix = Matrix()
    private val rect = RectF()
    private var playStart = -1L

    fun play() {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            finish()
            return
        }
        playStart = AnimationUtils.currentAnimationTimeMillis()
    }

    fun finish() {
        playStart = -1L
    }

    fun isAnimating(nowAnimMs: Long = AnimationUtils.currentAnimationTimeMillis()): Boolean {
        if (playStart < 0L) return false
        val scale = ValueAnimator.getDurationScale().let { if (it > 0f) it else 1f }
        val elapsed = nowAnimMs - playStart
        if (elapsed >= GESTURE_MS * scale) {
            playStart = -1L
            return false
        }
        return true
    }

    private fun gestureTime(): Float {
        if (playStart < 0L) return -1f
        val scale = ValueAnimator.getDurationScale().let { if (it > 0f) it else 1f }
        val t = (AnimationUtils.currentAnimationTimeMillis() - playStart) / scale
        if (t >= GESTURE_MS) {
            playStart = -1L
            return -1f
        }
        return t
    }

    private fun seg(t: Float, a: Float, b: Float): Float = ((t - a) / (b - a)).coerceIn(0f, 1f)
    private fun hump(t: Float, a: Float, b: Float): Float = sin(PI * seg(t, a, b)).toFloat()
    private fun springPart(t: Float, delay: Float, response: Float, damping: Float): Float =
        if (t <= delay) 0f else SuvoMotion.spring((t - delay) / 1000f, response, damping)

    private fun rubber(t: Float): Float {
        if (t <= 0f) return 0f
        return (exp(-t / 200.0) * sin(2.0 * PI * t / 340.0)).toFloat()
    }

    private fun ease(rawX: Float): Float {
        val x = rawX.coerceIn(0f, 1f)
        var lo = 0f
        var hi = 1f
        var t = x
        for (i in 0 until 8) {
            val bx = bezier(t, 0.2f, 0f)
            if (bx < x) lo = t else hi = t
            t = (lo + hi) * 0.5f
        }
        return bezier(t, 0f, 1f)
    }

    private fun bezier(t: Float, p1: Float, p2: Float): Float {
        val u = 1f - t
        return 3f * u * u * t * p1 + 3f * u * t * t * p2 + t * t * t
    }

    private fun wave(t: Float, delay: Float, ms: Float): Float {
        val u = t - delay
        if (u <= 0f) return 0f
        if (u < ms) return sin(PI * ease(u / ms)).toFloat()
        return -0.25f * rubber(u - ms)
    }

    private fun applyGesture(out: Matrix, t: Float) {
        when (kind) {
            SuvoNavIconKind.HOME -> {
                val crouch = hump(t, 0f, 150f)
                out.preScale(1f + 0.12f * crouch, 1f - 0.16f * crouch, 12f, 20f)
                val jump = seg(t, 110f, 430f)
                out.preTranslate(0f, -6.5f * 4f * jump * (1f - jump))
                val air = hump(t, 110f, 430f)
                out.preScale(1f - 0.06f * air, 1f + 0.1f * air, 12f, 20f)
                val squash = rubber(t - 430f)
                out.preScale(1f + 0.22f * squash, 1f - 0.24f * squash, 12f, 20f)
            }
            SuvoNavIconKind.SEARCH -> {
                val pulse = hump(t, 0f, 320f)
                val s = 1f + 0.14f * pulse
                out.preScale(s, s, 11f, 11f)
                out.preRotate(-10f * sin(PI * seg(t, 0f, 460f)).toFloat(), 11f, 11f)
            }
            SuvoNavIconKind.LIBRARY -> {
                val k = if (t < 100f) {
                    1f - 0.25f * ease(t / 100f)
                } else {
                    0.75f + 0.25f * springPart(t, 100f, 0.42f, 0.45f)
                }
                out.preScale(k, k, 4f, 20.5f)
            }
            SuvoNavIconKind.SETTINGS -> {
                // Both slider knobs animate independently in draw()
            }
        }
    }

    private fun drawSplash(canvas: android.graphics.Canvas, t: Float) {
        if (kind != SuvoNavIconKind.HOME) return
        val start = 430f
        val end = 700f
        if (t <= start || t >= end) return
        val f = seg(t, start, end)
        val x = 5f + 4f * (1f - (1f - f).pow(3f))
        val y = -1.5f * 4f * f * (1f - f)
        dotPaint.color = strokePaint.color
        dotPaint.alpha = (strokePaint.alpha * (1f - f * f)).roundToInt().coerceIn(0, 255)
        val radius = 1.1f * (1f - 0.6f * f)
        canvas.drawCircle(12f - x, 20.5f + y, radius, dotPaint)
        canvas.drawCircle(12f + x, 20.5f + y, radius, dotPaint)
    }

    fun draw(canvas: android.graphics.Canvas, left: Float, top: Float, sizePx: Float, colorArgb: Int) {
        if (sizePx <= 0f) return
        strokePaint.color = colorArgb
        val t = gestureTime()
        val time = if (t >= 0f) t else REST

        canvas.save()
        canvas.translate(left, top)
        val s = sizePx / 24f
        canvas.scale(s, s)

        gestureMatrix.reset()
        if (t >= 0f) applyGesture(gestureMatrix, t)

        path.reset()
        when (kind) {
            SuvoNavIconKind.HOME -> {
                path.moveTo(4f, 10.5f)
                path.lineTo(12f, 4f)
                path.lineTo(20f, 10.5f)
                path.lineTo(20f, 19f)
                path.quadTo(20f, 20f, 19f, 20f)
                path.lineTo(15f, 20f)
                path.lineTo(15f, 14.5f)
                path.lineTo(9f, 14.5f)
                path.lineTo(9f, 20f)
                path.lineTo(5f, 20f)
                path.quadTo(4f, 20f, 4f, 19f)
                path.close()
            }
            SuvoNavIconKind.SEARCH -> {
                path.addCircle(10.8f, 10.8f, 6.2f, AndroidPath.Direction.CW)
                path.moveTo(15.4f, 15.4f)
                path.lineTo(20f, 20f)
            }
            SuvoNavIconKind.LIBRARY -> {
                rect.set(4f, 3.5f, 20f, 20.5f)
                path.addRoundRect(rect, 2.5f, 2.5f, AndroidPath.Direction.CW)
                for (i in 0 until 3) {
                    val k = springPart(time, 140f + 70f * i, 0.32f, 0.75f)
                    if (k <= 0.01f) continue
                    path.moveTo(8f, LIST_ROWS[i])
                    path.lineTo(8f + (LIST_ENDS[i] - 8f) * k, LIST_ROWS[i])
                }
            }
            SuvoNavIconKind.SETTINGS -> {
                path.moveTo(4f, 7f)
                path.lineTo(20f, 7f)
                path.moveTo(4f, 17f)
                path.lineTo(20f, 17f)
                path.addCircle(9f + 6f * wave(time, 0f, 600f), 7f, 2.2f, AndroidPath.Direction.CW)
                path.addCircle(15f - 6f * wave(time, 90f, 600f), 17f, 2.2f, AndroidPath.Direction.CW)
            }
        }
        path.transform(gestureMatrix)
        canvas.drawPath(path, strokePaint)
        if (t >= 0f) drawSplash(canvas, t)
        canvas.restore()
    }
}

/**
 * Tracks page scroll delta to compact/expand SuvoGlassNavBar with exact Suvo thresholds:
 * compact after 24dp scroll down, restore after 12dp scroll up.
 */
@Stable
class SuvoNavScrollState(private val density: Float) {
    var minimized by mutableStateOf(false)
        private set
    private var scrollAcc = 0f

    fun onScrollDelta(dyPx: Float) {
        if (dyPx == 0f) return
        if (sign(dyPx) != sign(scrollAcc)) scrollAcc = 0f
        scrollAcc += dyPx
        val compactThreshold = 24f * density
        val expandThreshold = 12f * density
        if (scrollAcc > compactThreshold) {
            minimized = true
        } else if (scrollAcc < -expandThreshold) {
            minimized = false
        }
    }

    fun expand() {
        scrollAcc = 0f
        minimized = false
    }

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val dy = -available.y
            if (abs(dy) > 0.5f) {
                onScrollDelta(dy)
            }
            return Offset.Zero
        }
    }
}

val LocalSuvoNavScroll = staticCompositionLocalOf<SuvoNavScrollState?> { null }

/**
 * Floating Liquid Glass & Material 3 capsule bottom navigation bar:
 * - Single-capsule Liquid Glass pill with AGSL lens refraction + chromatic dispersion + specular rim
 * - Velocity-coupled lifting/stretching selection pill (travel, liftH, liftV, stretch springs)
 * - Tactile press scale (PRESS_SCALE = 0.02f), rubber-band drag shift (SHIFT_X/Y, STRETCH_X/Y)
 * - Continuous horizontal drag scrubbing across tabs with edge resistance (0.33f) and segment haptics
 * - Scroll-to-compact (COMPACT_SCALE = 0.86f, COMPACT_DROP_DP = 4f)
 * - Animated Canvas vector icons
 */
@Composable
fun SuvoGlassNavBar(
    tabs: List<SuvoNavTabItem>,
    selectedIndex: Int,
    onSelect: (index: Int, originInWindow: Offset) -> Unit,
    modifier: Modifier = Modifier,
    scrollState: SuvoNavScrollState? = null,
    showTrailingTab: Boolean = false,
    trailingTabContent: (@Composable () -> Unit)? = null
) {
    val style = LocalUiThemeStyle.current
    val isMaterialMode = style != UiThemeStyle.LIQUID_GLASS
    val uiCustom = LocalUiCustomization.current
    val isFloating = uiCustom.floatingBottomNav
    val palette = LocalDynamicPalette.current
    val backdrop = LocalScreenBackdrop.current
    val glassBlurEnabled = LocalLiquidGlassBlur.current
    val context = LocalContext.current
    val view = LocalView.current
    val densityObj = LocalDensity.current
    val density = densityObj.density

    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelect)

    // Capsule geometry, spring, and gesture constants
    val barHeightDp = 66f
    val barInsetXDp = 12f
    val barInsetYDp = 10f
    val pillInsetDp = 4f
    val pillLiftDp = 6f
    val compactScale = 0.86f
    val compactDropDp = 4f
    val pressScale = 0.02f
    val shiftXDp = 5f
    val shiftYDp = 2.5f
    val stretchXFactor = 0.015f
    val stretchYFactor = 0.006f
    val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop.toFloat() }

    val icons = remember(tabs) { tabs.map { SuvoAnimatedNavIcon(it.iconKind) } }

    // Damped spring instances for pill travel, lift, press, drag shift, and compact mode
    val travel = remember { SuvoSpring.period(0.4, 0.85).apply { reset(selectedIndex.toDouble()) } }
    val liftH = remember { SuvoSpring.period(0.3, 0.55) }
    val liftV = remember { SuvoSpring.period(0.3, 0.7) }
    val press = remember { SuvoSpring(500.0, 36.0) }
    val shiftX = remember { SuvoSpring(260.0, 18.0) }
    val shiftY = remember { SuvoSpring(260.0, 18.0) }
    val compact = remember { SuvoSpring(220.0, 28.0) }

    var stretch by remember { mutableDoubleStateOf(0.0) }
    var tracking by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var touchPos by remember { mutableStateOf(Offset.Unspecified) }
    var barPosInWindow by remember { mutableStateOf(Offset.Zero) }
    var barWidthPx by remember { mutableFloatStateOf(0f) }
    var barHeightPx by remember { mutableFloatStateOf(barHeightDp * density) }

    var animActive by remember { mutableStateOf(false) }
    val pendingKick = remember { booleanArrayOf(false) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var lastSelected by remember { mutableIntStateOf(selectedIndex) }

    fun kick() {
        pendingKick[0] = true
        if (!animActive) {
            animActive = true
        }
    }

    // Respond to external selectedIndex changes (e.g., Back button returning to Home)
    LaunchedEffect(selectedIndex) {
        if (selectedIndex != lastSelected) {
            lastSelected = selectedIndex
            scrollState?.expand()
            if (ValueAnimator.areAnimatorsEnabled()) {
                icons.getOrNull(selectedIndex)?.play()
                compact.target = 0.0
                travel.target = selectedIndex.toDouble()
                liftH.target = 1.0
                liftV.target = 1.0
                kick()
            } else {
                travel.reset(selectedIndex.toDouble())
                liftH.reset(0.0)
                liftV.reset(0.0)
                compact.reset(0.0)
                stretch = 0.0
                frameTick++
            }
        }
    }

    // Respond to scroll-to-compact state
    val isMinimized = (scrollState?.minimized == true) && !tracking && !SuvoMotion.touchExploration(context)
    LaunchedEffect(isMinimized) {
        val target = if (isMinimized) 1.0 else 0.0
        compact.target = target
        if (SuvoMotion.reduceMotion()) {
            compact.reset(target)
            frameTick++
        } else {
            kick()
        }
    }

    // Single unbroken frame physics loop (never cancels mid-animation; zero cost when idle)
    LaunchedEffect(animActive) {
        if (!animActive) return@LaunchedEffect
        var lastNanos = 0L
        while (animActive) {
            pendingKick[0] = false
            val now = withFrameNanos { it }
            val dt = if (lastNanos == 0L) 1.0 / 60.0 else ((now - lastNanos) / 1e9).coerceIn(0.001, 0.05)
            lastNanos = now

            if (dragging) {
                val before = travel.value
                travel.value += (travel.target - travel.value) * (1.0 - exp(-dt / 0.04))
                travel.velocity = if (dt > 0.0) (travel.value - before) / dt else 0.0
            } else {
                travel.target = currentSelectedIndex.toDouble()
                travel.step(dt)
                if (abs(travel.target - travel.value) < 0.12) {
                    liftH.target = 0.0
                    liftV.target = 0.0
                }
            }
            liftH.step(dt)
            liftV.step(dt)

            val stepDp = if (tabs.isEmpty() || density <= 0f) 0f else barWidthPx / tabs.size / density
            val desiredStretch = min(abs(travel.velocity) * stepDp * 6e-5, 0.12)
            stretch += (desiredStretch - stretch) * (1.0 - exp(-dt / 0.06))

            press.step(dt)
            shiftX.step(dt)
            shiftY.step(dt)
            compact.step(dt)

            val nowAnimMs = AnimationUtils.currentAnimationTimeMillis()
            var iconActive = false
            for (icon in icons) {
                if (icon.isAnimating(nowAnimMs)) iconActive = true
            }

            val pillRest = !dragging && travel.atRest() && liftH.atRest() && liftV.atRest() &&
                liftH.target == 0.0 && stretch < 5e-4
            if (pillRest) {
                travel.reset(travel.target)
                stretch = 0.0
            }
            val barRest = !tracking && press.atRest() && shiftX.atRest() && shiftY.atRest() && compact.atRest()

            frameTick = now
            if (pillRest && barRest && !iconActive && !pendingKick[0]) {
                animActive = false
            }
        }
    }

    @Suppress("UNUSED_VARIABLE")
    val tick = frameTick

    val p = press.value.toFloat()
    val sx = shiftX.value.toFloat()
    val sy = shiftY.value.toFloat()
    val c = compact.value.toFloat()
    val stX = abs(sx) / (shiftXDp * density) * stretchXFactor
    val stY = abs(sy) / (shiftYDp * density) * stretchYFactor
    val factor = 1f - (1f - compactScale) * c
    val scaleX = factor * (1f + pressScale * p + stX - 0.5f * stY)
    val scaleY = factor * (1f + pressScale * p + stY - 0.25f * stX)
    val drop = barHeightPx * (1f - factor) / 2f + compactDropDp * density * c

    val dynamicAccent = if (isMaterialMode) MaterialTheme.colorScheme.primary else palette.primary
    val activeColor = dynamicAccent
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
    val pillColor = if (isMaterialMode) {
        dynamicAccent.copy(alpha = 0.22f)
    } else {
        palette.primary.copy(alpha = 0.20f)
    }
    val labelPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 11f * density
            isFakeBoldText = true
        }
    }

    val barShape = if (isFloating) CircleShape else androidx.compose.foundation.shape.RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    val surfaceMod = when (style) {
        UiThemeStyle.MATERIAL_COMPOSE -> Modifier
            .shadow(if (isFloating) 12.dp else 0.dp, barShape, clip = false)
            .clip(barShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), barShape)
        UiThemeStyle.AMOLED_MINIMAL -> Modifier
            .clip(barShape)
            .background(Color(0xF5050507))
            .border(1.dp, Color.White.copy(alpha = 0.14f), barShape)
        UiThemeStyle.NEON_CYBER -> Modifier
            .shadow(if (isFloating) 14.dp else 0.dp, barShape, clip = false)
            .clip(barShape)
            .background(Color(0xF20D0D1C))
            .border(1.2.dp, palette.primary.copy(alpha = 0.65f), barShape)
        UiThemeStyle.CLASSIC_TUBE -> Modifier
            .clip(barShape)
            .background(Color(0xFA161616))
            .border(0.8.dp, Color.White.copy(alpha = 0.08f), barShape)
        UiThemeStyle.LIQUID_GLASS ->
        Modifier.suvoLiquidGlass(
            backdrop = backdrop,
            cornerRadius = (barHeightDp / 2f).dp,
            blurRadius = if (glassBlurEnabled) 10.dp else SuvoGlassTokens.BACKDROP_BLUR_DP.dp,
            lensHeight = SuvoGlassTokens.LENS_DP.dp,
            lensAmount = SuvoGlassTokens.LENS_DP.dp,
            depthEffect = true,
            chromaticAberration = true,
            tintColor = if (glassBlurEnabled) Color(0x88121212) else SuvoGlassTokens.CAPSULE_TINT,
            flatFallbackColor = SuvoGlassTokens.FLAT_CAPSULE,
            edgeAlpha = SuvoGlassTokens.EDGE_ALPHA,
            rimAlpha = SuvoGlassTokens.RIM_ALPHA,
            saturation = SuvoGlassTokens.SATURATION,
            touchGlowPos = touchPos,
            touchGlowStrength = p
        )
    }

    val trailingTarget = if (showTrailingTab && trailingTabContent != null) 1f else 0f
    val trailingFrac by androidx.compose.animation.core.animateFloatAsState(
        targetValue = trailingTarget,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "navTrailingTabFrac"
    )
    val trailingMaxWidthDp = 58f
    val trailingPx = trailingMaxWidthDp * density * trailingFrac
    val latestTrailingPx by rememberUpdatedState(trailingPx)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (isFloating) barInsetXDp.dp else 0.dp, vertical = if (isFloating) barInsetYDp.dp else 0.dp)
            .height(barHeightDp.dp)
            .onGloballyPositioned { coords ->
                barPosInWindow = coords.positionInWindow()
                barWidthPx = coords.size.width.toFloat()
                barHeightPx = coords.size.height.toFloat()
            }
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = scaleY
                translationX = sx
                translationY = sy + drop
            }
            .then(surfaceMod)
            .pointerInput(tabs.size) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat()
                    val tabsWidth = (w - latestTrailingPx).coerceAtLeast(1f)
                    if (w <= 0f || tabs.isEmpty() || down.position.x > tabsWidth) return@awaitEachGesture
                    val segment = tabsWidth / tabs.size
                    val animate = ValueAnimator.areAnimatorsEnabled()
                    val selAtDown = currentSelectedIndex

                    tracking = true
                    dragging = false
                    val downX = down.position.x
                    val downY = down.position.y
                    var startIndex = selAtDown
                    var lastHaptic = selAtDown
                    touchPos = down.position
                    scrollState?.expand()

                    if (animate) {
                        press.target = 1.0
                        shiftX.target = 0.0
                        shiftY.target = 0.0
                        kick()
                    } else {
                        press.reset(1.0)
                        shiftX.reset(0.0)
                        shiftY.reset(0.0)
                        frameTick++
                    }

                    var lastPos = down.position
                    var wasDrag = false
                    var completedNormally = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                if (change != null) lastPos = change.position
                                completedNormally = true
                                break
                            }
                            lastPos = change.position
                            touchPos = lastPos
                            val dx = lastPos.x - downX
                            val dy = lastPos.y - downY

                            if (animate) {
                                shiftX.target = SuvoMotion.rubber(dx, shiftXDp * density).toDouble()
                                shiftY.target = SuvoMotion.rubber(dy, shiftYDp * density).toDouble()
                            }

                            if (!dragging && abs(dx) > touchSlop && abs(dx) > abs(dy) && tabs.size > 1) {
                                dragging = true
                                wasDrag = true
                                startIndex = currentSelectedIndex
                                lastHaptic = startIndex
                                travel.target = travel.value
                                travel.velocity = 0.0
                                liftH.target = 1.0
                                liftV.target = 1.0
                            }

                            if (dragging) {
                                change.consume()
                                var resistedDx = dx
                                if ((dx > 0f && startIndex == tabs.size - 1) || (dx < 0f && startIndex == 0)) {
                                    resistedDx *= 0.33f
                                }
                                val pos = (startIndex + resistedDx / segment).coerceIn(0f, tabs.size - 1f)
                                travel.target = pos.toDouble()
                                val near = pos.roundToInt().coerceIn(0, tabs.size - 1)
                                if (near != lastHaptic) {
                                    SuvoMotion.selectionTick(view)
                                    lastHaptic = near
                                }
                                if (!animate) travel.reset(pos.toDouble())
                            }
                            kick()
                        }
                    } finally {
                        tracking = false
                        dragging = false
                        press.target = 0.0
                        shiftX.target = 0.0
                        shiftY.target = 0.0
                    }

                    val activeSel = currentSelectedIndex
                    val targetIndex = if (!completedNormally) {
                        activeSel
                    } else if (wasDrag) {
                        val steps = (lastPos.x - downX) / segment
                        val jump = when {
                            steps > 0.3f -> max(1, steps.roundToInt())
                            steps < -0.3f -> min(-1, steps.roundToInt())
                            else -> 0
                        }
                        (startIndex + jump).coerceIn(0, tabs.size - 1)
                    } else {
                        (lastPos.x / segment).toInt().coerceIn(0, tabs.size - 1)
                    }

                    val tabCenterInWindow = Offset(
                        x = barPosInWindow.x + (targetIndex + 0.5f) * segment,
                        y = barPosInWindow.y + size.height / 2f
                    )

                    if (completedNormally && targetIndex != activeSel) {
                        if (!wasDrag) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        lastSelected = targetIndex
                        if (animate) {
                            icons.getOrNull(targetIndex)?.play()
                            compact.target = 0.0
                            travel.target = targetIndex.toDouble()
                            liftH.target = 1.0
                            liftV.target = 1.0
                            kick()
                        } else {
                            travel.reset(targetIndex.toDouble())
                            liftH.reset(0.0)
                            liftV.reset(0.0)
                            compact.reset(0.0)
                            stretch = 0.0
                        }
                        currentOnSelect(targetIndex, tabCenterInWindow)
                    } else {
                        travel.target = activeSel.toDouble()
                        liftH.target = 0.0
                        liftV.target = 0.0
                        if (completedNormally && !wasDrag && targetIndex == activeSel && animate) {
                            icons.getOrNull(activeSel)?.play()
                            SuvoMotion.selectionTick(view)
                        }
                        if (!animate) {
                            press.reset(0.0)
                            shiftX.reset(0.0)
                            shiftY.reset(0.0)
                            travel.reset(activeSel.toDouble())
                            frameTick++
                        } else {
                            kick()
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val drawTick = frameTick
            if (tabs.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas

            val tabsWidth = (size.width - trailingPx).coerceAtLeast(1f)
            val segment = tabsWidth / tabs.size
            val pos = travel.value.toFloat().coerceIn(0f, (tabs.size - 1).toFloat())
            val inset = pillInsetDp * density
            val baseW = segment - 2f * inset
            val baseH = size.height - 2f * inset

            // 1. Sliding, lifting, and velocity-stretching selection pill
            if (baseW > 0f && baseH > 0f) {
                val liftedH = baseH + pillLiftDp * density
                val lh = liftH.value.toFloat()
                val lv = liftV.value.toFloat()
                val ext = stretch.toFloat()
                val pillW = (baseW + (liftedH * baseW / baseH - baseW) * lh) * (1f + ext)
                val pillH = (baseH + (liftedH - baseH) * lv) * (1f - ext)
                val cx = (pos + 0.5f) * segment
                val cy = size.height / 2f
                drawRoundRect(
                    color = pillColor,
                    topLeft = Offset(cx - pillW / 2f, cy - pillH / 2f),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
                )
            }

            // 2. Animated vector icons + labels
            val iconSizePx = 23f * density
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                tabs.forEachIndexed { idx, tab ->
                    val cx = (idx + 0.5f) * segment
                    val proximity = (1f - abs(pos - idx)).coerceIn(0f, 1f)
                    val blended = androidx.compose.ui.graphics.lerp(inactiveColor, activeColor, proximity)
                    val colorArgb = blended.toArgb()

                    val iconLeft = cx - iconSizePx / 2f
                    val iconTop = size.height * 0.22f - iconSizePx * 0.08f
                    icons.getOrNull(idx)?.draw(native, iconLeft, iconTop, iconSizePx, colorArgb)

                    labelPaint.color = colorArgb
                    val textY = size.height * 0.80f
                    native.drawText(tab.label, cx, textY, labelPaint)
                }
            }
        }

        // 3. Embedded compact Now Playing tab inside the same capsule when scrolling
        if (trailingFrac > 0.02f && trailingTabContent != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width((trailingMaxWidthDp * trailingFrac).dp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        alpha = trailingFrac.coerceIn(0f, 1f)
                        val sc = 0.7f + 0.3f * trailingFrac
                        this.scaleX = sc
                        this.scaleY = sc
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(1.dp)
                        .height(30.dp)
                        .background(Color.White.copy(alpha = 0.16f))
                )
                trailingTabContent()
            }
        }
    }
}

/**
 * Circular liquid wave tab reveal transition originating from the selected bottom nav tab:
 * Circular liquid wave reveal originating from the tapped bottom nav tab (cx, cy):
 * - Duration 900ms with WAVE PathInterpolator(0.4f, 0.1f, 0.15f, 1f)
 * - Incoming tab: expanding circular clip + subtle settle scale (1.04 -> 1.0) + AGSL RIM_SHADER refraction & shine
 * - Outgoing tab: shrinking (1.0 -> 0.92), fading (1.0 -> 0.45), progressive blur (0 -> 10dp) + AGSL PUSH_SHADER outward distortion
 * - Expanding rotating SweepGradient glowing ring
 */
@Composable
fun SuvoTabRevealHost(
    targetTab: Int,
    revealOriginInWindow: Offset,
    tabCount: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable (tab: Int) -> Unit
) {
    val density = LocalDensity.current.density
    val glassPerf = LocalGlassPerf.current
    val waveInterpolator = remember { PathInterpolator(0.4f, 0.1f, 0.15f, 1f) }
    val clipCircle = remember { Path() }

    val rimShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(TAB_REVEAL_RIM_SHADER) }.getOrNull()
        } else null
    }
    val pushShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(TAB_REVEAL_PUSH_SHADER) }.getOrNull()
        } else null
    }

    var currentTab by remember { mutableIntStateOf(targetTab) }
    var outgoingTab by remember { mutableStateOf<Int?>(null) }
    var progress by remember { mutableFloatStateOf(1f) }
    var hostPosInWindow by remember { mutableStateOf(Offset.Zero) }
    var hostWidth by remember { mutableFloatStateOf(0f) }
    var hostHeight by remember { mutableFloatStateOf(0f) }
    var activeCx by remember { mutableFloatStateOf(0f) }
    var activeCy by remember { mutableFloatStateOf(0f) }
    var effectsBroken by remember { mutableStateOf(false) }

    LaunchedEffect(targetTab) {
        if (targetTab == currentTab) return@LaunchedEffect
        if (SuvoMotion.reduceMotion() || hostWidth <= 0f || hostHeight <= 0f) {
            outgoingTab = null
            currentTab = targetTab
            progress = 1f
            return@LaunchedEffect
        }

        val localOrigin = if (revealOriginInWindow != Offset.Unspecified) {
            revealOriginInWindow - hostPosInWindow
        } else {
            val seg = hostWidth / max(1, tabCount)
            Offset((targetTab + 0.5f) * seg, hostHeight - 44f * density)
        }
        activeCx = localOrigin.x.coerceIn(0f, hostWidth)
        activeCy = localOrigin.y.coerceIn(0f, hostHeight)

        outgoingTab = currentTab
        currentTab = targetTab
        progress = 0f

        val durationNs = 520_000_000L
        val startNs = withFrameNanos { it }
        while (true) {
            val nowNs = withFrameNanos { it }
            val raw = ((nowNs - startNs).toFloat() / durationNs).coerceIn(0f, 1f)
            progress = waveInterpolator.getInterpolation(raw)
            if (raw >= 1f) break
        }
        outgoingTab = null
        progress = 1f
    }

    val isRevealing = outgoingTab != null && progress < 1f
    val reducedGlass = glassPerf?.reducedGlassMode == true
    val startR = 26f * density
    val maxR = if (hostWidth > 0f && hostHeight > 0f) {
        hypot(max(activeCx, hostWidth - activeCx), max(activeCy, hostHeight - activeCy)) + 40f * density
    } else 1000f
    val radius = startR + (maxR - startR) * progress
    val force = 1f - progress * progress * progress

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInWindow()
                val w = coords.size.width.toFloat()
                val h = coords.size.height.toFloat()
                if (hostPosInWindow != pos) hostPosInWindow = pos
                if (hostWidth != w) hostWidth = w
                if (hostHeight != h) hostHeight = h
            }
    ) {
        // Outgoing tab (behind incoming circular wave) — skip heavy full-screen blur pass
        val outTab = outgoingTab
        if (isRevealing && outTab != null) {
            val k = 1f - 0.08f * progress
            val outAlpha = 1f - 0.55f * progress
            val outEffect = if (!reducedGlass && !effectsBroken && pushShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching {
                    pushShader.setFloatUniform("center", activeCx, activeCy)
                    pushShader.setFloatUniform("width", 40f * density)
                    pushShader.setFloatUniform("radius", radius / max(k, 0.1f))
                    pushShader.setFloatUniform("amount", 48f * density * force)
                    RenderEffect.createRuntimeShaderEffect(pushShader, "content").asComposeRenderEffect()
                }.onFailure { effectsBroken = true }.getOrNull()
            } else null

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(
                            pivotFractionX = if (hostWidth > 0f) activeCx / hostWidth else 0.5f,
                            pivotFractionY = if (hostHeight > 0f) activeCy / hostHeight else 1f
                        )
                        scaleX = k
                        scaleY = k
                        alpha = outAlpha
                        renderEffect = outEffect
                    }
            ) {
                content(outTab)
            }
        }

        // Incoming / current tab
        val inScale = if (isRevealing) 1.04f - 0.04f * progress else 1f
        val inEffect = if (isRevealing && !reducedGlass && !effectsBroken && rimShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                rimShader.setFloatUniform("center", activeCx, activeCy)
                rimShader.setFloatUniform("width", 34f * density)
                rimShader.setFloatUniform("radius", radius)
                rimShader.setFloatUniform("amount", 26f * density * force)
                RenderEffect.createRuntimeShaderEffect(rimShader, "content").asComposeRenderEffect()
            }.onFailure { effectsBroken = true }.getOrNull()
        } else null

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isRevealing) {
                        Modifier
                            .drawWithContent {
                                clipCircle.reset()
                                clipCircle.addOval(Rect(center = Offset(activeCx, activeCy), radius = radius))
                                clipPath(clipCircle) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(
                                    pivotFractionX = if (hostWidth > 0f) activeCx / hostWidth else 0.5f,
                                    pivotFractionY = if (hostHeight > 0f) activeCy / hostHeight else 1f
                                )
                                scaleX = inScale
                                scaleY = inScale
                                renderEffect = inEffect
                            }
                    } else Modifier
                )
        ) {
            content(currentTab)
        }

        // Expanding glowing accent ring (solid color paints — no redundant constant-color SweepGradient)
        if (isRevealing) {
            val glowPaint = remember(density) {
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 16f * density
                }
            }
            val linePaint = remember(density) {
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f * density
                }
            }
            val accentArgb = accentColor.toArgb()

            Canvas(modifier = Modifier.fillMaxSize()) {
                if (radius <= 0f || progress >= 1f) return@Canvas
                val fade = (1f - progress).coerceIn(0f, 1f)
                glowPaint.color = accentArgb
                glowPaint.alpha = (55f * fade).roundToInt()
                linePaint.color = accentArgb
                linePaint.alpha = (200f * fade).roundToInt()
                drawIntoCanvas { c ->
                    c.nativeCanvas.drawCircle(activeCx, activeCy, radius, glowPaint)
                    c.nativeCanvas.drawCircle(activeCx, activeCy, radius, linePaint)
                }
            }
        }
    }
}

// AGSL shaders for circular tab wave reveal (incoming rim refraction & outgoing push)
private const val TAB_REVEAL_RIM_SHADER =
    "uniform shader content;\n" +
    "uniform float2 center;\n" +
    "uniform float radius;\n" +
    "uniform float width;\n" +
    "uniform float amount;\n" +
    "half4 main(float2 p) {\n" +
    "  float2 d = p - center;\n" +
    "  float dist = length(d);\n" +
    "  float e = radius - dist;\n" +
    "  if (e < 0.0 || e > width) return content.eval(p);\n" +
    "  float2 n = d / max(dist, 1.0);\n" +
    "  float k = 1.0 - e / width;\n" +
    "  half4 c = content.eval(p - n * amount * k * k);\n" +
    "  float shine = 0.22 * k * k * k;\n" +
    "  c.rgb = min(c.rgb + half3(shine) * c.a, c.aaa);\n" +
    "  return c;\n" +
    "}\n"

private const val TAB_REVEAL_PUSH_SHADER =
    "uniform shader content;\n" +
    "uniform float2 center;\n" +
    "uniform float radius;\n" +
    "uniform float width;\n" +
    "uniform float amount;\n" +
    "half4 main(float2 p) {\n" +
    "  float2 d = p - center;\n" +
    "  float dist = length(d);\n" +
    "  float x = (dist - radius) / width;\n" +
    "  if (x < -1.0 || x > 5.0) return content.eval(p);\n" +
    "  float2 n = d / max(dist, 1.0);\n" +
    "  float push = amount * exp(-0.9 * max(x, 0.0));\n" +
    "  return content.eval(p - n * push);\n" +
    "}\n"
