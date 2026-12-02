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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Eclipse-2 Liquid Glass engine (adapted from somilkhan/Eclipse-2 GlassNavPill,
 * BackdropBlurLayout, GlassCardView, LiquidSupport & Motion) for Jetpack Compose.
 *
 * Uses Compose GraphicsLayer backdrop capture + Android RenderEffect blur/saturation
 * + Eclipse-2's exact AGSL lens refraction (CAPSULE_SHADER) and diagonal specular rim
 * (RIM_SHADER) shaders on API 33+, with automatic hardware-blur + rim fallback on API 31-32.
 */
object EclipseGlassTokens {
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

    // Exact AGSL lens refraction shader from Eclipse-2 GlassNavPill.java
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
        "half4 main(float2 p){float2 hs=size*0.5;float2 c=p-hs;float sd=sdRoundedRect(c,hs,radius);if(-sd>=refractionHeight)return content.eval(p);sd=min(sd,0.0);float d=circleMap(clamp(1.0-(-sd)/max(refractionHeight,0.001),0.0,1.0))*refractionAmount;float gr=min(radius*1.5,min(hs.x,hs.y));float2 grad=normalize(gradRounded(c,hs,gr)+depth*c/max(length(c),0.001));float2 q=p+d*grad;float k=chroma*(c.x*c.y)/max(hs.x*hs.y,1.0);if(abs(k)<0.001)return content.eval(q);float2 disp=d*grad*k;half4 a=content.eval(q+disp),b=content.eval(q+disp*0.6667),c0=content.eval(q+disp*0.3333),d0=content.eval(q),e=content.eval(q-disp*0.3333),f=content.eval(q-disp*0.6667),g=content.eval(q-disp);half r=(a.r+b.r+c0.r)/3.5+g.r/7.0;half grn=b.g/7.0+(c0.g+d0.g+e.g)/3.5;half bl=(e.b+f.b+g.b)/3.0;half al=(a.a+b.a+c0.a+d0.a+e.a+f.a+g.a)/7.0;return half4(r,grn,bl,al);}\n"

    // Exact AGSL diagonal specular rim shader from Eclipse-2 GlassNavPill.java
    const val RIM_SHADER =
        "uniform float2 size;\n" +
        "uniform float radius;\n" +
        "uniform float2 light;\n" +
        "float sdRoundedRect(float2 p,float2 hs,float r){float2 q=abs(p)-(hs-float2(r));return length(max(q,0.0))+min(max(q.x,q.y),0.0)-r;}\n" +
        "float2 gradRounded(float2 p,float2 hs,float r){float2 q=abs(p)-(hs-float2(r));if(q.x>=0.0||q.y>=0.0)return sign(p)*normalize(max(q,0.0)+0.0001);float x=step(q.y,q.x);return sign(p)*float2(x,1.0-x);}\n" +
        "half4 main(float2 p){float2 hs=size*0.5;float gr=min(radius*1.5,min(hs.x,hs.y));float i=abs(dot(gradRounded(p-hs,hs,gr),light));return half4(half(i));}\n"
}

/** Motion / haptics / accessibility helpers ported directly from Eclipse-2 Motion.java & LiquidSupport.java. */
object EclipseMotion {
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
 * 2nd-order damped spring matching Eclipse-2's GlassNavPill.Spring physics.
 */
class EclipseSpring(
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
        fun period(response: Double, dampingRatio: Double): EclipseSpring {
            val w = 2.0 * Math.PI / max(0.05, response)
            val k = w * w
            val c = 2.0 * dampingRatio * w
            return EclipseSpring(k, c)
        }
    }
}

/**
 * Abstraction for a captured Compose backdrop layer sampled by Eclipse-2 Liquid Glass surfaces.
 */
@Stable
sealed interface EclipseBackdrop {
    fun drawInto(scope: DrawScope, surfacePosInWindow: Offset)
}

