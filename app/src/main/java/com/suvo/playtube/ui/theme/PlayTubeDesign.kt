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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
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
import com.suvo.playtube.data.model.ListItemDensity
import com.suvo.playtube.data.model.UiThemeStyle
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
    val glassSurface: Color = Color(0xB82F2A21),
    val glow1: Color = Color(0xFFEAC16C),
    val glow2: Color = Color(0xFFFFD98A),
    val glow3: Color = Color(0xFFC98A3A),
    val glow4: Color = Color(0xFFB8732A)
)

data class OverlaySheetRequest(
    val title: String,
    val scrollable: Boolean = true,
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

data class OverlayDialogRequest(
    val title: String,
    val confirmLabel: String = "OK",
    val dismissLabel: String? = "Cancel",
    val confirmEnabled: () -> Boolean = { true },
    val onConfirm: () -> Unit = {},
    val onDismiss: (() -> Unit)? = null,
    val content: @Composable () -> Unit = {}
)

@Stable
class OverlayHostState {
    var activeSheet by mutableStateOf<OverlaySheetRequest?>(null)
        private set
    var activePopup by mutableStateOf<AnchoredPopupRequest?>(null)
        private set
    var activeDialog by mutableStateOf<OverlayDialogRequest?>(null)
        private set

    val isShowing: Boolean get() = activeSheet != null || activePopup != null || activeDialog != null

    fun showSheet(title: String, scrollable: Boolean = true, content: @Composable () -> Unit) {
        activePopup = null
        activeDialog = null
        activeSheet = OverlaySheetRequest(title, scrollable, content)
    }

    fun showPopup(anchorInWindow: Offset, actions: List<GlassPopupAction>) {
        activeSheet = null
        activeDialog = null
        activePopup = AnchoredPopupRequest(anchorInWindow, actions)
    }

    fun showDialog(
        title: String,
        confirmLabel: String = "OK",
        dismissLabel: String? = "Cancel",
        confirmEnabled: () -> Boolean = { true },
        onConfirm: () -> Unit = {},
        onDismiss: (() -> Unit)? = null,
        content: @Composable () -> Unit = {}
    ) {
        activeSheet = null
        activePopup = null
        activeDialog = OverlayDialogRequest(
            title = title,
            confirmLabel = confirmLabel,
            dismissLabel = dismissLabel,
            confirmEnabled = confirmEnabled,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            content = content
        )
    }

    fun showInputDialog(
        title: String,
        placeholder: String,
        initialValue: String = "",
        confirmLabel: String = "OK",
        dismissLabel: String = "Cancel",
        onConfirm: (String) -> Unit
    ) {
        val textState = mutableStateOf(initialValue)
        showDialog(
            title = title,
            confirmLabel = confirmLabel,
            dismissLabel = dismissLabel,
            confirmEnabled = { textState.value.trim().isNotEmpty() },
            onConfirm = {
                val clean = textState.value.trim()
                if (clean.isNotEmpty()) {
                    dismiss()
                    onConfirm(clean)
                }
            },
            content = {
                SuvoGlassDialogTextField(
                    value = textState.value,
                    onValueChange = { textState.value = it },
                    placeholder = placeholder,
                    onDone = {
                        val clean = textState.value.trim()
                        if (clean.isNotEmpty()) {
                            dismiss()
                            onConfirm(clean)
                        }
                    }
                )
            }
        )
    }

    fun dismiss() {
        activeSheet = null
        activePopup = null
        activeDialog = null
    }
}

data class SuvoUiCustomization(
    val cardCornerRadiusDp: Int = 20,
    val listItemDensity: ListItemDensity = ListItemDensity.COMFORTABLE,
    val showChannelAvatars: Boolean = true,
    val showViewCounts: Boolean = true,
    val showDurationBadges: Boolean = true,
    val showGlassOnListItems: Boolean = true,
    val floatingBottomNav: Boolean = true
)

val LocalUiThemeStyle = staticCompositionLocalOf { UiThemeStyle.LIQUID_GLASS }
val LocalUiCustomization = staticCompositionLocalOf { SuvoUiCustomization() }
val LocalDynamicPalette = staticCompositionLocalOf { DynamicPaletteColors() }
val LocalScreenBackdrop = staticCompositionLocalOf<SuvoBackdrop?> { null }
val LocalAmbientBackdrop = staticCompositionLocalOf<SuvoBackdrop?> { null }
val LocalLiquidGlassBlur = staticCompositionLocalOf { false }
val LocalOverlayHost = staticCompositionLocalOf<OverlayHostState> { error("No OverlayHostState provided") }
val LocalInsideGlass = compositionLocalOf { false }

enum class LiquidGlassIntensity {
    /** Full strength for large floating surfaces (top bar, bottom nav, mini player, sheets, dialogs). */
    FULL,
    /** Lighter liquid glass for scrolling list and grid items (Home, Search, Up Next, Library, comments, channels). */
    ITEM
}

/**
 * Single place to tune list/grid item liquid glass strength while keeping the real liquid glass look.
 */
object LiquidGlassTuning {
    const val ITEM_STRENGTH: Float = 0.50f
    val ITEM_BLUR_RADIUS: Dp = 6.dp
    val ITEM_LENS_HEIGHT: Dp = 8.dp
    val ITEM_LENS_AMOUNT: Dp = 14.dp
    const val ITEM_DEPTH_EFFECT: Boolean = false
    const val ITEM_CHROMATIC_ABERRATION: Boolean = false
}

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
    amoledBlack: Boolean = false,
    customAccentHex: String = "",
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseTarget = if (dynamicEnabled) dynamicPalette else DynamicPaletteColors()
    val parsedAccent = remember(customAccentHex) {
        if (customAccentHex.isBlank()) null
        else runCatching { Color(android.graphics.Color.parseColor(customAccentHex)) }.getOrNull()
    }
    val target = baseTarget.let { p ->
        val withAccent = if (parsedAccent != null) {
            p.copy(
                primary = parsedAccent,
                primaryContainer = lerp(parsedAccent, Color.Black, 0.65f),
                glow1 = parsedAccent,
                glow2 = lerp(parsedAccent, Color.White, 0.25f)
            )
        } else p
        when {
            amoledBlack || style == UiThemeStyle.AMOLED_MINIMAL -> withAccent.copy(
                background = Color.Black,
                surfaceLow = Color(0xFF060608),
                surfaceHigh = Color(0xFF101014),
                surfaceHighest = Color(0xFF18181E),
                ambientTop = Color.Black
            )
            style == UiThemeStyle.NEON_CYBER -> withAccent.copy(
                background = Color(0xFF06060E),
                surfaceLow = Color(0xFF0D0D1A),
                surfaceHigh = Color(0xFF15152A),
                surfaceHighest = Color(0xFF1F1F3A),
                ambientTop = Color(0xFF140D2E)
            )
            style == UiThemeStyle.CLASSIC_TUBE -> withAccent.copy(
                background = Color(0xFF0F0F0F),
                surfaceLow = Color(0xFF181818),
                surfaceHigh = Color(0xFF222222),
                surfaceHighest = Color(0xFF2C2C2C),
                ambientTop = Color(0xFF141414)
            )
            else -> withAccent
        }
    }

    val primary by animateColorAsState(target.primary, tween(450), label = "primary")
    val primaryContainer by animateColorAsState(target.primaryContainer, tween(450), label = "pCont")
    val background by animateColorAsState(target.background, tween(450), label = "bg")
    val surfaceLow by animateColorAsState(target.surfaceLow, tween(450), label = "sLow")
    val surfaceHigh by animateColorAsState(target.surfaceHigh, tween(450), label = "sHigh")
    val surfaceHighest by animateColorAsState(target.surfaceHighest, tween(450), label = "sHighest")
    val ambientTop by animateColorAsState(target.ambientTop, tween(450), label = "ambTop")
    val glassSurface by animateColorAsState(target.glassSurface, tween(450), label = "glass")

    val glow1 by animateColorAsState(target.glow1, tween(1000), label = "glow1")
    val glow2 by animateColorAsState(target.glow2, tween(1000), label = "glow2")
    val glow3 by animateColorAsState(target.glow3, tween(1000), label = "glow3")
    val glow4 by animateColorAsState(target.glow4, tween(1000), label = "glow4")

    val smooth = DynamicPaletteColors(
        primary = primary,
        primaryContainer = primaryContainer,
        background = background,
        surfaceLow = surfaceLow,
        surfaceHigh = surfaceHigh,
        surfaceHighest = surfaceHighest,
        ambientTop = ambientTop,
        glassSurface = glassSurface,
        glow1 = glow1,
        glow2 = glow2,
        glow3 = glow3,
        glow4 = glow4
    )

    val colorScheme = if (style == UiThemeStyle.MATERIAL_COMPOSE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dyn = dynamicDarkColorScheme(context)
        dyn.copy(
            primary = if (dynamicEnabled) primary else dyn.primary,
            primaryContainer = if (dynamicEnabled) primaryContainer else dyn.primaryContainer,
            onPrimaryContainer = if (dynamicEnabled) Color(0xFFFFF0D4) else dyn.onPrimaryContainer,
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
    intensity: LiquidGlassIntensity = LiquidGlassIntensity.FULL,
    blurRadius: Dp = 4.dp,
    lensHeight: Dp = 16.dp,
    lensAmount: Dp = 32.dp,
    liquidStyle: LiquidStyle? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val style = LocalUiThemeStyle.current
    val palette = LocalDynamicPalette.current
    val insideGlass = LocalInsideGlass.current
    val backdrop = if (insideGlass) {
        null
    } else when {
        useLiveBackdrop -> LocalScreenBackdrop.current ?: LocalAmbientBackdrop.current
        useAmbientBackdrop -> LocalAmbientBackdrop.current ?: LocalScreenBackdrop.current
        else -> null
    }
    val glassBlurEnabled = LocalLiquidGlassBlur.current
    val view = LocalView.current
    val needsHighlight = liquidStyle != null && style == UiThemeStyle.LIQUID_GLASS
    val scope = rememberCoroutineScope()
    val hl = remember(scope, needsHighlight) { if (needsHighlight) InteractiveHighlight(scope) else null }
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

    val pressMod = if (liquidStyle != null && hl != null) {
        Modifier
            .graphicsLayer { liquidTransform(liquidStyle, hl.pressProgress, hl.offset, size) }
            .then(hl.gestureModifier)
    } else Modifier

    // No glass on top of glass: anything inside an outer glass surface draws a clean plain surface
    // with the same shape, size, press feedback, and cheap drag-stretch, skipping all glass shaders.
    if (insideGlass && style == UiThemeStyle.LIQUID_GLASS) {
        val plainTint = when {
            elevated -> Color.White.copy(alpha = 0.13f)
            onClick != null -> Color.White.copy(alpha = 0.06f)
            else -> Color.White.copy(alpha = 0.05f)
        }
        Box(
            modifier = modifier
                .then(pressMod)
                .clip(shape)
                .background(plainTint)
                .then(if (liquidStyle != null && hl != null) hl.glowModifier(liquidStyle.glow) else Modifier)
                .then(clickMod),
            content = content
        )
    } else if (style == UiThemeStyle.LIQUID_GLASS && backdrop != null && (intensity != LiquidGlassIntensity.ITEM || LocalUiCustomization.current.showGlassOnListItems)) {
        val isItem = intensity == LiquidGlassIntensity.ITEM
        val strength = LiquidGlassTuning.ITEM_STRENGTH.coerceIn(0.15f, 1f)
        val effBlur = if (isItem) LiquidGlassTuning.ITEM_BLUR_RADIUS * strength else blurRadius.coerceAtLeast(10.dp)
        val effLensH = if (isItem) LiquidGlassTuning.ITEM_LENS_HEIGHT * strength else lensHeight
        val effLensA = if (isItem) LiquidGlassTuning.ITEM_LENS_AMOUNT * strength else lensAmount
        val effDepth = if (isItem) LiquidGlassTuning.ITEM_DEPTH_EFFECT else true
        val effChromatic = if (isItem) LiquidGlassTuning.ITEM_CHROMATIC_ABERRATION else true
        val tintAlpha = if (isItem) {
            if (glassBlurEnabled) {
                if (elevated) 0.24f else 0.18f
            } else {
                if (elevated) 0.14f else 0.10f
            }
        } else {
            if (glassBlurEnabled) {
                if (elevated) 0.28f else 0.20f
            } else {
                if (elevated) 0.14f else 0.10f
            }
        }

        val suvoBlur = if (glassBlurEnabled) {
            effBlur
        } else if (isItem) {
            2.dp
        } else {
            SuvoGlassTokens.BACKDROP_BLUR_DP.dp
        }
        val suvoTint = Color(0xFF121212).copy(alpha = if (isItem) tintAlpha + 0.14f else tintAlpha + 0.22f)
        Box(
            modifier = modifier
                .then(pressMod)
                .suvoLiquidGlass(
                    backdrop = backdrop,
                    cornerRadius = cornerRadius,
                    blurRadius = suvoBlur,
                    lensHeight = effLensH,
                    lensAmount = effLensA,
                    depthEffect = effDepth,
                    chromaticAberration = effChromatic,
                    tintColor = suvoTint,
                    edgeAlpha = if (isItem) 0.10f else SuvoGlassTokens.EDGE_ALPHA,
                    rimAlpha = if (isItem) 0.28f else SuvoGlassTokens.RIM_ALPHA,
                    saturation = if (isItem) 1.25f else SuvoGlassTokens.SATURATION
                )
                .then(if (liquidStyle != null && hl != null) Modifier.clip(backdropShape).then(hl.glowModifier(liquidStyle.glow)) else Modifier)
                .then(clickMod)
        ) {
            CompositionLocalProvider(LocalInsideGlass provides true) {
                content()
            }
        }
    } else if (style == UiThemeStyle.LIQUID_GLASS) {
        val topColor = if (elevated) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.08f)
        val bottomColor = if (elevated) palette.surfaceHigh.copy(alpha = 0.78f) else palette.surfaceLow.copy(alpha = 0.74f)
        val rimBrush = remember(palette.primary) {
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f), palette.primary.copy(alpha = 0.28f))
            )
        }
        Box(
            modifier = modifier
                .then(pressMod)
                .clip(shape)
                .drawWithCache {
                    val bgBrush = Brush.verticalGradient(listOf(topColor, bottomColor))
                    onDrawBehind { drawRect(bgBrush) }
                }
                .border(0.9.dp, rimBrush, shape)
                .then(if (liquidStyle != null && hl != null) hl.glowModifier(liquidStyle.glow) else Modifier)
                .then(clickMod)
        ) {
            CompositionLocalProvider(LocalInsideGlass provides true) {
                content()
            }
        }
    } else if (style == UiThemeStyle.AMOLED_MINIMAL) {
        val fill = if (elevated) Color(0xFF0C0C10) else Color(0xFF050507)
        val borderColor = if (elevated) palette.primary.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.10f)
        Box(
            modifier = modifier
                .then(pressMod)
                .clip(shape)
                .background(fill)
                .border(0.9.dp, borderColor, shape)
                .then(clickMod),
            content = content
        )
    } else if (style == UiThemeStyle.NEON_CYBER) {
        val fill = if (elevated) Color(0xFF141428) else Color(0xFF0C0C1A)
        val neonBrush = Brush.linearGradient(
            listOf(palette.primary.copy(alpha = if (elevated) 0.85f else 0.45f), Color(0xFF06B6D4).copy(alpha = 0.45f))
        )
        Box(
            modifier = modifier
                .then(pressMod)
                .clip(shape)
                .background(fill)
                .border(1.2.dp, neonBrush, shape)
                .then(clickMod),
            content = content
        )
    } else if (style == UiThemeStyle.CLASSIC_TUBE) {
        val fill = if (elevated) Color(0xFF242424) else Color(0xFF181818)
        Box(
            modifier = modifier
                .clip(shape)
                .background(fill)
                .then(clickMod),
            content = content
        )
    } else {
        val fill = if (elevated) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        Box(modifier = modifier.clip(shape).background(fill).then(clickMod), content = content)
    }
}

