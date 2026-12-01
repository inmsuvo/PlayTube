package com.suvo.playtube.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.suvo.playtube.PlayTubeApp
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.player.EqPresets
import com.suvo.playtube.player.EqualizerController
import com.suvo.playtube.player.EqualizerUiState
import com.suvo.playtube.ui.theme.BeatGlowLayer
import com.suvo.playtube.ui.theme.BlurredArtworkBackdrop
import com.suvo.playtube.ui.theme.LiquidChip
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidPillButton
import com.suvo.playtube.ui.theme.LiquidToggle
import com.suvo.playtube.ui.theme.LocalAmbientBackdrop
import com.suvo.playtube.ui.theme.LocalBeatGlow
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalLiquidGlassBlur
import com.suvo.playtube.ui.theme.LocalScreenBackdrop
import com.suvo.playtube.ui.theme.PlayTubeTheme
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.rememberAudioBeatGlowState
import com.suvo.playtube.ui.theme.rememberThumbnailDynamicPalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun EqualizerRoot(onBack: () -> Unit) {
    val app = PlayTubeApp.instance
    val controller = app.playerController.equalizerController
    val settings by app.preferences.settingsFlow.collectAsState(initial = AppSettings())
    val playback by app.playerController.uiState.collectAsState()
    val eq by controller.state.collectAsState()

    val beatGlow = rememberAudioBeatGlowState(
        owner = "equalizer",
        beatSyncEnabled = settings.beatSyncEnabled,
        isPlaying = playback.isPlaying,
        currentVideoId = playback.currentVideo?.videoId,
        audioSessionId = app.playerController.exoPlayer.audioSessionId,
        beatAnalyzer = app.playerController.beatAnalyzer
    )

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
        Row(verticalAlignment = Alignment.CenterVertically) {
            LiquidIconButton(onClick = onBack) {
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
            LiquidToggle(checked = eq.enabled, onCheckedChange = { controller.setEnabled(it) })
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EqPresets.all.keys.toList()) { name ->
                LiquidChip(
                    label = name,
                    selected = eq.preset == name,
                    onClick = { touch(); controller.selectPreset(name) },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                )
            }
            if (eq.preset == "Custom") {
                item {
                    LiquidChip(
                        label = "Custom",
                        selected = true,
                        onClick = null,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }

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

        SuvoGlassSurface(
            cornerRadius = 28.dp,
            useAmbientBackdrop = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp).alpha(if (eq.enabled) 1f else 0.55f),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    RotaryEffectKnob(
                        title = "Bass Boost",
                        valueText = "${(eq.bass * 100).toInt()}%",
                        value = eq.bass,
                        range = 0f..1f,
                        defaultValue = 0f,
                        onChange = { touch(); controller.setBass(it) },
                        modifier = Modifier.weight(1f)
                    )
                    RotaryEffectKnob(
                        title = "Loudness",
                        valueText = "+${"%.1f".format(eq.loudness * 9f)} dB",
                        value = eq.loudness,
                        range = 0f..1f,
                        defaultValue = 0f,
                        onChange = { touch(); controller.setLoudness(it) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    RotaryEffectKnob(
                        title = "Gain",
                        valueText = formatDb(eq.preampDb) + " dB",
                        value = eq.preampDb,
                        range = -12f..12f,
                        defaultValue = 0f,
                        bipolar = true,
                        onChange = { touch(); controller.setPreamp(snap(it)) },
                        modifier = Modifier.weight(1f)
                    )
                    RotaryEffectKnob(
                        title = "Virtualizer",
                        valueText = "${(eq.widen * 100).toInt()}%",
                        value = eq.widen,
                        range = 0f..1f,
                        defaultValue = 0f,
                        onChange = { touch(); controller.setWiden(it) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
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
                    LiquidToggle(checked = eq.limiter, onCheckedChange = { touch(); controller.setLimiter(it) })
                }
            }
        }

        LiquidPillButton(
            label = "Reset all",
            active = true,
            onClick = { controller.resetAll() },
            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 20.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun RotaryEffectKnob(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    defaultValue: Float,
    bipolar: Boolean = false,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current
    val view = LocalView.current
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onChange)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val span = (range.endInclusive - range.start).coerceAtLeast(0.0001f)
    val normalized = ((value - range.start) / span).coerceIn(0f, 1f)

    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .pointerInput(range, defaultValue) {
                    detectTapGestures(
                        onDoubleTap = {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            currentOnChange(defaultValue)
                        }
                    )
                }
                .pointerInput(range) {
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                            dragFraction = ((currentValue - range.start) / span).coerceIn(0f, 1f)
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val delta = (-dragAmount.y + dragAmount.x * 0.65f) / 260f
                            val nextFrac = (dragFraction + delta).coerceIn(0f, 1f)
                            if (nextFrac != dragFraction) {
                                if ((nextFrac == 0f || nextFrac == 1f) && dragFraction != nextFrac) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                dragFraction = nextFrac
                                currentOnChange(range.start + nextFrac * span)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startAngle = 135f
                val totalSweep = 270f
                val strokeWidth = 6.dp.toPx()
                val arcInset = 9.dp.toPx()
                val arcTopLeft = Offset(arcInset, arcInset)
                val arcSize = Size(size.width - arcInset * 2f, size.height - arcInset * 2f)
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = (size.minDimension / 2f) - 2.dp.toPx()

                val tickCount = 15
                for (i in 0..tickCount) {
                    val frac = i / tickCount.toFloat()
                    val deg = startAngle + frac * totalSweep
                    val rad = Math.toRadians(deg.toDouble())
                    val isMajor = i == 0 || i == tickCount || (bipolar && i == tickCount / 2)
                    val tickInner = outerRadius - if (isMajor) 5.dp.toPx() else 3.dp.toPx()
                    val p1 = Offset(
                        center.x + (tickInner * cos(rad)).toFloat(),
                        center.y + (tickInner * sin(rad)).toFloat()
                    )
                    val p2 = Offset(
                        center.x + (outerRadius * cos(rad)).toFloat(),
                        center.y + (outerRadius * sin(rad)).toFloat()
                    )
                    val isLit = if (bipolar) {
                        val mid = 0.5f
                        (normalized >= mid && frac in mid..normalized) ||
                            (normalized < mid && frac in normalized..mid)
                    } else {
                        frac <= normalized + 0.001f
                    }
                    drawLine(
                        color = if (isLit) palette.primary.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.22f),
                        start = p1,
                        end = p2,
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                if (bipolar) {
                    val midAngle = startAngle + totalSweep / 2f
                    val sweep = (normalized - 0.5f) * totalSweep
                    if (kotlin.math.abs(sweep) > 0.5f) {
                        drawArc(
                            color = palette.primary,
                            startAngle = midAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                } else if (normalized > 0.002f) {
                    drawArc(
                        color = palette.primary,
                        startAngle = startAngle,
                        sweepAngle = normalized * totalSweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                val knobRadius = (size.minDimension / 2f) - 18.dp.toPx()
                if (isDragging) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.primary.copy(alpha = 0.26f), Color.Transparent),
                            center = center,
                            radius = knobRadius + 10.dp.toPx()
                        ),
                        radius = knobRadius + 10.dp.toPx(),
                        center = center
                    )
                }
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDragging) 0.24f else 0.18f),
                            palette.surfaceHigh.copy(alpha = 0.94f),
                            palette.surfaceLow.copy(alpha = 0.98f)
                        ),
                        startY = center.y - knobRadius,
                        endY = center.y + knobRadius
                    ),
                    radius = knobRadius,
                    center = center
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDragging) 0.55f else 0.32f),
                            Color.White.copy(alpha = 0.06f),
                            palette.primary.copy(alpha = if (isDragging) 0.55f else 0.22f)
                        ),
                        start = Offset(center.x - knobRadius, center.y - knobRadius),
                        end = Offset(center.x + knobRadius, center.y + knobRadius)
                    ),
                    radius = knobRadius,
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx())
                )

                val pointerAngleDeg = startAngle + normalized * totalSweep
                val pointerRad = Math.toRadians(pointerAngleDeg.toDouble())
                val notchStart = knobRadius * 0.34f
                val notchEnd = knobRadius * 0.78f
                val startPt = Offset(
                    center.x + (notchStart * cos(pointerRad)).toFloat(),
                    center.y + (notchStart * sin(pointerRad)).toFloat()
                )
                val endPt = Offset(
                    center.x + (notchEnd * cos(pointerRad)).toFloat(),
                    center.y + (notchEnd * sin(pointerRad)).toFloat()
                )
                drawLine(
                    color = if (isDragging || normalized > 0.005f || (bipolar && kotlin.math.abs(normalized - 0.5f) > 0.01f)) {
                        palette.primary
                    } else {
                        Color.White.copy(alpha = 0.85f)
                    },
                    start = startPt,
                    end = endPt,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelLarge,
            color = palette.primary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

private fun snap(v: Float): Float = (Math.round(v * 2f) / 2f).let { if (kotlin.math.abs(it) < 0.4f) 0f else it }

private fun formatDb(db: Float): String =
    if (db == db.toInt().toFloat()) "%+.0f".format(db).replace("+0", "0").replace("-0", "0")
    else "%+.1f".format(db)
