package com.suvo.playtube.ui.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.Canvas
import kotlin.math.exp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Stable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.suvo.playtube.R
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as floatLerp
import coil.compose.AsyncImage
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.suvo.playtube.data.model.UiThemeStyle
import com.suvo.playtube.player.BeatSyncFrame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

object PlayTubeTokens {
    val TopBarHeight: Dp = 72.dp
    val CornerButtonSize: Dp = 46.dp
    val BottomBarHeight: Dp = 64.dp
    val MiniPlayerHeight: Dp = 64.dp
    val HorizontalPadding: Dp = 16.dp
    val CardRadius: Dp = 28.dp
    val RowRadius: Dp = 20.dp
    val SheetRadius: Dp = 32.dp
    val FieldRadius: Dp = 36.dp
    val PillRadius: Dp = 999.dp
}

data class DynamicPaletteColors(
    val primary: Color = Color(0xFFEAC16C),
    val primaryContainer: Color = Color(0xFF5B4300),
    val background: Color = Color(0xFF17130B),
    val surfaceLow: Color = Color(0xFF201B13),
    val surfaceHigh: Color = Color(0xFF2F2A21),
    val surfaceHighest: Color = Color(0xFF3A342B),
    val ambientTop: Color = Color(0xFF2D2414),
    val glassSurface: Color = Color(0xB82F2A21)
)

data class OverlaySheetRequest(
    val title: String,
    val content: @Composable () -> Unit
)

data class GlassPopupAction(
    val label: String,
    val icon: ImageVector,
    val tint: Color? = null,
    val onClick: () -> Unit
)

data class AnchoredPopupRequest(
    val anchorInWindow: Offset,
    val actions: List<GlassPopupAction>
)

@Stable
class OverlayHostState {
    var activeSheet by mutableStateOf<OverlaySheetRequest?>(null)
        private set
    var activePopup by mutableStateOf<AnchoredPopupRequest?>(null)
        private set

    val isShowing: Boolean get() = activeSheet != null || activePopup != null

    fun showSheet(title: String, content: @Composable () -> Unit) {
        activePopup = null
        activeSheet = OverlaySheetRequest(title, content)
    }

    fun showPopup(anchorInWindow: Offset, actions: List<GlassPopupAction>) {
        activeSheet = null
        activePopup = AnchoredPopupRequest(anchorInWindow, actions)
    }

    fun dismiss() {
        activeSheet = null
        activePopup = null
    }
}

val LocalUiThemeStyle = staticCompositionLocalOf { UiThemeStyle.LIQUID_GLASS }
val LocalDynamicPalette = staticCompositionLocalOf { DynamicPaletteColors() }
val LocalScreenBackdrop = staticCompositionLocalOf<Backdrop?> { null }
val LocalAmbientBackdrop = staticCompositionLocalOf<Backdrop?> { null }
val LocalLiquidGlassBlur = staticCompositionLocalOf { false }
val LocalBeatSyncFrame = staticCompositionLocalOf { BeatSyncFrame() }
val LocalOverlayHost = staticCompositionLocalOf<OverlayHostState> { error("No OverlayHostState provided") }

class G2SquircleShape(private val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val r = min(with(density) { radius.toPx() }, min(w, h) / 2f)
        val k = min(r * 1.28f, min(w, h) / 2f)
        val path = Path().apply {
            moveTo(k, 0f)
            lineTo(w - k, 0f)
            cubicTo(w - k * 0.36f, 0f, w, k * 0.36f, w, k)
            lineTo(w, h - k)
            cubicTo(w, h - k * 0.36f, w - k * 0.36f, h, w - k, h)
            lineTo(k, h)
            cubicTo(k * 0.36f, h, 0f, h - k * 0.36f, 0f, h - k)
            lineTo(0f, k)
            cubicTo(0f, k * 0.36f, k * 0.36f, 0f, k, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

fun Modifier.topScrollFadingEdge(enabled: Boolean, edgeHeight: Dp = 26.dp): Modifier {
    if (!enabled) return this
    return this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val px = edgeHeight.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    1f to Color.Black,
                    startY = 0f,
                    endY = px
                ),
                size = Size(size.width, px),
                blendMode = BlendMode.DstIn
            )
        }
}

private val OutfitSemiBoldFamily = FontFamily(
    Font(R.font.outfit_semibold, FontWeight.SemiBold)
)
private val PlusJakartaMediumFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium)
)
private val ManropeRegularFamily = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal)
)

private val BaseM3Typography = Typography()