@Composable
fun LiquidIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = PlayTubeTokens.CornerButtonSize,
    active: Boolean = false,
    useLiveBackdrop: Boolean = false,
    transparentVideoControl: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val hl = remember(scope) { InteractiveHighlight(scope) }
    val shape = CircleShape
    val lStyle = remember(size) {
        val scale = if (size < 40.dp) 6.dp else 14.dp
        val drag = if (size < 40.dp) 3.dp else 4.5.dp
        LiquidStyle(pressScale = scale, maxDragScale = drag, damping = 0.05f, glow = true)
    }

    if (transparentVideoControl) {
        Box(
            modifier = modifier
                .size(size)
                .graphicsLayer { liquidTransform(lStyle, hl.pressProgress, hl.offset, size = this.size) }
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
            modifier = modifier.size(size),
            cornerRadius = PlayTubeTokens.PillRadius,
            elevated = active || size >= 40.dp,
            useLiveBackdrop = useLiveBackdrop,
            useAmbientBackdrop = !useLiveBackdrop,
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
fun SuvoGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useLiveBackdrop: Boolean = false,
    transparentVideoControl: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidIconButton(
        onClick = onClick,
        modifier = modifier,
        useLiveBackdrop = useLiveBackdrop,
        transparentVideoControl = transparentVideoControl,
        content = content
    )
}

@Composable
fun LiquidPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    active: Boolean = false,
    useLiveBackdrop: Boolean = false,
    cornerRadius: Dp = PlayTubeTokens.PillRadius,
    contentPadding: PaddingValues = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
    onAnchoredClick: ((Offset) -> Unit)? = null
) {
    val palette = LocalDynamicPalette.current
    var anchor by remember { mutableStateOf(Offset.Zero) }
    val contentTint = if (active) palette.primary else MaterialTheme.colorScheme.onSurface
    val finalMod = if (onAnchoredClick != null) {
        modifier.onGloballyPositioned { anchor = it.positionInWindow() }
    } else modifier

    SuvoGlassSurface(
        modifier = finalMod,
        cornerRadius = cornerRadius,
        elevated = active,
        useLiveBackdrop = useLiveBackdrop,
        useAmbientBackdrop = !useLiveBackdrop,
        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp, damping = 0.05f, glow = true),
        onClick = {
            if (onAnchoredClick != null) onAnchoredClick(anchor) else onClick()
        }
    ) {
        Row(
            modifier = Modifier.align(Alignment.Center).padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentTint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentTint,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LiquidChip(
    label: String,
    selected: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    useLiveBackdrop: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 15.dp, vertical = 9.dp)
) {
    val palette = LocalDynamicPalette.current
    SuvoGlassSurface(
        modifier = modifier,
        cornerRadius = PlayTubeTokens.PillRadius,
        elevated = selected,
        useLiveBackdrop = useLiveBackdrop,
        useAmbientBackdrop = !useLiveBackdrop,
        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp, damping = 0.05f, glow = true),
        onClick = onClick
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) palette.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.Center).padding(contentPadding),
            maxLines = 1
        )
    }
}

