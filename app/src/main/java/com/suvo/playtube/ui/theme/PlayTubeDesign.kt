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
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.vector.ImageVector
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
    val content: @Composable ColumnScope.() -> Unit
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

    fun showSheet(title: String, content: @Composable ColumnScope.() -> Unit) {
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

val LocalOverlayHost = staticCompositionLocalOf { OverlayHostState() }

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

        // Anchor directly beside the target 3-dot button, flipping up if near bottom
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
                        blur(6.dp.toPx())
                        lens(
                            refractionHeight = 16.dp.toPx(),
                            refractionAmount = 32.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    },
                    onDrawSurface = {
                        drawRect(Color(0xFF0E0E13).copy(alpha = 0.36f))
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
                        blur(8.dp.toPx())
                        lens(
                            refractionHeight = 20.dp.toPx(),
                            refractionAmount = 40.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    },
                    onDrawSurface = {
                        drawRect(Color(0xFF0E0E13).copy(alpha = 0.44f))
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
