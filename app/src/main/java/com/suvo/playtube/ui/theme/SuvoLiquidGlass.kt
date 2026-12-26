package com.suvo.playtube.ui.theme

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.view.animation.PathInterpolator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * PlayTube Suvo Liquid Glass engine for Jetpack Compose.
 *
 * Uses Compose GraphicsLayer backdrop capture + Android RenderEffect blur/saturation
 * + AGSL lens refraction (CAPSULE_SHADER) and diagonal specular rim
 * (RIM_SHADER) shaders on API 33+, with automatic hardware-blur + rim fallback on API 31-32.
 */
object SuvoGlassTokens {
    const val BACKDROP_SCALE = 0.5f
    const val BACKDROP_BLUR_DP = 3f
    const val LENS_DP = 28f
    const val CHROMA = 0.6f
    const val SATURATION = 1.5f
    val CAPSULE_TINT = Color(0x66121212)
    val FLAT_CAPSULE = Color(0xF0121212)
    const val EDGE_ALPHA = 0.12f
    const val RIM_ALPHA = 0.5f
    const val GLOW_ALPHA = 0.25f
    const val GLOW_RADIUS_DP = 64f

    // AGSL rounded-capsule lens refraction shader with fast 3-tap RGB chromatic dispersion
    const val CAPSULE_SHADER =
        "uniform shader content;\n" +
        "uniform float2 size;\n" +
        "uniform float radius;\n" +
        "uniform float refractionHeight;\n" +
        "uniform float refractionAmount;\n" +
        "uniform float depth;\n" +
        "uniform float chroma;\n" +
        "float sdRoundedRect(float2 p,float2 hs,float r){float2 q=abs(p)-(hs-float2(r));return length(max(q,0.0))+min(max(q.x,q.y),0.0)-r;}\n" +
        "float2 gradRounded(float2 p,float2 hs,float r){float2 q=abs(p)-(hs-float2(r));if(q.x>=0.0||q.y>=0.0)return sign(p)*normalize(max(q,0.0)+0.0001);float x=step(q.y,q.x);return sign(p)*float2(x,1.0-x);}\n" +
        "float circleMap(float x){return 1.0-sqrt(max(0.0,1.0-x*x));}\n" +
        "half4 main(float2 p){float2 hs=size*0.5;float2 c=p-hs;float sd=sdRoundedRect(c,hs,radius);if(-sd>=refractionHeight)return content.eval(p);sd=min(sd,0.0);float d=circleMap(clamp(1.0-(-sd)/max(refractionHeight,0.001),0.0,1.0))*refractionAmount;float gr=min(radius*1.5,min(hs.x,hs.y));float2 grad=normalize(gradRounded(c,hs,gr)+depth*c/max(length(c),0.001));float2 q=p+d*grad;float k=chroma*(c.x*c.y)/max(hs.x*hs.y,1.0);if(abs(k)<0.001)return content.eval(q);float2 disp=d*grad*k;half4 rSample=content.eval(q+disp);half4 gSample=content.eval(q);half4 bSample=content.eval(q-disp);return half4(rSample.r,gSample.g,bSample.b,(rSample.a+gSample.a+bSample.a)*0.3333);}\n"

    // AGSL diagonal specular rim shader
    const val RIM_SHADER =
        "uniform float2 size;\n" +
        "uniform float radius;\n" +
        "uniform float2 light;\n" +
        "float sdRoundedRect(float2 p,float2 hs,float r){float2 q=abs(p)-(hs-float2(r));return length(max(q,0.0))+min(max(q.x,q.y),0.0)-r;}\n" +
        "float2 gradRounded(float2 p,float2 hs,float r){float2 q=abs(p)-(hs-float2(r));if(q.x>=0.0||q.y>=0.0)return sign(p)*normalize(max(q,0.0)+0.0001);float x=step(q.y,q.x);return sign(p)*float2(x,1.0-x);}\n" +
        "half4 main(float2 p){float2 hs=size*0.5;float gr=min(radius*1.5,min(hs.x,hs.y));float i=abs(dot(gradRounded(p-hs,hs,gr),light));return half4(half(i));}\n"
}

