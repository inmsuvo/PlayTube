package com.suvo.playtube

import android.Manifest
import android.app.PictureInPictureParams
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.UiThemeStyle
import com.suvo.playtube.player.PlaybackService
import com.suvo.playtube.ui.screens.DownloadsScreen
import com.suvo.playtube.ui.screens.HomeScreen
import com.suvo.playtube.ui.screens.MiniPlayerBar
import com.suvo.playtube.ui.screens.PlayerScreen
import com.suvo.playtube.ui.screens.SettingsScreen
import com.suvo.playtube.ui.screens.WebSignInScreen
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalUiThemeStyle
import com.suvo.playtube.ui.theme.PlayTubeTheme
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.rememberThumbnailDynamicPalette
import com.suvo.playtube.viewmodel.PlayTubeViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: PlayTubeViewModel by viewModels()
    private var controllerFuture: ListenableFuture<MediaController>? = null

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

        setContent {
            val settings by viewModel.settings.collectAsState()
            val homeState by viewModel.homeState.collectAsState()
            val playback by viewModel.playbackState.collectAsState()
            val eqState by viewModel.equalizerState.collectAsState()
            val sleepState by viewModel.sleepTimerState.collectAsState()
            val downloads by viewModel.downloads.collectAsState()
            val playerExpanded by viewModel.isPlayerExpanded.collectAsState()
            val showWebSignIn by viewModel.showWebSignIn.collectAsState()

            var isFullscreen by remember { mutableStateOf(false) }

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
                var selectedTab by remember { mutableIntStateOf(0) }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Edge-to-edge content — NO top statusBarsPadding clipping!
                    when (selectedTab) {
                        0 -> HomeScreen(
                            state = homeState,
                            layoutMode = settings.feedLayoutMode,
                            isSignedIn = settings.isSignedIn,
                            onSelectChip = { viewModel.refreshHome(it) },
                            onToggleLayout = {
                                val next = if (settings.feedLayoutMode == FeedLayoutMode.GRID) FeedLayoutMode.LIST else FeedLayoutMode.GRID
                                viewModel.setFeedLayoutMode(next)
                            },
                            onToggleSearch = viewModel::toggleInlineSearch,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onSubmitSearch = viewModel::submitSearch,
                            onRefresh = { viewModel.refreshHome() },
                            onLoadMore = { viewModel.loadMoreHome() },
                            onOpenSignIn = { viewModel.openWebSignIn() },
                            onVideoClick = { viewModel.playVideo(it, expandPlayer = true) },
                            onPlayAudioClick = {
                                viewModel.playVideo(it, expandPlayer = false)
                                viewModel.toggleAudioOnly(true)
                            },
                            onDownloadClick = { viewModel.downloadVideo(it) }
                        )
                        1 -> DownloadsScreen(
                            downloads = downloads,
                            onPlayDownload = { viewModel.playVideo(it, expandPlayer = true) },
                            onDelete = viewModel::removeDownload
                        )
                        else -> SettingsScreen(
                            settings = settings,
                            hasOverlayPermission = Settings.canDrawOverlays(this@MainActivity),
                            onOpenWebSignIn = { viewModel.openWebSignIn() },
                            onSwitchToGuest = { viewModel.signOutToGuest() },
                            onSelectUiStyle = viewModel::setUiStyle,
                            onToggleDynamicTheme = viewModel::setDynamicThumbnailUi,
                            onToggleBackgroundPlay = viewModel::setBackgroundPlay,
                            onToggleAutoPip = viewModel::setAutoPip,
                            onSelectQuality = viewModel::setPreferredQuality,
                            onRequestOverlayPermission = { requestOverlayPermission() }
                        )
                    }

                    // Bottom Mini-Player + Floating Capsule Tab Bar (3 tabs: Home, Downloads, Settings — Search is inline in Home!)
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (playback.currentVideo != null && !playerExpanded) {
                            MiniPlayerBar(
                                playback = playback,
                                onExpand = { viewModel.setPlayerExpanded(true) },
                                onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                                onClose = { viewModel.playerController.stopAndClear() },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        PlayTubeBottomNav(
                            selectedIndex = selectedTab,
                            onSelect = { selectedTab = it }
                        )
                    }

                    AnimatedVisibility(
                        visible = playerExpanded && playback.currentVideo != null,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut()
                    ) {
                        PlayerScreen(
                            exoPlayer = viewModel.playerController.exoPlayer,
                            playback = playback,
                            eqState = eqState,
                            eqController = viewModel.playerController.equalizerController,
                            sleepState = sleepState,
                            sleepManager = viewModel.playerController.sleepTimerManager,
                            isFullscreen = isFullscreen,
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
                            onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                            onSeekTo = { viewModel.playerController.seekTo(it) },
                            onSeekBy = { viewModel.playerController.seekBy(it) },
                            onPlayPrevious = { viewModel.playerController.playPrevious() },
                            onPlayNext = { viewModel.playerController.playNextRelated() },
                            onToggleAudioOnly = viewModel::toggleAudioOnly,
                            onSelectQuality = viewModel::selectQuality,
                            onSelectSpeed = viewModel::setSpeed,
                            onEnterPip = { enterPipNow() },
                            onLaunchFloating = { launchFloatingOrAskPermission() },
                            onDownload = { viewModel.downloadCurrentVideo() },
                            onPlayRelated = { viewModel.playVideo(it, expandPlayer = true) }
                        )
                    }

                    AnimatedVisibility(
                        visible = showWebSignIn,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut()
                    ) {
                        WebSignInScreen(
                            onSignedIn = viewModel::onWebSignInSuccess,
                            onClose = viewModel::closeWebSignIn
                        )
                    }
                }
            }
        }
    }

    private fun applyFullscreen(fullscreen: Boolean) {
        requestedOrientation = if (fullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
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

    private fun enterPipNow() {
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        enterPictureInPictureMode(params)
    }

    private fun launchFloatingOrAskPermission() {
        if (Settings.canDrawOverlays(this)) {
            viewModel.startFloatingWindow()
        } else {
            requestOverlayPermission()
        }
    }

    private fun requestOverlayPermission() {
        startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
        )
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val settings = viewModel.settings.value
        val playback = viewModel.playbackState.value
        if (settings.autoPipOnLeave && playback.isPlaying && !playback.isAudioOnlyMode) {
            enterPipNow()
        }
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onDestroy()
    }
}

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
private fun PlayTubeBottomNav(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val style = LocalUiThemeStyle.current
    val palette = LocalDynamicPalette.current
    val tabs = listOf(
        NavTab("Home", Icons.Rounded.Home),
        NavTab("Downloads", Icons.Rounded.Download),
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
                            .background(if (selected) palette.primary.copy(alpha = 0.14f) else Color.Transparent)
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
