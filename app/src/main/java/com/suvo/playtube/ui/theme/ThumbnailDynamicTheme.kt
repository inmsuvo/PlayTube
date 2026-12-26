package com.suvo.playtube.ui.theme

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun rememberThumbnailDynamicPalette(
    thumbnailUrl: String?,
    enabled: Boolean
): DynamicPaletteColors {
    val context = LocalContext.current
    var palette by remember { mutableStateOf(DynamicPaletteColors()) }

    LaunchedEffect(thumbnailUrl, enabled) {
        if (!enabled || thumbnailUrl.isNullOrBlank()) {
            palette = DynamicPaletteColors()
            return@LaunchedEffect
        }
        extractPaletteFromThumbnail(context, thumbnailUrl)?.let { palette = it }
    }
    return palette
}

private suspend fun extractPaletteFromThumbnail(
    context: Context,
    url: String
): DynamicPaletteColors? = withContext(Dispatchers.IO) {
    runCatching {
        val loader = coil.Coil.imageLoader(context)
        val request = ImageRequest.Builder(context).data(url).size(160, 90).allowHardware(false).build()
        val result = loader.execute(request) as? SuccessResult ?: return@runCatching null
        val bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
        val p = Palette.from(bitmap).generate()

        val rawSeed = p.vibrantSwatch?.rgb ?: p.lightVibrantSwatch?.rgb ?: p.dominantSwatch?.rgb ?: 0xFFEAC16C.toInt()
        val rawDark = p.darkVibrantSwatch?.rgb ?: p.darkMutedSwatch?.rgb ?: rawSeed

        val seed = Color(rawSeed)
        val dark = Color(rawDark)

        DynamicPaletteColors(
            primary = lerp(seed, Color.White, 0.24f),
            primaryContainer = lerp(dark, Color(0xFF17130B), 0.45f),
            background = lerp(dark, Color(0xFF100E0A), 0.88f),
            surfaceLow = lerp(dark, Color(0xFF1C1813), 0.82f),
            surfaceHigh = lerp(dark, Color(0xFF2B261E), 0.76f),
            surfaceHighest = lerp(dark, Color(0xFF383228), 0.72f),
            ambientTop = lerp(dark, Color(0xFF17130B), 0.48f),
            glassSurface = lerp(dark, Color(0xFF28231B), 0.72f).copy(alpha = 0.72f),
            glow1 = vividGlow(seed),
            glow2 = vividGlow(p.lightVibrantSwatch?.rgb?.let { Color(it) } ?: hueShift(seed, 40f)),
            glow3 = vividGlow(p.mutedSwatch?.rgb?.let { Color(it) } ?: hueShift(seed, -40f)),
            glow4 = vividGlow(p.dominantSwatch?.rgb?.let { Color(it) } ?: hueShift(seed, 20f))
        )
    }.getOrNull()
}

/** Makes a thumbnail color bright and saturated enough to read as light, keeping its hue. */
private fun vividGlow(color: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    hsv[1] = hsv[1].coerceAtLeast(0.45f)
    hsv[2] = hsv[2].coerceIn(0.78f, 1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun hueShift(color: Color, degrees: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    hsv[0] = (hsv[0] + degrees + 360f) % 360f
    return Color(android.graphics.Color.HSVToColor(hsv))
}
