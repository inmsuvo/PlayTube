package com.suvo.playtube.ui.theme

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suvo.playtube.data.model.UiThemeStyle

object PlayTubeTokens {
    val TopBarHeight: Dp = 56.dp
    val BottomBarHeight: Dp = 68.dp
    val MiniPlayerHeight: Dp = 64.dp
    val ScreenHorizontalPadding: Dp = 16.dp
    val CardSpacing: Dp = 14.dp
    val IconButtonSize: Dp = 40.dp
    val GlassRadius: Dp = 22.dp
    val MaterialRadius: Dp = 16.dp
    val PillRadius: Dp = 999.dp
}

data class DynamicPaletteColors(
    val accent: Color = Color(0xFFFF2E54),
    val ambientTop: Color = Color(0xFF1D1F2A),
    val ambientMid: Color = Color(0xFF101218),
    val glassTint: Color = Color(0xBF151822)
)

val LocalUiThemeStyle = staticCompositionLocalOf { UiThemeStyle.LIQUID_GLASS }
val LocalDynamicPalette = staticCompositionLocalOf { DynamicPaletteColors() }

private val PlayTubeTypography = Typography(
    headlineSmall = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 19.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun PlayTubeTheme(
    style: UiThemeStyle,
    dynamicPalette: DynamicPaletteColors,
    dynamicEnabled: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val effectivePalette = if (dynamicEnabled) dynamicPalette else DynamicPaletteColors()

    val animatedAccent by animateColorAsState(
        targetValue = effectivePalette.accent,
        animationSpec = tween(550),
        label = "accent"
    )
    val animatedTop by animateColorAsState(
        targetValue = effectivePalette.ambientTop,
        animationSpec = tween(550),
        label = "ambientTop"
    )
    val animatedMid by animateColorAsState(
        targetValue = effectivePalette.ambientMid,
        animationSpec = tween(550),
        label = "ambientMid"
    )
    val animatedGlass by animateColorAsState(
        targetValue = effectivePalette.glassTint,
        animationSpec = tween(550),
        label = "glassTint"
    )

    val smoothPalette = DynamicPaletteColors(
        accent = animatedAccent,
        ambientTop = animatedTop,
        ambientMid = animatedMid,
        glassTint = animatedGlass
    )

    val colorScheme = if (style == UiThemeStyle.MATERIAL_COMPOSE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context).copy(
            primary = if (dynamicEnabled) animatedAccent else dynamicDarkColorScheme(context).primary,
            background = Color(0xFF0B0C10),
            surface = Color(0xFF12141B)
        )
    } else {
        darkColorScheme(
            primary = animatedAccent,
            onPrimary = Color.White,
            secondary = lerp(animatedAccent, Color.White, 0.35f),
            background = Color(0xFF090A0E),
            surface = Color(0xFF13151D),
            surfaceVariant = Color(0xFF1D202B),
            onBackground = Color(0xFFF3F5FA),
            onSurface = Color(0xFFF3F5FA),
            onSurfaceVariant = Color(0xFFA7AEBE),
            outline = Color(0x33FFFFFF)
        )
    }

    CompositionLocalProvider(
        LocalUiThemeStyle provides style,
        LocalDynamicPalette provides smoothPalette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PlayTubeTypography,
            content = content
        )
    }
}

fun Modifier.liquidBackdropBlur(radiusPx: Float = 36f): Modifier {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        graphicsLayer {
            renderEffect = RenderEffect.createBlurEffect(
                radiusPx,
                radiusPx,
                Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        }
    } else {
        this
    }
}

@Composable
fun PlayTubeAdaptiveSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp? = null,
    elevated: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val style = LocalUiThemeStyle.current
    val palette = LocalDynamicPalette.current
    val radius = cornerRadius ?: if (style == UiThemeStyle.LIQUID_GLASS) {
        PlayTubeTokens.GlassRadius
    } else {
        PlayTubeTokens.MaterialRadius
    }
    val shape = RoundedCornerShape(radius)

    if (style == UiThemeStyle.LIQUID_GLASS) {
        val fill = if (elevated) {
            lerp(palette.glassTint, Color(0xFF1C2030), 0.25f)
        } else {
            palette.glassTint
        }
        val rimBrush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.08f),
                palette.accent.copy(alpha = 0.22f)
            )
        )
        Box(
            modifier = modifier
                .clip(shape)
                .background(fill)
                .border(width = 1.dp, brush = rimBrush, shape = shape),
            content = content
        )
    } else {
        val surfaceColor = if (elevated) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surface
        }
        Box(
            modifier = modifier
                .clip(shape)
                .background(surfaceColor),
            content = content
        )
    }
}