@Composable
fun LiquidListItemContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = PlayTubeTokens.RowRadius,
    elevated: Boolean = false,
    liquidStyle: LiquidStyle? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    SuvoGlassSurface(
        modifier = modifier,
        cornerRadius = cornerRadius,
        elevated = elevated,
        useLiveBackdrop = false,
        useAmbientBackdrop = true,
        intensity = LiquidGlassIntensity.ITEM,
        liquidStyle = liquidStyle,
        onClick = onClick,
        content = content
    )
}

@Composable
fun LiquidToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    SuvoLiquidToggle(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier)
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
    modifier: Modifier = Modifier,
    thick: Boolean = false
) {
    // iOS-style slider: no thumb, a rounded track that swells under the finger (Apple Music /
    // Control Center look). thick = Control-Center sized pill for settings-type sliders.
    val palette = LocalDynamicPalette.current
    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }

    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    val trackHeight by androidx.compose.animation.core.animateDpAsState(
        targetValue = when {
            thick -> if (dragging) 38.dp else 32.dp
            else -> if (dragging) 14.dp else 8.dp
        },
        animationSpec = spring(0.6f, 420f),
        label = "iosTrackH"
    )
    val grow by animateFloatAsState(if (dragging) 1.025f else 1f, spring(0.6f, 380f), label = "iosGrow")
    val fillColor = if (enabled) lerp(palette.primary, Color.White, 0.72f) else Color.White.copy(alpha = 0.28f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (thick) 44.dp else 40.dp)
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
                .height(trackHeight)
                .graphicsLayer { scaleX = grow; scaleY = grow }
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (thick) 0.14f else 0.20f))
                .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape)
        ) {
            if (bufferedFraction > 0f) {
                Box(modifier = Modifier.fillMaxWidth(bufferedFraction.coerceIn(0f, 1f)).fillMaxHeight().background(Color.White.copy(alpha = 0.22f)))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(fillColor)
            )
        }
    }
}