@Stable
class LayerEclipseBackdrop internal constructor(
    val graphicsLayer: GraphicsLayer,
    private val backgroundColor: Color?
) : EclipseBackdrop {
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
class CombinedEclipseBackdrop internal constructor(
    private val layers: List<EclipseBackdrop>
) : EclipseBackdrop {
    override fun drawInto(scope: DrawScope, surfacePosInWindow: Offset) {
        for (i in layers.indices) {
            layers[i].drawInto(scope, surfacePosInWindow)
        }
    }
}

@Composable
fun rememberEclipseBackdrop(
    backgroundColor: Color? = null
): LayerEclipseBackdrop {
    val graphicsLayer = rememberGraphicsLayer()
    return remember(graphicsLayer, backgroundColor) {
        LayerEclipseBackdrop(graphicsLayer, backgroundColor)
    }
}

@Composable
fun rememberCombinedEclipseBackdrop(
    vararg backdrops: EclipseBackdrop
): EclipseBackdrop {
    val list = backdrops.toList()
    return remember(list) { CombinedEclipseBackdrop(list) }
}

/**
 * Captures this composable's rendered output into [backdrop] while also drawing it normally.
 * Floating glass surfaces must be siblings of (not inside) this composable to avoid recursion.
 */
fun Modifier.eclipseBackdropSource(backdrop: LayerEclipseBackdrop): Modifier = this
    .onGloballyPositioned { coords ->
        backdrop.positionInWindow = coords.positionInWindow()
    }
    .drawWithContent {
        if (size.width > 0f && size.height > 0f) {
            backdrop.graphicsLayer.record {
                this@drawWithContent.drawContent()
            }
            backdrop.hasRecorded = true
            drawLayer(backdrop.graphicsLayer)
        } else {
            drawContent()
        }
    }

/**
 * Applies Eclipse-2's authentic Liquid Glass rendering to any Compose container:
 * 1. Samples [backdrop] at this composable's exact window coordinates into a GPU layer
 * 2. Chains saturation (1.5x) + blur + Eclipse-2 AGSL CAPSULE_SHADER (edge lens refraction + chroma)
 * 3. Composites translucent chrome tint + optional radial touch glow + hairline + diagonal specular rim
 */
fun Modifier.eclipseLiquidGlass(
    backdrop: EclipseBackdrop?,
    cornerRadius: Dp,
    blurRadius: Dp = EclipseGlassTokens.BACKDROP_BLUR_DP.dp,
    lensHeight: Dp = EclipseGlassTokens.LENS_DP.dp,
    lensAmount: Dp = EclipseGlassTokens.LENS_DP.dp,
    depthEffect: Boolean = true,
    chromaticAberration: Boolean = true,
    tintColor: Color = EclipseGlassTokens.CAPSULE_TINT,
    flatFallbackColor: Color = EclipseGlassTokens.FLAT_CAPSULE,
    edgeAlpha: Float = EclipseGlassTokens.EDGE_ALPHA,
    rimAlpha: Float = EclipseGlassTokens.RIM_ALPHA,
    saturation: Float = EclipseGlassTokens.SATURATION,
    touchGlowPos: Offset = Offset.Unspecified,
    touchGlowStrength: Float = 0f,
    topCornersOnly: Boolean = false
): Modifier = composed {
    val context = LocalContext.current
    val density = LocalDensity.current
    val glassLayer = rememberGraphicsLayer()
    val highContrast = remember(context) { EclipseMotion.highContrast(context) }

    val lensShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(EclipseGlassTokens.CAPSULE_SHADER) }.getOrNull()
        } else null
    }
    val rimShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(EclipseGlassTokens.RIM_SHADER) }.getOrNull()
        } else null
    }

    var myPosInWindow by remember { mutableStateOf(Offset.Zero) }
    var shaderFailed by remember { mutableStateOf(false) }

    val cornerPx = with(density) { cornerRadius.toPx() }
    val blurPx = with(density) { blurRadius.toPx() }
    val lensHPx = with(density) { lensHeight.toPx() }
    val lensAPx = with(density) { lensAmount.toPx() }
    val glowRadiusPx = with(density) { EclipseGlassTokens.GLOW_RADIUS_DP.dp.toPx() }
    val strokePx = with(density) { max(1f, 0.85.dp.toPx()) }
    val rimStrokePx = with(density) { max(1.1f, 1.15.dp.toPx()) }

    this
        .onGloballyPositioned { coords ->
            myPosInWindow = coords.positionInWindow()
        }
        .drawWithContent {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) {
                drawContent()
                return@drawWithContent
            }

            val r = min(cornerPx, min(w, h) / 2f)
            val clipPathObj = Path().apply {
                if (topCornersOnly) {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(Offset.Zero, size),
                            topLeft = CornerRadius(r, r),
                            topRight = CornerRadius(r, r),
                            bottomRight = CornerRadius.Zero,
                            bottomLeft = CornerRadius.Zero
                        )
                    )
                } else {
                    addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(r, r)))
                }
            }

            clipPath(clipPathObj) {
                val canUseLiveGlass = !highContrast && !shaderFailed && backdrop != null &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

                if (canUseLiveGlass && backdrop != null) {
                    val effect = runCatching {
                        buildEclipseRenderEffect(
                            width = w,
                            height = h,
                            radius = r,
                            blurPx = blurPx,
                            saturation = saturation,
                            lensShader = lensShader,
                            lensHeightPx = lensHPx,
                            lensAmountPx = lensAPx,
                            depthEffect = depthEffect,
                            chromaticAberration = chromaticAberration
                        )
                    }.onFailure {
                        shaderFailed = true
                    }.getOrNull()

                    glassLayer.renderEffect = effect?.asComposeRenderEffect()
                    glassLayer.record(size = IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1))) {
                        backdrop.drawInto(this, myPosInWindow)
                    }
                    drawLayer(glassLayer)
                    drawRect(tintColor)
                } else {
                    drawRect(flatFallbackColor)
                }

                // Interactive radial touch glow (Eclipse-2 GlassNavPill GLOW_ALPHA = 0.25f)
                val glow = touchGlowStrength.coerceIn(0f, 1f) * EclipseGlassTokens.GLOW_ALPHA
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

                // Hairline edge outline (Eclipse-2 EDGE_ALPHA = 0.12f)
                if (edgeAlpha > 0f) {
                    drawPath(
                        path = clipPathObj,
                        color = Color.White.copy(alpha = if (highContrast) 0.6f else edgeAlpha),
                        style = Stroke(width = strokePx)
                    )
                }

                // Diagonal specular rim (Eclipse-2 RIM_SHADER on API 33+ or diagonal gradient fallback)
                if (!highContrast && rimAlpha > 0f) {
                    if (rimShader != null && !shaderFailed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        runCatching {
                            rimShader.setFloatUniform("size", w, h)
                            rimShader.setFloatUniform("radius", r)
                            rimShader.setFloatUniform("light", -0.70710677f, -0.70710677f)
                            drawPath(
                                path = clipPathObj,
                                brush = ShaderBrush(rimShader),
                                alpha = rimAlpha,
                                style = Stroke(width = rimStrokePx),
                                blendMode = BlendMode.Plus
                            )
                        }.onFailure {
                            drawFallbackSpecularRim(clipPathObj, w, h, rimAlpha, rimStrokePx)
                        }
                    } else {
                        drawFallbackSpecularRim(clipPathObj, w, h, rimAlpha, rimStrokePx)
                    }
                }
            }
        }
}

