package com.suvo.playtube

import android.Manifest
import android.app.PictureInPictureParams
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.widget.Toast
import com.suvo.playtube.ui.theme.BeatGlowLayer
import com.suvo.playtube.ui.theme.LocalBeatGlow
import com.suvo.playtube.ui.theme.rememberAudioBeatGlowState
import androidx.compose.runtime.LaunchedEffect
import android.graphics.drawable.Icon
import android.content.IntentFilter
import android.content.Context
import android.content.BroadcastReceiver
import android.app.RemoteAction
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.UiThemeStyle
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.player.PlaybackService
import com.suvo.playtube.ui.screens.DownloadsScreen
import com.suvo.playtube.ui.screens.HomeScreen
import com.suvo.playtube.ui.screens.MiniPlayerBar
import com.suvo.playtube.ui.EqualizerActivity
import com.suvo.playtube.ui.screens.PlayerScreen
import com.suvo.playtube.ui.screens.SettingsScreen
import com.suvo.playtube.ui.screens.WebSignInScreen
import com.suvo.playtube.ui.theme.BlurredArtworkBackdrop
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalOverlayHost
import com.suvo.playtube.ui.theme.LocalLiquidGlassBlur
import com.suvo.playtube.ui.theme.LocalAmbientBackdrop
import com.suvo.playtube.ui.theme.LocalScreenBackdrop
import com.suvo.playtube.ui.theme.LocalUiThemeStyle
import com.suvo.playtube.ui.theme.OverlayHostState
import com.suvo.playtube.ui.theme.PlayTubeTheme
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.RootGlassSheetHost
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.rememberThumbnailDynamicPalette
import com.suvo.playtube.viewmodel.PlayTubeViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: PlayTubeViewModel by viewModels()
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_PIP_AUDIO -> {
                    viewModel.toggleAudioOnly(true)
                    if (!viewModel.playbackState.value.isPlaying) {
                        viewModel.playerController.togglePlayPause()
                    }
                    // Dismiss PiP cleanly while keeping background audio running
                    moveTaskToBack(true)
                }
                ACTION_PIP_PLAY_PAUSE -> {
                    viewModel.playerController.togglePlayPause()
                    updatePipParamsIfInPip()
                }
                ACTION_PIP_HEART -> {
                    viewModel.playbackState.value.currentVideo?.let { cur ->
                        viewModel.toggleFavorite(cur)
                    }
                    updatePipParamsIfInPip()
                }
            }
        }
    }

    private val recordAudioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setBeatSync(true)
        } else {
            viewModel.setBeatSync(false)
            Toast.makeText(
                this,
                "Beat Sync needs the audio permission to analyze the music (nothing is recorded).",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        bindMediaSession()
        ContextCompat.registerReceiver(
            this,
            pipActionReceiver,
            IntentFilter().apply {
                addAction(ACTION_PIP_AUDIO)
                addAction(ACTION_PIP_PLAY_PAUSE)
                addAction(ACTION_PIP_HEART)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            val homeState by viewModel.homeState.collectAsState()
            val playback by viewModel.playbackState.collectAsState()
            val eqState by viewModel.equalizerState.collectAsState()
            val sleepState by viewModel.sleepTimerState.collectAsState()
            val downloads by viewModel.downloads.collectAsState()
            val favorites by viewModel.favorites.collectAsState()
            val localPlaylists by viewModel.localPlaylists.collectAsState()
            val ytPlaylists by viewModel.ytPlaylists.collectAsState()
            val history by viewModel.watchHistory.collectAsState()
            val recentSearches by viewModel.recentSearches.collectAsState()
            val likedVideoIds by viewModel.likedVideoIds.collectAsState()
            val dislikedVideoIds by viewModel.dislikedVideoIds.collectAsState()
            val subscribedChannelKeys by viewModel.subscribedChannelKeys.collectAsState()
            val notifiedChannelKeys by viewModel.notifiedChannelKeys.collectAsState()
            val commentsState by viewModel.commentsState.collectAsState()
            val playerExpanded by viewModel.isPlayerExpanded.collectAsState()
            val showWebSignIn by viewModel.showWebSignIn.collectAsState()

            var isFullscreen by remember { mutableStateOf(false) }
            var selectedTab by remember { mutableIntStateOf(0) }
            val favoriteIds = remember(favorites) { favorites.map { it.videoId }.toSet() }
            LaunchedEffect(playback.isPlaying, playback.currentVideo?.videoId, favoriteIds) {
                updatePipParamsIfInPip()
            }
            val overlayHost = remember { OverlayHostState() }

            val beatGlow = rememberAudioBeatGlowState(
                owner = "main",
                beatSyncEnabled = settings.beatSyncEnabled,
                isPlaying = playback.isPlaying,
                currentVideoId = playback.currentVideo?.videoId,
                audioSessionId = viewModel.playerController.exoPlayer.audioSessionId,
                beatAnalyzer = viewModel.playerController.beatAnalyzer,
                onPermissionMissing = { viewModel.setBeatSync(false) }
            )
            val screenBackdrop = rememberLayerBackdrop {
                drawRect(Color(0xFF0A0A0D))
                drawContent()
            }

            // Proper Back Press Handling — NEVER closes app while sheet/signin/fullscreen/player/search/other-tab is open!
            val canHandleBack = overlayHost.isShowing ||
                showWebSignIn ||
                isFullscreen ||
                (playerExpanded && playback.currentVideo != null) ||
                homeState.isSearchActive ||
                selectedTab != 0

            BackHandler(enabled = canHandleBack) {
                when {
                    overlayHost.isShowing -> overlayHost.dismiss()
                    showWebSignIn -> viewModel.closeWebSignIn()
                    isFullscreen -> {
                        isFullscreen = false
                        applyFullscreen(false)
                    }
                    playerExpanded && playback.currentVideo != null -> viewModel.setPlayerExpanded(false)
                    homeState.isSearchActive -> viewModel.toggleInlineSearch(false)
                    selectedTab != 0 -> selectedTab = 0
                }
            }

            val activeThumbnail = playback.currentVideo?.thumbnailUrl
                ?: homeState.videos.firstOrNull()?.thumbnailUrl
            val dynamicPalette = rememberThumbnailDynamicPalette(
                thumbnailUrl = activeThumbnail,
                enabled = settings.dynamicThumbnailUi
            )

            PlayTubeTheme(
                style = settings.uiThemeStyle,
                dynamicPalette = dynamicPalette,
                dynamicEnabled = settings.dynamicThumbnailUi
            ) {
                CompositionLocalProvider(
                    LocalScreenBackdrop provides screenBackdrop,
                    LocalLiquidGlassBlur provides settings.liquidGlassBlur,
                    LocalOverlayHost provides overlayHost,
                    LocalBeatGlow provides beatGlow
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // z0: Captured Backdrop Content Layer (all floating Liquid Glass surfaces are SIBLINGS of this Box!)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .layerBackdrop(screenBackdrop)
                        ) {
                            val playerTransitionState = remember { MutableTransitionState(false) }
                            playerTransitionState.targetState = playerExpanded && playback.currentVideo != null
                            val isPlayerFullyExpanded = playerTransitionState.isIdle && playerTransitionState.currentState

                            val mainAmbientBackdrop = rememberLayerBackdrop {
                                drawRect(Color(0xFF0A0A0D))
                                drawContent()
                            }
                            // Static artwork backdrop sampled by scrolling list items (no per-beat invalidation).
                            Box(modifier = Modifier.fillMaxSize().layerBackdrop(mainAmbientBackdrop)) {
                                if (!isPlayerFullyExpanded) {
                                    BlurredArtworkBackdrop(
                                        thumbnailUrl = activeThumbnail,
                                        enabled = settings.dynamicThumbnailUi
                                    )
                                }
                            }
                            // Beat glow stays visible behind every screen and inside screenBackdrop for floating glass bars.
                            if (!isPlayerFullyExpanded) {
                                BeatGlowLayer()
                            }

                            CompositionLocalProvider(LocalAmbientBackdrop provides mainAmbientBackdrop) {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    val dir = if (targetState > initialState) 1 else -1
                                    (slideInHorizontally(tween(300)) { dir * it / 5 } + fadeIn(tween(260))) togetherWith
                                        (slideOutHorizontally(tween(240)) { -dir * it / 5 } + fadeOut(tween(200)))
                                },
                                label = "tabTransition",
                                modifier = Modifier.fillMaxSize()
                            ) { tab ->
                                when (tab) {
                                    0 -> HomeScreen(
                                        state = homeState,
                                        layoutMode = settings.feedLayoutMode,
                                        searchLayoutMode = settings.searchLayoutMode,
                                        isSignedIn = settings.isSignedIn,
                                        userAvatarUrl = settings.userAvatarUrl,
                                        favoriteIds = favoriteIds,
                                        recentSearches = recentSearches,
                                        onSelectChip = { viewModel.refreshHome(it) },
                                        onToggleLayout = {
                                            val next = if (settings.feedLayoutMode == FeedLayoutMode.GRID) FeedLayoutMode.LIST else FeedLayoutMode.GRID
                                            viewModel.setFeedLayoutMode(next)
                                        },
                                        onToggleSearchLayout = {
                                            val next = if (settings.searchLayoutMode == FeedLayoutMode.GRID) FeedLayoutMode.LIST else FeedLayoutMode.GRID
                                            viewModel.setSearchLayoutMode(next)
                                        },
                                        onToggleSearch = viewModel::toggleInlineSearch,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onSubmitSearch = viewModel::submitSearch,
                                        onPullRefresh = { viewModel.refreshHome(isPullRefresh = true) },
                                        onLoadMore = { viewModel.loadMoreHome() },
                                        onLoadMoreForYou = { viewModel.loadMoreForYou() },
                                        onLoadMoreSearch = { viewModel.loadMoreSearch() },
                                        onChannelClick = { viewModel.openSubscribedChannel(it) },
                                        onOpenSignIn = { viewModel.openWebSignIn() },
                                        onVideoClick = { viewModel.playVideo(it, expandPlayer = true) },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onPlayAudioClick = {
                                            viewModel.playVideo(it, expandPlayer = false)
                                            viewModel.toggleAudioOnly(true)
                                        },
                                        onShareClick = { shareVideo(it) },
                                        onDownloadClick = { viewModel.downloadVideo(it) }
                                    )
                                    1 -> DownloadsScreen(
                                        favorites = favorites,
                                        localPlaylists = localPlaylists,
                                        youtubePlaylists = ytPlaylists,
                                        downloads = downloads,
                                        history = history,
                                        onPlayVideo = { viewModel.playVideo(it, expandPlayer = true) },
                                        onPlayPlaylist = { viewModel.playPlaylist(it, 0) },
                                        onPlayPlaylistAt = { vids, idx -> viewModel.playPlaylist(vids, idx) },
                                        onPlayYoutubePlaylist = { viewModel.playYoutubePlaylist(it) },
                                        onRemoveFavorite = viewModel::toggleFavorite,
                                        onCreatePlaylist = { viewModel.createPlaylist(it) },
                                        onRenamePlaylist = viewModel::renamePlaylist,
                                        onRemoveFromPlaylist = viewModel::removeVideoFromPlaylist,
                                        onDeletePlaylist = viewModel::deletePlaylist,
                                        onDeleteDownload = viewModel::removeDownload
                                    )
                                    else -> SettingsScreen(
                                        settings = settings,
                                        onOpenSignIn = { viewModel.openWebSignIn() },
                                        onSwitchToGuest = { viewModel.signOutToGuest() },
                                        onSelectUiStyle = viewModel::setUiStyle,
                                        onToggleDynamicTheme = viewModel::setDynamicThumbnailUi,
                                        onToggleLiquidGlassBlur = viewModel::setLiquidGlassBlur,
                                        onToggleBeatSync = { enable ->
                                            if (!enable) {
                                                viewModel.setBeatSync(false)
                                            } else if (ContextCompat.checkSelfPermission(
                                                    this@MainActivity, Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                            ) {
                                                viewModel.setBeatSync(true)
                                            } else {
                                                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        },
                                        onToggleBackgroundPlay = viewModel::setBackgroundPlay,
                                        onToggleAutoPip = viewModel::setAutoPip,
                                        onSelectQuality = viewModel::setPreferredQuality
                                    )
                                }
                            }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visibleState = playerTransitionState,
                                enter = slideInVertically(tween(340)) { it } + fadeIn(tween(240)),
                                exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(200))
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    val curVid = playback.currentVideo
                                    val curChannelId = playback.resolvedStream?.channelId?.ifBlank { curVid?.channelId.orEmpty() }.orEmpty()
                                    val curChannelKey = viewModel.channelKey(curChannelId, curVid?.channelName.orEmpty())
                                    PlayerScreen(
                                        exoPlayer = viewModel.playerController.exoPlayer,
                                        playback = playback,
                                        eqState = eqState,
                                        sleepState = sleepState,
                                        sleepManager = viewModel.playerController.sleepTimerManager,
                                        isSignedIn = settings.isSignedIn,
                                        isFavorite = curVid?.videoId in favoriteIds,
                                        isLiked = curVid?.videoId in likedVideoIds,
                                        isDisliked = curVid?.videoId in dislikedVideoIds,
                                        isSubscribed = curChannelKey in subscribedChannelKeys || (curChannelId.isNotBlank() && curChannelId in subscribedChannelKeys),
                                        isNotified = curChannelKey in notifiedChannelKeys || (curChannelId.isNotBlank() && curChannelId in notifiedChannelKeys),
                                        localPlaylists = localPlaylists,
                                        isFullscreen = isFullscreen,
                                        dynamicThumbnailUi = settings.dynamicThumbnailUi,
                                        upNextLayoutMode = settings.upNextLayoutMode,
                                        onToggleUpNextLayout = {
                                            val next = if (settings.upNextLayoutMode == FeedLayoutMode.GRID) FeedLayoutMode.LIST else FeedLayoutMode.GRID
                                            viewModel.setUpNextLayoutMode(next)
                                        },
                                        onToggleFullscreen = {
                                            isFullscreen = !isFullscreen
                                            applyFullscreen(isFullscreen)
                                        },
                                        onCollapse = {
                                            if (isFullscreen) {
                                                isFullscreen = false
                                                applyFullscreen(false)
                                            }
                                            viewModel.setPlayerExpanded(false)
                                        },
                                        onRetry = { viewModel.playerController.retryCurrent() },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onToggleLike = viewModel::toggleLike,
                                        onToggleDislike = viewModel::toggleDislike,
                                        onToggleSubscribe = viewModel::toggleSubscribe,
                                        onToggleNotification = viewModel::toggleChannelNotification,
                                        onRequestSignIn = { viewModel.openWebSignIn() },
                                        onAddToPlaylist = viewModel::addVideoToPlaylist,
                                        onCreateQuickPlaylist = { name, vid -> viewModel.createPlaylist(name, vid) },
                                        onOpenEqualizer = { startActivity(Intent(this@MainActivity, EqualizerActivity::class.java)) },
                                        onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                                        onSeekTo = { viewModel.playerController.seekTo(it) },
                                        onSeekBy = { viewModel.playerController.seekBy(it) },
                                        onPlayPrevious = { viewModel.playerController.playPrevious() },
                                        onPlayNext = { viewModel.playerController.playNextRelated() },
                                        onToggleAudioOnly = viewModel::toggleAudioOnly,
                                        onSelectQuality = viewModel::selectQuality,
                                        onSelectSpeed = viewModel::setSpeed,
                                        onEnterPip = { enterPipNow() },
                                        onShare = { shareVideo(it) },
                                        onDownload = { viewModel.downloadCurrentVideo() },
                                        commentsState = commentsState,
                                        onLoadComments = { viewModel.loadCommentsForVideo(it) },
                                        onSwitchCommentSort = viewModel::switchCommentSort,
                                        onLoadMoreComments = viewModel::loadMoreComments,
                                        onToggleCommentReplies = viewModel::toggleCommentReplies,
                                        onToggleLikeComment = viewModel::toggleLikeComment,
                                        onPostComment = viewModel::postComment,
                                        onPlayRelated = { viewModel.playVideo(it, expandPlayer = true) }
                                    )
                                }
                            }
                        }

                        // z3: Floating Liquid Glass Mini-Player + Capsule Bottom Nav (SIBLINGS of layerBackdrop -> REAL optical refraction!)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !playerExpanded && !showWebSignIn,
                            enter = fadeIn(tween(200)),
                            exit = fadeOut(tween(150)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .zIndex(3f)
                                .navigationBarsPadding()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = playback.currentVideo != null,
                                    enter = slideInVertically { it } + fadeIn(),
                                    exit = slideOutVertically { it } + fadeOut()
                                ) {
                                    MiniPlayerBar(
                                        playback = playback,
                                        isFavorite = playback.currentVideo?.videoId in favoriteIds,
                                        onExpand = { viewModel.setPlayerExpanded(true) },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                                        onClose = { viewModel.playerController.stopAndClear() },
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }

                                PlayTubeBottomNav(selectedIndex = selectedTab, onSelect = { selectedTab = it })
                            }
                        }

                        // z5: Web Sign-In Screen
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showWebSignIn,
                            enter = slideInVertically(tween(320)) { it } + fadeIn(),
                            exit = slideOutVertically(tween(240)) { it } + fadeOut(),
                            modifier = Modifier.fillMaxSize().zIndex(5f)
                        ) {
                            WebSignInScreen(
                                onSignedIn = viewModel::onWebSignInSuccess,
                                onClose = viewModel::closeWebSignIn
                            )
                        }

                        // z10: ROOT OVERLAY HOST — Every Bottom Sheet & Dialog sits ABOVE Mini-Player & Bottom Nav with REAL Kyant Liquid Glass!
                        Box(modifier = Modifier.fillMaxSize().zIndex(10f)) {
                            RootGlassSheetHost(host = overlayHost)
                        }
                    }
                }
            }
        }
    }


    override fun onStop() {
        super.onStop()
        viewModel.playerController.flushWatchProgress()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!shared.isNullOrBlank()) {
                    viewModel.openIncomingYoutubeLink(shared)
                }
            }
            Intent.ACTION_VIEW -> {
                val url = intent.dataString
                if (!url.isNullOrBlank()) {
                    viewModel.openIncomingYoutubeLink(url)
                }
            }
        }
    }

    private fun shareVideo(video: VideoItem) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, video.title)
            putExtra(Intent.EXTRA_TEXT, "${video.title}\nhttps://youtu.be/${video.videoId}")
        }
        runCatching { startActivity(Intent.createChooser(shareIntent, "Share via")) }
    }

    private fun applyFullscreen(fullscreen: Boolean) {
        requestedOrientation = if (fullscreen) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (fullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun bindMediaSession() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
    }

    private fun buildPipParams(): PictureInPictureParams {
        val playback = viewModel.playbackState.value
        val curId = playback.currentVideo?.videoId
        val isFav = curId != null && viewModel.favorites.value.any { it.videoId == curId }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val audioAction = RemoteAction(
            Icon.createWithResource(this, R.drawable.ic_pip_audio),
            "Audio",
            "Switch to background audio",
            PendingIntent.getBroadcast(this, 701, Intent(ACTION_PIP_AUDIO).setPackage(packageName), flags)
        )
        val playPauseAction = RemoteAction(
            Icon.createWithResource(this, if (playback.isPlaying) R.drawable.ic_pip_pause else R.drawable.ic_pip_play),
            if (playback.isPlaying) "Pause" else "Play",
            if (playback.isPlaying) "Pause playback" else "Resume playback",
            PendingIntent.getBroadcast(this, 702, Intent(ACTION_PIP_PLAY_PAUSE).setPackage(packageName), flags)
        )
        val heartAction = RemoteAction(
            Icon.createWithResource(this, if (isFav) R.drawable.ic_pip_heart_filled else R.drawable.ic_pip_heart_outline),
            if (isFav) "Unfavorite" else "Favorite",
            "Toggle favorite",
            PendingIntent.getBroadcast(this, 703, Intent(ACTION_PIP_HEART).setPackage(packageName), flags)
        )

        return PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(listOf(audioAction, playPauseAction, heartAction))
            .build()
    }

    private fun updatePipParamsIfInPip() {
        if (isInPictureInPictureMode) {
            runCatching { setPictureInPictureParams(buildPipParams()) }
        }
    }

    private fun enterPipNow() {
        runCatching { enterPictureInPictureMode(buildPipParams()) }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val settings = viewModel.settings.value
        val playback = viewModel.playbackState.value
        // Auto-PiP ONLY when leaving directly from the active Video Player screen (never from Home/Library/Settings)
        if (settings.autoPipOnLeave && viewModel.isPlayerExpanded.value && playback.isPlaying && !playback.isAudioOnlyMode) {
            enterPipNow()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(pipActionReceiver) }
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onDestroy()
    }

    companion object {
        private const val ACTION_PIP_AUDIO = "com.suvo.playtube.PIP_AUDIO"
        private const val ACTION_PIP_PLAY_PAUSE = "com.suvo.playtube.PIP_PLAY_PAUSE"
        private const val ACTION_PIP_HEART = "com.suvo.playtube.PIP_HEART"
    }
}

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
private fun PlayTubeBottomNav(selectedIndex: Int, onSelect: (Int) -> Unit) {
    val style = LocalUiThemeStyle.current
    val palette = LocalDynamicPalette.current
    val tabs = listOf(
        NavTab("Home", Icons.Rounded.Home),
        NavTab("Library", Icons.Rounded.LibraryMusic),
        NavTab("Settings", Icons.Rounded.Settings)
    )

    if (style == UiThemeStyle.MATERIAL_COMPOSE) {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEachIndexed { idx, tab ->
                NavigationBarItem(
                    selected = idx == selectedIndex,
                    onClick = { onSelect(idx) },
                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                    label = { Text(tab.label) }
                )
            }
        }
    } else {
        SuvoGlassSurface(
            cornerRadius = PlayTubeTokens.PillRadius,
            elevated = true,
            useLiveBackdrop = true,
            blurRadius = 16.dp,
            lensHeight = 8.dp,
            lensAmount = 24.dp,
            liquidStyle = LiquidStyle(pressScale = 3.dp, maxDragScale = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .height(PlayTubeTokens.BottomBarHeight)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == selectedIndex
                    val tint = if (selected) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(G2SquircleShape(PlayTubeTokens.PillRadius))
                            .background(if (selected) palette.primary.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { onSelect(idx) }
                            .padding(horizontal = 22.dp, vertical = 7.dp)
                    ) {
                        Icon(imageVector = tab.icon, contentDescription = tab.label, tint = tint)
                        Text(text = tab.label, style = MaterialTheme.typography.labelSmall, color = tint)
                    }
                }
            }
        }
    }
}
