package com.suvo.playtube.ui.screens

import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.rememberUpdatedState
import com.suvo.playtube.data.model.CommentItem
import com.suvo.playtube.data.model.CommentSortMode
import com.suvo.playtube.data.model.CommentsUiState
import com.suvo.playtube.ui.components.CollapsedCommentsCard
import com.suvo.playtube.ui.components.CommentsBottomSheetContent
import com.suvo.playtube.ui.components.YouTubeCommentsPanel
import com.suvo.playtube.ui.components.WindowedLazyList
import com.suvo.playtube.ui.components.rememberWindowedListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import android.app.Activity
import android.content.Context
import android.media.AudioManager
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionDisabled
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import kotlinx.coroutines.flow.StateFlow
import com.suvo.playtube.ui.theme.LocalOverlayHost
import com.suvo.playtube.ui.theme.verticalFadingEdge
import com.suvo.playtube.ui.theme.horizontalFadingEdge
import com.suvo.playtube.ui.theme.LocalScreenBackdrop
import com.suvo.playtube.ui.theme.LocalAmbientBackdrop
import com.suvo.playtube.ui.theme.suvoBackdropSource
import com.suvo.playtube.ui.theme.rememberSuvoBackdrop
import androidx.compose.runtime.CompositionLocalProvider
import com.suvo.playtube.ui.theme.GlassPopupAction
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Offset
import com.suvo.playtube.ui.theme.topScrollFadingEdge
import androidx.compose.material.icons.rounded.WebAsset
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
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
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.suvo.playtube.ui.theme.BlurredArtworkBackdrop
import com.suvo.playtube.R
import androidx.compose.foundation.shape.RoundedCornerShape
import android.view.LayoutInflater
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.LocalPlaylist
import com.suvo.playtube.data.model.StreamOption
import com.suvo.playtube.data.model.CaptionTrack
import com.suvo.playtube.data.model.RepeatModeOption
import com.suvo.playtube.data.model.SpatialAudioMode
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.player.EqualizerController
import com.suvo.playtube.player.EqualizerUiState
import com.suvo.playtube.player.PlaybackUiState
import com.suvo.playtube.player.SleepTimerManager
import com.suvo.playtube.player.SleepTimerState
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.ShimmerSkeletonBox
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidListItemContainer
import com.suvo.playtube.ui.theme.LiquidPillButton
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
    playbackFlow: StateFlow<PlaybackUiState>,
    eqState: EqualizerUiState,
    sleepState: SleepTimerState,
    sleepManager: SleepTimerManager,
    isSignedIn: Boolean = false,
    isFavorite: Boolean,
    isLiked: Boolean = false,
    isDisliked: Boolean = false,
    isSubscribed: Boolean = false,
    isNotified: Boolean = false,
    localPlaylists: List<LocalPlaylist>,
    isFullscreen: Boolean,
    dynamicThumbnailUi: Boolean = true,
    upNextLayoutMode: FeedLayoutMode = FeedLayoutMode.LIST,
    onToggleUpNextLayout: () -> Unit = {},
    onToggleFullscreen: () -> Unit,
    onCollapse: () -> Unit,
    onRetry: () -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onToggleLike: (VideoItem) -> Unit = {},
    onToggleDislike: (VideoItem) -> Unit = {},
    onToggleSubscribe: (String, String) -> Unit = { _, _ -> },
    onToggleNotification: (String, String) -> Unit = { _, _ -> },
    onRequestSignIn: () -> Unit = {},
    onAddToPlaylist: (String, VideoItem) -> Unit,
    onCreateQuickPlaylist: (String, VideoItem) -> Unit,
    onOpenEqualizer: () -> Unit,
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
    commentsState: CommentsUiState = CommentsUiState(),
    onLoadComments: (String) -> Unit = {},
    onSwitchCommentSort: (CommentSortMode) -> Unit = {},
    onLoadMoreComments: () -> Unit = {},
    onToggleCommentReplies: (CommentItem) -> Unit = {},
    onToggleLikeComment: (CommentItem) -> Unit = {},
    onPostComment: (String) -> Unit = {},
    vocalRemoverEnabled: Boolean = false,
    seekIntervalSeconds: Int = 10,
    spatialAudioMode: SpatialAudioMode = SpatialAudioMode.OFF,
    skipSilenceEnabled: Boolean = false,
    onToggleVocalRemover: (Boolean) -> Unit = {},
    onToggleCaptions: () -> String = { "No captions" },
    onSelectCaptionTrack: (CaptionTrack?) -> Unit = {},
    onCycleRepeatMode: () -> RepeatModeOption = { RepeatModeOption.OFF },
    onCycleAbLoop: () -> String = { "" },
    onToggleSlowedReverb: () -> Unit = {},
    onCycleSpatialAudio: () -> Unit = {},
    onToggleSkipSilence: (Boolean) -> Unit = {},
    onLoadLyrics: () -> Unit = {},
    onClearSponsorToast: () -> Unit = {},
    onPlayRelated: (VideoItem) -> Unit,
    onShuffleUpNext: () -> Unit = {},
    onRemoveFromQueue: (String) -> Unit = {},
    onClearQueue: () -> Unit = {},
    onClearResumeToast: () -> Unit = {},
    onOpenChannel: ((channelId: String, channelName: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val overlayHost = LocalOverlayHost.current
    val upNextWindowedState = rememberWindowedListState(key = playback.currentVideo?.videoId)
    val upNextScrolled by remember { derivedStateOf { upNextWindowedState.isScrolled } }
    val palette = LocalDynamicPalette.current
    val video = playback.currentVideo ?: return
    val latestCommentsState by rememberUpdatedState(commentsState)
    val latestPlayback by rememberUpdatedState(playback)
    var isHolding2x by remember { mutableStateOf(false) }
    var speedBeforeHold by remember { mutableFloatStateOf(1f) }
    var gestureHudKind by remember { mutableStateOf(0) } // 0=none, 1=brightness, 2=volume
    var gestureHudLevel by remember { mutableFloatStateOf(0.5f) }
    LaunchedEffect(video.videoId) {
        onLoadComments(video.videoId)
    }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var fsPanel by remember(video.videoId) { mutableStateOf(0) } // 0=none, 1=Up Next, 2=Comments
    LaunchedEffect(isFullscreen) {
        if (!isFullscreen) fsPanel = 0
    }
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var seekSide by remember { mutableStateOf(0) } // -1 left rewind, +1 right forward, 0 none
    LaunchedEffect(playback.lastSkippedSponsorLabel) {
        val label = playback.lastSkippedSponsorLabel
        if (!label.isNullOrBlank()) {
            seekFeedback = label
            kotlinx.coroutines.delay(2000L)
            onClearSponsorToast()
        }
    }
    LaunchedEffect(playback.resumedFromMs) {
        if (playback.resumedFromMs != null) {
            kotlinx.coroutines.delay(5500L)
            onClearResumeToast()
        }
    }
    var videoResizeOption by remember { mutableStateOf(VideoResizeOption.FIT) }
    LaunchedEffect(isFullscreen) {
        if (!isFullscreen) {
            videoResizeOption = VideoResizeOption.FIT
        }
    }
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

    LaunchedEffect(seekFeedback, seekSide) {
        if (seekFeedback != null && !isHolding2x) {
            delay(700L)
            seekFeedback = null
            seekSide = 0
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
        val playerAmbientBackdrop = rememberSuvoBackdrop(backgroundColor = palette.background)
        Box(modifier = Modifier.fillMaxSize().suvoBackdropSource(playerAmbientBackdrop)) {
            BlurredArtworkBackdrop(
                thumbnailUrl = video.thumbnailUrl,
                enabled = dynamicThumbnailUi
            )
            com.suvo.playtube.ui.theme.BeatGlowLayer()
        }
        CompositionLocalProvider(LocalAmbientBackdrop provides playerAmbientBackdrop) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier)
        ) {
            // Pro Gesture Video Container (Drag Down = Minimize, Drag Up = Fullscreen, Double-Tap = ±seekInterval)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isFullscreen) Modifier.fillMaxSize() else Modifier.aspectRatio(16f / 9f))
                    .zIndex(2f)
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
                            onPress = {
                                tryAwaitRelease()
                                if (isHolding2x) {
                                    isHolding2x = false
                                    onSelectSpeed(speedBeforeHold)
                                    seekFeedback = null
                                    seekSide = 0
                                }
                            },
                            onLongPress = {
                                if (!controlsLocked) {
                                    speedBeforeHold = latestPlayback.playbackSpeed
                                    isHolding2x = true
                                    onSelectSpeed(2.0f)
                                    seekSide = 0
                                    seekFeedback = "2x ▸▸"
                                }
                            },
                            onDoubleTap = { offset ->
                                if (controlsLocked) return@detectTapGestures
                                val deltaMs = seekIntervalSeconds * 1000L
                                if (offset.x < size.width / 2f) {
                                    onSeekBy(-deltaMs)
                                    seekSide = -1
                                    seekFeedback = "${seekIntervalSeconds} seconds"
                                } else {
                                    onSeekBy(deltaMs)
                                    seekSide = 1
                                    seekFeedback = "${seekIntervalSeconds} seconds"
                                }
                            }
                        )
                    }
                    .pointerInput(isFullscreen, controlsLocked, fsPanel) {
                        var totalDrag = 0f
                        var mode = 0 // 0=exit/minimize, 1=brightness, 2=volume
                        var startLevel = 0.5f
                        detectVerticalDragGestures(
                            onDragStart = { startOffset ->
                                totalDrag = 0f
                                if (isFullscreen && !controlsLocked && fsPanel == 0 && size.width > 0) {
                                    val xFrac = startOffset.x / size.width.toFloat()
                                    when {
                                        xFrac < 0.38f -> {
                                            mode = 1
                                            val act = context as? Activity
                                            val curB = act?.window?.attributes?.screenBrightness ?: -1f
                                            startLevel = if (curB >= 0f) curB.coerceIn(0.04f, 1f) else 0.5f
                                            gestureHudKind = 1
                                            gestureHudLevel = startLevel
                                        }
                                        xFrac > 0.62f -> {
                                            mode = 2
                                            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                            val maxV = (am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
                                            val curV = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                                            startLevel = (curV.toFloat() / maxV.toFloat()).coerceIn(0f, 1f)
                                            gestureHudKind = 2
                                            gestureHudLevel = startLevel
                                        }
                                        else -> mode = 0
                                    }
                                } else {
                                    mode = 0
                                }
                            },
                            onVerticalDrag = { _, dragAmount ->
                                if (controlsLocked) return@detectVerticalDragGestures
                                totalDrag += dragAmount
                                if (mode == 1) {
                                    val delta = -totalDrag / (size.height.coerceAtLeast(200) * 0.75f)
                                    val next = (startLevel + delta).coerceIn(0.04f, 1f)
                                    gestureHudLevel = next
                                    (context as? Activity)?.window?.let { win ->
                                        val lp = win.attributes
                                        lp.screenBrightness = next
                                        win.attributes = lp
                                    }
                                } else if (mode == 2) {
                                    val delta = -totalDrag / (size.height.coerceAtLeast(200) * 0.75f)
                                    val next = (startLevel + delta).coerceIn(0f, 1f)
                                    gestureHudLevel = next
                                    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                    if (am != null) {
                                        val maxV = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                        am.setStreamVolume(AudioManager.STREAM_MUSIC, (next * maxV).roundToInt(), 0)
                                    }
                                } else if (!isFullscreen) {
                                    dragOffsetY = totalDrag.coerceIn(-220f, 420f)
                                } else if (totalDrag > 0f) {
                                    dragOffsetY = totalDrag.coerceIn(0f, 340f)
                                }
                            },
                            onDragEnd = {
                                if (!controlsLocked && mode == 0) {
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
                                gestureHudKind = 0
                                mode = 0
                            },
                            onDragCancel = {
                                dragOffsetY = 0f
                                gestureHudKind = 0
                                mode = 0
                            }
                        )
                    }
            ) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                    if (playback.isAudioOnlyMode) {
                        AsyncImage(model = video.thumbnailUrl, contentDescription = video.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        Box(modifier = Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.Center) {
                            Text("Background Audio Mode", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    } else {
                        val activeResizeMode = if (isFullscreen) {
                            videoResizeOption.resizeMode
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                        AndroidView(
                            factory = { ctx ->
                                (LayoutInflater.from(ctx).inflate(R.layout.view_playtube_player, null, false) as PlayerView).apply {
                                    player = exoPlayer
                                    useController = false
                                    resizeMode = activeResizeMode
                                }
                            },
                            update = { view ->
                                if (view.player !== exoPlayer) {
                                    view.player = exoPlayer
                                }
                                if (view.resizeMode != activeResizeMode) {
                                    view.resizeMode = activeResizeMode
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                val ytDur = playback.durationMs.coerceAtLeast(1L)
                val ytBufFrac = (playback.bufferedMs.toFloat() / ytDur.toFloat()).coerceIn(0f, 1f)
                val ytPlayedFrac = ((if (isScrubbing) scrubPositionMs else playback.positionMs.toFloat()) / ytDur.toFloat()).coerceIn(0f, 1f)

                if (playback.isBuffering && playback.errorMessage == null && !controlsVisible) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(44.dp).align(Alignment.Center)
                    )
                }

                // YouTube-style left / right double-tap seek ripple overlay
                androidx.compose.animation.AnimatedVisibility(
                    visible = seekSide != 0 && seekFeedback != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .then(
                                    if (seekSide == -1) {
                                        Modifier.clip(RoundedCornerShape(topEnd = 120.dp, bottomEnd = 120.dp))
                                            .background(Color.White.copy(alpha = 0.16f))
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (seekSide == -1) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.FastRewind, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(seekFeedback.orEmpty(), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .then(
                                    if (seekSide == 1) {
                                        Modifier.clip(RoundedCornerShape(topStart = 120.dp, bottomStart = 120.dp))
                                            .background(Color.White.copy(alpha = 0.16f))
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (seekSide == 1) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(seekFeedback.orEmpty(), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                                }
                            }
                        }
                    }
                }

                // YouTube-style top-center pill for 2x hold or SponsorBlock skip toast
                if (seekSide == 0 && seekFeedback != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                            .clip(CircleShape)
                            .background(Color(0xD9000000))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = seekFeedback.orEmpty(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }

                // Fullscreen Brightness / Volume vertical swipe HUD
                if (isFullscreen && gestureHudKind != 0) {
                    val pct = (gestureHudLevel * 100f).roundToInt().coerceIn(0, 100)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 56.dp)
                            .clip(CircleShape)
                            .background(Color(0xD9000000))
                            .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = if (gestureHudKind == 1) Icons.Rounded.Brightness6 else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(92.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.28f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(gestureHudLevel.coerceIn(0f, 1f))
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary)
                            )
                        }
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }

                // Smart Resume pill ("Resumed from 12:34 · Start over")
                playback.resumedFromMs?.let { resMs ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = if (isFullscreen) 18.dp else 10.dp)
                            .clip(CircleShape)
                            .background(Color(0xD9000000))
                            .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .clickable {
                                onSeekTo(0L)
                                onClearResumeToast()
                            }
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Resumed from ${formatTimeMs(resMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Text(
                            text = "Start over",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primary
                        )
                    }
                }

                // Main YouTube-style overlay controls
                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsVisible && playback.errorMessage == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    val openPlayerSettingsSheet: () -> Unit = {
                        overlayHost.showSheet(title = "Player Settings") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Quality row
                                Text("Quality", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val qOpts = playback.resolvedStream?.videoOptions.orEmpty()
                                if (qOpts.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(qOpts) { opt ->
                                            val sel = opt.label == playback.selectedQuality?.label
                                            LiquidPillButton(
                                                label = opt.label,
                                                active = sel,
                                                onClick = {
                                                    onSelectQuality(opt)
                                                    overlayHost.dismiss()
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Text("Auto (${playback.selectedQuality?.label ?: "Default"})", style = MaterialTheme.typography.bodySmall, color = Color.White)
                                }

                                // Speed row
                                Text("Playback speed", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f)) { spd ->
                                        val sel = playback.playbackSpeed == spd
                                        LiquidPillButton(
                                            label = if (spd == 1.0f) "Normal" else "${spd}x",
                                            active = sel,
                                            onClick = {
                                                onSelectSpeed(spd)
                                                overlayHost.dismiss()
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }

                                // Quick actions
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    LiquidPillButton(
                                        label = if (controlsLocked) "Unlock" else "Lock screen",
                                        icon = if (controlsLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                        active = controlsLocked,
                                        onClick = {
                                            controlsLocked = !controlsLocked
                                            overlayHost.dismiss()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiquidPillButton(
                                        label = if (playback.isAudioOnlyMode) "Video" else "Audio only",
                                        icon = Icons.Rounded.Headphones,
                                        active = playback.isAudioOnlyMode,
                                        onClick = {
                                            onToggleAudioOnly(!playback.isAudioOnlyMode)
                                            overlayHost.dismiss()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    LiquidPillButton(
                                        label = "Equalizer",
                                        icon = Icons.Rounded.Equalizer,
                                        active = eqState.enabled,
                                        onClick = {
                                            overlayHost.dismiss()
                                            onOpenEqualizer()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiquidPillButton(
                                        label = if (sleepState.active) "Sleep ON" else "Sleep timer",
                                        icon = Icons.Rounded.Bedtime,
                                        active = sleepState.active,
                                        onClick = {
                                            overlayHost.showSheet(title = "Sleep Timer") {
                                                SleepTimerSheetContent(
                                                    sleepState = sleepState,
                                                    manager = sleepManager,
                                                    onDismiss = { overlayHost.dismiss() }
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    val repLabel = when (playback.repeatMode) {
                                        RepeatModeOption.OFF -> "Repeat: Off"
                                        RepeatModeOption.REPEAT_ONE -> "Repeat: One"
                                        RepeatModeOption.REPEAT_ALL -> "Repeat: All"
                                    }
                                    LiquidPillButton(
                                        label = repLabel,
                                        icon = if (playback.repeatMode == RepeatModeOption.REPEAT_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        active = playback.repeatMode != RepeatModeOption.OFF,
                                        onClick = {
                                            val next = onCycleRepeatMode()
                                            seekSide = 0
                                            seekFeedback = when (next) {
                                                RepeatModeOption.OFF -> "Repeat off"
                                                RepeatModeOption.REPEAT_ONE -> "Repeat one"
                                                RepeatModeOption.REPEAT_ALL -> "Repeat all"
                                            }
                                            overlayHost.dismiss()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    val abLabel = when {
                                        playback.abLoopStartMs != null && playback.abLoopEndMs != null -> "A-B ✓"
                                        playback.abLoopStartMs != null -> "Set B"
                                        else -> "A-B Loop"
                                    }
                                    LiquidPillButton(
                                        label = abLabel,
                                        icon = Icons.Rounded.Loop,
                                        active = playback.abLoopStartMs != null,
                                        onClick = {
                                            seekSide = 0
                                            seekFeedback = onCycleAbLoop()
                                            overlayHost.dismiss()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (isFullscreen && !playback.isAudioOnlyMode) {
                                    LiquidPillButton(
                                        label = "Resize: ${videoResizeOption.label}",
                                        icon = Icons.Rounded.AspectRatio,
                                        active = false,
                                        onClick = {
                                            videoResizeOption = videoResizeOption.next()
                                            seekSide = 0
                                            seekFeedback = videoResizeOption.label
                                            overlayHost.dismiss()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    val sec = (playback.positionMs / 1000L).coerceAtLeast(0L)
                                    val tsUrl = "https://youtu.be/${video.videoId}?t=$sec"
                                    LiquidPillButton(
                                        label = "Share @ ${formatTimeMs(playback.positionMs)}",
                                        icon = Icons.Rounded.Schedule,
                                        active = false,
                                        onClick = {
                                            val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(android.content.Intent.EXTRA_TEXT, "${video.title}\n$tsUrl")
                                            }
                                            context.startActivity(android.content.Intent.createChooser(send, "Share at timestamp"))
                                            overlayHost.dismiss()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiquidPillButton(
                                        label = "Copy link",
                                        icon = Icons.Rounded.ContentCopy,
                                        active = false,
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                            cm?.setPrimaryClip(android.content.ClipData.newPlainText("PlayTube Link", tsUrl))
                                            android.widget.Toast.makeText(context, "Timestamp link copied", android.widget.Toast.LENGTH_SHORT).show()
                                            overlayHost.dismiss()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    LiquidPillButton(
                                        label = "Copy title",
                                        icon = Icons.Rounded.ContentCopy,
                                        active = false,
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                            cm?.setPrimaryClip(android.content.ClipData.newPlainText("Title", video.title))
                                            android.widget.Toast.makeText(context, "Title copied", android.widget.Toast.LENGTH_SHORT).show()
                                            overlayHost.dismiss()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiquidPillButton(
                                        label = "Stats",
                                        icon = Icons.Rounded.Info,
                                        active = false,
                                        onClick = {
                                            overlayHost.dismiss()
                                            val streamType = when {
                                                playback.isAudioOnlyMode -> "Audio Only"
                                                playback.resolvedStream?.hlsUrl != null && playback.selectedQuality == null -> "HLS"
                                                playback.selectedQuality?.isMuxed == true -> "Muxed MP4"
                                                else -> "Adaptive DASH"
                                            }
                                            val bufAheadSec = ((playback.bufferedMs - playback.positionMs) / 1000L).coerceAtLeast(0L)
                                            overlayHost.showDialog(
                                                title = "Stats for Nerds",
                                                confirmLabel = "Close",
                                                onConfirm = { overlayHost.dismiss() }
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("Video ID: ${video.videoId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                                    Text("Resolution: ${playback.selectedQuality?.label ?: "Auto"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                                    Text("Stream mode: $streamType", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                                    Text("Speed / Pitch: ${playback.playbackSpeed}x / ${playback.playbackPitch}x", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                                    Text("Buffer ahead: ${bufAheadSec}s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                                    Text("Queue: ${playback.relatedVideos.size} (${playback.manualQueueCount} manual)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                                    Text("EQ / Spatial: ${if (eqState.enabled) "ON" else "OFF"} / ${spatialAudioMode.name}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (playback.manualQueueCount > 0) {
                                    LiquidPillButton(
                                        label = "Clear manual queue (${playback.manualQueueCount})",
                                        icon = Icons.Rounded.Close,
                                        active = false,
                                        onClick = {
                                            onClearQueue()
                                            overlayHost.dismiss()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color(0xB8000000),
                                        0.32f to Color(0x28000000),
                                        0.66f to Color(0x36000000),
                                        1.0f to Color(0xCC000000)
                                    )
                                )
                            )
                    ) {
                        // Top bar (YouTube layout)
                        if (!controlsLocked) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = if (isFullscreen) onToggleFullscreen else onCollapse),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Minimize",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }

                                if (isFullscreen) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 6.dp)
                                    ) {
                                        Text(
                                            text = video.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = video.channelName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }

                                // CC button with signature YouTube underline when enabled
                                if (!playback.isAudioOnlyMode) {
                                    val ccAvailable = playback.resolvedStream?.captionTracks.orEmpty().isNotEmpty()
                                    Column(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                val tracks = playback.resolvedStream?.captionTracks.orEmpty()
                                                if (tracks.size > 1 && !playback.captionsEnabled) {
                                                    overlayHost.showSheet(title = "Captions (CC)") {
                                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            LiquidPillButton(
                                                                label = "Off",
                                                                active = !playback.captionsEnabled,
                                                                onClick = {
                                                                    onSelectCaptionTrack(null)
                                                                    overlayHost.dismiss()
                                                                },
                                                                modifier = Modifier.fillMaxWidth()
                                                            )
                                                            tracks.forEach { tr ->
                                                                LiquidPillButton(
                                                                    label = tr.label,
                                                                    active = playback.captionsEnabled && playback.selectedCaption?.languageCode == tr.languageCode,
                                                                    onClick = {
                                                                        onSelectCaptionTrack(tr)
                                                                        seekSide = 0
                                                                        seekFeedback = "CC: ${tr.label}"
                                                                        overlayHost.dismiss()
                                                                    },
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    seekSide = 0
                                                    seekFeedback = onToggleCaptions()
                                                }
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (playback.captionsEnabled) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionDisabled,
                                            contentDescription = "Captions",
                                            tint = if (playback.captionsEnabled || ccAvailable) Color.White else Color.White.copy(alpha = 0.55f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        if (playback.captionsEnabled) {
                                            Spacer(modifier = Modifier.height(1.dp))
                                            Box(modifier = Modifier.width(16.dp).height(2.dp).background(Color(0xFFFF0033)))
                                        }
                                    }
                                }

                                // Settings gear (YouTube style)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = openPlayerSettingsSheet),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Player settings",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        // Center YouTube transport buttons: Prev — Big Play/Pause — Next
                        if (!controlsLocked) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 42.dp else 28.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x4D000000))
                                        .clickable(onClick = onPlayPrevious),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x73000000))
                                        .clickable(onClick = onTogglePlayPause),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (playback.isBuffering) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 3.dp,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = "Play/Pause",
                                            tint = Color.White,
                                            modifier = Modifier.size(38.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x4D000000))
                                        .clickable(onClick = onPlayNext),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            // Bottom YouTube time row + Fullscreen Up Next / Comments / Exit (sits cleanly above permanent progress bar)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .then(if (isFullscreen) Modifier.navigationBarsPadding().displayCutoutPadding() else Modifier)
                                    .padding(horizontal = if (isFullscreen) 20.dp else 12.dp)
                                    .padding(bottom = if (isFullscreen) 40.dp else 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val displayedPosMs = if (isScrubbing) scrubPositionMs.toLong() else playback.positionMs
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = formatTimeMs(displayedPosMs),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = " / ${formatTimeMs(playback.durationMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.72f)
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isFullscreen) {
                                        val cleanFsCmt = commentsState.totalCountText
                                            .replace(Regex("(?i)\\s*comments?"), "")
                                            .trim()
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (fsPanel == 1) palette.primary.copy(alpha = 0.85f) else Color(0x66000000))
                                                .border(0.7.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                                .clickable {
                                                    fsPanel = if (fsPanel == 1) 0 else 1
                                                    controlsVisible = false
                                                }
                                                .padding(horizontal = 11.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                                contentDescription = "Up Next",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Up Next",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (fsPanel == 2) palette.primary.copy(alpha = 0.85f) else Color(0x66000000))
                                                .border(0.7.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                                .clickable {
                                                    fsPanel = if (fsPanel == 2) 0 else 2
                                                    controlsVisible = false
                                                }
                                                .padding(horizontal = 11.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                                contentDescription = "Comments",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (cleanFsCmt.isNotBlank()) cleanFsCmt else "Comments",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onToggleFullscreen),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                            contentDescription = "Fullscreen",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            // YouTube Screen Lock state — sleek unlock pill
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xD9000000))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                    .clickable { controlsLocked = false }
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = "Unlock", tint = Color.White, modifier = Modifier.size(18.dp))
                                Text("Screen locked · Tap to unlock", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                            }
                        }
                    }
                }

                // Single permanent progress bar — flush bottom edge in portrait, safely inset & centered in fullscreen
                if (playback.errorMessage == null && !controlsLocked && fsPanel == 0 && (!isFullscreen || controlsVisible || isScrubbing)) {
                    val displayedPosMs = if (isScrubbing) scrubPositionMs.toLong() else playback.positionMs
                    val deltaSec = ((displayedPosMs - playback.positionMs) / 1000L)
                    val deltaText = if (isScrubbing && deltaSec != 0L) {
                        val sign = if (deltaSec > 0) "+" else "-"
                        val absSec = kotlin.math.abs(deltaSec)
                        " ($sign${absSec / 60}:${"%02d".format(absSec % 60)})"
                    } else ""

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .then(
                                if (isFullscreen) {
                                    Modifier
                                        .navigationBarsPadding()
                                        .displayCutoutPadding()
                                        .padding(horizontal = 20.dp, vertical = 10.dp)
                                } else Modifier
                            )
                    ) {
                        if (isScrubbing) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(bottom = 18.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xDD000000))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${formatTimeMs(displayedPosMs)}$deltaText / ${formatTimeMs(playback.durationMs)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                        }

                        YouTubeRedScrubber(
                            value = if (isScrubbing) scrubPositionMs else playback.positionMs.toFloat(),
                            valueRange = 0f..ytDur.toFloat(),
                            bufferedFraction = ytBufFrac,
                            showThumb = controlsVisible || isScrubbing,
                            interactive = controlsVisible || isScrubbing,
                            flushBottom = !isFullscreen,
                            onValueChange = { newVal ->
                                isScrubbing = true
                                scrubPositionMs = newVal
                            },
                            onValueChangeFinished = {
                                val targetMs = scrubPositionMs.toLong().coerceIn(0L, ytDur)
                                isScrubbing = false
                                onSeekTo(targetMs)
                            }
                        )
                    }
                }

                // Fullscreen right-side slide-in drawer for Up Next & Mini Comments
                androidx.compose.animation.AnimatedVisibility(
                    visible = isFullscreen && fsPanel != 0,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier.fillMaxSize().zIndex(4f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x66000000))
                            .clickable { fsPanel = 0 }
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = isFullscreen && fsPanel != 0,
                    enter = slideInHorizontally(tween(240)) { it } + fadeIn(tween(180)),
                    exit = slideOutHorizontally(tween(200)) { it } + fadeOut(tween(140)),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .zIndex(5f)
                ) {
                    if (fsPanel == 1) {
                        Column(
                            modifier = Modifier
                                .width(340.dp)
                                .fillMaxHeight()
                                .background(Color(0xEC0F0F12))
                                .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                                .navigationBarsPadding()
                                .displayCutoutPadding()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .clickable(enabled = false) {}
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Up Next",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .clickable(onClick = onShuffleUpNext),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = "Shuffle queue",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .clickable { fsPanel = 0 },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close panel",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(playback.relatedVideos, key = { "fs_up_${it.videoId}" }) { rel ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(G2SquircleShape(12.dp))
                                            .clickable {
                                                onPlayRelated(rel)
                                                fsPanel = 0
                                            }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(116.dp)
                                                .aspectRatio(16f / 9f)
                                                .clip(G2SquircleShape(10.dp))
                                                .background(Color.White.copy(alpha = 0.08f))
                                        ) {
                                            AsyncImage(
                                                model = rel.thumbnailUrl,
                                                contentDescription = rel.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (rel.durationText.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(4.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(Color(0xCC000000))
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = rel.durationText,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rel.title,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = rel.channelName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.7f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val promptFsSignIn: (String) -> Unit = { reason ->
                            overlayHost.showDialog(
                                title = "Sign in required",
                                confirmLabel = "Sign In",
                                dismissLabel = "Cancel",
                                onConfirm = {
                                    overlayHost.dismiss()
                                    onRequestSignIn()
                                }
                            ) {
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(360.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                                .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                                .displayCutoutPadding()
                                .clickable(enabled = false) {}
                        ) {
                            YouTubeCommentsPanel(
                                commentsState = latestCommentsState,
                                isSignedIn = isSignedIn,
                                onClose = { fsPanel = 0 },
                                onSwitchSort = onSwitchCommentSort,
                                onLoadMore = onLoadMoreComments,
                                onRetry = { onLoadComments(video.videoId) },
                                onToggleReplies = onToggleCommentReplies,
                                onToggleLikeComment = onToggleLikeComment,
                                onPostComment = onPostComment,
                                onRequestSignIn = promptFsSignIn
                            )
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
                        LiquidPillButton(
                            label = "Retry Stream",
                            icon = Icons.Rounded.Refresh,
                            active = true,
                            onClick = onRetry,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            if (!isFullscreen) {
                var lowerTab by remember(video.videoId) { mutableStateOf(0) } // 0=Up Next, 1=Comments, 2=Lyrics
                LaunchedEffect(lowerTab, video.videoId) {
                    if (lowerTab == 2 && playback.lyricsResult == null && !playback.isLyricsLoading) {
                        onLoadLyrics()
                    }
                }
                val upNextItems = if (!(playback.isRelatedLoading && playback.relatedVideos.isEmpty())) {
                    playback.relatedVideos
                } else emptyList()
                var titleExpanded by remember(video.videoId) { mutableStateOf(false) }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                WindowedLazyList(
                    items = upNextItems,
                    itemKey = { "upnext_${it.videoId}" },
                    state = upNextWindowedState,
                    layoutMode = upNextLayoutMode,
                    gridColumns = 2,
                    gridHorizontalSpacing = 12.dp,
                    estimatedListItemHeightDp = 86,
                    estimatedGridRowHeightDp = 166,
                    headerCount = 4,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .topScrollFadingEdge(upNextScrolled),
                    headerContent = {
                    // 1. Clean expandable title + subtle views/quality meta + borderless favorite button
                    item(key = "meta") {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { titleExpanded = !titleExpanded }
                            ) {
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = if (titleExpanded) Int.MAX_VALUE else 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaLine = listOf(video.viewCountText, playback.selectedQuality?.label ?: "")
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                if (metaLine.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (titleExpanded) metaLine else "$metaLine  ·  more",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isFavorite) palette.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
                                    .clickable { onToggleFavorite(video) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFavorite) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // 2. Clean Channel row (Avatar + Name + high-contrast Subscribe pill + Notification bell)
                    item(key = "channel_row") {
                        val effectiveChannelId = playback.resolvedStream?.channelId?.ifBlank { video.channelId } ?: video.channelId
                        val promptSignIn: (String) -> Unit = { reason ->
                            overlayHost.showDialog(
                                title = "Sign in required",
                                confirmLabel = "Sign In",
                                dismissLabel = "Cancel",
                                onConfirm = {
                                    overlayHost.dismiss()
                                    onRequestSignIn()
                                }
                            ) {
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        val chInitial = video.channelName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (onOpenChannel != null) {
                                            Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onOpenChannel(effectiveChannelId, video.channelName) }
                                        } else Modifier
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(palette.primary.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!video.channelAvatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = video.channelAvatarUrl,
                                            contentDescription = video.channelName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = chInitial,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = palette.primary
                                        )
                                    }
                                }
                                Text(
                                    text = video.channelName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSubscribed) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.onBackground)
                                    .clickable {
                                        if (isSignedIn) onToggleSubscribe(effectiveChannelId, video.channelName)
                                        else promptSignIn("Sign in with your YouTube account to subscribe to channels.")
                                    }
                                    .padding(horizontal = 15.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isSubscribed) "Subscribed" else "Subscribe",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isSubscribed) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.background
                                )
                            }

                            if (isSubscribed) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable {
                                            if (isSignedIn) onToggleNotification(effectiveChannelId, video.channelName)
                                            else promptSignIn("Sign in with your YouTube account to manage channel notifications.")
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isNotified) Icons.Rounded.NotificationsActive else Icons.Outlined.Notifications,
                                        contentDescription = if (isNotified) "Notifications On" else "Notifications Off",
                                        tint = if (isNotified) palette.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 3. Single sleek tonal action strip with grouped Like | Dislike capsule
                    item(key = "actions") {
                        val promptSignIn: (String) -> Unit = { reason ->
                            overlayHost.showDialog(
                                title = "Sign in required",
                                confirmLabel = "Sign In",
                                dismissLabel = "Cancel",
                                onConfirm = {
                                    overlayHost.dismiss()
                                    onRequestSignIn()
                                }
                            ) {
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        val baseLikeCount = playback.resolvedStream?.likeCount ?: -1L
                        val displayLikeCount = if (baseLikeCount >= 0L) baseLikeCount + if (isLiked) 1L else 0L else -1L
                        val formattedLikeCount = formatCompactCount(displayLikeCount)
                        val baseDislikeCount = playback.dislikeCount
                        val displayDislikeCount = if (baseDislikeCount >= 0L) baseDislikeCount + if (isDisliked) 1L else 0L else -1L
                        val formattedDislikeCount = formatCompactCount(displayDislikeCount)

                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalFadingEdge(startFade = 6.dp, endFade = 24.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Grouped Like | Dislike capsule (YouTube signature control)
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clickable {
                                                if (isSignedIn) onToggleLike(video)
                                                else promptSignIn("Sign in with your YouTube account to like videos.")
                                            }
                                            .padding(start = 13.dp, end = 11.dp, top = 8.dp, bottom = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isLiked) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                                            contentDescription = "Like",
                                            tint = if (isLiked) palette.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        if (formattedLikeCount.isNotEmpty()) {
                                            Text(
                                                text = formattedLikeCount,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (isLiked) palette.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(18.dp)
                                            .background(Color.White.copy(alpha = 0.16f))
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clickable {
                                                if (isSignedIn) onToggleDislike(video)
                                                else promptSignIn("Sign in with your YouTube account to dislike videos.")
                                            }
                                            .padding(start = 11.dp, end = 13.dp, top = 8.dp, bottom = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isDisliked) Icons.Rounded.ThumbDown else Icons.Outlined.ThumbDown,
                                            contentDescription = "Dislike",
                                            tint = if (isDisliked) palette.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        if (formattedDislikeCount.isNotEmpty()) {
                                            Text(
                                                text = formattedDislikeCount,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                                color = if (isDisliked) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            item { ActionPill(Icons.Rounded.Share, "Share") { onShare(video) } }
                            item { ActionPill(Icons.Rounded.Headphones, if (playback.isAudioOnlyMode) "Video" else "Audio", playback.isAudioOnlyMode) { onToggleAudioOnly(!playback.isAudioOnlyMode) } }
                            item {
                                AnchoredActionPill(Icons.AutoMirrored.Rounded.PlaylistAdd, "Save") { anchor ->
                                    val actions = buildList {
                                        add(
                                            GlassPopupAction(
                                                label = "+ New Playlist",
                                                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                                tint = palette.primary,
                                                onClick = { onCreateQuickPlaylist("My Mix #${localPlaylists.size + 1}", video) }
                                            )
                                        )
                                        localPlaylists.forEach { pl ->
                                            add(
                                                GlassPopupAction(
                                                    label = "${pl.name} (${pl.videos.size})",
                                                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                                    tint = Color.White,
                                                    onClick = { onAddToPlaylist(pl.id, video) }
                                                )
                                            )
                                        }
                                    }
                                    overlayHost.showPopup(anchor, actions)
                                }
                            }
                            item { ActionPill(Icons.Rounded.PictureInPictureAlt, "PiP", onClick = onEnterPip) }
                            item { ActionPill(Icons.Rounded.Download, "Download", onClick = onDownload) }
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
                                        listOf(0.25f, 0.5f, 0.75f, 0.85f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f, 4.0f).map { spd ->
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
                            item { ActionPill(Icons.Rounded.Equalizer, "EQ", eqState.enabled) { onOpenEqualizer() } }
                            item {
                                ActionPill(Icons.Rounded.RecordVoiceOver, "Karaoke", vocalRemoverEnabled) {
                                    onToggleVocalRemover(!vocalRemoverEnabled)
                                }
                            }
                            item {
                                ActionPill(Icons.Rounded.Nightlight, "Slowed+Rev", playback.slowedReverbActive) {
                                    onToggleSlowedReverb()
                                }
                            }
                            item {
                                val spLabel = when (spatialAudioMode) {
                                    SpatialAudioMode.OFF -> "Spatial"
                                    SpatialAudioMode.STUDIO -> "Studio"
                                    SpatialAudioMode.CINEMA -> "Cinema"
                                }
                                ActionPill(Icons.Rounded.SpatialAudio, spLabel, spatialAudioMode != SpatialAudioMode.OFF) {
                                    onCycleSpatialAudio()
                                }
                            }
                            item {
                                ActionPill(Icons.Rounded.Hearing, "Skip Silence", skipSilenceEnabled) {
                                    onToggleSkipSilence(!skipSilenceEnabled)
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
                        }
                    }

                    // 4. Sleek underline tab bar (Up Next / Comments · N / Lyrics) + compact Grid/List toggle
                    item(key = "player_lower_tabs") {
                        val cleanCmtCount = commentsState.totalCountText
                            .replace(Regex("(?i)\\s*comments?"), "")
                            .trim()
                        val tabLabels = listOf(
                            "Up Next",
                            if (cleanCmtCount.isNotBlank()) "Comments · $cleanCmtCount" else "Comments",
                            "Lyrics"
                        )
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    tabLabels.forEachIndexed { idx, label ->
                                        val active = lowerTab == idx
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clickable { lowerTab = idx }
                                                .padding(top = 4.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.height(7.dp))
                                            Box(
                                                modifier = Modifier
                                                    .width(if (active) 28.dp else 0.dp)
                                                    .height(2.5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (active) palette.primary else Color.Transparent)
                                            )
                                        }
                                    }
                                }
                                if (lowerTab == 0) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.08f))
                                                .clickable(onClick = onShuffleUpNext),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shuffle,
                                                contentDescription = "Shuffle queue",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.08f))
                                                .clickable(onClick = onToggleUpNextLayout),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (upNextGridMode) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                                contentDescription = if (upNextGridMode) "Switch to list" else "Switch to grid",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.10f))
                            )
                        }
                    }

                    },
                    footerContent = {
                        if (playback.isRelatedLoading && playback.relatedVideos.isEmpty()) {
                            items(4, key = { "upnext_skel_$it" }) {
                                ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(76.dp), cornerRadius = 14.dp)
                            }
                        }
                    },
                    gridItemContent = { rel, itemMod ->
                        Column(
                            modifier = itemMod
                                .clip(G2SquircleShape(14.dp))
                                .clickable { onPlayRelated(rel) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9.2f)
                                    .clip(G2SquircleShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                            ) {
                                AsyncImage(
                                    model = rel.thumbnailUrl,
                                    contentDescription = rel.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (rel.durationText.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(5.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xCC000000))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = rel.durationText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = rel.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = rel.channelName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    listItemContent = { rel ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(G2SquircleShape(14.dp))
                                .clickable { onPlayRelated(rel) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(136.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(G2SquircleShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                            ) {
                                AsyncImage(
                                    model = rel.thumbnailUrl,
                                    contentDescription = rel.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (rel.durationText.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(5.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xCC000000))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = rel.durationText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f).padding(top = 2.dp)) {
                                Text(
                                    text = rel.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = listOf(rel.channelName, rel.viewCountText)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable { onRemoveFromQueue(rel.videoId) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove from queue",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                )

                // Fixed full-height YouTube-style Comments panel directly below the 16:9 video
                androidx.compose.animation.AnimatedVisibility(
                    visible = lowerTab == 1,
                    enter = slideInVertically(tween(240)) { it } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(140)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    val promptCommentSignIn: (String) -> Unit = { reason ->
                        overlayHost.showDialog(
                            title = "Sign in required",
                            confirmLabel = "Sign In",
                            dismissLabel = "Cancel",
                            onConfirm = {
                                overlayHost.dismiss()
                                onRequestSignIn()
                            }
                        ) {
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    YouTubeCommentsPanel(
                        commentsState = latestCommentsState,
                        isSignedIn = isSignedIn,
                        onClose = { lowerTab = 0 },
                        onSwitchSort = onSwitchCommentSort,
                        onLoadMore = onLoadMoreComments,
                        onRetry = { onLoadComments(video.videoId) },
                        onToggleReplies = onToggleCommentReplies,
                        onToggleLikeComment = onToggleLikeComment,
                        onPostComment = onPostComment,
                        onRequestSignIn = promptCommentSignIn
                    )
                }

                // Fixed full-height Lyrics panel directly below the 16:9 video
                androidx.compose.animation.AnimatedVisibility(
                    visible = lowerTab == 2,
                    enter = slideInVertically(tween(240)) { it } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(140)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .navigationBarsPadding()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(38.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Lyrics",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable { lowerTab = 0 },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close lyrics",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color.White.copy(alpha = 0.08f))
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            SyncedLyricsSheetContent(
                                playbackFlow = playbackFlow,
                                onSeekTo = onSeekTo
                            )
                        }
                    }
                }
                } // end lower Box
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
    var originInWindow by remember { mutableStateOf(Offset.Zero) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .onGloballyPositioned { coords ->
                val p = coords.positionInWindow()
                originInWindow = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height)
            }
            .clip(CircleShape)
            .background(if (active) palette.primary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
            .clickable { onClick(originInWindow) }
            .padding(horizontal = 13.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) palette.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = if (active) palette.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun ActionPill(icon: ImageVector, label: String, active: Boolean = false, onClick: () -> Unit) {
    val palette = LocalDynamicPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) palette.primary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) palette.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = if (active) palette.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun SleepTimerSheetContent(sleepState: SleepTimerState, manager: SleepTimerManager, onDismiss: () -> Unit) {
    val palette = LocalDynamicPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(15, 30, 45, 60).forEach { mins ->
            LiquidListItemContainer(
                cornerRadius = PlayTubeTokens.RowRadius,
                liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                onClick = { manager.startMinutes(mins); onDismiss() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("$mins minutes", color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(14.dp))
            }
        }
        LiquidListItemContainer(
            cornerRadius = PlayTubeTokens.RowRadius,
            liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
            onClick = { manager.enableEndOfVideo(); onDismiss() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("End of current video", color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(14.dp))
        }
        if (sleepState.active) {
            LiquidListItemContainer(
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
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(width = 62.dp, height = 38.dp).clip(G2SquircleShape(10.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(video.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(video.channelName, style = MaterialTheme.typography.bodySmall, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LiquidIconButton(onClick = { onToggleFavorite(video) }, size = 34.dp, active = isFavorite, useLiveBackdrop = true) {
                    Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Fav", tint = if (isFavorite) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                LiquidIconButton(onClick = onTogglePlayPause, size = 34.dp, active = true, useLiveBackdrop = true) {
                    Icon(if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause", tint = palette.primary, modifier = Modifier.size(19.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                LiquidIconButton(onClick = onClose, size = 32.dp, useLiveBackdrop = true) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                }
            }
            Box(modifier = Modifier.fillMaxWidth(progress).height(2.5.dp).background(palette.primary))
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

private fun formatCompactCount(count: Long): String {
    if (count < 0L) return ""
    return when {
        count >= 1_000_000_000L -> formatScaledCount(count / 1_000_000_000.0, "B")
        count >= 1_000_000L -> formatScaledCount(count / 1_000_000.0, "M")
        count >= 1_000L -> formatScaledCount(count / 1_000.0, "K")
        else -> count.toString()
    }
}

private fun formatScaledCount(value: Double, suffix: String): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    return if (rounded >= 10.0 || rounded % 1.0 == 0.0) {
        "${rounded.toLong()}$suffix"
    } else {
        "${"%.1f".format(java.util.Locale.US, rounded)}$suffix"
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
private enum class VideoResizeOption(val label: String, val resizeMode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    CROP("Crop", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    FILL("Fill", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    FIT_WIDTH("Fit Width", AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH),
    FIT_HEIGHT("Fit Height", AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT);

    fun next(): VideoResizeOption {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

@Composable
private fun SuvoVideoOverlayPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(shape)
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.28f))
                )
            )
            .border(
                0.9.dp,
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.10f))
                ),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(16.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun YouTubeRedScrubber(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    bufferedFraction: Float,
    showThumb: Boolean = true,
    interactive: Boolean = true,
    flushBottom: Boolean = true,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ytRed = Color(0xFFFF0033)
    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val thumbScale by animateFloatAsState(
        targetValue = when {
            dragging -> 1.4f
            showThumb -> 1f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "ytThumbScale"
    )
    val trackHeightDp = when {
        dragging -> 4.5.dp
        showThumb -> 3.dp
        else -> 2.5.dp
    }
    val thumbPx = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }
    val gestureMod = if (interactive) {
        Modifier
            .pointerInput(valueRange) {
                detectTapGestures { pos ->
                    val frac = (pos.x / widthPx).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                    onValueChangeFinished()
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false; onValueChangeFinished() },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + frac * span)
                    }
                )
            }
    } else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (flushBottom) 22.dp else 28.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .then(gestureMod),
        contentAlignment = if (flushBottom) Alignment.BottomStart else Alignment.CenterStart
    ) {
        // Permanent track (flush bottom in portrait, safely centered in fullscreen)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeightDp)
                .then(if (!flushBottom) Modifier.clip(CircleShape) else Modifier)
                .background(Color.White.copy(alpha = if (showThumb) 0.30f else 0.24f))
        ) {
            if (bufferedFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(bufferedFraction.coerceIn(0f, 1f))
                        .height(trackHeightDp)
                        .background(Color.White.copy(alpha = if (showThumb) 0.58f else 0.48f))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(trackHeightDp)
                    .background(ytRed)
            )
        }
        // Signature YouTube red thumb dot — grows right on the exact same bar when controls show
        Box(
            modifier = Modifier
                .offset {
                    val x = (fraction * widthPx - thumbPx / 2f).coerceIn(0f, (widthPx - thumbPx).coerceAtLeast(0f))
                    val y = if (flushBottom) with(this) { 4.5.dp.roundToPx() } else 0
                    IntOffset(x.roundToInt(), y)
                }
                .size(12.dp)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                    alpha = thumbScale.coerceIn(0f, 1f)
                }
                .clip(CircleShape)
                .background(ytRed)
        )
    }
}

@Composable
private fun SyncedLyricsSheetContent(
    playbackFlow: StateFlow<PlaybackUiState>,
    onSeekTo: (Long) -> Unit
) {
    val playback by playbackFlow.collectAsState()
    val palette = LocalDynamicPalette.current
    val lyrics = playback.lyricsResult
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when {
            playback.isLyricsLoading -> {
                repeat(6) {
                    ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(20.dp), cornerRadius = 8.dp)
                }
            }
            lyrics == null -> {
                Text(
                    text = "No synced lyrics found for this track.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            lyrics.isSynced -> {
                val activeIdx = lyrics.syncedLines.indexOfLast { it.timeMs <= playback.positionMs + 300L }
                lyrics.syncedLines.forEachIndexed { idx, line ->
                    val isCurrent = idx == activeIdx
                    Text(
                        text = line.text,
                        style = if (isCurrent) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                        color = if (isCurrent) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCurrent) palette.primary.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable { onSeekTo(line.timeMs) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
            else -> {
                Text(
                    text = lyrics.plainLyrics,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
