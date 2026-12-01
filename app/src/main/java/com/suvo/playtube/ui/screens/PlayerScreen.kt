package com.suvo.playtube.ui.screens

import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import com.suvo.playtube.ui.theme.LocalOverlayHost
import com.suvo.playtube.ui.theme.verticalFadingEdge
import com.suvo.playtube.ui.theme.horizontalFadingEdge
import com.suvo.playtube.ui.theme.LocalScreenBackdrop
import com.suvo.playtube.ui.theme.LocalAmbientBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import androidx.compose.runtime.CompositionLocalProvider
import com.suvo.playtube.ui.theme.GlassPopupAction
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Offset
import com.suvo.playtube.ui.theme.topScrollFadingEdge
import androidx.compose.material.icons.rounded.WebAsset
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.suvo.playtube.ui.theme.BlurredArtworkBackdrop
import com.suvo.playtube.R
import androidx.compose.foundation.shape.RoundedCornerShape
import android.view.LayoutInflater
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.LocalPlaylist
import com.suvo.playtube.data.model.StreamOption
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.player.EqualizerController
import com.suvo.playtube.player.EqualizerUiState
import com.suvo.playtube.player.PlaybackUiState
import com.suvo.playtube.player.SleepTimerManager
import com.suvo.playtube.player.SleepTimerState
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalBeatSyncFrame
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.ShimmerSkeletonBox
import com.suvo.playtube.ui.theme.SuvoGlassIconButton
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.SuvoLiquidSlider
import com.suvo.playtube.ui.theme.SuvoLiquidToggle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt


@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    exoPlayer: ExoPlayer,
    playback: PlaybackUiState,
    eqState: EqualizerUiState,
    eqController: EqualizerController,
    sleepState: SleepTimerState,
    sleepManager: SleepTimerManager,
    isFavorite: Boolean,
    localPlaylists: List<LocalPlaylist>,
    isFullscreen: Boolean,
    dynamicThumbnailUi: Boolean = true,
    upNextLayoutMode: FeedLayoutMode = FeedLayoutMode.LIST,
    onToggleUpNextLayout: () -> Unit = {},
    onToggleFullscreen: () -> Unit,
    onCollapse: () -> Unit,
    onRetry: () -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onAddToPlaylist: (String, VideoItem) -> Unit,
    onCreateQuickPlaylist: (String, VideoItem) -> Unit,
    onOpenSystemEq: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onPlayPrevious: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleAudioOnly: (Boolean) -> Unit,
    onSelectQuality: (StreamOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onEnterPip: () -> Unit,
    onShare: (VideoItem) -> Unit,
    onDownload: () -> Unit,
    onPlayRelated: (VideoItem) -> Unit
) {
    val overlayHost = LocalOverlayHost.current
    val upNextListState = rememberLazyListState()
    val upNextScrolled by remember { derivedStateOf { upNextListState.firstVisibleItemIndex > 0 || upNextListState.firstVisibleItemScrollOffset > 8 } }
    val palette = LocalDynamicPalette.current
    val video = playback.currentVideo ?: return
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val upNextGridMode = upNextLayoutMode == FeedLayoutMode.GRID
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }

    // Keep screen awake while watching video (allow sleep in Background Audio mode)
    val hostView = LocalView.current
    DisposableEffect(hostView, playback.isAudioOnlyMode) {
        hostView.keepScreenOn = !playback.isAudioOnlyMode
        onDispose {
            hostView.keepScreenOn = false
        }
    }

    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(0.75f, 380f),
        label = "playerDragY"
    )
    val dragScale = if (isFullscreen) 1f else (1f - (animatedOffsetY.coerceAtLeast(0f) / 1800f)).coerceIn(0.88f, 1f)
    val dragUpProgress = ((-animatedOffsetY).coerceAtLeast(0f) / 180f).coerceIn(0f, 1f)
    val videoUpScale = 1f + dragUpProgress * 0.10f
    val fsDownProgress = if (isFullscreen) (animatedOffsetY.coerceAtLeast(0f) / 240f).coerceIn(0f, 1f) else 0f
    val fsDownScale = 1f - fsDownProgress * 0.14f
    val fsDownCorner = (fsDownProgress * 24f).dp

    LaunchedEffect(controlsVisible, playback.isPlaying, isScrubbing) {
        if (controlsVisible && playback.isPlaying && !isScrubbing) {
            delay(3500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(650L)
            seekFeedback = null
        }
    }

    val dragProgress = (animatedOffsetY.coerceAtLeast(0f) / 300f).coerceIn(0f, 1f)
    val dragCorner = (dragProgress * 28f).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = if (isFullscreen) 0f else animatedOffsetY.coerceAtLeast(0f)
                scaleX = dragScale
                scaleY = dragScale
            }
            .clip(RoundedCornerShape(topStart = dragCorner, topEnd = dragCorner))
            .background(palette.background)
    ) {
        val playerAmbientBackdrop = rememberLayerBackdrop {
            drawRect(palette.background)
            drawContent()
        }
        Box(modifier = Modifier.fillMaxSize().layerBackdrop(playerAmbientBackdrop)) {
            BlurredArtworkBackdrop(
                thumbnailUrl = video.thumbnailUrl,
                enabled = dynamicThumbnailUi
            )
        }
        CompositionLocalProvider(LocalAmbientBackdrop provides playerAmbientBackdrop) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier)
        ) {
            // Pro Gesture Video Container (Drag Down = Minimize, Drag Up = Fullscreen, Double-Tap = ±10s)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isFullscreen) Modifier.fillMaxSize() else Modifier.aspectRatio(16f / 9f))
                    .graphicsLayer {
                        if (!isFullscreen && dragUpProgress > 0f) {
                            scaleX = videoUpScale
                            scaleY = videoUpScale
                            translationY = animatedOffsetY * 0.18f
                        } else if (isFullscreen && fsDownProgress > 0f) {
                            scaleX = fsDownScale
                            scaleY = fsDownScale
                            translationY = animatedOffsetY * 0.45f
                        }
                    }
                    .then(if (isFullscreen && fsDownProgress > 0f) Modifier.clip(RoundedCornerShape(fsDownCorner)) else Modifier)
                    .background(Color.Black)
                    .pointerInput(controlsLocked) {
                        detectTapGestures(
                            onTap = { controlsVisible = !controlsVisible },
                            onDoubleTap = { offset ->
                                if (controlsLocked) return@detectTapGestures
                                if (offset.x < size.width / 2f) {
                                    onSeekBy(-10_000L)
                                    seekFeedback = "-10s"
                                } else {
                                    onSeekBy(10_000L)
                                    seekFeedback = "+10s"
                                }
                            }
                        )
                    }
                    .pointerInput(isFullscreen, controlsLocked) {
                        var totalDrag = 0f
                        detectVerticalDragGestures(
                            onDragStart = { totalDrag = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                if (controlsLocked) return@detectVerticalDragGestures
                                totalDrag += dragAmount
                                if (!isFullscreen) {
                                    dragOffsetY = totalDrag.coerceIn(-220f, 420f)
                                } else if (totalDrag > 0f) {
                                    dragOffsetY = totalDrag.coerceIn(0f, 340f)
                                }
                            },
                            onDragEnd = {
                                if (!controlsLocked) {
                                    if (!isFullscreen && totalDrag > 160f) {
                                        dragOffsetY = 0f
                                        onCollapse()
                                    } else if (!isFullscreen && totalDrag < -110f) {
                                        dragOffsetY = 0f
                                        onToggleFullscreen()
                                    } else if (isFullscreen && totalDrag > 130f) {
                                        onToggleFullscreen()
                                    }
                                }
                                dragOffsetY = 0f
                            },
                            onDragCancel = { dragOffsetY = 0f }
                        )
                    }
            ) {
                val videoBackdrop = rememberLayerBackdrop {
                    drawRect(Color.Black)
                    drawContent()
                }
                Box(modifier = Modifier.fillMaxSize().layerBackdrop(videoBackdrop)) {
                    if (playback.isAudioOnlyMode) {
                        val beat = LocalBeatSyncFrame.current
                        val artPulse by animateFloatAsState(
                            targetValue = if (beat.active && playback.isPlaying) 1f + beat.bassLevel * 0.05f else 1f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
                            label = "bgArtPulse"
                        )
                        AsyncImage(
                            model = video.thumbnailUrl,
                            contentDescription = video.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { scaleX = artPulse; scaleY = artPulse }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x88000000), Color(0xBB000000))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Background Audio Mode", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                if (beat.active) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.Bottom,
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        beat.bands.forEachIndexed { idx, level ->
                                            val barH by animateFloatAsState(
                                                targetValue = if (playback.isPlaying) (6f + level * 32f) else 6f,
                                                animationSpec = spring(dampingRatio = 0.7f, stiffness = 520f),
                                                label = "eqBar_$idx"
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(6.dp)
                                                    .height(barH.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color.White, palette.primary)
                                                        )
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                (LayoutInflater.from(ctx).inflate(R.layout.view_playtube_player, null, false) as PlayerView).apply {
                                    player = exoPlayer
                                    useController = false
                                }
                            },
                            update = { view ->
                                if (view.player !== exoPlayer) {
                                    view.player = exoPlayer
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (playback.isBuffering && playback.errorMessage == null) {
                    CircularProgressIndicator(color = palette.primary, modifier = Modifier.align(Alignment.Center))
                }

                seekFeedback?.let { fb ->
                    SuvoGlassSurface(cornerRadius = PlayTubeTokens.PillRadius, elevated = true, modifier = Modifier.align(Alignment.Center)) {
                        Text(fb, style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsVisible && playback.errorMessage == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    CompositionLocalProvider(LocalScreenBackdrop provides videoBackdrop) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x55000000))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!controlsLocked) {
                                SuvoGlassIconButton(useLiveBackdrop = true, 
                                    onClick = if (isFullscreen) onToggleFullscreen else onCollapse,
                                    transparentVideoControl = true,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize", tint = Color.White)
                                }
                            } else Spacer(modifier = Modifier.size(38.dp))

                            SuvoGlassIconButton(useLiveBackdrop = true, 
                                onClick = { controlsLocked = !controlsLocked },
                                transparentVideoControl = true,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = if (controlsLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = "Lock",
                                    tint = if (controlsLocked) palette.primary else Color.White
                                )
                            }
                        }

                        if (!controlsLocked) {
                            // Transparent Blurry Transport Buttons
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SuvoGlassIconButton(useLiveBackdrop = true, onClick = onPlayPrevious, transparentVideoControl = true, modifier = Modifier.size(42.dp)) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                                }
                                SuvoGlassIconButton(useLiveBackdrop = true, onClick = { onSeekBy(-10_000L) }, transparentVideoControl = true, modifier = Modifier.size(42.dp)) {
                                    Icon(Icons.Rounded.Replay10, contentDescription = "-10s", tint = Color.White)
                                }
                                SuvoGlassIconButton(useLiveBackdrop = true, onClick = onTogglePlayPause, transparentVideoControl = true, modifier = Modifier.size(56.dp)) {
                                    Icon(
                                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                SuvoGlassIconButton(useLiveBackdrop = true, onClick = { onSeekBy(10_000L) }, transparentVideoControl = true, modifier = Modifier.size(42.dp)) {
                                    Icon(Icons.Rounded.Forward10, contentDescription = "+10s", tint = Color.White)
                                }
                                SuvoGlassIconButton(useLiveBackdrop = true, onClick = onPlayNext, transparentVideoControl = true, modifier = Modifier.size(42.dp)) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White)
                                }
                            }

                            Column(modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)) {
                                val dur = playback.durationMs.coerceAtLeast(1L)
                                val bufFrac = (playback.bufferedMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                                val displayedPosMs = if (isScrubbing) scrubPositionMs.toLong() else playback.positionMs
                                val deltaSec = ((displayedPosMs - playback.positionMs) / 1000L)
                                val deltaText = if (isScrubbing && deltaSec != 0L) {
                                    val sign = if (deltaSec > 0) "+" else "-"
                                    val absSec = kotlin.math.abs(deltaSec)
                                    " ($sign${absSec / 60}:${"%02d".format(absSec % 60)})"
                                } else ""
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${formatTimeMs(displayedPosMs)}$deltaText / ${formatTimeMs(playback.durationMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isScrubbing) palette.primary else Color.White
                                    )
                                    IconButton(onClick = onToggleFullscreen, modifier = Modifier.size(32.dp)) {
                                        Icon(if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen, contentDescription = "Fullscreen", tint = Color.White)
                                    }
                                }
                                SuvoLiquidSlider(
                                    value = if (isScrubbing) scrubPositionMs else playback.positionMs.toFloat(),
                                    onValueChange = { newVal ->
                                        isScrubbing = true
                                        scrubPositionMs = newVal
                                    },
                                    onValueChangeFinished = {
                                        val targetMs = scrubPositionMs.toLong().coerceIn(0L, dur)
                                        isScrubbing = false
                                        onSeekTo(targetMs)
                                    },
                                    valueRange = 0f..dur.toFloat(),
                                    bufferedFraction = bufFrac
                                )
                            }
                        }
                    }
                    }
                }

                playback.errorMessage?.let { err ->
                    Column(
                        modifier = Modifier.fillMaxSize().background(Color(0xD912100C)).padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(err, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(12.dp))
                        SuvoGlassSurface(
                            cornerRadius = PlayTubeTokens.PillRadius,
                            elevated = true,
                            liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                            onClick = onRetry
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Retry Stream", color = palette.primary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            if (!isFullscreen) {
                LazyColumn(
                    state = upNextListState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .topScrollFadingEdge(upNextScrolled)
                ) {
                    item(key = "meta") {
                        Row(verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(video.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = listOf(video.channelName, video.viewCountText, playback.selectedQuality?.label ?: "")
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SuvoGlassIconButton(onClick = { onToggleFavorite(video) }, modifier = Modifier.size(42.dp)) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFavorite) palette.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    item(key = "actions") {
                        LazyRow(modifier = Modifier.fillMaxWidth().horizontalFadingEdge(startFade = 12.dp, endFade = 24.dp), contentPadding = PaddingValues(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { ActionPill(Icons.Rounded.Headphones, if (playback.isAudioOnlyMode) "Video" else "BG Audio", playback.isAudioOnlyMode) { onToggleAudioOnly(!playback.isAudioOnlyMode) } }
                            item { ActionPill(Icons.Rounded.PictureInPictureAlt, "PiP", onClick = onEnterPip) }
                            item { ActionPill(Icons.Rounded.Share, "Share") { onShare(video) } }
                            item {
                                AnchoredActionPill(Icons.Rounded.PlaylistAdd, "Save") { anchor ->
                                    val actions = buildList {
                                        add(
                                            GlassPopupAction(
                                                label = "+ New Playlist",
                                                icon = Icons.Rounded.PlaylistAdd,
                                                tint = palette.primary,
                                                onClick = { onCreateQuickPlaylist("My Mix #${localPlaylists.size + 1}", video) }
                                            )
                                        )
                                        localPlaylists.forEach { pl ->
                                            add(
                                                GlassPopupAction(
                                                    label = "${pl.name} (${pl.videos.size})",
                                                    icon = Icons.Rounded.PlaylistAdd,
                                                    tint = Color.White,
                                                    onClick = { onAddToPlaylist(pl.id, video) }
                                                )
                                            )
                                        }
                                    }
                                    overlayHost.showPopup(anchor, actions)
                                }
                            }
                            item {
                                AnchoredActionPill(Icons.Rounded.HighQuality, playback.selectedQuality?.label ?: "Quality") { anchor ->
                                    val opts = playback.resolvedStream?.videoOptions.orEmpty()
                                    if (opts.isNotEmpty()) {
                                        overlayHost.showPopup(
                                            anchor,
                                            opts.map { opt ->
                                                val selected = opt.label == playback.selectedQuality?.label
                                                GlassPopupAction(
                                                    label = if (selected) "${opt.label} ✓" else opt.label,
                                                    icon = Icons.Rounded.HighQuality,
                                                    tint = if (selected) palette.primary else Color.White,
                                                    onClick = { onSelectQuality(opt) }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                            item {
                                AnchoredActionPill(Icons.Rounded.Speed, "${playback.playbackSpeed}x") { anchor ->
                                    overlayHost.showPopup(
                                        anchor,
                                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f).map { spd ->
                                            val selected = playback.playbackSpeed == spd
                                            GlassPopupAction(
                                                label = if (selected) "${spd}x ✓" else "${spd}x",
                                                icon = Icons.Rounded.Speed,
                                                tint = if (selected) palette.primary else Color.White,
                                                onClick = { onSelectSpeed(spd) }
                                            )
                                        }
                                    )
                                }
                            }
                            item {
                                ActionPill(Icons.Rounded.Equalizer, "EQ", eqState.enabled) {
                                    eqController.attachToSession(exoPlayer.audioSessionId)
                                    overlayHost.showSheet("Equalizer & AudioFX") { EqualizerSheetContent(eqState, eqController, exoPlayer.audioSessionId, onOpenSystemEq) }
                                }
                            }
                            item {
                                val sleepLabel = if (sleepState.active) {
                                    if (sleepState.stopAtEndOfVideo) "End" else "${sleepState.remainingSeconds / 60}m"
                                } else "Sleep"
                                AnchoredActionPill(Icons.Rounded.Bedtime, sleepLabel, sleepState.active) { anchor ->
                                    val actions = buildList {
                                        listOf(15, 30, 45, 60).forEach { mins ->
                                            add(
                                                GlassPopupAction(
                                                    label = "$mins minutes",
                                                    icon = Icons.Rounded.Bedtime,
                                                    tint = Color.White,
                                                    onClick = { sleepManager.startMinutes(mins) }
                                                )
                                            )
                                        }
                                        add(
                                            GlassPopupAction(
                                                label = "End of Video",
                                                icon = Icons.Rounded.Bedtime,
                                                tint = palette.primary,
                                                onClick = { sleepManager.enableEndOfVideo() }
                                            )
                                        )
                                        if (sleepState.active) {
                                            add(
                                                GlassPopupAction(
                                                    label = "Turn Off Timer",
                                                    icon = Icons.Rounded.Close,
                                                    tint = Color(0xFFFF6B6B),
                                                    onClick = { sleepManager.cancel() }
                                                )
                                            )
                                        }
                                    }
                                    overlayHost.showPopup(anchor, actions)
                                }
                            }
                            item { ActionPill(Icons.Rounded.Download, "Download", onClick = onDownload) }
                        }
                    }

                    item(key = "upnext_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Up Next", style = MaterialTheme.typography.titleSmall, color = palette.primary)
                            SuvoGlassSurface(
                                cornerRadius = PlayTubeTokens.PillRadius,
                                useAmbientBackdrop = true,
                                liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                                onClick = onToggleUpNextLayout
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (upNextGridMode) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                                        contentDescription = "Switch Up Next Layout",
                                        tint = palette.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (upNextGridMode) "Grid" else "List",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.primary
                                    )
                                }
                            }
                        }
                    }

                    if (playback.isRelatedLoading && playback.relatedVideos.isEmpty()) {
                        items(3) { ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(76.dp), cornerRadius = 18.dp) }
                    } else if (upNextGridMode) {
                        val pairs = playback.relatedVideos.chunked(2)
                        items(pairs, key = { row -> "ug_${row.joinToString("_") { it.videoId }}" }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { rel ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(G2SquircleShape(18.dp))
                                            .background(palette.surfaceLow.copy(alpha = 0.80f))
                                            .clickable { onPlayRelated(rel) }
                                    ) {
                                        AsyncImage(
                                            model = rel.thumbnailUrl,
                                            contentDescription = rel.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f)
                                        )
                                        Column(modifier = Modifier.padding(9.dp)) {
                                            Text(rel.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(rel.channelName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    } else {
                        items(playback.relatedVideos, key = { it.videoId }) { rel ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(G2SquircleShape(20.dp))
                                    .background(palette.surfaceLow.copy(alpha = 0.78f))
                                    .clickable { onPlayRelated(rel) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = rel.thumbnailUrl,
                                    contentDescription = rel.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.width(120.dp).aspectRatio(16f / 9f).clip(G2SquircleShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rel.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(rel.channelName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

    }
}
    }

@Composable
private fun AnchoredActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: (Offset) -> Unit
) {
    val palette = LocalDynamicPalette.current
    var anchor by remember { mutableStateOf(Offset.Zero) }
    SuvoGlassSurface(
        cornerRadius = PlayTubeTokens.PillRadius,
        elevated = active,
        useAmbientBackdrop = true,
        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
        onClick = { onClick(anchor) },
        modifier = Modifier.onGloballyPositioned { anchor = it.positionInWindow() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = if (active) palette.primary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) palette.primary else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun ActionPill(icon: ImageVector, label: String, active: Boolean = false, onClick: () -> Unit) {
    val palette = LocalDynamicPalette.current
    SuvoGlassSurface(
        cornerRadius = PlayTubeTokens.PillRadius,
        elevated = active,
        useAmbientBackdrop = true,
        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
        onClick = onClick
    ) {
        Row(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = if (active) palette.primary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) palette.primary else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun EqualizerSheetContent(
    eqState: EqualizerUiState,
    controller: EqualizerController,
    sessionId: Int,
    onOpenSystemEq: () -> Unit
) {
    val palette = LocalDynamicPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(eqState.statusText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Enable Equalizer", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            SuvoLiquidToggle(checked = eqState.enabled, onCheckedChange = { controller.setEnabled(it, sessionId) })
        }

        if (eqState.presets.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(eqState.presets.indices.toList()) { idx ->
                    val selected = idx == eqState.selectedPreset
                    SuvoGlassSurface(
                        cornerRadius = PlayTubeTokens.PillRadius,
                        elevated = selected,
                        onClick = { controller.selectPreset(idx, sessionId) }
                    ) {
                        Text(eqState.presets[idx], style = MaterialTheme.typography.labelMedium, color = if (selected) palette.primary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }
        }

        eqState.bands.forEach { band ->
            Column {
                Text("${band.centerFreqHz} Hz (${band.levelMb / 100} dB)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SuvoLiquidSlider(
                    value = band.levelMb.toFloat(),
                    onValueChange = { controller.setBandLevel(band.index, it.toInt(), sessionId) },
                    valueRange = eqState.minLevelMb.toFloat()..eqState.maxLevelMb.toFloat(),
                    enabled = eqState.enabled
                )
            }
        }

        Column {
            Text("Bass Boost (${eqState.bassBoostStrength / 10}%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SuvoLiquidSlider(
                value = eqState.bassBoostStrength.toFloat(),
                onValueChange = { controller.setBassBoost(it.toInt(), sessionId) },
                valueRange = 0f..1000f,
                enabled = eqState.enabled
            )
        }

        Column {
            Text("Loudness (+${eqState.loudnessGainMb / 100} dB)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SuvoLiquidSlider(
                value = eqState.loudnessGainMb.toFloat(),
                onValueChange = { controller.setLoudnessGain(it.toInt(), sessionId) },
                valueRange = 0f..1500f,
                enabled = eqState.enabled
            )
        }

        SuvoGlassSurface(
            cornerRadius = PlayTubeTokens.RowRadius,
            elevated = true,
            onClick = onOpenSystemEq,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open Phone System Equalizer", color = palette.primary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.Center).padding(12.dp))
        }
    }
}

@Composable
private fun SleepTimerSheetContent(sleepState: SleepTimerState, manager: SleepTimerManager, onDismiss: () -> Unit) {
    val palette = LocalDynamicPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(15, 30, 45, 60).forEach { mins ->
            SuvoGlassSurface(
                cornerRadius = PlayTubeTokens.RowRadius,
                liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                onClick = { manager.startMinutes(mins); onDismiss() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("$mins minutes", color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(14.dp))
            }
        }
        SuvoGlassSurface(
            cornerRadius = PlayTubeTokens.RowRadius,
            liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
            onClick = { manager.enableEndOfVideo(); onDismiss() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("End of current video", color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(14.dp))
        }
        if (sleepState.active) {
            SuvoGlassSurface(
                cornerRadius = PlayTubeTokens.RowRadius,
                elevated = true,
                onClick = { manager.cancel(); onDismiss() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancel active timer", color = palette.primary, modifier = Modifier.padding(14.dp))
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    playback: PlaybackUiState,
    isFavorite: Boolean,
    onExpand: () -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val video = playback.currentVideo ?: return
    val palette = LocalDynamicPalette.current
    val progress = if (playback.durationMs > 0L) (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    SuvoGlassSurface(
        cornerRadius = 24.dp,
        elevated = true,
        useLiveBackdrop = true,
        blurRadius = 4.dp,
        lensHeight = 14.dp,
        lensAmount = 28.dp,
        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 4.dp),
        onClick = onExpand,
        modifier = modifier.fillMaxWidth().height(PlayTubeTokens.MiniPlayerHeight)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                val miniBeat = LocalBeatSyncFrame.current
                val thumbPulse by animateFloatAsState(
                    targetValue = if (miniBeat.active && playback.isPlaying) 1f + miniBeat.bassLevel * 0.05f else 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
                    label = "miniThumbPulse"
                )
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 62.dp, height = 38.dp)
                        .graphicsLayer { scaleX = thumbPulse; scaleY = thumbPulse }
                        .clip(G2SquircleShape(10.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(video.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(video.channelName, style = MaterialTheme.typography.bodySmall, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onToggleFavorite(video) }, modifier = Modifier.size(34.dp)) {
                    Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Fav", tint = if (isFavorite) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(34.dp)) {
                    Icon(if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause", tint = palette.primary)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
            val barBeat = LocalBeatSyncFrame.current
            val barGlowAlpha by animateFloatAsState(
                targetValue = if (barBeat.active && playback.isPlaying) (0.20f + barBeat.bassLevel * 0.65f).coerceIn(0f, 0.85f) else 0f,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
                label = "miniBarGlow"
            )
            if (barGlowAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(3.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    palette.primary.copy(alpha = barGlowAlpha),
                                    Color.White.copy(alpha = barGlowAlpha * 0.9f),
                                    palette.primary
                                )
                            )
                        )
                )
            } else {
                Box(modifier = Modifier.fillMaxWidth(progress).height(2.5.dp).background(palette.primary))
            }
        }
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
