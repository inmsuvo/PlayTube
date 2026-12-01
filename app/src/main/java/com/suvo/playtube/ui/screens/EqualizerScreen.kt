package com.suvo.playtube.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.suvo.playtube.PlayTubeApp
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.player.EqAudioProcessor
import com.suvo.playtube.player.EqPresets
import com.suvo.playtube.player.EqualizerController
import com.suvo.playtube.player.EqualizerUiState
import com.suvo.playtube.ui.theme.BlurredArtworkBackdrop
import com.suvo.playtube.ui.theme.IosVerticalSlider
import com.suvo.playtube.ui.theme.LocalAmbientBackdrop
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalLiquidGlassBlur
import com.suvo.playtube.ui.theme.LocalScreenBackdrop
import com.suvo.playtube.ui.theme.PlayTubeTheme
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.SuvoGlassIconButton
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.SuvoLiquidSlider
import com.suvo.playtube.ui.theme.SuvoLiquidToggle
import com.suvo.playtube.ui.theme.rememberThumbnailDynamicPalette

private val BAND_LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "6k", "8k", "12k", "16k")

@Composable
fun EqualizerRoot(onBack: () -> Unit) {
    val app = PlayTubeApp.instance
    val controller = app.playerController.equalizerController
    val settings by app.preferences.settingsFlow.collectAsState(initial = AppSettings())
    val playback by app.playerController.uiState.collectAsState()
    val eq by controller.state.collectAsState()

    val thumbnail = playback.currentVideo?.thumbnailUrl
    val palette = rememberThumbnailDynamicPalette(thumbnail, settings.dynamicThumbnailUi)

    PlayTubeTheme(
        style = settings.uiThemeStyle,
        dynamicPalette = palette,
        dynamicEnabled = settings.dynamicThumbnailUi
    ) {
        val screenBackdrop = rememberLayerBackdrop {
            drawRect(Color(0xFF0A0A0D))
            drawContent()
        }
        val ambientBackdrop = rememberLayerBackdrop {
            drawRect(Color(0xFF0A0A0D))
            drawContent()
        }
        CompositionLocalProvider(
            LocalScreenBackdrop provides screenBackdrop,
            LocalAmbientBackdrop provides ambientBackdrop,
            LocalLiquidGlassBlur provides settings.liquidGlassBlur
        ) {
            Box(modifier = Modifier.fillMaxSize().layerBackdrop(screenBackdrop)) {
                Box(modifier = Modifier.fillMaxSize().layerBackdrop(ambientBackdrop)) {
                    BlurredArtworkBackdrop(thumbnailUrl = thumbnail, enabled = settings.dynamicThumbnailUi)
                }
                EqualizerContent(
                    eq = eq,
                    controller = controller,
                    nowPlaying = playback.currentVideo?.title,
                    onBack = onBack
                )
            }
        }
    }
}

