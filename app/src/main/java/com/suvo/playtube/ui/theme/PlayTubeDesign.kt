package com.suvo.playtube.ui.theme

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
    val BottomBarHeight: Dp = 64.dp
    val MiniPlayerHeight: Dp = 62.dp
    val HorizontalPadding: Dp = 16.dp
    val GlassRadius: Dp = 20.dp
    val MaterialRadius: Dp = 14.dp
    val PillRadius: Dp = 999.dp
}

data class DynamicPaletteColors(
    val accent: Color = Color(0xFFFF3355),
    val ambientTop: Color = Color(0xFF1A1D29),
    val ambientMid: Color = Color(0xFF0E1017),
    val glassSurface: Color = Color(0xD912151E)
)

val LocalUiThemeStyle = staticCompositionLocalOf { UiThemeStyle.LIQUID_GLASS }
val LocalDynamicPalette = staticCompositionLocalOf { DynamicPaletteColors() }

private val PlayTubeTypography = Typography(
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    titleSmall = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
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
    val target = if (dynamicEnabled) dynamicPalette else DynamicPaletteColors()

    val accent by animateColorAsState(target.accent, tween(500), label = "accent")
    val ambientTop by animateColorAsState(target.ambientTop, tween(500), label = "ambientTop")
    val ambientMid by animateColorAsState(target.ambientMid, tween(500), label = "ambientMid")
    val glassSurface by animateColorAsState(target.glassSurface, tween(500), label = "glassSurface")

    val smoothPalette = DynamicPaletteColors(accent, ambientTop, ambientMid, glassSurface)

    val colorScheme = if (style == UiThemeStyle.MATERIAL_COMPOSE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context).copy(
            primary = if (dynamicEnabled) accent else dynamicDarkColorScheme(context).primary,
            background = Color(0xFF0A0B0F),
            surface = Color(0xFF13151C)
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            background = Color(0xFF07080C),
            surface = Color(0xFF11141C),
            surfaceVariant = Color(0xFF1B1F2B),
            onBackground = Color(0xFFF5F7FC),
            onSurface = Color(0xFFF5F7FC),
            onSurfaceVariant = Color(0xFF9EA6B8),
            outline = Color(0x28FFFFFF)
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
        val bgBrush = Brush.verticalGradient(
            colors = if (elevated) {
                listOf(
                    lerp(palette.glassSurface, Color(0xFF23283A), 0.30f),
                    lerp(palette.glassSurface, Color(0xFF0E1018), 0.25f)
                )
            } else {
                listOf(
                    palette.glassSurface,
                    lerp(palette.glassSurface, Color(0xFF0B0D13), 0.35f)
                )
            }
        )
        val rimBrush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.32f),
                Color.White.copy(alpha = 0.08f),
                palette.accent.copy(alpha = 0.24f)
            )
        )
        Box(
            modifier = modifier
                .clip(shape)
                .background(bgBrush)
                .border(width = 0.9.dp, brush = rimBrush, shape = shape),
            content = content
        )
    } else {
        val fill = if (elevated) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surface
        }
        Box(
            modifier = modifier
                .clip(shape)
                .background(fill),
            content = content
        )
    }
}