private val PlayTubeTypography = Typography(
    displayLarge = BaseM3Typography.displayLarge.copy(fontFamily = OutfitSemiBoldFamily, fontWeight = FontWeight.SemiBold),
    displayMedium = BaseM3Typography.displayMedium.copy(fontFamily = OutfitSemiBoldFamily, fontWeight = FontWeight.SemiBold),
    displaySmall = BaseM3Typography.displaySmall.copy(fontFamily = OutfitSemiBoldFamily, fontWeight = FontWeight.SemiBold),
    headlineLarge = BaseM3Typography.headlineLarge.copy(fontFamily = OutfitSemiBoldFamily, fontWeight = FontWeight.SemiBold),
    headlineMedium = BaseM3Typography.headlineMedium.copy(fontFamily = OutfitSemiBoldFamily, fontWeight = FontWeight.SemiBold),
    headlineSmall = BaseM3Typography.headlineSmall.copy(fontFamily = OutfitSemiBoldFamily, fontWeight = FontWeight.SemiBold, fontSize = 23.sp),
    titleLarge = BaseM3Typography.titleLarge.copy(fontFamily = OutfitSemiBoldFamily, fontWeight = FontWeight.SemiBold),
    titleMedium = BaseM3Typography.titleMedium.copy(fontFamily = OutfitSemiBoldFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    titleSmall = BaseM3Typography.titleSmall.copy(fontFamily = PlusJakartaMediumFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodyLarge = BaseM3Typography.bodyLarge.copy(fontFamily = PlusJakartaMediumFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp),
    bodyMedium = BaseM3Typography.bodyMedium.copy(fontFamily = PlusJakartaMediumFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodySmall = BaseM3Typography.bodySmall.copy(fontFamily = ManropeRegularFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelLarge = BaseM3Typography.labelLarge.copy(fontFamily = ManropeRegularFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    labelMedium = BaseM3Typography.labelMedium.copy(fontFamily = ManropeRegularFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelSmall = BaseM3Typography.labelSmall.copy(fontFamily = ManropeRegularFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp)
)

@Composable
fun PlayTubeTheme(
    style: UiThemeStyle,
    dynamicPalette: DynamicPaletteColors,
    dynamicEnabled: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val target = if (dynamicEnabled) dynamicPalette else DynamicPaletteColors()

    val primary by animateColorAsState(target.primary, tween(450), label = "primary")
    val primaryContainer by animateColorAsState(target.primaryContainer, tween(450), label = "pCont")
    val background by animateColorAsState(target.background, tween(450), label = "bg")
    val surfaceLow by animateColorAsState(target.surfaceLow, tween(450), label = "sLow")
    val surfaceHigh by animateColorAsState(target.surfaceHigh, tween(450), label = "sHigh")
    val surfaceHighest by animateColorAsState(target.surfaceHighest, tween(450), label = "sHighest")
    val ambientTop by animateColorAsState(target.ambientTop, tween(450), label = "ambTop")
    val glassSurface by animateColorAsState(target.glassSurface, tween(450), label = "glass")

    val smooth = DynamicPaletteColors(primary, primaryContainer, background, surfaceLow, surfaceHigh, surfaceHighest, ambientTop, glassSurface)

    val colorScheme = if (style == UiThemeStyle.MATERIAL_COMPOSE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context).copy(
            primary = if (dynamicEnabled) primary else dynamicDarkColorScheme(context).primary,
            background = background,
            surface = surfaceLow,
            surfaceVariant = surfaceHigh,
            onBackground = Color(0xFFF3EFE8),
            onSurface = Color(0xFFF3EFE8),
            onSurfaceVariant = Color(0xFFC8C0B2)
        )
    } else {
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF261A00),
            primaryContainer = primaryContainer,
            onPrimaryContainer = Color(0xFFFFF0D4),
            background = background,
            surface = surfaceLow,
            surfaceVariant = surfaceHigh,
            onBackground = Color(0xFFF3EFE8),
            onSurface = Color(0xFFF3EFE8),
            onSurfaceVariant = Color(0xFFC8C0B2),
            outlineVariant = Color(0xFF4D4639),
            error = Color(0xFFFFB4AB)
        )
    }

    CompositionLocalProvider(
        LocalUiThemeStyle provides style,
        LocalDynamicPalette provides smooth,
        LocalContentColor provides colorScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PlayTubeTypography,
            content = content
        )
    }
}

@Composable
fun BlurredArtworkBackdrop(
    thumbnailUrl: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current
    Box(modifier = modifier.fillMaxSize().background(palette.background)) {
        if (enabled && !thumbnailUrl.isNullOrBlank()) {
            Crossfade(targetState = thumbnailUrl, animationSpec = tween(700), label = "bgArtwork") { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 0.44f
                            scaleX = 1.2f
                            scaleY = 1.2f
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                renderEffect = RenderEffect.createBlurEffect(96f, 96f, Shader.TileMode.MIRROR).asComposeRenderEffect()
                            }
                        }
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.ambientTop.copy(alpha = 0.55f),
                            palette.background.copy(alpha = 0.78f),
                            palette.background.copy(alpha = 0.94f)
                        )
                    )
                )
        )
    }
}



