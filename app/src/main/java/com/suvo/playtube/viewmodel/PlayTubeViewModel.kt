package com.suvo.playtube.viewmodel

import android.app.Application
import android.content.Intent
import android.webkit.CookieManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suvo.playtube.PlayTubeApp
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.data.model.DownloadRecord
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.FilterChipItem
import com.suvo.playtube.data.model.LocalPlaylist
import com.suvo.playtube.data.model.PlaylistSummary
import com.suvo.playtube.data.model.StreamOption
import com.suvo.playtube.data.model.UiThemeStyle
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.player.PlayTubeDownloadHub
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    val recommendedVideos: List<VideoItem> = emptyList(),
    val recommendedTopic: String = "",
    val continuationToken: String? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isPaginating: Boolean = false,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val suggestions: List<String> = emptyList(),
    val searchResults: List<VideoItem> = emptyList(),
    val isSearching: Boolean = false,
    val error: String? = null
)

class PlayTubeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PlayTubeApp
    private val repository = app.repository
    private val preferences = app.preferences
    val playerController = app.playerController

    private var suggestionJob: Job? = null
    private var jinaRecJob: Job? = null

    val settings: StateFlow<AppSettings> = preferences.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )
    val favorites: StateFlow<List<VideoItem>> = preferences.favoritesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val localPlaylists: StateFlow<List<LocalPlaylist>> = preferences.localPlaylistsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val recentSearches: StateFlow<List<String>> = preferences.recentSearchesFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )

    val watchHistory: StateFlow<List<VideoItem>> = preferences.historyFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val playbackState = playerController.uiState
    val equalizerState = playerController.equalizerController.state
    val sleepTimerState = playerController.sleepTimerManager.state
    val downloads: StateFlow<List<DownloadRecord>> = PlayTubeDownloadHub.downloads

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _ytPlaylists = MutableStateFlow<List<PlaylistSummary>>(emptyList())
    val ytPlaylists: StateFlow<List<PlaylistSummary>> = _ytPlaylists.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _showWebSignIn = MutableStateFlow(false)
    val showWebSignIn: StateFlow<Boolean> = _showWebSignIn.asStateFlow()

    init {
        viewModelScope.launch {
            val initialSettings = preferences.settingsFlow.first()
            repository.setCookie(initialSettings.youtubeCookie)
            refreshHome()
            if (initialSettings.isSignedIn) refreshYoutubePlaylists()
            refreshUserProfile()
        }
    }

    fun toggleFavorite(video: VideoItem) = viewModelScope.launch { preferences.toggleFavorite(video) }
    fun createPlaylist(name: String, initialVideo: VideoItem? = null) = viewModelScope.launch { preferences.createPlaylist(name, initialVideo) }
    fun addVideoToPlaylist(playlistId: String, video: VideoItem) = viewModelScope.launch { preferences.addVideoToPlaylist(playlistId, video) }
    fun deletePlaylist(playlistId: String) = viewModelScope.launch { preferences.deletePlaylist(playlistId) }

    fun refreshUserProfile() {
        viewModelScope.launch {
            val (name, avatar) = app.innerTubeClient.fetchAccountProfile()
            if (!avatar.isNullOrBlank() || !name.isNullOrBlank()) {
                preferences.setUserProfile(name.orEmpty(), avatar.orEmpty())
            }
        }
    }

    fun playVideoById(videoId: String) {
        val cleanId = videoId.trim()
        if (cleanId.isBlank()) return
        val placeholder = VideoItem(
            videoId = cleanId,
            title = "Loading video...",
            channelName = "YouTube",
            thumbnailUrl = "https://i.ytimg.com/vi/$cleanId/hqdefault.jpg"
        )
        playVideo(placeholder, expandPlayer = true)
    }

    fun openIncomingYoutubeLink(rawInput: String) {
        val text = rawInput.trim()
        if (text.isBlank()) return
        // Extract first URL from shared text if present
        val urlMatch = Regex("""https?://\S+""").find(text)?.value ?: text

        // 1. Video ID patterns: youtu.be/<id>, /watch?v=<id>, /shorts/<id>, /live/<id>, /embed/<id>, /v/<id>
        val videoPatterns = listOf(
            Regex("""(?:youtu\.be/|/shorts/|/live/|/embed/|/v/)([A-Za-z0-9_-]{11})"""),
            Regex("""[?&]v=([A-Za-z0-9_-]{11})""")
        )
        for (pat in videoPatterns) {
            val id = pat.find(urlMatch)?.groupValues?.getOrNull(1)
            if (!id.isNullOrBlank()) {
                playVideoById(id)
                return
            }
        }

        // 2. Playlist ID: ?list=... or &list=...
        val listId = Regex("""[?&]list=([A-Za-z0-9_-]+)""").find(urlMatch)?.groupValues?.getOrNull(1)
        if (!listId.isNullOrBlank()) {
            playYoutubePlaylist(listId)
            return
        }

        // 3. Search query URL: /results?search_query=...
        val searchQ = Regex("""[?&]search_query=([^&#]+)""").find(urlMatch)?.groupValues?.getOrNull(1)
        if (!searchQ.isNullOrBlank()) {
            val decoded = runCatching { java.net.URLDecoder.decode(searchQ, "UTF-8") }.getOrDefault(searchQ)
            toggleInlineSearch(true)
            updateSearchQuery(decoded)
            submitSearch(decoded)
        }
    }

    fun refreshYoutubePlaylists() {
        viewModelScope.launch {
            _ytPlaylists.value = repository.loadYoutubePlaylists()
        }
    }

    fun playYoutubePlaylist(playlistId: String) {
        viewModelScope.launch {
            val videos = repository.loadPlaylistVideos(playlistId)
            if (videos.isNotEmpty()) {
                playPlaylist(videos, 0)
            }
        }
    }

    fun playPlaylist(videos: List<VideoItem>, startIndex: Int = 0) {
        if (videos.isEmpty()) return
        viewModelScope.launch { preferences.recordHistory(videos[startIndex.coerceIn(videos.indices)]) }
        playerController.playPlaylist(videos, startIndex, settings.value.preferredQualityHeight)
        _isPlayerExpanded.value = true
    }

    fun toggleInlineSearch(active: Boolean) {
        _homeState.value = _homeState.value.copy(
            isSearchActive = active,
            searchQuery = if (!active) "" else _homeState.value.searchQuery,
            suggestions = if (!active) emptyList() else _homeState.value.suggestions,
            searchResults = if (!active) emptyList() else _homeState.value.searchResults,
            isSearching = false
        )
    }

    fun updateSearchQuery(query: String) {
        _homeState.value = _homeState.value.copy(searchQuery = query)
        suggestionJob?.cancel()
        if (query.isBlank()) {
            _homeState.value = _homeState.value.copy(suggestions = emptyList(), searchResults = emptyList())
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(180L)
            val list = repository.getSearchSuggestions(query)
            _homeState.value = _homeState.value.copy(suggestions = list)
        }
    }

    fun submitSearch(overrideQuery: String? = null) {
        val q = (overrideQuery ?: _homeState.value.searchQuery).trim()
        if (q.isBlank()) return
        suggestionJob?.cancel()
        _homeState.value = _homeState.value.copy(searchQuery = q, suggestions = emptyList(), isSearching = true, error = null)
        viewModelScope.launch {
            runCatching {
                val res = repository.searchVideos(q)
                _homeState.value = _homeState.value.copy(searchResults = res.videos, isSearching = false)
            }.onFailure { err ->
                _homeState.value = _homeState.value.copy(isSearching = false, error = err.message ?: "Search failed")
            }
        }
    }

    fun openWebSignIn() { _showWebSignIn.value = true }
    fun closeWebSignIn() { _showWebSignIn.value = false }

    fun onWebSignInSuccess(cookie: String) {
        viewModelScope.launch {
            preferences.setYoutubeCookie(cookie)
            repository.setCookie(cookie)
            _showWebSignIn.value = false
            refreshHome()
            refreshYoutubePlaylists()
            refreshUserProfile()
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
            _ytPlaylists.value = emptyList()
            refreshHome()
        }
    }

    fun refreshHome(chip: FilterChipItem? = null, isPullRefresh: Boolean = false) {
        if (chip == null) refreshUsageRecommendations()
        viewModelScope.launch {
            _homeState.value = _homeState.value.copy(
                isLoading = !isPullRefresh && _homeState.value.videos.isEmpty(),
                isRefreshing = isPullRefresh,
                error = null,
                selectedChipTitle = chip?.title ?: _homeState.value.selectedChipTitle
            )
            runCatching {
                val feed = repository.loadHomeFeed(chip = chip)
                val mergedChips = if (feed.chips.isNotEmpty()) feed.chips else _homeState.value.chips
                _homeState.value = _homeState.value.copy(
                    chips = mergedChips,
                    selectedChipTitle = chip?.title ?: mergedChips.firstOrNull { it.selected }?.title ?: mergedChips.firstOrNull()?.title,
                    videos = feed.videos,
                    continuationToken = feed.continuationToken,
                    isLoading = false,
                    isRefreshing = false
                )
            }.onFailure { err ->
                _homeState.value = _homeState.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = err.message ?: "Failed to load feed"
                )
            }
        }
    }


    fun refreshUsageRecommendations() {
        jinaRecJob?.cancel()
        jinaRecJob = viewModelScope.launch {
            val seedQuery = buildUsageSeedQuery()
            val fetched = app.innerTubeClient.fetchJinaSearchVideos(seedQuery)
            if (fetched.isNotEmpty()) {
                val existingIds = _homeState.value.videos.map { it.videoId }.toSet()
                val unique = fetched.filterNot { it.videoId in existingIds }.ifEmpty { fetched }
                _homeState.value = _homeState.value.copy(
                    recommendedVideos = unique.take(12),
                    recommendedTopic = seedQuery
                )
            }
        }
    }

    private fun buildUsageSeedQuery(): String {
        val hist = watchHistory.value
        val favs = favorites.value
        val searches = recentSearches.value

        // Weight recent watch history + favorites channels & keywords + recent searches
        val candidates = mutableListOf<String>()
        if (searches.isNotEmpty()) {
            candidates += searches.first()
        }
        val topChannels = (hist.take(8) + favs.take(6))
            .map { it.channelName.trim() }
            .filter { it.length in 3..32 && !it.equals("YouTube", ignoreCase = true) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
        if (topChannels.isNotEmpty()) {
            candidates += topChannels.first()
        }

        val stopWords = setOf("the", "and", "for", "with", "official", "video", "full", "song", "songs", "audio", "music", "new", "2024", "2025", "2026", "hd", "4k", "8k", "status", "shorts")
        val titleWords = (hist.take(6) + favs.take(4))
            .flatMap { it.title.split(Regex("[^A-Za-z0-9\u0980-\u09FF]+")) }
            .map { it.trim() }
            .filter { it.length >= 4 && it.lowercase() !in stopWords }
            .groupingBy { it.lowercase() }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(2)
            .map { it.key }
        if (titleWords.isNotEmpty()) {
            candidates += titleWords.joinToString(" ")
        }

        return candidates.firstOrNull()?.take(48) ?: "trending lofi music"
    }

    fun loadMoreHome() {
        val current = _homeState.value
        val token = current.continuationToken ?: return
        if (current.isPaginating || current.isLoading || current.isSearchActive) return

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

    fun playVideo(video: VideoItem, expandPlayer: Boolean = true) {
        if (_homeState.value.recommendedVideos.isEmpty()) refreshUsageRecommendations()
        viewModelScope.launch { preferences.recordHistory(video) }
        playerController.playVideo(video, settings.value.preferredQualityHeight)
        if (expandPlayer) _isPlayerExpanded.value = true
    }

    fun setPlayerExpanded(expanded: Boolean) { _isPlayerExpanded.value = expanded }
    fun selectQuality(option: StreamOption) = playerController.selectQuality(option)
    fun toggleAudioOnly(enabled: Boolean) = playerController.toggleAudioOnlyMode(enabled)
    fun setSpeed(speed: Float) = playerController.setPlaybackSpeed(speed)

    fun downloadCurrentVideo() {
        val video = playbackState.value.currentVideo ?: return
        val stream = playbackState.value.resolvedStream ?: return
        val url = playbackState.value.selectedQuality?.videoUrl ?: stream.audioOnlyUrl ?: return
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

    fun setUiStyle(style: UiThemeStyle) = viewModelScope.launch { preferences.setUiThemeStyle(style) }
    fun setFeedLayoutMode(mode: FeedLayoutMode) = viewModelScope.launch { preferences.setFeedLayoutMode(mode) }
    fun setDynamicThumbnailUi(enabled: Boolean) = viewModelScope.launch { preferences.setDynamicThumbnailUi(enabled) }
    fun setLiquidGlassBlur(enabled: Boolean) = viewModelScope.launch { preferences.setLiquidGlassBlur(enabled) }
    fun setBackgroundPlay(enabled: Boolean) = viewModelScope.launch { preferences.setBackgroundPlay(enabled) }
    fun setAutoPip(enabled: Boolean) = viewModelScope.launch { preferences.setAutoPip(enabled) }
    fun setPreferredQuality(height: Int) = viewModelScope.launch { preferences.setPreferredQuality(height) }
}
