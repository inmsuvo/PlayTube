package com.suvo.playtube.viewmodel

import android.app.Application
import android.content.Intent
import android.webkit.CookieManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suvo.playtube.PlayTubeApp
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.data.model.DownloadRecord
import com.suvo.playtube.data.model.FilterChipItem
import com.suvo.playtube.data.model.StreamOption
import com.suvo.playtube.data.model.UiThemeStyle
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.player.FloatingPlayerService
import com.suvo.playtube.player.PlayTubeDownloadHub
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val chips: List<FilterChipItem> = emptyList(),
    val selectedChipTitle: String? = null,
    val videos: List<VideoItem> = emptyList(),
    val continuationToken: String? = null,
    val isLoading: Boolean = true,
    val isPaginating: Boolean = false,
    val error: String? = null
)

data class SearchUiState(
    val query: String = "",
    val results: List<VideoItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class PlayTubeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PlayTubeApp
    private val repository = app.repository
    private val preferences = app.preferences
    val playerController = app.playerController

    val settings: StateFlow<AppSettings> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    val playbackState = playerController.uiState
    val equalizerState = playerController.equalizerController.state
    val sleepTimerState = playerController.sleepTimerManager.state
    val downloads: StateFlow<List<DownloadRecord>> = PlayTubeDownloadHub.downloads

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _showWebSignIn = MutableStateFlow(false)
    val showWebSignIn: StateFlow<Boolean> = _showWebSignIn.asStateFlow()

    init {
        viewModelScope.launch {
            val initialSettings = preferences.settingsFlow.first()
            repository.setCookie(initialSettings.youtubeCookie)
            refreshHome()
        }
    }

    fun openWebSignIn() {
        _showWebSignIn.value = true
    }

    fun closeWebSignIn() {
        _showWebSignIn.value = false
    }

    fun onWebSignInSuccess(cookie: String) {
        viewModelScope.launch {
            preferences.setYoutubeCookie(cookie)
            repository.setCookie(cookie)
            _showWebSignIn.value = false
            refreshHome()
        }
    }

    fun signOutToGuest() {
        viewModelScope.launch {
            runCatching {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
            }
            preferences.setYoutubeCookie("")
            repository.setCookie("")
            refreshHome()
        }
    }

    fun refreshHome(chip: FilterChipItem? = null) {
        viewModelScope.launch {
            _homeState.value = _homeState.value.copy(
                isLoading = true,
                error = null,
                selectedChipTitle = chip?.title
            )
            runCatching {
                val feed = repository.loadHomeFeed(chip = chip)
                val mergedChips = if (feed.chips.isNotEmpty()) feed.chips else _homeState.value.chips
                _homeState.value = HomeUiState(
                    chips = mergedChips,
                    selectedChipTitle = chip?.title ?: mergedChips.firstOrNull { it.selected }?.title ?: mergedChips.firstOrNull()?.title,
                    videos = feed.videos,
                    continuationToken = feed.continuationToken,
                    isLoading = false
                )
            }.onFailure { err ->
                _homeState.value = _homeState.value.copy(
                    isLoading = false,
                    error = err.message ?: "Failed to load YouTube feed"
                )
            }
        }
    }

    fun loadMoreHome() {
        val current = _homeState.value
        val token = current.continuationToken ?: return
        if (current.isPaginating || current.isLoading) return

        viewModelScope.launch {
            _homeState.value = current.copy(isPaginating = true)
            runCatching {
                val next = repository.loadHomeFeed(continuation = token)
                _homeState.value = _homeState.value.copy(
                    videos = (_homeState.value.videos + next.videos).distinctBy { it.videoId },
                    continuationToken = next.continuationToken,
                    isPaginating = false
                )
            }.onFailure {
                _homeState.value = _homeState.value.copy(isPaginating = false)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchState.value = _searchState.value.copy(query = query)
    }

    fun submitSearch() {
        val q = _searchState.value.query.trim()
        if (q.isBlank()) return
        viewModelScope.launch {
            _searchState.value = _searchState.value.copy(isLoading = true, error = null)
            runCatching {
                val res = repository.searchVideos(q)
                _searchState.value = _searchState.value.copy(results = res.videos, isLoading = false)
            }.onFailure { err ->
                _searchState.value = _searchState.value.copy(
                    isLoading = false,
                    error = err.message ?: "Search failed"
                )
            }
        }
    }

    fun playVideo(video: VideoItem, expandPlayer: Boolean = true) {
        playerController.playVideo(video, settings.value.preferredQualityHeight)
        if (expandPlayer) _isPlayerExpanded.value = true
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _isPlayerExpanded.value = expanded
    }

    fun selectQuality(option: StreamOption) = playerController.selectQuality(option)

    fun toggleAudioOnly(enabled: Boolean) = playerController.toggleAudioOnlyMode(enabled)

    fun setSpeed(speed: Float) = playerController.setPlaybackSpeed(speed)

    fun downloadCurrentVideo() {
        val video = playbackState.value.currentVideo ?: return
        val stream = playbackState.value.resolvedStream ?: return
        val url = playbackState.value.selectedQuality?.videoUrl
            ?: stream.audioOnlyUrl
            ?: return
        PlayTubeDownloadHub.enqueueDownload(app, video, url)
    }

    fun downloadVideo(video: VideoItem) {
        viewModelScope.launch {
            runCatching {
                val stream = repository.resolveStream(video.videoId)
                val targetUrl = stream.videoOptions.firstOrNull { it.isMuxed }?.videoUrl
                    ?: stream.videoOptions.firstOrNull()?.videoUrl
                    ?: stream.audioOnlyUrl
                    ?: return@runCatching
                PlayTubeDownloadHub.enqueueDownload(app, video, targetUrl)
            }
        }
    }

    fun removeDownload(videoId: String) = PlayTubeDownloadHub.removeDownload(app, videoId)

    fun startFloatingWindow() {
        val intent = Intent(app, FloatingPlayerService::class.java)
        app.startForegroundService(intent)
        _isPlayerExpanded.value = false
    }

    fun setUiStyle(style: UiThemeStyle) = viewModelScope.launch { preferences.setUiThemeStyle(style) }
    fun setDynamicThumbnailUi(enabled: Boolean) = viewModelScope.launch { preferences.setDynamicThumbnailUi(enabled) }
    fun setBackgroundPlay(enabled: Boolean) = viewModelScope.launch { preferences.setBackgroundPlay(enabled) }
    fun setAutoPip(enabled: Boolean) = viewModelScope.launch { preferences.setAutoPip(enabled) }
    fun setPreferredQuality(height: Int) = viewModelScope.launch { preferences.setPreferredQuality(height) }
}