/** Motion, haptics, and accessibility helpers for Suvo Liquid Glass components. */
object SuvoMotion {
    val POWER3_OUT = PathInterpolator(0.215f, 0.61f, 0.355f, 1f)
    val POWER4_OUT = PathInterpolator(0.165f, 0.84f, 0.44f, 1f)
    val BACK_OUT = PathInterpolator(0.34f, 1.56f, 0.64f, 1f)

    fun reduceMotion(): Boolean = !ValueAnimator.areAnimatorsEnabled()

    fun touchExploration(context: Context): Boolean {
        return runCatching {
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            am != null && am.isEnabled && am.isTouchExplorationEnabled
        }.getOrDefault(false)
    }

    fun powerSave(context: Context): Boolean {
        return runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm != null && pm.isPowerSaveMode
        }.getOrDefault(false)
    }

    fun highContrast(context: Context): Boolean {
        return runCatching {
            Settings.Secure.getInt(context.contentResolver, "high_text_contrast_enabled", 0) == 1
        }.getOrDefault(false)
    }

    fun selectionTick(view: View) {
        val code = if (Build.VERSION.SDK_INT >= 34) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(code)
    }

    fun rubber(distance: Float, max: Float): Float {
        if (max <= 0f) return 0f
        return sign(distance) * max * (1f - 1f / (abs(distance) / max * 0.55f + 1f))
    }

    fun spring(t: Float, response: Float, damping: Float): Float {
        if (t <= 0f) return 0f
        val z = damping.toDouble().coerceIn(0.05, 0.999)
        val w0 = 2.0 * Math.PI / max(0.05, response.toDouble())
        val wd = w0 * sqrt(1.0 - z * z)
        val zw = z * w0
        return (1.0 - exp(-zw * t) * (cos(wd * t) + (zw / wd) * sin(wd * t))).toFloat()
    }
}

/**
 * 2nd-order damped spring physics engine for Suvo Liquid Glass interactions.
 */
class SuvoSpring(
    private val stiffness: Double,
    private val damping: Double
) {
    var value: Double = 0.0
    var velocity: Double = 0.0
    var target: Double = 0.0

    fun reset(v: Double) {
        value = v
        target = v
        velocity = 0.0
    }

    fun step(dt: Double) {
        val clampedDt = dt.coerceIn(0.0, 0.05)
        if (clampedDt <= 0.0) return
        val steps = max(1, (clampedDt / 0.004).roundToInt())
        val h = clampedDt / steps
        for (i in 0 until steps) {
            val force = -stiffness * (value - target) - damping * velocity
            velocity += force * h
            value += velocity * h
        }
    }

    fun atRest(eps: Double = 5e-4): Boolean {
        return abs(target - value) < eps && abs(velocity) < eps * 10.0
    }

    companion object {
        fun period(response: Double, dampingRatio: Double): SuvoSpring {
            val w = 2.0 * Math.PI / max(0.05, response)
            val k = w * w
            val c = 2.0 * dampingRatio * w
            return SuvoSpring(k, c)
        }
    }
}

/**
 * Abstraction for a captured Compose backdrop layer sampled by Suvo Liquid Glass surfaces.
 */
@Stable
sealed interface SuvoBackdrop {
    fun drawInto(scope: DrawScope, surfacePosInWindow: Offset)
}

@Stable
class LayerSuvoBackdrop internal constructor(
    val graphicsLayer: GraphicsLayer,
    private val backgroundColor: Color?
) : SuvoBackdrop {
    var positionInWindow by mutableStateOf(Offset.Zero)
    var hasRecorded by mutableStateOf(false)

    override fun drawInto(scope: DrawScope, surfacePosInWindow: Offset) {
        if (backgroundColor != null) {
            scope.drawRect(backgroundColor)
        }
        if (!hasRecorded) return
        val dx = positionInWindow.x - surfacePosInWindow.x
        val dy = positionInWindow.y - surfacePosInWindow.y
        scope.translate(left = dx, top = dy) {
            scope.drawLayer(graphicsLayer)
        }
    }
}