private fun DrawScope.drawFallbackSpecularRim(
    path: Path,
    w: Float,
    h: Float,
    rimAlpha: Float,
    strokePx: Float
) {
    val brush = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = rimAlpha * 0.9f),
            0.35f to Color.White.copy(alpha = rimAlpha * 0.12f),
            0.70f to Color.White.copy(alpha = rimAlpha * 0.12f),
            1f to Color.White.copy(alpha = rimAlpha * 0.50f)
        ),
        start = Offset.Zero,
        end = Offset(min(w, h * 4f), h)
    )
    drawPath(
        path = path,
        brush = brush,
        style = Stroke(width = strokePx),
        blendMode = BlendMode.Plus
    )
}

private fun buildEclipseRenderEffect(
    width: Float,
    height: Float,
    radius: Float,
    blurPx: Float,
    saturation: Float,
    lensShader: RuntimeShader?,
    lensHeightPx: Float,
    lensAmountPx: Float,
    depthEffect: Boolean,
    chromaticAberration: Boolean
): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null

    val satMatrix = ColorMatrix().apply { setSaturation(saturation) }
    val satEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(satMatrix))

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
        lensShader.setFloatUniform("chroma", if (chromaticAberration) EclipseGlassTokens.CHROMA else 0f)
        chain = RenderEffect.createChainEffect(
            RenderEffect.createRuntimeShaderEffect(lensShader, "content"),
            chain
        )
    }

    return chain
}