@Composable
private fun EqualizerContent(
    eq: EqualizerUiState,
    controller: EqualizerController,
    nowPlaying: String?,
    onBack: () -> Unit
) {
    val palette = LocalDynamicPalette.current
    // Touching any control switches the equalizer on, so a slider never "does nothing".
    fun touch() { if (!eq.enabled) controller.setEnabled(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PlayTubeTokens.HorizontalPadding)
            .navigationBarsPadding()
            .padding(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            SuvoGlassIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Equalizer",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    nowPlaying ?: "12-band • Bass • Gain • Limiter",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            SuvoLiquidToggle(checked = eq.enabled, onCheckedChange = { controller.setEnabled(it) })
        }

        // Presets
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EqPresets.all.keys.toList()) { name ->
                val selected = eq.preset == name
                SuvoGlassSurface(
                    cornerRadius = PlayTubeTokens.PillRadius,
                    elevated = selected,
                    useAmbientBackdrop = true,
                    onClick = { touch(); controller.selectPreset(name) }
                ) {
                    Text(
                        name,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) palette.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
            if (eq.preset == "Custom") {
                item {
                    SuvoGlassSurface(
                        cornerRadius = PlayTubeTokens.PillRadius,
                        elevated = true,
                        useAmbientBackdrop = true
                    ) {
                        Text(
                            "Custom",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // 12-band equalizer
        SuvoGlassSurface(
            cornerRadius = 28.dp,
            useAmbientBackdrop = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp).alpha(if (eq.enabled) 1f else 0.55f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResponseCurve(eq.bandsDb, modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 6.dp))

                Row(modifier = Modifier.fillMaxWidth().height(14.dp)) {
                    eq.bandsDb.forEach { db ->
                        Text(
                            formatDb(db),
                            fontSize = 8.sp,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                            color = if (db == 0f) MaterialTheme.colorScheme.onSurfaceVariant else palette.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                    eq.bandsDb.forEachIndexed { i, db ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            IosVerticalSlider(
                                value = db,
                                onValueChange = { touch(); controller.setBand(i, it) },
                                valueRange = -EqualizerController.MAX_BAND_DB..EqualizerController.MAX_BAND_DB,
                                enabled = eq.enabled,
                                pillWidth = 22.dp
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    BAND_LABELS.forEach { label ->
                        Text(
                            label,
                            fontSize = 9.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Effects
        SuvoGlassSurface(
            cornerRadius = 28.dp,
            useAmbientBackdrop = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp).alpha(if (eq.enabled) 1f else 0.55f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EffectSlider("Bass Boost", "${(eq.bass * 100).toInt()}%", eq.bass, 0f..1f) { touch(); controller.setBass(it) }
                EffectSlider("Loudness", "+${"%.1f".format(eq.loudness * 9f)} dB", eq.loudness, 0f..1f) { touch(); controller.setLoudness(it) }
                EffectSlider("Gain", formatDb(eq.preampDb) + " dB", eq.preampDb, -12f..12f) { touch(); controller.setPreamp(snap(it)) }
                EffectSlider("Virtualizer", "${(eq.widen * 100).toInt()}%", eq.widen, 0f..1f) { touch(); controller.setWiden(it) }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Limiter", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "Prevents clipping when boosting",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SuvoLiquidToggle(checked = eq.limiter, onCheckedChange = { touch(); controller.setLimiter(it) })
                }
            }
        }

        SuvoGlassSurface(
            cornerRadius = PlayTubeTokens.PillRadius,
            elevated = true,
            useAmbientBackdrop = true,
            onClick = { controller.resetAll() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Reset all",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primary,
                modifier = Modifier.align(Alignment.Center).padding(vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun EffectSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val palette = LocalDynamicPalette.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = palette.primary)
        }
        SuvoLiquidSlider(value = value, onValueChange = onChange, valueRange = range, thick = true)
    }
}

@Composable
private fun ResponseCurve(bands: List<Float>, modifier: Modifier = Modifier) {
    val palette = LocalDynamicPalette.current
    val line = lerp(palette.primary, Color.White, 0.55f)
    Canvas(modifier = modifier) {
        val n = bands.size
        if (n < 2) return@Canvas
        val w = size.width
        val h = size.height
        val mid = h / 2f
        val amp = h * 0.42f
        val pts = bands.mapIndexed { i, db ->
            Offset(w * (i + 0.5f) / n, mid - (db / EqualizerController.MAX_BAND_DB) * amp)
        }
        // zero line
        drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, mid), Offset(w, mid), strokeWidth = 1.dp.toPx())

        val path = Path().apply {
            moveTo(0f, pts.first().y)
            lineTo(pts.first().x, pts.first().y)
            for (i in 0 until n - 1) {
                val mx = (pts[i].x + pts[i + 1].x) / 2f
                val my = (pts[i].y + pts[i + 1].y) / 2f
                quadraticTo(pts[i].x, pts[i].y, mx, my)
            }
            lineTo(pts.last().x, pts.last().y)
            lineTo(w, pts.last().y)
        }
        val fill = Path().apply {
            addPath(path)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            fill,
            Brush.verticalGradient(listOf(line.copy(alpha = 0.28f), Color.Transparent))
        )
        drawPath(path, line, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun snap(v: Float): Float = (Math.round(v * 2f) / 2f).let { if (kotlin.math.abs(it) < 0.4f) 0f else it }

private fun formatDb(db: Float): String =
    if (db == db.toInt().toFloat()) "%+.0f".format(db).replace("+0", "0").replace("-0", "0")
    else "%+.1f".format(db)