@Stable
class CombinedSuvoBackdrop internal constructor(
    private val layers: List<SuvoBackdrop>
) : SuvoBackdrop {
    override fun drawInto(scope: DrawScope, surfacePosInWindow: Offset) {
        for (i in layers.indices) {
            layers[i].drawInto(scope, surfacePosInWindow)
        }
    }
}

@Composable
fun rememberSuvoBackdrop(
    backgroundColor: Color? = null
): LayerSuvoBackdrop {
    val graphicsLayer = rememberGraphicsLayer()
    return remember(graphicsLayer, backgroundColor) {
        LayerSuvoBackdrop(graphicsLayer, backgroundColor)
    }
}

@Composable
fun rememberCombinedSuvoBackdrop(
    vararg backdrops: SuvoBackdrop
): SuvoBackdrop {
    val list = backdrops.toList()
    return remember(list) { CombinedSuvoBackdrop(list) }
}

/**
 * Captures this composable's rendered output into [backdrop] while also drawing it normally.
 * Floating glass surfaces must be siblings of (not inside) this composable to avoid recursion.
 */
fun Modifier.suvoBackdropSource(backdrop: LayerSuvoBackdrop): Modifier = this
    .onGloballyPositioned { coords ->
        val pos = coords.positionInWindow()
        if (backdrop.positionInWindow != pos) {
            backdrop.positionInWindow = pos
        }
    }
    .drawWithContent {
        if (size.width > 0f && size.height > 0f) {
            backdrop.graphicsLayer.record {
                this@drawWithContent.drawContent()
            }
            if (!backdrop.hasRecorded) {
                backdrop.hasRecorded = true
            }
            drawLayer(backdrop.graphicsLayer)
        } else {
            drawContent()
        }
    }

/**
 * Per-surface draw-phase cache so steady-state frames allocate zero Paths, Brushes,
 * ColorMatrices, or RenderEffects.
 */
private class SuvoGlassDrawCache {
    val clipPath = Path()
    var clipW = -1f
    var clipH = -1f
    var clipR = -1f
    var clipTopOnly = false

    val satMatrix = ColorMatrix()
    var lastSaturation = Float.NaN
    var cachedSatEffect: RenderEffect? = null

    var effectValid = false
    var effW = -1f
    var effH = -1f
    var effR = -1f
    var effBlurPx = -1f
    var effSat = Float.NaN
    var effLensH = -1f
    var effLensA = -1f
    var effDepth = false
    var effChroma = false
    var effUseLens = false
    var cachedComposeEffect: ComposeRenderEffect? = null

    var rimBrushShader: RuntimeShader? = null
    var cachedRimShaderBrush: ShaderBrush? = null

    var fbW = -1f
    var fbH = -1f
    var fbAlpha = -1f
    var cachedFallbackRimBrush: Brush? = null

    fun ensureClipPath(w: Float, h: Float, r: Float, topCornersOnly: Boolean): Path {
        if (clipW != w || clipH != h || clipR != r || clipTopOnly != topCornersOnly) {
            clipPath.reset()
            if (topCornersOnly) {
                clipPath.addRoundRect(
                    RoundRect(
                        rect = Rect(0f, 0f, w, h),
                        topLeft = CornerRadius(r, r),
                        topRight = CornerRadius(r, r),
                        bottomRight = CornerRadius.Zero,
                        bottomLeft = CornerRadius.Zero
                    )
                )
            } else {
                clipPath.addRoundRect(RoundRect(Rect(0f, 0f, w, h), CornerRadius(r, r)))
            }
            clipW = w
            clipH = h
            clipR = r
            clipTopOnly = topCornersOnly
        }
        return clipPath
    }