@Composable
fun GeminiAuroraBeatGlow(
    active: Boolean,
    frameProvider: () -> BeatSyncFrame,
    modifier: Modifier = Modifier
) {
    // Strictly inactive & zero drawing when toggle is OFF or audio is paused
    if (!active) return

    val palette = LocalDynamicPalette.current

    // Smooth 1000ms palette cross-fade across 4 distinct dynamic thumbnail colors (no hardcoded colors)
    val blobColor1 by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(durationMillis = 1000),
        label = "auroraColor1"
    )
    val blobColor2 by animateColorAsState(
        targetValue = lerp(palette.primary, Color.White, 0.34f),
        animationSpec = tween(durationMillis = 1100),
        label = "auroraColor2"
    )
    val blobColor3 by animateColorAsState(
        targetValue = palette.primaryContainer,
        animationSpec = tween(durationMillis = 950),
        label = "auroraColor3"
    )
    val blobColor4 by animateColorAsState(
        targetValue = lerp(palette.ambientTop, palette.primary, 0.52f),
        animationSpec = tween(durationMillis = 1200),
        label = "auroraColor4"
    )

    // Continuous slow organic drift phases (no pointer input, never blocks touches)
    val infinite = rememberInfiniteTransition(label = "geminiAuroraDrift")
    val driftA by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 13000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "driftA"
    )
    val driftB by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 17500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "driftB"
    )
    val driftC by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 21000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "driftC"
    )

    // Soft blur on API 31+ for seamless liquid-light blending; gradient-only fallback on lower APIs
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
            renderEffect = RenderEffect.createBlurEffect(72f, 72f, Shader.TileMode.CLAMP).asComposeRenderEffect()
        }
    } else {
        Modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    }

    // Bass & midHigh are read strictly inside the Canvas draw lambda (zero per-frame recomposition)
    Canvas(modifier = modifier.fillMaxSize().then(blurModifier)) {
        val frame = frameProvider()
        val bass = if (frame.active) frame.bassLevel.coerceIn(0f, 1f) else 0f
        val midHigh = if (frame.active) frame.midHighLevel.coerceIn(0f, 1f) else 0f

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Dim base level (~35% intensity) when bass is low; swells smoothly on bass
        val intensity = (0.35f + bass * 0.45f).coerceIn(0.30f, 0.85f)
        // Radius grows +10% to +25% on bass; glow reaches ~35-45% down screen
        val radiusScale = 1.0f + bass * 0.24f
        val verticalReach = h * (0.38f + bass * 0.07f)
        // Subtle mids/highs boost to drift phase offset
        val liveDrift = midHigh * 0.35f

        val p1 = driftA + liveDrift
        val p2 = driftB - liveDrift * 0.8f
        val p3 = driftC + liveDrift * 0.6f

        // 4 overlapping soft radial blobs anchored along the top edge
        val blobs = listOf(
            Triple(
                Offset(w * (0.20f + 0.14f * cos(p1)), verticalReach * (0.14f + 0.10f * sin(p2)) + bass * h * 0.03f),
                w * 0.62f * radiusScale,
                blobColor1
            ),
            Triple(
                Offset(w * (0.52f + 0.16f * sin(p2)), verticalReach * (0.20f + 0.12f * cos(p3)) + bass * h * 0.04f),
                w * 0.68f * radiusScale,
                blobColor2
            ),
            Triple(
                Offset(w * (0.82f + 0.12f * cos(p3)), verticalReach * (0.12f + 0.11f * sin(p1)) + bass * h * 0.03f),
                w * 0.60f * radiusScale,
                blobColor3
            ),
            Triple(
                Offset(w * (0.40f + 0.18f * sin(p3 + 1.4f)), verticalReach * (0.28f + 0.09f * cos(p1)) + bass * h * 0.05f),
                w * 0.56f * radiusScale,
                blobColor4
            )
        )

        blobs.forEachIndexed { idx, (center, radius, color) ->
            val blobAlpha = (intensity * if (idx == 1) 0.72f else 0.62f).coerceIn(0f, 0.85f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to color.copy(alpha = blobAlpha),
                        0.45f to color.copy(alpha = blobAlpha * 0.48f),
                        0.78f to color.copy(alpha = blobAlpha * 0.14f),
                        1.0f to Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }

        // Smooth bottom fade-out mask at 35-45% height so there are ZERO hard edges anywhere
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Black,
                    0.55f to Color.Black,
                    0.82f to Color.Black.copy(alpha = 0.35f),
                    1.0f to Color.Transparent
                ),
                startY = 0f,
                endY = verticalReach * 1.15f
            ),
            size = Size(w, verticalReach * 1.15f),
            blendMode = BlendMode.DstIn
        )
        // Clear anything below the fade region cleanly
        if (h > verticalReach * 1.15f) {
            drawRect(
                color = Color.Transparent,
                topLeft = Offset(0f, verticalReach * 1.15f),
                size = Size(w, h - verticalReach * 1.15f),
                blendMode = BlendMode.Clear
            )
        }
    }
}

