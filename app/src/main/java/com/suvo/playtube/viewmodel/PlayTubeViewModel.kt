package com.suvo.playtube.viewmodel

import android.app.Application
import android.content.Intent
import android.webkit.CookieManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suvo.playtube.PlayTubeApp
import com.suvo.playtube.data.foryou.RefreshPolicyInput
import com.suvo.playtube.data.foryou.ForYouSearchClient
import com.suvo.playtube.data.foryou.ForYouRefreshPolicy
import com.suvo.playtube.data.foryou.ForYouRefreshPath
import com.suvo.playtube.data.foryou.ForYouProfileStore
import com.suvo.playtube.data.foryou.ForYouLlmClient
import com.suvo.playtube.data.foryou.ForYouFeedMixer
import com.suvo.playtube.data.foryou.ForYouConfig
import android.util.Log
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
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.put
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import com.suvo.playtube.data.model.PlayedVideoTelemetry
import com.suvo.playtube.data.model.FavoriteMeta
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
    val isForYouLoading: Boolean = false,
    val continuationToken: String? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isPaginating: Boolean = false,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val suggestions: List<String> = emptyList(),
    val searchResults: List<VideoItem> = emptyList(),
    val searchContinuation: String? = null,
    val isSearching: Boolean = false,
    val isSearchPaginating: Boolean = false,
    val originalSearchQuery: String = "",
    val searchChannelQueue: List<String> = emptyList(),
    val searchChannelIndex: Int = 0,
    val subscribedChannels: List<VideoItem> = emptyList(),
    val error: String? = null
)

class PlayTubeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PlayTubeApp
    private val repository = app.repository
    private val preferences = app.preferences
    val playerController = app.playerController

    private var suggestionJob: Job? = null
    private var activeHomeChip: FilterChipItem? = null
    private var jinaRecJob: Job? = null
    private var lastLlmRefreshMs: Long = 0L
    private var lastTelemetryFingerprint: String = ""
    private val forYouLlmClient = ForYouLlmClient()
    private val forYouSearchClient by lazy { ForYouSearchClient(app.innerTubeClient) }
    private var cachedForYouKeywords: List<String> = emptyList()
    private var cachedForYouKeywordsAtMs: Long = 0L
    private var recentForYouKeywords: List<String> = emptyList()
    private var cachedForYouPool: List<VideoItem> = emptyList()
    private val shownForYouIds = LinkedHashSet<String>()

    val settings: StateFlow<AppSettings> = preferences.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )
    val favorites: StateFlow<List<VideoItem>> = preferences.favoritesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val localPlaylists: StateFlow<List<LocalPlaylist>> = preferences.localPlaylistsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val playedTelemetry: StateFlow<List<PlayedVideoTelemetry>> = preferences.playedTelemetryFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )

    val favoriteMeta: StateFlow<List<FavoriteMeta>> = preferences.favoriteMetaFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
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
            val disk = preferences.loadForYouCache()
            if (disk.cachedKeywords.isNotEmpty()) {
                cachedForYouKeywords = disk.cachedKeywords
                cachedForYouKeywordsAtMs = disk.cachedKeywordsAtMs
            }
            if (disk.recentKeywordsUsed.isNotEmpty()) {
                recentForYouKeywords = disk.recentKeywordsUsed
            }
            if (disk.pool.isNotEmpty()) {
                cachedForYouPool = disk.pool
                val initial = disk.pool.take(ForYouConfig.INITIAL_VISIBLE_COUNT)
                shownForYouIds.addAll(initial.map { it.videoId })
                _homeState.value = _homeState.value.copy(
                    recommendedVideos = initial,
                    recommendedTopic = cachedForYouKeywords.joinToString(" · ")
                )
            }
        }
        playerController.onWatchProgress = { video, durationSec, watchedSec ->
            viewModelScope.launch {
                preferences.recordPlayedTelemetry(video, durationSec, watchedSec)
            }
        }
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
    fun renamePlaylist(playlistId: String, newName: String) = viewModelScope.launch { preferences.renamePlaylist(playlistId, newName) }
    fun removeVideoFromPlaylist(playlistId: String, videoId: String) = viewModelScope.launch { preferences.removeVideoFromPlaylist(playlistId, videoId) }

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
        // Seed channel queue from watch history + recent plays for infinite search keywords
        val channels = (watchHistory.value + playedTelemetry.value.map {
            VideoItem(it.videoId, it.title, it.channel, thumbnailUrl = "")
        })
            .map { it.channelName.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(12)
        viewModelScope.launch { preferences.recordSearchQuery(q) }
        _homeState.value = _homeState.value.copy(
            searchQuery = q,
            originalSearchQuery = q,
            suggestions = emptyList(),
            isSearching = true,
            error = null,
            searchContinuation = null,
            searchChannelQueue = channels,
            searchChannelIndex = 0,
            isSearchPaginating = false
        )
        viewModelScope.launch {
            runCatching {
                val res = repository.searchVideos(q)
                _homeState.value = _homeState.value.copy(
                    searchResults = res.videos,
                    searchContinuation = res.continuationToken,
                    isSearching = false
                )
            }.onFailure { err ->
                _homeState.value = _homeState.value.copy(isSearching = false, error = err.message ?: "Search failed")
            }
        }
    }

    /** Infinite search: continuation first, then original query + watched channel names. */
    fun loadMoreSearch() {
        val s = _homeState.value
        if (!s.isSearchActive || s.isSearching || s.isSearchPaginating) return
        viewModelScope.launch {
            _homeState.value = s.copy(isSearchPaginating = true)
            runCatching {
                val token = s.searchContinuation
                if (!token.isNullOrBlank()) {
                    val res = repository.searchVideos(s.originalSearchQuery.ifBlank { s.searchQuery }, continuation = token)
                    _homeState.value = _homeState.value.copy(
                        searchResults = (_homeState.value.searchResults + res.videos).distinctBy { it.videoId },
                        searchContinuation = res.continuationToken,
                        isSearchPaginating = false
                    )
                    return@runCatching
                }
                // No continuation — smart keyword: original query + next channel from watch history
                val queue = s.searchChannelQueue
                var idx = s.searchChannelIndex
                if (queue.isEmpty()) {
                    _homeState.value = _homeState.value.copy(isSearchPaginating = false)
                    return@runCatching
                }
                val channel = queue[idx % queue.size]
                idx += 1
                val keyword = "${s.originalSearchQuery.ifBlank { s.searchQuery }} $channel".trim()
                val res = repository.searchVideos(keyword)
                _homeState.value = _homeState.value.copy(
                    searchResults = (_homeState.value.searchResults + res.videos).distinctBy { it.videoId },
                    searchContinuation = res.continuationToken,
                    searchChannelIndex = idx,
                    isSearchPaginating = false
                )
            }.onFailure {
                _homeState.value = _homeState.value.copy(isSearchPaginating = false)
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
        val targetChip = if (isPullRefresh) activeHomeChip else chip
        if (!isPullRefresh) {
            activeHomeChip = chip
        }
        if (targetChip == null || isPullRefresh) {
            refreshUsageRecommendations(isFirstLoad = !isPullRefresh && _homeState.value.recommendedVideos.isEmpty())
        }
        viewModelScope.launch {
            _homeState.value = _homeState.value.copy(
                isLoading = !isPullRefresh && _homeState.value.videos.isEmpty(),
                isRefreshing = isPullRefresh,
                error = null,
                selectedChipTitle = targetChip?.title ?: _homeState.value.selectedChipTitle
            )
            runCatching {
                val feed = repository.loadHomeFeed(chip = targetChip)
                val mergedChips = if (feed.chips.isNotEmpty()) feed.chips else _homeState.value.chips
                _homeState.value = _homeState.value.copy(
                    chips = mergedChips,
                    selectedChipTitle = targetChip?.title ?: mergedChips.firstOrNull { it.selected }?.title ?: mergedChips.firstOrNull()?.title,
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


    fun refreshUsageRecommendations(isFirstLoad: Boolean = false) {
        val played5 = playedTelemetry.value.take(5)
        val fav5 = favoriteMeta.value.take(5)
        val now = System.currentTimeMillis()
        val currentHash = ForYouProfileStore.buildProfileHash(played5, fav5)
        val playedIds = played5.map { it.videoId }.toSet()
        val unseenPoolCount = cachedForYouPool.count { it.videoId !in shownForYouIds && it.videoId !in playedIds }

        val decision = ForYouRefreshPolicy.decide(
            RefreshPolicyInput(
                inFlight = jinaRecJob?.isActive == true,
                isFirstLoad = isFirstLoad,
                isColdStart = played5.isEmpty() && fav5.isEmpty(),
                nowMs = now,
                lastRefreshAtMs = lastLlmRefreshMs,
                currentProfileHash = currentHash,
                lastProfileHash = lastTelemetryFingerprint,
                cachedKeywords = cachedForYouKeywords,
                cachedKeywordsAtMs = cachedForYouKeywordsAtMs,
                unseenPoolCount = unseenPoolCount
            )
        )
        Log.d("ForYouRefreshPolicy", "path=${decision.logTag} unseenPool=$unseenPoolCount elapsed=${now - lastLlmRefreshMs}ms")

        when (decision) {
            ForYouRefreshPath.IN_FLIGHT_IGNORE,
            ForYouRefreshPath.NOOP -> return

            ForYouRefreshPath.RESHUFFLE -> {
                val excluded = playedIds + _homeState.value.videos.map { it.videoId }.toSet()
                val reshuffled = ForYouFeedMixer.reshuffleUnseen(
                    cachedPool = cachedForYouPool,
                    shownIds = shownForYouIds,
                    excludedIds = excluded,
                    visibleCount = ForYouConfig.INITIAL_VISIBLE_COUNT
                )
                if (reshuffled.isNotEmpty()) {
                    shownForYouIds.addAll(reshuffled.map { it.videoId })
                    _homeState.value = _homeState.value.copy(recommendedVideos = reshuffled)
                }
                lastLlmRefreshMs = now
                return
            }

            ForYouRefreshPath.COLD_START,
            ForYouRefreshPath.CACHED_KEYWORDS,
            ForYouRefreshPath.LLM -> {
                jinaRecJob = viewModelScope.launch {
                    if (_homeState.value.recommendedVideos.isEmpty()) {
                        _homeState.value = _homeState.value.copy(isForYouLoading = true)
                    }
                    try {
                        val keywords: List<String> = when (decision) {
                            ForYouRefreshPath.COLD_START -> ForYouConfig.DEFAULT_COLD_START_KEYWORDS
                            ForYouRefreshPath.CACHED_KEYWORDS -> cachedForYouKeywords.ifEmpty {
                                ForYouProfileStore.extractFallbackKeywords(played5, fav5, cachedForYouKeywords)
                            }
                            else -> {
                                val profileJson = ForYouProfileStore.buildProfileJson(played5, fav5, recentForYouKeywords)
                                val fromLlm = forYouLlmClient.generateKeywords(profileJson)
                                if (fromLlm != null) {
                                    cachedForYouKeywords = fromLlm
                                    cachedForYouKeywordsAtMs = now
                                    recentForYouKeywords = (fromLlm + recentForYouKeywords).distinct().take(ForYouConfig.MAX_RECENT_KEYWORDS)
                                    fromLlm
                                } else {
                                    ForYouProfileStore.extractFallbackKeywords(played5, fav5, cachedForYouKeywords)
                                }
                            }
                        }

                        // Parallel search (allSettled semantics) across all 3 keywords
                        val perKeywordLists = forYouSearchClient.searchAllParallel(keywords)
                        val excludedIds = playedIds + shownForYouIds + _homeState.value.videos.map { it.videoId }.toSet()
                        val mixed = ForYouFeedMixer.mixRoundRobin(
                            perKeywordLists = perKeywordLists,
                            excludedIds = excludedIds,
                            visibleCount = ForYouConfig.INITIAL_VISIBLE_COUNT
                        )

                        if (mixed.visible.isNotEmpty()) {
                            cachedForYouPool = mixed.fullPool
                            shownForYouIds.addAll(mixed.visible.map { it.videoId })
                            if (shownForYouIds.size > 120) {
                                val keep = shownForYouIds.toList().takeLast(60)
                                shownForYouIds.clear()
                                shownForYouIds.addAll(keep)
                            }
                            _homeState.value = _homeState.value.copy(
                                recommendedVideos = mixed.visible,
                                recommendedTopic = keywords.joinToString(" · "),
                                isForYouLoading = false
                            )
                            preferences.saveForYouCache(
                                pool = cachedForYouPool,
                                cachedKeywords = cachedForYouKeywords,
                                cachedKeywordsAtMs = cachedForYouKeywordsAtMs,
                                recentKeywordsUsed = recentForYouKeywords
                            )
                        } else {
                            // All 3 searches failed -> keep previous cached feed smoothly
                            _homeState.value = _homeState.value.copy(isForYouLoading = false)
                        }

                        lastLlmRefreshMs = System.currentTimeMillis()
                        lastTelemetryFingerprint = currentHash
                    } finally {
                        _homeState.value = _homeState.value.copy(isForYouLoading = false)
                    }
                }
            }
        }
    }

    fun loadMoreHome() {
        val current = _homeState.value
        if (current.isPaginating || current.isLoading || current.isSearchActive) return
        // Search mode infinite scroll
        if (current.isSearchActive) {
            loadMoreSearch()
            return
        }

        viewModelScope.launch {
            _homeState.value = current.copy(isPaginating = true)
            runCatching {
                val token = current.continuationToken
                val nextVideos = mutableListOf<VideoItem>()
                var nextToken: String? = token
                if (!token.isNullOrBlank()) {
                    val next = repository.loadHomeFeed(continuation = token)
                    nextVideos += next.videos
                    nextToken = next.continuationToken
                } else {
                    // Truly endless: when home continuation ends, pull related-by-last-search / telemetry channels
                    val lastSearch = recentSearches.value.firstOrNull().orEmpty()
                    val channel = watchHistory.value.firstOrNull()?.channelName.orEmpty()
                    val seed = listOf(lastSearch, channel, "mix").filter { it.isNotBlank() }.joinToString(" ")
                    if (seed.isNotBlank()) {
                        val extra = repository.searchVideos(seed).videos
                        nextVideos += extra
                    }
                    // Keep feeding recommended pool if available
                    val moreRec = cachedForYouPool.filter { it.videoId !in shownForYouIds }.take(8)
                    moreRec.forEach { shownForYouIds.add(it.videoId) }
                    nextVideos += moreRec
                }
                // Mix a few results from last search query into the feed
                val lastQ = recentSearches.value.firstOrNull()
                if (!lastQ.isNullOrBlank() && nextVideos.size < 6) {
                    runCatching {
                        nextVideos += repository.searchVideos(lastQ).videos.take(4)
                    }
                }
                _homeState.value = _homeState.value.copy(
                    videos = (_homeState.value.videos + nextVideos).distinctBy { it.videoId },
                    continuationToken = nextToken,
                    isPaginating = false
                )
            }.onFailure {
                _homeState.value = _homeState.value.copy(isPaginating = false)
            }
        }
    }

    fun playVideo(video: VideoItem, expandPlayer: Boolean = true) {
        viewModelScope.launch { preferences.recordPlayedTelemetry(video, 0L, 0L) }
        if (_homeState.value.recommendedVideos.isEmpty()) refreshUsageRecommendations(isFirstLoad = true)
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

    
    /** Real YouTube like via InnerTube. Returns false if guest or request failed. */
    fun likeVideo(videoId: String, onResult: (Boolean) -> Unit = {}) {
        if (!settings.value.isSignedIn) {
            openWebSignIn()
            onResult(false)
            return
        }
        viewModelScope.launch {
            val ok = repository.likeVideo(videoId)
            onResult(ok)
        }
    }

    fun dislikeVideo(videoId: String, onResult: (Boolean) -> Unit = {}) {
        if (!settings.value.isSignedIn) {
            openWebSignIn()
            onResult(false)
            return
        }
        viewModelScope.launch {
            val ok = repository.dislikeVideo(videoId)
            onResult(ok)
        }
    }

    fun removeVideoRating(videoId: String, onResult: (Boolean) -> Unit = {}) {
        if (!settings.value.isSignedIn) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val ok = repository.removeLike(videoId)
            onResult(ok)
        }
    }

    fun subscribeToChannel(channelId: String?, videoId: String, onResult: (Boolean) -> Unit = {}) {
        if (!settings.value.isSignedIn) {
            openWebSignIn()
            onResult(false)
            return
        }
        viewModelScope.launch {
            val id = channelId?.takeIf { it.startsWith("UC") } ?: repository.resolveChannelId(videoId)
            if (id.isNullOrBlank()) {
                onResult(false)
                return@launch
            }
            val ok = repository.subscribeChannel(id)
            onResult(ok)
        }
    }

    fun unsubscribeFromChannel(channelId: String?, videoId: String, onResult: (Boolean) -> Unit = {}) {
        if (!settings.value.isSignedIn) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val id = channelId?.takeIf { it.startsWith("UC") } ?: repository.resolveChannelId(videoId)
            if (id.isNullOrBlank()) {
                onResult(false)
                return@launch
            }
            val ok = repository.unsubscribeChannel(id)
            onResult(ok)
        }
    }

    fun setChannelBell(channelId: String?, videoId: String, enabled: Boolean, onResult: (Boolean) -> Unit = {}) {
        if (!settings.value.isSignedIn) {
            openWebSignIn()
            onResult(false)
            return
        }
        viewModelScope.launch {
            val id = channelId?.takeIf { it.startsWith("UC") } ?: repository.resolveChannelId(videoId)
            if (id.isNullOrBlank()) {
                onResult(false)
                return@launch
            }
            val ok = repository.setChannelNotifications(id, enabled)
            onResult(ok)
        }
    }


    fun setUiStyle(style: UiThemeStyle) = viewModelScope.launch { preferences.setUiThemeStyle(style) }
    fun setFeedLayoutMode(mode: FeedLayoutMode) = viewModelScope.launch { preferences.setFeedLayoutMode(mode) }
    fun setUpNextLayoutMode(mode: FeedLayoutMode) = viewModelScope.launch { preferences.setUpNextLayoutMode(mode) }
    fun setDynamicThumbnailUi(enabled: Boolean) = viewModelScope.launch { preferences.setDynamicThumbnailUi(enabled) }
    fun setLiquidGlassBlur(enabled: Boolean) = viewModelScope.launch { preferences.setLiquidGlassBlur(enabled) }
    fun setBeatSync(enabled: Boolean) = viewModelScope.launch { preferences.setBeatSync(enabled) }
    fun setBackgroundPlay(enabled: Boolean) = viewModelScope.launch { preferences.setBackgroundPlay(enabled) }
    fun setAutoPip(enabled: Boolean) = viewModelScope.launch { preferences.setAutoPip(enabled) }
    fun setPreferredQuality(height: Int) = viewModelScope.launch { preferences.setPreferredQuality(height) }
}
