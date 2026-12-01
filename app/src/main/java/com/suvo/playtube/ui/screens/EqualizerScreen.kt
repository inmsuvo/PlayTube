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
import com.suvo.playtube.ui.theme.BeatGlowDriver
import com.suvo.playtube.ui.theme.BeatGlowLayer
import com.suvo.playtube.ui.theme.BeatGlowState
import com.suvo.playtube.ui.theme.BlurredArtworkBackdrop
import com.suvo.playtube.ui.theme.EqRotaryKnob
import com.suvo.playtube.ui.theme.LocalAmbientBackdrop
import com.suvo.playtube.ui.theme.LocalBeatGlow
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalLiquidGlassBlur
import com.suvo.playtube.ui.theme.LocalScreenBackdrop
import com.suvo.playtube.ui.theme.PlayTubeTheme
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.SuvoGlassIconButton
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.SuvoLiquidToggle
import com.suvo.playtube.ui.theme.rememberThumbnailDynamicPalette
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat


@Composable
fun EqualizerRoot(onBack: () -> Unit) {
    val app = PlayTubeApp.instance
    val controller = app.playerController.equalizerController
    val settings by app.preferences.settingsFlow.collectAsState(initial = AppSettings())
    val playback by app.playerController.uiState.collectAsState()
    val eq by controller.state.collectAsState()
    val context = LocalContext.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()

    val thumbnail = playback.currentVideo?.thumbnailUrl
    val palette = rememberThumbnailDynamicPalette(thumbnail, settings.dynamicThumbnailUi)

    val beatGlow = remember { BeatGlowState() }
    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    val beatActive = settings.beatSyncEnabled && micGranted && playback.isPlaying &&
        lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    LaunchedEffect(beatActive, playback.currentVideo?.videoId) {
        app.playerController.beatAnalyzer.update(
            beatActive,
            app.playerController.exoPlayer.audioSessionId
        )
    }
    DisposableEffect(Unit) {
        onDispose { app.playerController.beatAnalyzer.update(false, 0) }
    }
    BeatGlowDriver(
        state = beatGlow,
        levels = app.playerController.beatAnalyzer.levels,
        active = beatActive
    )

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
            LocalLiquidGlassBlur provides settings.liquidGlassBlur,
            LocalBeatGlow provides beatGlow
        ) {
            Box(modifier = Modifier.fillMaxSize().layerBackdrop(screenBackdrop)) {
                Box(modifier = Modifier.fillMaxSize().layerBackdrop(ambientBackdrop)) {
                    BlurredArtworkBackdrop(thumbnailUrl = thumbnail, enabled = settings.dynamicThumbnailUi)
                    BeatGlowLayer()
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

        // 12-band equalizer (Flow-style curve editor)
        SuvoGlassSurface(
            cornerRadius = 28.dp,
            useAmbientBackdrop = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            EqCurveEditor(
                bands = eq.bandsDb,
                onBandChange = { i, db -> touch(); controller.setBand(i, db) },
                enabled = eq.enabled,
                modifier = Modifier.fillMaxWidth().height(300.dp).padding(horizontal = 6.dp, vertical = 8.dp)
            )
        }

        // Effects
        SuvoGlassSurface(
            cornerRadius = 28.dp,
            useAmbientBackdrop = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp).alpha(if (eq.enabled) 1f else 0.55f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Rotary knobs replace the old buggy sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    EqRotaryKnob(
                        label = "Bass Boost",
                        valueText = "${(eq.bass * 100).toInt()}%",
                        value = eq.bass,
                        valueRange = 0f..1f,
                        onValueChange = { touch(); controller.setBass(it) },
                        enabled = true,
                        modifier = Modifier.weight(1f)
                    )
                    EqRotaryKnob(
                        label = "Loudness",
                        valueText = "+${"%.1f".format(eq.loudness * 9f)} dB",
                        value = eq.loudness,
                        valueRange = 0f..1f,
                        onValueChange = { touch(); controller.setLoudness(it) },
                        enabled = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    EqRotaryKnob(
                        label = "Gain",
                        valueText = formatDb(eq.preampDb) + " dB",
                        value = eq.preampDb,
                        valueRange = -12f..12f,
                        onValueChange = { touch(); controller.setPreamp(snap(it)) },
                        enabled = true,
                        modifier = Modifier.weight(1f)
                    )
                    EqRotaryKnob(
                        label = "Virtualizer",
                        valueText = "${(eq.widen * 100).toInt()}%",
                        value = eq.widen,
                        valueRange = 0f..1f,
                        onValueChange = { touch(); controller.setWiden(it) },
                        enabled = true,
                        modifier = Modifier.weight(1f)
                    )
                }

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

private fun snap(v: Float): Float = (Math.round(v * 2f) / 2f).let { if (kotlin.math.abs(it) < 0.4f) 0f else it }

private fun formatDb(db: Float): String =
    if (db == db.toInt().toFloat()) "%+.0f".format(db).replace("+0", "0").replace("-0", "0")
    else "%+.1f".format(db)