    fun getSatEffect(saturation: Float): RenderEffect {
        val existing = cachedSatEffect
        if (existing != null && lastSaturation == saturation) return existing
        satMatrix.setSaturation(saturation)
        val created = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(satMatrix))
        lastSaturation = saturation
        cachedSatEffect = created
        return created
    }

    fun getOrBuildComposeEffect(
        width: Float,
        height: Float,
        radius: Float,
        blurPx: Float,
        saturation: Float,
        lensShader: RuntimeShader?,
        lensHeightPx: Float,
        lensAmountPx: Float,
        depthEffect: Boolean,
        chromaticAberration: Boolean,
        useLens: Boolean
    ): ComposeRenderEffect? {
        if (effectValid &&
            effW == width &&
            effH == height &&
            effR == radius &&
            effBlurPx == blurPx &&
            effSat == saturation &&
            effLensH == lensHeightPx &&
            effLensA == lensAmountPx &&
            effDepth == depthEffect &&
            effChroma == chromaticAberration &&
            effUseLens == useLens
        ) {
            return cachedComposeEffect
        }

        val built = buildSuvoRenderEffect(
            width = width,
            height = height,
            radius = radius,
            blurPx = blurPx,
            saturation = saturation,
            satEffectProvider = ::getSatEffect,
            lensShader = if (useLens) lensShader else null,
            lensHeightPx = lensHeightPx,
            lensAmountPx = lensAmountPx,
            depthEffect = depthEffect,
            chromaticAberration = chromaticAberration
        )?.asComposeRenderEffect()

        effectValid = true
        effW = width
        effH = height
        effR = radius
        effBlurPx = blurPx
        effSat = saturation
        effLensH = lensHeightPx
        effLensA = lensAmountPx
        effDepth = depthEffect
        effChroma = chromaticAberration
        effUseLens = useLens
        cachedComposeEffect = built
        return built
    }

    fun getRimShaderBrush(shader: RuntimeShader): ShaderBrush {
        val existing = cachedRimShaderBrush
        if (existing != null && rimBrushShader === shader) return existing
        val created = ShaderBrush(shader)
        rimBrushShader = shader
        cachedRimShaderBrush = created
        return created
    }

    fun getFallbackRimBrush(w: Float, h: Float, rimAlpha: Float): Brush {
        val existing = cachedFallbackRimBrush
        if (existing != null && fbW == w && fbH == h && fbAlpha == rimAlpha) return existing
        val created = Brush.linearGradient(
            colorStops = arrayOf(
                0f to Color.White.copy(alpha = rimAlpha * 0.9f),
                0.35f to Color.White.copy(alpha = rimAlpha * 0.12f),
                0.70f to Color.White.copy(alpha = rimAlpha * 0.12f),
                1f to Color.White.copy(alpha = rimAlpha * 0.50f)
            ),
            start = Offset.Zero,
            end = Offset(min(w, h * 4f), h)
        )
        fbW = w
        fbH = h
        fbAlpha = rimAlpha
        cachedFallbackRimBrush = created
        return created
    }
}

/**
 * Applies Suvo Liquid Glass optical refraction and rim rendering to any Compose container:
 * 1. Samples [backdrop] into a 0.5x downscaled GPU layer (4x fewer pixels than full-res)
 * 2. Caches saturation + blur + AGSL CAPSULE_SHADER (3-tap chroma) RenderEffect across frames
 * 3. Composites translucent chrome tint + optional radial touch glow + hairline + diagonal specular rim
 * 4. Steps down chromatic aberration while scrolling and lens shader under sustained jank via [LocalGlassPerf]
 */