data class LiquidStyle(
    val pressScale: Dp = 4.dp,
    val maxDragScale: Dp = 4.dp,
    val damping: Float = 0.05f,
    val glow: Boolean = true
)

class InteractiveHighlight(private val scope: CoroutineScope) {
    private val pressSpec = spring<Float>(0.5f, 300f, 0.001f)
    private val posSpec = spring<Offset>(0.5f, 300f, Offset.VisibilityThreshold)
    private val press = Animatable(0f, 0.001f)
    private val pos = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)
    private var start = Offset.Zero

    val pressProgress: Float get() = press.value
    val offset: Offset get() = pos.value - start

    private val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { RuntimeShader(
            """
            uniform float2 size;
            layout(color) uniform half4 color;
            uniform float radius;
            uniform float2 position;
            half4 main(float2 c) {
                float d = distance(c, position);
                return color * smoothstep(radius, radius * 0.5, d);
            }
            """.trimIndent()
        ) }.getOrNull()
    } else null

    fun glowModifier(enabled: Boolean): Modifier = Modifier.drawWithContent {
        drawContent()
        val p = press.value
        if (enabled && p > 0.001f) {
            if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                drawRect(Color.White.copy(alpha = 0.09f * p), blendMode = BlendMode.Plus)
                shader.setFloatUniform("size", size.width, size.height)
                shader.setColorUniform("color", Color.White.copy(alpha = 0.18f * p).toArgb())
                shader.setFloatUniform("radius", size.minDimension * 1.5f)
                shader.setFloatUniform("position", pos.value.x.coerceIn(0f, size.width), pos.value.y.coerceIn(0f, size.height))
                drawRect(ShaderBrush(shader), blendMode = BlendMode.Plus)
            } else {
                drawRect(Color.White.copy(alpha = 0.22f * p), blendMode = BlendMode.Plus)
            }
        }
    }

    val gestureModifier: Modifier = Modifier.pointerInput(scope) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            start = down.position
            scope.launch { press.animateTo(1f, pressSpec) }
            scope.launch { pos.snapTo(start) }
            var up = false
            while (!up) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.changedToUpIgnoreConsumed() || change.isConsumed) up = true
                else scope.launch { pos.snapTo(change.position) }
            }
            scope.launch { press.animateTo(0f, pressSpec) }
            scope.launch { pos.animateTo(start, posSpec) }
        }
    }
}

fun GraphicsLayerScope.liquidTransform(s: LiquidStyle, p: Float, o: Offset, size: Size) {
    if (size.minDimension <= 0f) return
    val w = size.width
    val h = size.height
    val scale = floatLerp(1f, 1f + s.pressScale.toPx() / h, p)
    val m = size.minDimension
    translationX = m * tanh(s.damping * o.x / m)
    translationY = m * tanh(s.damping * o.y / m)
    val d = s.maxDragScale.toPx() / h
    val a = atan2(o.y, o.x)
    scaleX = scale + d * abs(cos(a) * o.x / size.maxDimension) * min(w / h, 1f)
    scaleY = scale + d * abs(sin(a) * o.y / size.maxDimension) * min(h / w, 1f)
}

