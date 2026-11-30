package com.suvo.playtube

import android.Manifest
import android.app.PictureInPictureParams
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import androidx.activity.ComponentActivity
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.suvo.playtube.data.model.UiThemeStyle
import com.suvo.playtube.player.PlaybackService
import com.suvo.playtube.ui.screens.DownloadsScreen
import com.suvo.playtube.ui.screens.HomeScreen
import com.suvo.playtube.ui.screens.MiniPlayerBar
import com.suvo.playtube.ui.screens.PlayerScreen
import com.suvo.playtube.ui.screens.SearchScreen
import com.suvo.playtube.ui.screens.SettingsScreen
import com.suvo.playtube.ui.screens.WebSignInScreen
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalUiThemeStyle
import com.suvo.playtube.ui.theme.PlayTubeAdaptiveSurface
import com.suvo.playtube.ui.theme.PlayTubeTheme
import com.suvo.playtube.ui.theme.PlayTubeTokens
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
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        bindMediaSession()

        setContent {
            val settings by viewModel.settings.collectAsState()
            val homeState by viewModel.homeState.collectAsState()
            val searchState by viewModel.searchState.collectAsState()
            val playback by viewModel.playbackState.collectAsState()
            val eqState by viewModel.equalizerState.collectAsState()
            val sleepState by viewModel.sleepTimerState.collectAsState()
            val downloads by viewModel.downloads.collectAsState()
            val playerExpanded by viewModel.isPlayerExpanded.collectAsState()
            val showWebSignIn by viewModel.showWebSignIn.collectAsState()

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
                    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                        when (selectedTab) {
                            0 -> HomeScreen(
                                state = homeState,
                                isSignedIn = settings.isSignedIn,
                                onSelectChip = { viewModel.refreshHome(it) },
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
                            1 -> SearchScreen(
                                state = searchState,
                                onQueryChange = viewModel::updateSearchQuery,
                                onSubmit = viewModel::submitSearch,
                                onVideoClick = { viewModel.playVideo(it, expandPlayer = true) },
                                onPlayAudioClick = {
                                    viewModel.playVideo(it, expandPlayer = false)
                                    viewModel.toggleAudioOnly(true)
                                },
                                onDownloadClick = { viewModel.downloadVideo(it) }
                            )
                            2 -> DownloadsScreen(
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
                    }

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
                                modifier = Modifier.padding(horizontal = 14.dp)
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
                            onCollapse = { viewModel.setPlayerExpanded(false) },
                            onRetry = { viewModel.playerController.retryCurrent() },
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
        NavTab("Search", Icons.Rounded.Search),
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
        PlayTubeAdaptiveSurface(
            cornerRadius = PlayTubeTokens.PillRadius,
            elevated = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .height(PlayTubeTokens.BottomBarHeight)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == selectedIndex
                    val tint = if (selected) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (selected) palette.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { onSelect(idx) }
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    ) {
                        Icon(imageVector = tab.icon, contentDescription = tab.label, tint = tint)
                        Text(text = tab.label, style = MaterialTheme.typography.labelSmall, color = tint)
                    }
                }
            }
        }
    }
}