@Composable
fun RootGlassSheetHost(
    host: OverlayHostState
) {
    val sheet = host.activeSheet
    val popup = host.activePopup
    val dialog = host.activeDialog

    if (popup != null) {
        AnchoredLiquidPopupOverlay(request = popup, onDismiss = { host.dismiss() })
    }
    if (sheet != null) {
        DraggableLiquidBottomSheet(request = sheet, onDismiss = { host.dismiss() })
    }
    if (dialog != null) {
        LiquidGlassDialogOverlay(
            request = dialog,
            onDismiss = {
                dialog.onDismiss?.invoke()
                host.dismiss()
            }
        )
    }
}

@Composable
fun SuvoGlassDialogTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onDone: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(PlayTubeTokens.PillRadius))
            .background(Color.Black.copy(alpha = 0.24f))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.22f),
                shape = RoundedCornerShape(PlayTubeTokens.PillRadius)
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
            cursorBrush = SolidColor(palette.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
        )
    }
}

@Composable
fun SuvoGlassDialogButton(
    text: String,
    primary: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val hl = remember(scope) { InteractiveHighlight(scope) }
    val lStyle = remember { LiquidStyle(pressScale = 6.dp, maxDragScale = 5.dp, damping = 0.05f, glow = true) }
    val shape = remember { RoundedCornerShape(PlayTubeTokens.PillRadius) }

    val containerBg = when {
        primary && enabled -> palette.primary
        primary && !enabled -> palette.primary.copy(alpha = 0.40f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    val textColor = when {
        primary -> Color(0xFF13110D)
        else -> Color.White
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                if (enabled) {
                    liquidTransform(lStyle, hl.pressProgress, hl.offset, size)
                }
            }
            .then(if (enabled) hl.gestureModifier else Modifier)
            .clip(shape)
            .background(containerBg)
            .border(
                width = 0.9.dp,
                color = if (primary) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.20f),
                shape = shape
            )
            .then(if (enabled) hl.glowModifier(true) else Modifier)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun SuvoGlassDialog(
    title: String,
    confirmLabel: String = "OK",
    dismissLabel: String? = "Cancel",
    confirmEnabled: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit = {}
) {
    val request = remember(title, confirmLabel, dismissLabel, confirmEnabled, onConfirm, onDismiss, content) {
        OverlayDialogRequest(
            title = title,
            confirmLabel = confirmLabel,
            dismissLabel = dismissLabel,
            confirmEnabled = { confirmEnabled },
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            content = content
        )
    }
    LiquidGlassDialogOverlay(request = request, onDismiss = onDismiss)
}

@Composable
private fun LiquidGlassDialogOverlay(
    request: OverlayDialogRequest,
    onDismiss: () -> Unit
) {
    val palette = LocalDynamicPalette.current
    val backdrop = LocalScreenBackdrop.current
    val style = LocalUiThemeStyle.current
    val dialogShape = remember { RoundedCornerShape(28.dp) }

    var visible by remember(request) { mutableStateOf(false) }
    LaunchedEffect(request) { visible = true }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "dialogScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 560f),
        label = "dialogAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.50f * alpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        val cardMod = if (style == UiThemeStyle.LIQUID_GLASS && backdrop != null) {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
                .suvoLiquidGlass(
                    backdrop = backdrop,
                    cornerRadius = 28.dp,
                    blurRadius = 18.dp,
                    lensHeight = 24.dp,
                    lensAmount = 28.dp,
                    depthEffect = true,
                    chromaticAberration = true,
                    tintColor = Color(0xFF121212).copy(alpha = 0.56f),
                    edgeAlpha = SuvoGlassTokens.EDGE_ALPHA,
                    rimAlpha = SuvoGlassTokens.RIM_ALPHA,
                    saturation = SuvoGlassTokens.SATURATION
                )
                .clip(dialogShape)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.08f),
                            palette.primary.copy(alpha = 0.24f)
                        )
                    ),
                    shape = dialogShape
                )
        } else {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
                .clip(dialogShape)
                .background(palette.surfaceHigh.copy(alpha = 0.96f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), dialogShape)
        }

        Column(
            modifier = cardMod
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = request.title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )

            CompositionLocalProvider(LocalInsideGlass provides true) {
                request.content()
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (request.dismissLabel != null) {
                    SuvoGlassDialogButton(
                        text = request.dismissLabel,
                        primary = false,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                }
                SuvoGlassDialogButton(
                    text = request.confirmLabel,
                    primary = true,
                    enabled = request.confirmEnabled(),
                    onClick = request.onConfirm,
                    modifier = Modifier.weight(1f)
                )
            }
        }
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
                .suvoLiquidGlass(
                    backdrop = backdrop,
                    cornerRadius = 22.dp,
                    blurRadius = if (glassBlurEnabled) 12.dp else SuvoGlassTokens.BACKDROP_BLUR_DP.dp,
                    lensHeight = 20.dp,
                    lensAmount = 26.dp,
                    depthEffect = true,
                    chromaticAberration = true,
                    tintColor = Color(0xFF121212).copy(alpha = if (glassBlurEnabled) 0.48f else 0.36f),
                    edgeAlpha = SuvoGlassTokens.EDGE_ALPHA,
                    rimAlpha = SuvoGlassTokens.RIM_ALPHA,
                    saturation = SuvoGlassTokens.SATURATION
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
                .suvoLiquidGlass(
                    backdrop = backdrop,
                    cornerRadius = PlayTubeTokens.SheetRadius,
                    blurRadius = if (glassBlurEnabled) 14.dp else SuvoGlassTokens.BACKDROP_BLUR_DP.dp,
                    lensHeight = 24.dp,
                    lensAmount = 28.dp,
                    depthEffect = true,
                    chromaticAberration = true,
                    tintColor = Color(0xFF121212).copy(alpha = if (glassBlurEnabled) 0.52f else 0.38f),
                    edgeAlpha = SuvoGlassTokens.EDGE_ALPHA,
                    rimAlpha = SuvoGlassTokens.RIM_ALPHA,
                    saturation = SuvoGlassTokens.SATURATION,
                    topCornersOnly = true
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
            if (request.scrollable) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalFadingEdge(topFade = 12.dp, bottomFade = 18.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    CompositionLocalProvider(LocalInsideGlass provides true) {
                request.content()
            }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                ) {
                    CompositionLocalProvider(LocalInsideGlass provides true) {
                request.content()
            }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun ShimmerSkeletonBox(modifier: Modifier = Modifier, cornerRadius: Dp = 18.dp) {
    val palette = LocalDynamicPalette.current
    val shape = remember(cornerRadius) { G2SquircleShape(cornerRadius) }
    val colors = remember(palette.surfaceLow, palette.surfaceHighest) {
        listOf(
            palette.surfaceLow.copy(alpha = 0.7f),
            palette.surfaceHighest.copy(alpha = 0.85f),
            palette.surfaceLow.copy(alpha = 0.7f)
        )
    }
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shiftState = transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
        label = "shift"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                val shift = shiftState.value
                drawRect(
                    brush = Brush.linearGradient(
                        colors = colors,
                        start = Offset(shift, 0f),
                        end = Offset(shift + 320f, 180f)
                    )
                )
            }
    )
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