@Composable
fun SuvoGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = PlayTubeTokens.CardRadius,
    elevated: Boolean = false,
    useLiveBackdrop: Boolean = false,
    useAmbientBackdrop: Boolean = false,
    blurRadius: Dp = 4.dp,
    lensHeight: Dp = 16.dp,
    lensAmount: Dp = 32.dp,
    liquidStyle: LiquidStyle? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val style = LocalUiThemeStyle.current
    val palette = LocalDynamicPalette.current
    val backdrop = when {
        useLiveBackdrop -> LocalScreenBackdrop.current
        useAmbientBackdrop -> LocalAmbientBackdrop.current
        else -> null
    }
    val glassBlurEnabled = LocalLiquidGlassBlur.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val hl = remember(scope) { InteractiveHighlight(scope) }
    val shape = remember(cornerRadius) { G2SquircleShape(cornerRadius) }
    val backdropShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) {
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            onClick()
        }
    } else Modifier

    val pressMod = if (liquidStyle != null && style == UiThemeStyle.LIQUID_GLASS) {
        Modifier
            .graphicsLayer { liquidTransform(liquidStyle, hl.pressProgress, hl.offset, size) }
            .then(hl.gestureModifier)
    } else Modifier

    if (style == UiThemeStyle.LIQUID_GLASS && backdrop != null) {
        Box(
            modifier = modifier
                .then(pressMod)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { backdropShape },
                    effects = {
                        vibrancy()
                        if (glassBlurEnabled) {
                            blur((blurRadius.coerceAtLeast(10.dp)).toPx())
                        }
                        lens(
                            refractionHeight = lensHeight.toPx(),
                            refractionAmount = lensAmount.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    },
                    onDrawSurface = {
                        drawRect(
                            Color.Black.copy(
                                alpha = if (glassBlurEnabled) {
                                    if (elevated) 0.28f else 0.20f
                                } else {
                                    if (elevated) 0.14f else 0.10f
                                }
                            )
                        )
                    }
                )
                .clip(backdropShape)
                .then(if (liquidStyle != null) hl.glowModifier(liquidStyle.glow) else Modifier)
                .then(clickMod),
            content = content
        )
    } else if (style == UiThemeStyle.LIQUID_GLASS) {
        val surfaceBg = Brush.verticalGradient(
            if (elevated) listOf(Color.White.copy(alpha = 0.14f), palette.surfaceHigh.copy(alpha = 0.78f))
            else listOf(Color.White.copy(alpha = 0.08f), palette.surfaceLow.copy(alpha = 0.74f))
        )
        val rimBrush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f), palette.primary.copy(alpha = 0.28f))
        )
        Box(
            modifier = modifier
                .then(pressMod)
                .clip(shape)
                .background(surfaceBg)
                .border(0.9.dp, rimBrush, shape)
                .then(if (liquidStyle != null) hl.glowModifier(liquidStyle.glow) else Modifier)
                .then(clickMod),
            content = content
        )
    } else {
        val fill = if (elevated) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        Box(modifier = modifier.clip(shape).background(fill).then(clickMod), content = content)
    }
}

@Composable
fun SuvoGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useLiveBackdrop: Boolean = false,
    transparentVideoControl: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val hl = remember(scope) { InteractiveHighlight(scope) }
    val shape = CircleShape
    val lStyle = LiquidStyle(pressScale = 14.dp, maxDragScale = 4.5.dp, damping = 0.05f, glow = true)

    if (transparentVideoControl) {
        Box(
            modifier = modifier
                .size(PlayTubeTokens.CornerButtonSize)
                .graphicsLayer { liquidTransform(lStyle, hl.pressProgress, hl.offset, size) }
                .then(hl.gestureModifier)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.22f))))
                .border(0.9.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.10f))), shape)
                .then(hl.glowModifier(true))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onClick()
                },
            contentAlignment = Alignment.Center,
            content = content
        )
    } else {
        SuvoGlassSurface(
            modifier = modifier.size(PlayTubeTokens.CornerButtonSize),
            cornerRadius = PlayTubeTokens.PillRadius,
            elevated = true,
            useLiveBackdrop = useLiveBackdrop,
            blurRadius = 6.dp,
            lensHeight = 6.dp,
            lensAmount = 18.dp,
            liquidStyle = lStyle,
            onClick = onClick
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = content)
        }
    }
}

@Composable
fun SuvoLiquidToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalDynamicPalette.current
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }

    val thumbScale by animateFloatAsState(if (pressed) 1.32f else 1f, spring(0.5f, 300f), label = "tScale")
    val fraction by animateFloatAsState(if (checked) 1f else 0f, spring(0.75f, 400f), label = "tFrac")
    val trackColor by animateColorAsState(if (checked) palette.primary else palette.surfaceHighest, tween(220), label = "tCol")

    val density = LocalDensity.current
    val trackW = 64.dp
    val trackH = 28.dp
    val thumbW = 38.dp
    val thumbH = 24.dp
    val travelPx = with(density) { (trackW - thumbW - 4.dp).toPx() }

    Box(
        modifier = modifier
            .size(trackW, trackH)
            .clip(G2SquircleShape(PlayTubeTokens.PillRadius))
            .background(trackColor)
            .pointerInput(checked) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        onCheckedChange(!checked)
                    }
                )
            }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset((travelPx * fraction).roundToInt(), 0) }
                .size(thumbW, thumbH)
                .graphicsLayer { scaleX = thumbScale; scaleY = thumbScale }
                .clip(G2SquircleShape(PlayTubeTokens.PillRadius))
                .background(
                    Brush.verticalGradient(
                        if (pressed) listOf(Color.White.copy(alpha = 0.78f), Color.White.copy(alpha = 0.38f))
                        else listOf(Color.White, Color(0xFFEAEAEA))
                    )
                )
                .border(0.9.dp, Color.White.copy(alpha = 0.85f), G2SquircleShape(PlayTubeTokens.PillRadius))
        )
    }
}

