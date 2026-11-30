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
        val loader = ImageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(160, 90)
            .allowHardware(false)
            .build()
        val result = loader.execute(request) as? SuccessResult ?: return@runCatching null
        val bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
        val p = Palette.from(bitmap).generate()

        val rawSeed = p.vibrantSwatch?.rgb
            ?: p.lightVibrantSwatch?.rgb
            ?: p.dominantSwatch?.rgb
            ?: 0xFFEAC16C.toInt()
        val rawDark = p.darkVibrantSwatch?.rgb
            ?: p.darkMutedSwatch?.rgb
            ?: rawSeed

        val seed = Color(rawSeed)
        val dark = Color(rawDark)

        DynamicPaletteColors(
            primary = lerp(seed, Color.White, 0.22f),
            primaryContainer = lerp(dark, Color(0xFF17130B), 0.45f),
            background = lerp(dark, Color(0xFF12100C), 0.88f),
            surfaceLow = lerp(dark, Color(0xFF1C1813), 0.84f),
            surfaceHigh = lerp(dark, Color(0xFF2B261E), 0.78f),
            surfaceHighest = lerp(dark, Color(0xFF383228), 0.74f),
            ambientTop = lerp(dark, Color(0xFF17130B), 0.52f),
            glassSurface = lerp(dark, Color(0xFF28231B), 0.76f).copy(alpha = 0.76f)
        )
    }.getOrNull()
}