fun Modifier.suvoLiquidGlass(
    backdrop: SuvoBackdrop?,
    cornerRadius: Dp,
    blurRadius: Dp = SuvoGlassTokens.BACKDROP_BLUR_DP.dp,
    lensHeight: Dp = SuvoGlassTokens.LENS_DP.dp,
    lensAmount: Dp = SuvoGlassTokens.LENS_DP.dp,
    depthEffect: Boolean = true,
    chromaticAberration: Boolean = true,
    tintColor: Color = SuvoGlassTokens.CAPSULE_TINT,
    flatFallbackColor: Color = SuvoGlassTokens.FLAT_CAPSULE,
    edgeAlpha: Float = SuvoGlassTokens.EDGE_ALPHA,
    rimAlpha: Float = SuvoGlassTokens.RIM_ALPHA,
    saturation: Float = SuvoGlassTokens.SATURATION,
    touchGlowPos: Offset = Offset.Unspecified,
    touchGlowStrength: Float = 0f,
    topCornersOnly: Boolean = false
): Modifier = composed {
    val context = LocalContext.current
    val density = LocalDensity.current
    val glassPerf = LocalGlassPerf.current
    val glassLayer = rememberGraphicsLayer()
    val drawCache = remember { SuvoGlassDrawCache() }
    val highContrast = remember(context) { SuvoMotion.highContrast(context) }

    val wantsLens = lensHeight > 0.5.dp && lensAmount > 0.5.dp
    val lensShader = remember(wantsLens) {
        if (wantsLens && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(SuvoGlassTokens.CAPSULE_SHADER) }.getOrNull()
        } else null
    }
    val rimShader = remember(rimAlpha > 0f) {
        if (rimAlpha > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(SuvoGlassTokens.RIM_SHADER) }.getOrNull()
        } else null
    }

    var myPosInWindow by remember { mutableStateOf(Offset.Zero) }
    var shaderFailed by remember { mutableStateOf(false) }

    val cornerPx = with(density) { cornerRadius.toPx() }
    val blurPx = with(density) { blurRadius.toPx() }
    val lensHPx = with(density) { lensHeight.toPx() }
    val lensAPx = with(density) { lensAmount.toPx() }
    val glowRadiusPx = with(density) { SuvoGlassTokens.GLOW_RADIUS_DP.dp.toPx() }
    val strokePx = with(density) { max(1f, 0.85.dp.toPx()) }
    val rimStrokePx = with(density) { max(1.1f, 1.15.dp.toPx()) }

    this
        .onGloballyPositioned { coords ->
            val pos = coords.positionInWindow()
            if (myPosInWindow != pos) {
                myPosInWindow = pos
            }
        }
        .drawWithContent {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) {
                drawContent()
                return@drawWithContent
            }

            val r = min(cornerPx, min(w, h) / 2f)
            val clipPathObj = drawCache.ensureClipPath(w, h, r, topCornersOnly)

            clipPath(clipPathObj) {
                val canUseLiveGlass = !highContrast && !shaderFailed && backdrop != null &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

                if (canUseLiveGlass && backdrop != null) {
                    val isScrolling = glassPerf?.isScrolling == true
                    val reducedGlass = glassPerf?.reducedGlassMode == true
                    val downscale = if (min(w, h) < 72f) 1f else SuvoGlassTokens.BACKDROP_SCALE
                    val sw = ceil(w * downscale).toInt().coerceAtLeast(1)
                    val sh = ceil(h * downscale).toInt().coerceAtLeast(1)
                    val effChroma = chromaticAberration && !isScrolling && !reducedGlass
                    val effUseLens = lensShader != null && !reducedGlass
                    val effBlurScaled = (if (reducedGlass) min(blurPx, 8f) else blurPx) * downscale

                    val effect = runCatching {
                        drawCache.getOrBuildComposeEffect(
                            width = sw.toFloat(),
                            height = sh.toFloat(),
                            radius = r * downscale,
                            blurPx = effBlurScaled,
                            saturation = saturation,
                            lensShader = lensShader,
                            lensHeightPx = lensHPx * downscale,
                            lensAmountPx = lensAPx * downscale,
                            depthEffect = depthEffect,
                            chromaticAberration = effChroma,
                            useLens = effUseLens
                        )
                    }.onFailure {
                        shaderFailed = true
                    }.getOrNull()

                    val recordedOk = runCatching {
                        if (glassLayer.renderEffect !== effect) {
                            glassLayer.renderEffect = effect
                        }
                        glassLayer.record(size = IntSize(sw, sh)) {
                            if (downscale != 1f) {
                                scale(scaleX = downscale, scaleY = downscale, pivot = Offset.Zero) {
                                    backdrop.drawInto(this, myPosInWindow)
                                }
                            } else {
                                backdrop.drawInto(this, myPosInWindow)
                            }
                        }
                        if (downscale != 1f) {
                            val inv = 1f / downscale
                            scale(scaleX = inv, scaleY = inv, pivot = Offset.Zero) {
                                drawLayer(glassLayer)
                            }
                        } else {
                            drawLayer(glassLayer)
                        }
                        drawRect(tintColor)
                        true
                    }.onFailure {
                        shaderFailed = true
                    }.getOrDefault(false)
                    if (!recordedOk) {
                        drawRect(flatFallbackColor)
                    }
                } else {
                    drawRect(flatFallbackColor)
                }

                // Interactive radial touch glow
                val glow = touchGlowStrength.coerceIn(0f, 1f) * SuvoGlassTokens.GLOW_ALPHA
                if (glow > 0.004f && touchGlowPos != Offset.Unspecified) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = glow),
                                Color.White.copy(alpha = glow * 0.35f),
                                Color.Transparent
                            ),
                            center = touchGlowPos,
                            radius = glowRadiusPx
                        ),
                        blendMode = BlendMode.Plus
                    )
                }

                // Content inside the glass surface
                this@drawWithContent.drawContent()

                // Hairline edge outline
                if (edgeAlpha > 0f) {
                    drawPath(
                        path = clipPathObj,
                        color = Color.White.copy(alpha = if (highContrast) 0.6f else edgeAlpha),
                        style = Stroke(width = strokePx)
                    )
                }

                // Diagonal specular rim (AGSL RIM_SHADER on API 33+ or cached diagonal gradient fallback)
                if (!highContrast && rimAlpha > 0f) {
                    val skipRimShader = glassPerf?.useLightweightGlass == true
                    if (!skipRimShader && rimShader != null && !shaderFailed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        runCatching {
                            rimShader.setFloatUniform("size", w, h)
                            rimShader.setFloatUniform("radius", r)
                            rimShader.setFloatUniform("light", -0.70710677f, -0.70710677f)
                            drawPath(
                                path = clipPathObj,
                                brush = drawCache.getRimShaderBrush(rimShader),
                                alpha = rimAlpha,
                                style = Stroke(width = rimStrokePx),
                                blendMode = BlendMode.Plus
                            )
                        }.onFailure {
                            drawFallbackSpecularRim(drawCache, clipPathObj, w, h, rimAlpha, rimStrokePx)
                        }
                    } else {
                        drawFallbackSpecularRim(drawCache, clipPathObj, w, h, rimAlpha, rimStrokePx)
                    }
                }
            }
        }
}

