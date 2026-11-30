package com.suvo.playtube.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WebAsset
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.StreamOption
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.player.EqualizerController
import com.suvo.playtube.player.EqualizerUiState
import com.suvo.playtube.player.PlaybackUiState
import com.suvo.playtube.player.SleepTimerManager
import com.suvo.playtube.player.SleepTimerState
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeAdaptiveSurface
import com.suvo.playtube.ui.theme.PlayTubeTokens

private enum class PlayerSheet { NONE, QUALITY, SPEED, EQUALIZER, SLEEP }

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    exoPlayer: ExoPlayer,
    playback: PlaybackUiState,
    eqState: EqualizerUiState,
    eqController: EqualizerController,
    sleepState: SleepTimerState,
    sleepManager: SleepTimerManager,
    onCollapse: () -> Unit,
    onRetry: () -> Unit,
    onToggleAudioOnly: (Boolean) -> Unit,
    onSelectQuality: (StreamOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onEnterPip: () -> Unit,
    onLaunchFloating: () -> Unit,
    onDownload: () -> Unit,
    onPlayRelated: (VideoItem) -> Unit
) {
    val palette = LocalDynamicPalette.current
    val video = playback.currentVideo ?: return
    var activeSheet by remember { mutableStateOf(PlayerSheet.NONE) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.ambientTop, palette.ambientMid, Color(0xFF07080C))
                )
            )
            .statusBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
        ) {
            if (playback.isAudioOnlyMode) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x99000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Background Audio Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                        }
                    },
                    update = { it.player = exoPlayer },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (playback.isBuffering && playback.errorMessage == null) {
                CircularProgressIndicator(
                    color = palette.accent,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            playback.errorMessage?.let { err ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xCC07080C))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PlayTubeAdaptiveSurface(
                        cornerRadius = PlayTubeTokens.PillRadius,
                        elevated = true,
                        modifier = Modifier.clickable { onRetry() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry Stream", color = palette.accent, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            IconButton(
                onClick = onCollapse,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x88000000))
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize", tint = Color.White)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "meta") {
                Column {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = listOf(video.channelName, video.viewCountText, playback.selectedQuality?.label ?: "")
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "actions") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        ActionPill(
                            icon = Icons.Rounded.Headphones,
                            label = if (playback.isAudioOnlyMode) "Video" else "BG Audio",
                            active = playback.isAudioOnlyMode,
                            onClick = { onToggleAudioOnly(!playback.isAudioOnlyMode) }
                        )
                    }
                    item {
                        ActionPill(Icons.Rounded.WebAsset, "Floating", onClick = onLaunchFloating)
                    }
                    item {
                        ActionPill(Icons.Rounded.PictureInPictureAlt, "PiP", onClick = onEnterPip)
                    }
                    item {
                        ActionPill(
                            icon = Icons.Rounded.HighQuality,
                            label = playback.selectedQuality?.label ?: "Quality",
                            onClick = { activeSheet = PlayerSheet.QUALITY }
                        )
                    }
                    item {
                        ActionPill(Icons.Rounded.Speed, "${playback.playbackSpeed}x", onClick = { activeSheet = PlayerSheet.SPEED })
                    }
                    item {
                        ActionPill(Icons.Rounded.Equalizer, "EQ", active = eqState.enabled, onClick = { activeSheet = PlayerSheet.EQUALIZER })
                    }
                    item {
                        val sleepLabel = if (sleepState.active) {
                            if (sleepState.stopAtEndOfVideo) "End" else "${sleepState.remainingSeconds / 60}m"
                        } else "Sleep"
                        ActionPill(Icons.Rounded.Bedtime, sleepLabel, active = sleepState.active, onClick = { activeSheet = PlayerSheet.SLEEP })
                    }
                    item {
                        ActionPill(Icons.Rounded.Download, "Download", onClick = onDownload)
                    }
                }
            }

            if (playback.relatedVideos.isNotEmpty()) {
                item(key = "upnext_title") {
                    Text("Up Next", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                }
                items(playback.relatedVideos, key = { it.videoId }) { rel ->
                    PlayTubeAdaptiveSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayRelated(rel) }
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = rel.thumbnailUrl,
                                contentDescription = rel.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(124.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rel.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = rel.channelName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (activeSheet != PlayerSheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = PlayerSheet.NONE },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            when (activeSheet) {
                PlayerSheet.QUALITY -> {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Video Quality", style = MaterialTheme.typography.titleMedium)
                        playback.resolvedStream?.videoOptions.orEmpty().forEach { opt ->
                            val selected = opt.label == playback.selectedQuality?.label
                            PlayTubeAdaptiveSurface(
                                elevated = selected,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onSelectQuality(opt)
                                    activeSheet = PlayerSheet.NONE
                                }
                            ) {
                                Text(
                                    text = opt.label,
                                    color = if (selected) palette.accent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
                PlayerSheet.SPEED -> {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Playback Speed", style = MaterialTheme.typography.titleMedium)
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f).forEach { spd ->
                            val selected = playback.playbackSpeed == spd
                            PlayTubeAdaptiveSurface(
                                elevated = selected,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onSelectSpeed(spd)
                                    activeSheet = PlayerSheet.NONE
                                }
                            ) {
                                Text(
                                    text = "${spd}x",
                                    color = if (selected) palette.accent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
                PlayerSheet.EQUALIZER -> EqualizerSheetContent(eqState, eqController)
                PlayerSheet.SLEEP -> SleepTimerSheetContent(sleepState, sleepManager) { activeSheet = PlayerSheet.NONE }
                PlayerSheet.NONE -> Unit
            }
        }
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalDynamicPalette.current
    PlayTubeAdaptiveSurface(
        cornerRadius = PlayTubeTokens.PillRadius,
        elevated = active,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) palette.accent else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) palette.accent else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun EqualizerSheetContent(eqState: EqualizerUiState, controller: EqualizerController) {
    val palette = LocalDynamicPalette.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Equalizer & AudioFX", style = MaterialTheme.typography.titleMedium)
            Switch(checked = eqState.enabled, onCheckedChange = { controller.setEnabled(it) })
        }

        if (eqState.presets.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(eqState.presets.indices.toList()) { idx ->
                    val selected = idx == eqState.selectedPreset
                    PlayTubeAdaptiveSurface(
                        cornerRadius = PlayTubeTokens.PillRadius,
                        elevated = selected,
                        modifier = Modifier.clickable { controller.selectPreset(idx) }
                    ) {
                        Text(
                            text = eqState.presets[idx],
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) palette.accent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        eqState.bands.forEach { band ->
            Column {
                Text("${band.centerFreqHz} Hz (${band.levelMb / 100} dB)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = band.levelMb.toFloat(),
                    onValueChange = { controller.setBandLevel(band.index, it.toInt()) },
                    valueRange = eqState.minLevelMb.toFloat()..eqState.maxLevelMb.toFloat(),
                    enabled = eqState.enabled,
                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                )
            }
        }

        Column {
            Text("Bass Boost (${eqState.bassBoostStrength / 10}%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
                value = eqState.bassBoostStrength.toFloat(),
                onValueChange = { controller.setBassBoost(it.toInt()) },
                valueRange = 0f..1000f,
                enabled = eqState.enabled,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
            )
        }

        Column {
            Text("Loudness Enhancer (+${eqState.loudnessGainMb / 100} dB)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
                value = eqState.loudnessGainMb.toFloat(),
                onValueChange = { controller.setLoudnessGain(it.toInt()) },
                valueRange = 0f..1500f,
                enabled = eqState.enabled,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun SleepTimerSheetContent(sleepState: SleepTimerState, manager: SleepTimerManager, onDismiss: () -> Unit) {
    val palette = LocalDynamicPalette.current
    Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Sleep Timer", style = MaterialTheme.typography.titleMedium)
        listOf(15, 30, 45, 60).forEach { mins ->
            PlayTubeAdaptiveSurface(
                modifier = Modifier.fillMaxWidth().clickable {
                    manager.startMinutes(mins)
                    onDismiss()
                }
            ) {
                Text("$mins minutes", modifier = Modifier.padding(14.dp))
            }
        }
        PlayTubeAdaptiveSurface(
            modifier = Modifier.fillMaxWidth().clickable {
                manager.enableEndOfVideo()
                onDismiss()
            }
        ) {
            Text("End of current video", modifier = Modifier.padding(14.dp))
        }
        if (sleepState.active) {
            PlayTubeAdaptiveSurface(
                elevated = true,
                modifier = Modifier.fillMaxWidth().clickable {
                    manager.cancel()
                    onDismiss()
                }
            ) {
                Text("Cancel active timer", color = palette.accent, modifier = Modifier.padding(14.dp))
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun MiniPlayerBar(
    playback: PlaybackUiState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val video = playback.currentVideo ?: return
    val palette = LocalDynamicPalette.current
    val progress = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    PlayTubeAdaptiveSurface(
        elevated = true,
        modifier = modifier
            .fillMaxWidth()
            .height(PlayTubeTokens.MiniPlayerHeight)
            .clickable(onClick = onExpand)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(width = 64.dp, height = 38.dp).clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(video.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(video.channelName, style = MaterialTheme.typography.bodySmall, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = palette.accent
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(2.5.dp)
                    .background(palette.accent)
            )
        }
    }
}
