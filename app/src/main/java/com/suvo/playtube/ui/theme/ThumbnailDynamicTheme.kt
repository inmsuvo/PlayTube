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

        val rawAccent = p.vibrantSwatch?.rgb
            ?: p.lightVibrantSwatch?.rgb
            ?: p.dominantSwatch?.rgb
            ?: 0xFFFF3355.toInt()
        val rawDark = p.darkVibrantSwatch?.rgb
            ?: p.darkMutedSwatch?.rgb
            ?: rawAccent

        DynamicPaletteColors(
            accent = lerp(Color(rawAccent), Color.White, 0.14f),
            ambientTop = lerp(Color(rawDark), Color(0xFF0A0C12), 0.58f),
            ambientMid = lerp(Color(rawDark), Color(0xFF08090E), 0.86f),
            glassSurface = lerp(Color(rawDark), Color(0xFF10131C), 0.80f).copy(alpha = 0.86f)
        )
    }.getOrNull()
}