private fun DrawScope.drawFallbackSpecularRim(
    cache: SuvoGlassDrawCache,
    path: Path,
    w: Float,
    h: Float,
    rimAlpha: Float,
    strokePx: Float
) {
    drawPath(
        path = path,
        brush = cache.getFallbackRimBrush(w, h, rimAlpha),
        style = Stroke(width = strokePx),
        blendMode = BlendMode.Plus
    )
}

private fun buildSuvoRenderEffect(
    width: Float,
    height: Float,
    radius: Float,
    blurPx: Float,
    saturation: Float,
    satEffectProvider: (Float) -> RenderEffect,
    lensShader: RuntimeShader?,
    lensHeightPx: Float,
    lensAmountPx: Float,
    depthEffect: Boolean,
    chromaticAberration: Boolean
): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null

    val satEffect = satEffectProvider(saturation)

    var chain: RenderEffect = if (blurPx >= 0.5f) {
        RenderEffect.createChainEffect(
            satEffect,
            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
        )
    } else {
        satEffect
    }

    if (lensShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensHeightPx > 0.5f && lensAmountPx > 0.5f) {
        val clampedLensH = min(lensHeightPx, min(width, height) * 0.48f)
        lensShader.setFloatUniform("size", width, height)
        lensShader.setFloatUniform("radius", radius)
        lensShader.setFloatUniform("refractionHeight", clampedLensH)
        lensShader.setFloatUniform("refractionAmount", -lensAmountPx)
        lensShader.setFloatUniform("depth", if (depthEffect) 1f else 0f)
        lensShader.setFloatUniform("chroma", if (chromaticAberration) SuvoGlassTokens.CHROMA else 0f)
        chain = RenderEffect.createChainEffect(
            RenderEffect.createRuntimeShaderEffect(lensShader, "content"),
            chain
        )
    }

    return chain
}