@Composable
fun SuvoLiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    bufferedFraction: Float = 0f,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current
    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }

    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    val thumbScaleX by animateFloatAsState(if (dragging) 1.38f else 1f, spring(0.55f, 260f), label = "sx")
    val thumbScaleY by animateFloatAsState(if (dragging) 1.18f else 1f, spring(0.65f, 260f), label = "sy")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { pos ->
                    val frac = (pos.x / widthPx).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * (valueRange.endInclusive - valueRange.start))
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false; onValueChangeFinished?.invoke() },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, _ ->
                        val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + frac * (valueRange.endInclusive - valueRange.start))
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .border(0.6.dp, Color.White.copy(alpha = 0.18f), CircleShape)
        ) {
            if (bufferedFraction > 0f) {
                Box(modifier = Modifier.fillMaxWidth(bufferedFraction.coerceIn(0f, 1f)).fillMaxHeight().background(Color.White.copy(alpha = 0.28f)))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                if (enabled) palette.primary.copy(alpha = 0.8f) else palette.surfaceHigh,
                                if (enabled) lerp(palette.primary, Color.White, 0.25f) else palette.surfaceHigh
                            )
                        )
                    )
            )
        }

        val thumbW = 36.dp
        val thumbWPx = with(LocalDensity.current) { thumbW.toPx() }
        val offsetX = ((widthPx - thumbWPx).coerceAtLeast(0f) * fraction).roundToInt()

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX, 0) }
                .size(width = thumbW, height = 22.dp)
                .graphicsLayer { scaleX = thumbScaleX; scaleY = thumbScaleY }
                .shadow(elevation = if (dragging) 10.dp else 4.dp, shape = G2SquircleShape(12.dp))
                .clip(G2SquircleShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        if (dragging) listOf(Color.White.copy(alpha = 0.80f), Color.White.copy(alpha = 0.28f), palette.primary.copy(alpha = 0.35f))
                        else listOf(Color.White.copy(alpha = 0.96f), Color.White.copy(alpha = 0.72f))
                    )
                )
                .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.25f))), G2SquircleShape(12.dp))
        )
    }
}

@Composable
fun RootGlassSheetHost(
    host: OverlayHostState
) {
    val sheet = host.activeSheet
    val popup = host.activePopup

    if (popup != null) {
        AnchoredLiquidPopupOverlay(request = popup, onDismiss = { host.dismiss() })
    }
    if (sheet != null) {
        DraggableLiquidBottomSheet(request = sheet, onDismiss = { host.dismiss() })
    }
}

@Composable
private fun AnchoredLiquidPopupOverlay(
    request: AnchoredPopupRequest,
    onDismiss: () -> Unit
) {
    val palette = LocalDynamicPalette.current
    val backdrop = LocalScreenBackdrop.current
    val glassBlurEnabled = LocalLiquidGlassBlur.current
    val style = LocalUiThemeStyle.current
    val density = LocalDensity.current
    val popupShape = remember { RoundedCornerShape(22.dp) }

    var visible by remember(request) { mutableStateOf(false) }
    LaunchedEffect(request) { visible = true }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "popupScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 600f),
        label = "popupAlpha"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.16f * alpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val menuW = with(density) { 232.dp.toPx() }
        val estMenuH = with(density) { (request.actions.size * 50 + 16).dp.toPx() }
        val edgePad = with(density) { 12.dp.toPx() }
        val navPad = with(density) { 96.dp.toPx() }

        val rawX = request.anchorInWindow.x - menuW + with(density) { 28.dp.toPx() }
        val clampedX = rawX.coerceIn(edgePad, (screenW - menuW - edgePad).coerceAtLeast(edgePad))
        val fitsBelow = request.anchorInWindow.y + estMenuH + navPad < screenH
        val rawY = if (fitsBelow) {
            request.anchorInWindow.y + with(density) { 24.dp.toPx() }
        } else {
            request.anchorInWindow.y - estMenuH - with(density) { 8.dp.toPx() }
        }
        val clampedY = rawY.coerceIn(with(density) { 56.dp.toPx() }, (screenH - estMenuH - navPad).coerceAtLeast(56f))

        val popupMod = if (style == UiThemeStyle.LIQUID_GLASS && backdrop != null) {
            Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .width(232.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { popupShape },
                    effects = {
                        vibrancy()
                        if (glassBlurEnabled) {
                            blur(12.dp.toPx())
                        }
                        lens(
                            refractionHeight = 16.dp.toPx(),
                            refractionAmount = 32.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    },
                    onDrawSurface = {
                        drawRect(Color(0xFF0E0E13).copy(alpha = if (glassBlurEnabled) 0.40f else 0.24f))
                    }
                )
                .clip(popupShape)
        } else {
            Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .width(232.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
                .clip(popupShape)
                .background(palette.surfaceHigh.copy(alpha = 0.96f))
        }

        Column(
            modifier = popupMod
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(vertical = 6.dp)
        ) {
            request.actions.forEachIndexed { idx, action ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            action.onClick()
                        }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        tint = action.tint ?: palette.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        maxLines = 1
                    )
                }
                if (idx < request.actions.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DraggableLiquidBottomSheet(
    request: OverlaySheetRequest,
    onDismiss: () -> Unit
) {
    val palette = LocalDynamicPalette.current
    val backdrop = LocalScreenBackdrop.current
    val glassBlurEnabled = LocalLiquidGlassBlur.current
    val style = LocalUiThemeStyle.current
    val density = LocalDensity.current
    val shape = remember { RoundedCornerShape(topStart = PlayTubeTokens.SheetRadius, topEnd = PlayTubeTokens.SheetRadius) }

    var entered by remember(request) { mutableStateOf(false) }
    var dragOffsetPx by remember(request) { mutableFloatStateOf(0f) }
    var isDragging by remember(request) { mutableStateOf(false) }
    LaunchedEffect(request) { entered = true }

    val animatedOffsetY by animateFloatAsState(
        targetValue = if (!entered) with(density) { 420.dp.toPx() } else dragOffsetPx,
        animationSpec = if (isDragging) spring(stiffness = 2000f) else spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "sheetSlideY"
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = if (entered) (1f - (dragOffsetPx / 600f).coerceIn(0f, 0.85f)) * 0.42f else 0f,
        label = "sheetScrim"
    )
    val dismissThresholdPx = with(density) { 110.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        val sheetMod = if (style == UiThemeStyle.LIQUID_GLASS && backdrop != null) {
            Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, animatedOffsetY.roundToInt().coerceAtLeast(0)) }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        if (glassBlurEnabled) {
                            blur(14.dp.toPx())
                        }
                        lens(
                            refractionHeight = 20.dp.toPx(),
                            refractionAmount = 40.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    },
                    onDrawSurface = {
                        drawRect(Color(0xFF0E0E13).copy(alpha = if (glassBlurEnabled) 0.46f else 0.28f))
                    }
                )
                .clip(shape)
        } else {
            Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, animatedOffsetY.roundToInt().coerceAtLeast(0)) }
                .clip(shape)
                .background(palette.surfaceHigh.copy(alpha = 0.96f))
        }

        Column(
            modifier = sheetMod
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .pointerInput(request) {
                    detectVerticalDragGestures(
                        onDragStart = { isDragging = true },
                        onVerticalDrag = { _, dragAmount ->
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                        },
                        onDragEnd = {
                            isDragging = false
                            if (dragOffsetPx > dismissThresholdPx) {
                                onDismiss()
                            } else {
                                dragOffsetPx = 0f
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            dragOffsetPx = 0f
                        }
                    )
                }
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.46f))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(text = request.title, style = MaterialTheme.typography.titleMedium, color = palette.primary)
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalFadingEdge(topFade = 12.dp, bottomFade = 18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                request.content()
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun ShimmerSkeletonBox(modifier: Modifier = Modifier, cornerRadius: Dp = 18.dp) {
    val palette = LocalDynamicPalette.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
        label = "shift"
    )
    val brush = Brush.linearGradient(
        colors = listOf(palette.surfaceLow.copy(alpha = 0.7f), palette.surfaceHighest.copy(alpha = 0.85f), palette.surfaceLow.copy(alpha = 0.7f)),
        start = Offset(shift, 0f),
        end = Offset(shift + 320f, 180f)
    )
    Box(modifier = modifier.clip(G2SquircleShape(cornerRadius)).background(brush))
}


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FasterPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    indicatorTopOffset: Dp = 8.dp,
    triggerDistance: Dp = 60.dp,
    contentDownMaxDistance: Dp = 100.dp,
    contentDownTightness: Float = 0.7f,
    indicatorDownTightness: Float = 0.2f,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val triggerPx = with(density) { triggerDistance.toPx() }
    val maxContentPx = with(density) { contentDownMaxDistance.toPx() }

    var rawDragPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    // Exact FasterPullToRefreshLayout exponential damping curve
    val dampedContentOffsetPx = remember(rawDragPx, maxContentPx, contentDownTightness) {
        val calculated = rawDragPx * contentDownTightness
        if (calculated > maxContentPx) {
            val extra = calculated - maxContentPx
            maxContentPx + (maxContentPx * (1.0 - exp((-extra * 0.3 / maxContentPx))).toFloat())
        } else {
            calculated
        }
    }

    val animatedContentY by animateFloatAsState(
        targetValue = if (isDragging) dampedContentOffsetPx else 0f,
        animationSpec = if (isDragging) spring(stiffness = 3000f) else spring(dampingRatio = 0.58f, stiffness = 340f),
        label = "fasterPtrContentY"
    )

    val targetIndicatorVisible = isRefreshing || (isDragging && rawDragPx > 4f)
    val indicatorAlpha by animateFloatAsState(
        targetValue = when {
            isRefreshing -> 1f
            isDragging -> (rawDragPx / (triggerPx * 0.5f)).coerceIn(0f, 1f)
            else -> 0f
        },
        animationSpec = tween(durationMillis = if (isRefreshing) 180 else 220),
        label = "fasterPtrAlpha"
    )
    val indicatorScale by animateFloatAsState(
        targetValue = if (targetIndicatorVisible) 1f else 0.4f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 380f),
        label = "fasterPtrScale"
    )
    val indicatorMoveY by animateFloatAsState(
        targetValue = when {
            isRefreshing -> 0f
            isDragging -> (rawDragPx * indicatorDownTightness).coerceAtMost(triggerPx)
            else -> 0f
        },
        animationSpec = if (isDragging) spring(stiffness = 3000f) else spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "fasterPtrIndY"
    )

    val nestedConnection = remember(isRefreshing, triggerPx, contentDownTightness, maxContentPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isRefreshing || source != NestedScrollSource.UserInput) return Offset.Zero
                // If already pulled down and user drags back up, consume drag first
                if (available.y < 0f && rawDragPx > 0f) {
                    val consumed = available.y.coerceAtLeast(-rawDragPx)
                    rawDragPx = (rawDragPx + consumed).coerceAtLeast(0f)
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (isRefreshing || source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y > 0f) {
                    isDragging = true
                    rawDragPx += available.y
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (isDragging) {
                    val currentOffset = if (rawDragPx * contentDownTightness > maxContentPx) {
                        val extra = rawDragPx * contentDownTightness - maxContentPx
                        maxContentPx + (maxContentPx * (1.0 - exp((-extra * 0.3 / maxContentPx))).toFloat())
                    } else {
                        rawDragPx * contentDownTightness
                    }
                    isDragging = false
                    rawDragPx = 0f
                    if (!isRefreshing && currentOffset >= triggerPx) {
                        onRefresh()
                    }
                }
                return Velocity.Zero
            }
        }
    }

    Box(modifier = modifier.nestedScroll(nestedConnection)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = animatedContentY }
        ) {
            content()
        }

        if (indicatorAlpha > 0.01f || isRefreshing) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(8f)
                    .padding(top = indicatorTopOffset)
                    .graphicsLayer {
                        alpha = indicatorAlpha
                        scaleX = indicatorScale
                        scaleY = indicatorScale
                        translationY = indicatorMoveY
                    }
            ) {
                if (isRefreshing) {
                    ContainedLoadingIndicator()
                } else {
                    val pullProgress = (dampedContentOffsetPx / triggerPx).coerceIn(0f, 1f)
                    ContainedLoadingIndicator(progress = { pullProgress })
                }
            }
        }
    }
}


fun Modifier.verticalFadingEdge(
    topFade: Dp = 20.dp,
    bottomFade: Dp = 28.dp
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val topPx = topFade.toPx().coerceAtMost(size.height * 0.25f)
        val bottomPx = bottomFade.toPx().coerceAtMost(size.height * 0.25f)
        if (topPx > 0f && size.height > 0f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                    startY = 0f,
                    endY = topPx
                ),
                blendMode = BlendMode.DstIn
            )
        }
        if (bottomPx > 0f && size.height > 0f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startY = size.height - bottomPx,
                    endY = size.height
                ),
                blendMode = BlendMode.DstIn
            )
        }
    }

fun Modifier.horizontalFadingEdge(
    startFade: Dp = 14.dp,
    endFade: Dp = 22.dp
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val startPx = startFade.toPx().coerceAtMost(size.width * 0.2f)
        val endPx = endFade.toPx().coerceAtMost(size.width * 0.2f)
        if (startPx > 0f && size.width > 0f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                    startX = 0f,
                    endX = startPx
                ),
                blendMode = BlendMode.DstIn
            )
        }
        if (endPx > 0f && size.width > 0f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startX = size.width - endPx,
                    endX = size.width
                ),
                blendMode = BlendMode.DstIn
            )
        }
    }
