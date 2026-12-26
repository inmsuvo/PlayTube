package com.suvo.playtube.viewmodel

import android.app.Application
import android.util.Log
import android.webkit.CookieManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suvo.playtube.PlayTubeApp
import com.suvo.playtube.data.foryou.ForYouActivitySignals
import com.suvo.playtube.data.foryou.ForYouConfig
import com.suvo.playtube.data.foryou.ForYouFeedMixer
import com.suvo.playtube.data.foryou.ForYouLlmClient
import com.suvo.playtube.data.foryou.ForYouProfileStore
import com.suvo.playtube.data.foryou.ForYouRefreshPath
import com.suvo.playtube.data.foryou.ForYouRefreshPolicy
import com.suvo.playtube.data.foryou.ForYouSearchClient
import com.suvo.playtube.data.foryou.RefreshPolicyInput
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.data.model.CommentItem
import com.suvo.playtube.data.model.CommentSortMode
import com.suvo.playtube.data.model.CommentsUiState
import com.suvo.playtube.data.model.DownloadRecord
import com.suvo.playtube.data.model.FavoriteMeta
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.FilterChipItem
import com.suvo.playtube.data.model.LocalPlaylist
import com.suvo.playtube.data.model.PlayedVideoTelemetry
import com.suvo.playtube.data.model.PlaylistSummary
import com.suvo.playtube.data.model.StreamOption
import com.suvo.playtube.data.model.SubscribedChannel
import com.suvo.playtube.data.model.UiThemeStyle
import com.suvo.playtube.data.extras.SuvoSpotifyImporter
import com.suvo.playtube.data.innertube.SuvoDeviceAuthClient
import com.suvo.playtube.data.model.ListItemDensity
import com.suvo.playtube.data.model.RepeatModeOption
import com.suvo.playtube.data.model.SpatialAudioMode
import com.suvo.playtube.data.model.StreamEngine
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.player.PlayTubeDownloadHub
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
    val isForYouPaginating: Boolean = false,
    val subscribedChannels: List<SubscribedChannel> = emptyList(),
    val followingVideos: List<VideoItem> = emptyList(),
    val isFollowingVideosLoading: Boolean = false,
    val continuationToken: String? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isPaginating: Boolean = false,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val suggestions: List<String> = emptyList(),
    val searchResults: List<VideoItem> = emptyList(),
    val searchContinuationToken: String? = null,
    val isSearching: Boolean = false,
    val isSearchPaginating: Boolean = false,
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
    private var forYouPaginateJob: Job? = null
    private var followingVideosJob: Job? = null
    private var forYouExpansionStep: Int = 0
    private val likedVideosHistory = LinkedHashMap<String, VideoItem>()
    private var lastLlmRefreshMs: Long = 0L
    private var lastTelemetryFingerprint: String = ""
    private val forYouLlmClient = ForYouLlmClient()
    private val forYouSearchClient by lazy { ForYouSearchClient(app.innerTubeClient) }
    private var cachedForYouKeywords: List<String> = emptyList()
    private var cachedForYouKeywordsAtMs: Long = 0L
    private var recentForYouKeywords: List<String> = emptyList()
    private var cachedForYouPool: List<VideoItem> = emptyList()
    private val shownForYouIds = LinkedHashSet<String>()
    private val shownHomeIds = LinkedHashSet<String>()
    private var forYouRotationStep: Int = 0
    private var homeSeedRotationStep: Int = 0

    // Smart infinite search state
    private var activeSearchBaseQuery: String = ""
    private val usedSearchExpansionQueries = LinkedHashSet<String>()
    private var searchExpansionStep: Int = 0

    // Smart endless home feed state
    private val usedHomeExpansionQueries = LinkedHashSet<String>()
    private var homeExpansionStep: Int = 0
    private var lastMixedSearchQuery: String = ""
    private var cachedLastSearchMixVideos: List<VideoItem> = emptyList()

    val settings: StateFlow<AppSettings> = preferences.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )
    val favorites: StateFlow<List<VideoItem>> = preferences.favoritesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val localPlaylists: StateFlow<List<LocalPlaylist>> = preferences.localPlaylistsFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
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

    private val spotifyImporter = SuvoSpotifyImporter()
    private val _spotifyImportStatus = MutableStateFlow<String?>(null)
    val spotifyImportStatus: StateFlow<String?> = _spotifyImportStatus.asStateFlow()

    // Player engagement states (Task 4)
    private val _likedVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val likedVideoIds: StateFlow<Set<String>> = _likedVideoIds.asStateFlow()

    private val _dislikedVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val dislikedVideoIds: StateFlow<Set<String>> = _dislikedVideoIds.asStateFlow()

    private val _subscribedChannelKeys = MutableStateFlow<Set<String>>(emptySet())
    val subscribedChannelKeys: StateFlow<Set<String>> = _subscribedChannelKeys.asStateFlow()

    private val _notifiedChannelKeys = MutableStateFlow<Set<String>>(emptySet())
    val notifiedChannelKeys: StateFlow<Set<String>> = _notifiedChannelKeys.asStateFlow()

    // Player comments state
    private val _commentsState = MutableStateFlow(CommentsUiState())
    val commentsState: StateFlow<CommentsUiState> = _commentsState.asStateFlow()
    private var commentsLoadJob: Job? = null
    private var commentsTopToken: String? = null
    private var commentsNewestToken: String? = null
    private var commentsCreateParams: String? = null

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
            if (disk.shownFeedIds.isNotEmpty()) {
                shownHomeIds.addAll(disk.shownFeedIds)
                shownForYouIds.addAll(disk.shownFeedIds)
            }
            if (disk.pool.isNotEmpty()) {
                cachedForYouPool = disk.pool
                val unseen = disk.pool.filter { it.videoId !in shownForYouIds }
                val initial = if (unseen.size >= 6) {
                    unseen.take(ForYouConfig.INITIAL_VISIBLE_COUNT)
                } else {
                    disk.pool.shuffled().take(ForYouConfig.INITIAL_VISIBLE_COUNT)
                }
                _homeState.value = _homeState.value.copy(
                    recommendedVideos = initial,
                    recommendedTopic = cachedForYouKeywords.take(3).joinToString(" · ")
                )
            }
        }
        playerController.onWatchProgress = { video, durationSec, watchedSec ->
            viewModelScope.launch {
                preferences.recordPlayedTelemetry(video, durationSec, watchedSec)
            }
        }
        playerController.upNextExtrasProvider = { getSpotifyMixPool() }
        viewModelScope.launch {
            preferences.settingsFlow.collect { s ->
                repository.setStreamEngine(s.streamEngine)
                app.innerTubeClient.dohDns.enabled = s.cloudflareDnsEnabled
                playerController.sponsorBlockEnabled = s.sponsorBlockEnabled
                playerController.returnYouTubeDislikeEnabled = s.returnYouTubeDislikeEnabled
                playerController.deArrowEnabled = s.deArrowEnabled
                playerController.crossfadeSeconds = s.crossfadeSeconds
                playerController.preferredWifiQualityHeight = s.preferredWifiQualityHeight
                playerController.preferredMobileQualityHeight = s.preferredMobileQualityHeight
                playerController.setVocalRemover(s.vocalRemoverEnabled)
                playerController.setSpatialAudioMode(s.spatialAudioMode)
                if (!playerController.uiState.value.slowedReverbActive) {
                    playerController.setReverbAmount(s.reverbAmount)
                }
                playerController.setHeadphoneProfile(s.headphoneProfileId)
                playerController.setSkipSilence(s.skipSilenceEnabled)
                playerController.setRepeatMode(s.repeatMode)
                playerController.autoplayEnabled = s.autoplayEnabled
            }
        }
        viewModelScope.launch {
            val initialSettings = preferences.settingsFlow.first()
            repository.setStreamEngine(initialSettings.streamEngine)
            playerController.sponsorBlockEnabled = initialSettings.sponsorBlockEnabled
            playerController.returnYouTubeDislikeEnabled = initialSettings.returnYouTubeDislikeEnabled
            repository.setCookie(initialSettings.youtubeCookie)
            val savedRefresh = preferences.getYoutubeOAuthRefreshToken()
            val savedAccess = preferences.getYoutubeOAuthToken()
            val freshAccess = if (savedRefresh.isNotBlank()) {
                SuvoDeviceAuthClient().refreshAccessToken(savedRefresh)?.also { fresh ->
                    preferences.setYoutubeOAuth(fresh, savedRefresh)
                } ?: savedAccess
            } else savedAccess
            repository.setOAuthToken(freshAccess)
            refreshHome()
            if (initialSettings.isSignedIn) {
                refreshYoutubePlaylists()
                refreshSubscribedChannels()
            }
            refreshUserProfile()
        }
    }

    fun toggleFavorite(video: VideoItem) = viewModelScope.launch { preferences.toggleFavorite(video) }
    fun createPlaylist(name: String, initialVideo: VideoItem? = null) = viewModelScope.launch { preferences.createPlaylist(name, initialVideo) }
    fun addVideoToPlaylist(playlistId: String, video: VideoItem) = viewModelScope.launch { preferences.addVideoToPlaylist(playlistId, video) }
    fun removeVideoFromPlaylist(playlistId: String, videoId: String) = viewModelScope.launch { preferences.removeVideoFromPlaylist(playlistId, videoId) }
    fun renamePlaylist(playlistId: String, newName: String) = viewModelScope.launch { preferences.renamePlaylist(playlistId, newName) }
    fun deletePlaylist(playlistId: String) = viewModelScope.launch { preferences.deletePlaylist(playlistId) }

    // Task 4: Like, Dislike, Subscribe, Notification Bell
    fun toggleLike(video: VideoItem) {
        if (!settings.value.isSignedIn) return
        val id = video.videoId
        val wasLiked = id in _likedVideoIds.value
        _likedVideoIds.value = if (wasLiked) _likedVideoIds.value - id else _likedVideoIds.value + id
        if (wasLiked) {
            likedVideosHistory.remove(id)
        } else {
            likedVideosHistory[id] = video
            _dislikedVideoIds.value = _dislikedVideoIds.value - id
        }
        viewModelScope.launch {
            if (wasLiked) repository.removeLikeVideo(id) else repository.likeVideo(id)
        }
    }

    fun toggleDislike(video: VideoItem) {
        if (!settings.value.isSignedIn) return
        val id = video.videoId
        val wasDisliked = id in _dislikedVideoIds.value
        _dislikedVideoIds.value = if (wasDisliked) _dislikedVideoIds.value - id else _dislikedVideoIds.value + id
        if (!wasDisliked) {
            _likedVideoIds.value = _likedVideoIds.value - id
        }
        viewModelScope.launch {
            if (wasDisliked) repository.removeLikeVideo(id) else repository.dislikeVideo(id)
        }
    }

    fun channelKey(channelId: String, channelName: String): String =
        channelId.ifBlank { channelName.trim().lowercase() }

    fun toggleSubscribe(channelId: String, channelName: String) {
        if (!settings.value.isSignedIn) return
        val key = channelKey(channelId, channelName)
        val wasSubscribed = key in _subscribedChannelKeys.value
        _subscribedChannelKeys.value = if (wasSubscribed) {
            _subscribedChannelKeys.value - key
        } else {
            _subscribedChannelKeys.value + key
        }
        if (wasSubscribed) {
            _notifiedChannelKeys.value = _notifiedChannelKeys.value - key
        }
        viewModelScope.launch {
            if (channelId.isNotBlank()) {
                if (wasSubscribed) repository.unsubscribeChannel(channelId)
                else repository.subscribeChannel(channelId)
                refreshSubscribedChannels()
            }
        }
    }

    fun toggleChannelNotification(channelId: String, channelName: String) {
        if (!settings.value.isSignedIn) return
        val key = channelKey(channelId, channelName)
        if (key !in _subscribedChannelKeys.value) {
            toggleSubscribe(channelId, channelName)
        }
        val wasNotified = key in _notifiedChannelKeys.value
        _notifiedChannelKeys.value = if (wasNotified) {
            _notifiedChannelKeys.value - key
        } else {
            _notifiedChannelKeys.value + key
        }
    }

    fun refreshUserProfile() {
        viewModelScope.launch {
            val (name, avatar) = app.innerTubeClient.fetchAccountProfile()
            if (!avatar.isNullOrBlank() || !name.isNullOrBlank()) {
                preferences.setUserProfile(name.orEmpty(), avatar.orEmpty())
            }
        }
    }

    fun refreshSubscribedChannels() {
        if (!settings.value.isSignedIn && app.innerTubeClient.cookie.isBlank()) {
            _homeState.value = _homeState.value.copy(
                subscribedChannels = emptyList(),
                followingVideos = emptyList(),
                isFollowingVideosLoading = false
            )
            return
        }
        viewModelScope.launch {
            val channels = repository.loadSubscribedChannels()
            _homeState.value = _homeState.value.copy(subscribedChannels = channels)
            if (channels.isNotEmpty()) {
                val syncedKeys = channels.flatMap { ch ->
                    listOfNotNull(
                        ch.channelId.takeIf { it.isNotBlank() },
                        ch.name.trim().lowercase().takeIf { it.isNotBlank() }
                    )
                }.toSet()
                _subscribedChannelKeys.value = _subscribedChannelKeys.value + syncedKeys
                refreshFollowingVideos(channels)
            } else {
                _homeState.value = _homeState.value.copy(
                    followingVideos = emptyList(),
                    isFollowingVideosLoading = false
                )
            }
        }
    }

    private fun refreshFollowingVideos(channels: List<SubscribedChannel>) {
        if (!settings.value.isSignedIn || channels.isEmpty()) {
            _homeState.value = _homeState.value.copy(
                followingVideos = emptyList(),
                isFollowingVideosLoading = false
            )
            return
        }
        followingVideosJob?.cancel()
        followingVideosJob = viewModelScope.launch {
            _homeState.value = _homeState.value.copy(isFollowingVideosLoading = true)
            runCatching {
                val sampleChannels = channels.filter { it.channelId.isNotBlank() }.take(8)
                val perChannelVideos = coroutineScope {
                    sampleChannels.map { ch ->
                        async {
                            runCatching {
                                repository.loadChannelVideos(ch.channelId).take(5)
                            }.getOrDefault(emptyList())
                        }
                    }.awaitAll()
                }
                // Interleave round-robin so the Following carousel shows a fresh mix across followed channels
                val mixed = mutableListOf<VideoItem>()
                val seen = LinkedHashSet<String>()
                val maxLen = perChannelVideos.maxOfOrNull { it.size } ?: 0
                for (idx in 0 until maxLen) {
                    for (list in perChannelVideos) {
                        val item = list.getOrNull(idx) ?: continue
                        if (seen.add(item.videoId)) {
                            mixed += item
                        }
                    }
                }
                _homeState.value = _homeState.value.copy(
                    followingVideos = mixed.take(18),
                    isFollowingVideosLoading = false
                )
            }.onFailure {
                _homeState.value = _homeState.value.copy(isFollowingVideosLoading = false)
            }
        }
    }

    fun openSubscribedChannel(channel: SubscribedChannel) {
        activeSearchBaseQuery = channel.name
        usedSearchExpansionQueries.clear()
        searchExpansionStep = 0
        _homeState.value = _homeState.value.copy(
            isSearchActive = true,
            searchQuery = channel.name,
            suggestions = emptyList(),
            isSearching = true,
            error = null
        )
        viewModelScope.launch {
            runCatching {
                val fromChannel = repository.loadChannelVideos(channel.channelId)
                val videos = fromChannel.ifEmpty { repository.searchVideos(channel.name).videos }
                _homeState.value = _homeState.value.copy(
                    searchResults = videos,
                    searchContinuationToken = null,
                    isSearching = false
                )
            }.onFailure { err ->
                _homeState.value = _homeState.value.copy(
                    isSearching = false,
                    error = err.message ?: "Failed to load channel"
                )
            }
        }
    }

    suspend fun fetchChannelVideos(channel: SubscribedChannel): List<VideoItem> {
        val fromChannel = if (channel.channelId.isNotBlank()) {
            runCatching { repository.loadChannelVideos(channel.channelId) }.getOrDefault(emptyList())
        } else emptyList()
        return fromChannel.ifEmpty {
            if (channel.name.isNotBlank()) {
                runCatching { repository.searchVideos(channel.name).videos }.getOrDefault(emptyList())
            } else emptyList()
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
        val urlMatch = Regex("""https?://\S+""").find(text)?.value ?: text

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

        val listId = Regex("""[?&]list=([A-Za-z0-9_-]+)""").find(urlMatch)?.groupValues?.getOrNull(1)
        if (!listId.isNullOrBlank()) {
            playYoutubePlaylist(listId)
            return
        }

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
        if (!active) {
            activeSearchBaseQuery = ""
            usedSearchExpansionQueries.clear()
            searchExpansionStep = 0
        }
        _homeState.value = _homeState.value.copy(
            isSearchActive = active,
            searchQuery = if (!active) "" else _homeState.value.searchQuery,
            suggestions = if (!active) emptyList() else _homeState.value.suggestions,
            searchResults = if (!active) emptyList() else _homeState.value.searchResults,
            searchContinuationToken = if (!active) null else _homeState.value.searchContinuationToken,
            isSearching = false,
            isSearchPaginating = false
        )
    }

    fun updateSearchQuery(query: String) {
        _homeState.value = _homeState.value.copy(searchQuery = query)
        suggestionJob?.cancel()
        if (query.isBlank()) {
            _homeState.value = _homeState.value.copy(
                suggestions = emptyList(),
                searchResults = emptyList(),
                searchContinuationToken = null
            )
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
        activeSearchBaseQuery = q
        usedSearchExpansionQueries.clear()
        usedSearchExpansionQueries.add(q.lowercase())
        searchExpansionStep = 0
        _homeState.value = _homeState.value.copy(
            searchQuery = q,
            suggestions = emptyList(),
            isSearching = true,
            isSearchPaginating = false,
            searchContinuationToken = null,
            error = null
        )
        viewModelScope.launch {
            preferences.recordSearchQuery(q)
            runCatching {
                val res = repository.searchVideos(q)
                _homeState.value = _homeState.value.copy(
                    searchResults = res.videos,
                    searchContinuationToken = res.continuationToken,
                    isSearching = false
                )
            }.onFailure { err ->
                _homeState.value = _homeState.value.copy(isSearching = false, error = err.message ?: "Search failed")
            }
        }
    }

    /**
     * Task 2d: Infinite smart search.
     * When the user scrolls to the end of search results, automatically searches again using:
     *   new keyword = user's original query + channel name of watched/played videos
     * ranked by watch engagement & recency, with seamless continuation and endless fallback.
     */
    fun loadMoreSearch() {
        val current = _homeState.value
        if (!current.isSearchActive || current.isSearching || current.isSearchPaginating) return
        val baseQuery = activeSearchBaseQuery.ifBlank { current.searchQuery.trim() }
        if (baseQuery.isBlank()) return

        viewModelScope.launch {
            _homeState.value = _homeState.value.copy(isSearchPaginating = true)
            runCatching {
                val existingIds = _homeState.value.searchResults.map { it.videoId }.toSet()
                var appended = emptyList<VideoItem>()
                var nextToken: String? = null

                // First use smart keyword expansion (original query + watched/played channel name)
                val nextSmartQuery = pickNextSmartSearchQuery(baseQuery, _homeState.value.searchResults)
                if (nextSmartQuery != null) {
                    val smartRes = repository.searchVideos(nextSmartQuery)
                    appended = smartRes.videos.filter { it.videoId !in existingIds }
                    nextToken = smartRes.continuationToken
                }

                // Fallback to continuation token if smart query yielded nothing new
                if (appended.isEmpty() && !current.searchContinuationToken.isNullOrBlank()) {
                    val contRes = repository.searchVideos(baseQuery, continuation = current.searchContinuationToken)
                    appended = contRes.videos.filter { it.videoId !in existingIds }
                    nextToken = contRes.continuationToken
                }

                // Second smart attempt if still empty
                if (appended.isEmpty()) {
                    val fallbackQuery = pickNextSmartSearchQuery(baseQuery, _homeState.value.searchResults)
                    if (fallbackQuery != null) {
                        val res = repository.searchVideos(fallbackQuery)
                        appended = res.videos.filter { it.videoId !in existingIds }
                        nextToken = res.continuationToken
                    }
                }

                _homeState.value = _homeState.value.copy(
                    searchResults = (_homeState.value.searchResults + appended).distinctBy { it.videoId },
                    searchContinuationToken = nextToken,
                    isSearchPaginating = false
                )
            }.onFailure {
                _homeState.value = _homeState.value.copy(isSearchPaginating = false)
            }
        }
    }

    private fun pickNextSmartSearchQuery(baseQuery: String, currentResults: List<VideoItem>): String? {
        val genericChannels = setOf("youtube", "youtube creator", "unknown", "")

        // 1. Score watched/played channels by completion ratio + recency
        val watchedChannels = playedTelemetry.value
            .sortedByDescending { t ->
                val completion = if (t.durationSec > 0L) (t.watchedSec.toFloat() / t.durationSec.toFloat()).coerceIn(0f, 1f) else 0.5f
                completion * 100f + (t.playedAtMs / 1_000_000_000f)
            }
            .map { it.channel.trim() }
            .filter { it.lowercase() !in genericChannels }

        // 2. Include watch history & favorite channels
        val historyChannels = watchHistory.value.map { it.channelName.trim() }
            .filter { it.lowercase() !in genericChannels }
        val favoriteChannels = favorites.value.map { it.channelName.trim() }
            .filter { it.lowercase() !in genericChannels }

        // 3. Include channels from current search results if user history is exhausted
        val resultChannels = currentResults.map { it.channelName.trim() }
            .filter { it.lowercase() !in genericChannels }

        val rankedChannels = (watchedChannels + historyChannels + favoriteChannels + resultChannels)
            .distinctBy { it.lowercase() }

        for (channel in rankedChannels) {
            if (baseQuery.contains(channel, ignoreCase = true)) continue
            val candidate = "$baseQuery $channel".trim()
            if (usedSearchExpansionQueries.add(candidate.lowercase())) {
                return candidate
            }
        }

        // 4. Endless refinement suffixes if all channel combinations were already fetched
        val suffixes = listOf("latest", "best", "full", "live", "mix", "hd", "official", "playlist", "highlights", "session")
        while (searchExpansionStep < suffixes.size * 3) {
            val suffix = suffixes[searchExpansionStep % suffixes.size]
            val cycle = searchExpansionStep / suffixes.size
            searchExpansionStep++
            val candidate = if (cycle == 0) "$baseQuery $suffix" else "$baseQuery $suffix ${2026 - cycle}"
            if (usedSearchExpansionQueries.add(candidate.lowercase())) {
                return candidate
            }
        }
        return null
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
            refreshSubscribedChannels()
            refreshUserProfile()
        }
    }

    fun onOAuthSignInSuccess(accessToken: String, refreshToken: String) {
        viewModelScope.launch {
            preferences.setYoutubeOAuth(accessToken, refreshToken)
            repository.setOAuthToken(accessToken)
            _showWebSignIn.value = false
            refreshHome()
            refreshYoutubePlaylists()
            refreshSubscribedChannels()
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
            preferences.setYoutubeOAuth("", "")
            repository.setCookie("")
            repository.setOAuthToken("")
            _ytPlaylists.value = emptyList()
            _likedVideoIds.value = emptySet()
            _dislikedVideoIds.value = emptySet()
            _subscribedChannelKeys.value = emptySet()
            _notifiedChannelKeys.value = emptySet()
            likedVideosHistory.clear()
            followingVideosJob?.cancel()
            _homeState.value = _homeState.value.copy(
                subscribedChannels = emptyList(),
                followingVideos = emptyList(),
                isFollowingVideosLoading = false
            )
            refreshHome()
        }
    }

    fun refreshHome(chip: FilterChipItem? = null, isPullRefresh: Boolean = false) {
        val targetChip = if (isPullRefresh) activeHomeChip else chip
        if (!isPullRefresh) {
            activeHomeChip = chip
        }
        usedHomeExpansionQueries.clear()
        homeExpansionStep = 0
        if (isPullRefresh) {
            homeSeedRotationStep++
        }
        if (targetChip == null || isPullRefresh) {
            refreshUsageRecommendations(
                isFirstLoad = !isPullRefresh && _homeState.value.recommendedVideos.isEmpty(),
                forceRefresh = isPullRefresh
            )
            if (isPullRefresh && settings.value.isSignedIn && _homeState.value.subscribedChannels.isNotEmpty()) {
                refreshFollowingVideos(_homeState.value.subscribedChannels)
            }
        }
        viewModelScope.launch {
            _homeState.value = _homeState.value.copy(
                isLoading = !isPullRefresh && _homeState.value.videos.isEmpty(),
                isRefreshing = isPullRefresh,
                error = null,
                selectedChipTitle = targetChip?.title ?: _homeState.value.selectedChipTitle
            )
            runCatching {
                val signals = buildCurrentForYouSignals()
                val playedIds = signals.playedVideos.map { it.videoId }.toSet()
                val historyIds = signals.watchHistory.map { it.videoId }.toSet()
                val currentVisibleIds = if (isPullRefresh) _homeState.value.videos.map { it.videoId }.toSet() else emptySet()
                val excludedIds = playedIds + historyIds + shownHomeIds + currentVisibleIds +
                    _homeState.value.recommendedVideos.map { it.videoId }.toSet()

                val isMainHome = targetChip == null || targetChip.title.equals("For You", ignoreCase = true) || targetChip.title.equals("All", ignoreCase = true)

                val feedDeferred = async { repository.loadHomeFeed(chip = targetChip) }

                // 1. "Because you watched / liked" related videos from a rotating seed video
                val relatedDeferred = async {
                    if (!isMainHome) return@async emptyList<VideoItem>()
                    val seedCandidates = (
                        signals.likedVideos +
                            favorites.value +
                            signals.watchHistory
                        ).distinctBy { it.videoId }.filter { it.videoId.isNotBlank() }
                    if (seedCandidates.isEmpty()) return@async emptyList<VideoItem>()
                    val seed = seedCandidates[homeSeedRotationStep % seedCandidates.size]
                    runCatching { repository.loadRelatedVideos(seed, emptyList()).take(16) }
                        .getOrDefault(emptyList())
                }

                // 2. Fresh personalized discovery query (never stale on pull-to-refresh!)
                val personalizedDeferred = async {
                    if (!isMainHome) return@async emptyList<VideoItem>()
                    val query = pickNextHomeDiscoveryQuery()
                        ?: recentSearches.value.firstOrNull()?.trim()
                        ?: return@async emptyList<VideoItem>()
                    runCatching { repository.searchVideos(query).videos.take(16) }
                        .getOrDefault(emptyList())
                }

                val feed = feedDeferred.await()
                val relatedToRecent = relatedDeferred.await()
                val personalizedSearch = personalizedDeferred.await()

                val mergedVideos = if (isMainHome) {
                    val spotifyPool = if (settings.value.showHomeSpotifyMix) getSpotifyMixPool() else emptyList()
                    ForYouFeedMixer.mixHomeFeed(
                        baseFeed = feed.videos,
                        relatedToRecent = relatedToRecent,
                        personalizedSearch = personalizedSearch,
                        signals = signals,
                        excludedIds = excludedIds,
                        spotifyFeed = spotifyPool
                    )
                } else {
                    val unseen = feed.videos.filter { it.videoId !in excludedIds }
                    val seenFallback = feed.videos.filter { it.videoId in excludedIds }.shuffled()
                    (unseen + seenFallback).distinctBy { it.videoId }
                }

                // Track newly surfaced top videos so next launch / pull-refresh stays fresh
                val newlyShown = mergedVideos.take(24).map { it.videoId }
                shownHomeIds.addAll(newlyShown)
                trimShownSet(shownHomeIds, maxSize = 250)
                preferences.saveShownFeedIds((shownHomeIds + shownForYouIds).toList())

                val mergedChips = if (feed.chips.isNotEmpty()) feed.chips else _homeState.value.chips
                _homeState.value = _homeState.value.copy(
                    chips = mergedChips,
                    selectedChipTitle = targetChip?.title ?: mergedChips.firstOrNull { it.selected }?.title ?: mergedChips.firstOrNull()?.title,
                    videos = mergedVideos,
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

    private fun getSpotifyMixPool(): List<VideoItem> {
        val playlists = localPlaylists.value
        val spotifyFirst = playlists.filter { it.name.contains("spotify", ignoreCase = true) } +
            playlists.filterNot { it.name.contains("spotify", ignoreCase = true) }
        return spotifyFirst.flatMap { it.videos }
            .filter { it.videoId.isNotBlank() }
            .distinctBy { it.videoId }
            .take(30)
    }

    private fun trimShownSet(set: LinkedHashSet<String>, maxSize: Int = 250) {
        if (set.size > maxSize) {
            val keep = set.toList().takeLast((maxSize * 0.7).toInt())
            set.clear()
            set.addAll(keep)
        }
    }

    private fun buildCurrentForYouSignals(): ForYouActivitySignals {
        val likedList = likedVideosHistory.values.toList().asReversed()
        return ForYouActivitySignals(
            playedVideos = playedTelemetry.value.take(12),
            watchHistory = watchHistory.value.take(12),
            favoriteMeta = favoriteMeta.value.take(10),
            likedVideos = likedList.take(10),
            followedChannels = _homeState.value.subscribedChannels.take(12),
            recentSearches = recentSearches.value.take(8),
            timeOfDay = ForYouProfileStore.currentTimeOfDay(),
            recentKeywordsUsed = recentForYouKeywords
        )
    }

    fun refreshUsageRecommendations(isFirstLoad: Boolean = false, forceRefresh: Boolean = false) {
        val signals = buildCurrentForYouSignals()
        val now = System.currentTimeMillis()
        val currentHash = ForYouProfileStore.buildProfileHash(signals)
        val playedIds = signals.playedVideos.map { it.videoId }.toSet()
        val homeIds = _homeState.value.videos.map { it.videoId }.toSet()
        val unseenPoolCount = cachedForYouPool.count {
            it.videoId !in shownForYouIds && it.videoId !in playedIds && it.videoId !in homeIds
        }

        val decision = ForYouRefreshPolicy.decide(
            RefreshPolicyInput(
                inFlight = jinaRecJob?.isActive == true,
                isFirstLoad = isFirstLoad,
                isColdStart = signals.isColdStart,
                nowMs = now,
                lastRefreshAtMs = lastLlmRefreshMs,
                currentProfileHash = currentHash,
                lastProfileHash = lastTelemetryFingerprint,
                cachedKeywords = cachedForYouKeywords.take(3),
                cachedKeywordsAtMs = cachedForYouKeywordsAtMs,
                unseenPoolCount = unseenPoolCount,
                forceRefresh = forceRefresh
            )
        )
        Log.d("ForYouRefreshPolicy", "path=${decision.logTag} unseenPool=$unseenPoolCount force=$forceRefresh elapsed=${now - lastLlmRefreshMs}ms")

        when (decision) {
            ForYouRefreshPath.IN_FLIGHT_IGNORE,
            ForYouRefreshPath.NOOP -> return

            ForYouRefreshPath.RESHUFFLE -> {
                val excluded = playedIds + homeIds + shownForYouIds
                val reshuffled = ForYouFeedMixer.reshuffleUnseen(
                    cachedPool = cachedForYouPool,
                    shownIds = shownForYouIds,
                    excludedIds = excluded,
                    visibleCount = ForYouConfig.INITIAL_VISIBLE_COUNT
                )
                if (reshuffled.isNotEmpty()) {
                    shownForYouIds.addAll(reshuffled.map { it.videoId })
                    trimShownSet(shownForYouIds)
                    _homeState.value = _homeState.value.copy(recommendedVideos = reshuffled)
                }
                lastLlmRefreshMs = now
                return
            }

            ForYouRefreshPath.COLD_START,
            ForYouRefreshPath.CACHED_KEYWORDS,
            ForYouRefreshPath.LLM -> {
                forYouExpansionStep = 0
                forYouRotationStep++
                jinaRecJob = viewModelScope.launch {
                    if (_homeState.value.recommendedVideos.isEmpty()) {
                        _homeState.value = _homeState.value.copy(isForYouLoading = true)
                    }
                    try {
                        val profileJson = ForYouProfileStore.buildProfileJson(signals)
                        val keywords: List<String> = when (decision) {
                            ForYouRefreshPath.COLD_START -> ForYouProfileStore.pickColdStartKeywords(
                                recentKeywordsUsed = recentForYouKeywords,
                                timeOfDay = signals.timeOfDay,
                                step = forYouRotationStep
                            )
                            ForYouRefreshPath.CACHED_KEYWORDS -> {
                                val base = cachedForYouKeywords.ifEmpty {
                                    ForYouProfileStore.extractFallbackKeywords(signals, cachedForYouKeywords, step = forYouRotationStep)
                                }
                                if (base.size >= 4) base
                                else base + ForYouProfileStore.pickExplorationKeyword(signals.timeOfDay, recentForYouKeywords + base, step = forYouRotationStep)
                            }
                            else -> {
                                val fromLlm = forYouLlmClient.generateKeywords(profileJson)
                                if (fromLlm != null) {
                                    cachedForYouKeywords = fromLlm
                                    cachedForYouKeywordsAtMs = now
                                    fromLlm
                                } else {
                                    ForYouProfileStore.extractFallbackKeywords(signals, cachedForYouKeywords, step = forYouRotationStep)
                                }
                            }
                        }
                        recentForYouKeywords = (keywords + recentForYouKeywords)
                            .distinctBy { it.lowercase() }
                            .take(ForYouConfig.MAX_RECENT_KEYWORDS)

                        val perKeywordLists = forYouSearchClient.searchAllParallel(keywords)
                        val personalizedLists = if (perKeywordLists.size > 1) perKeywordLists.dropLast(1) else perKeywordLists
                        val explorationList = if (perKeywordLists.size > 1) perKeywordLists.last() else emptyList()

                        val personalizedCandidates = personalizedLists.flatten().distinctBy { it.videoId }
                        val latestHomeIds = _homeState.value.videos.map { it.videoId }.toSet()
                        val excludedIds = playedIds + shownForYouIds + latestHomeIds

                        // AI re-ranking (falls back cleanly to local scoring inside ForYouFeedMixer)
                        val aiRankedIds = if (decision != ForYouRefreshPath.COLD_START && personalizedCandidates.size >= 2) {
                            forYouLlmClient.rerankCandidates(
                                profileJson = profileJson,
                                candidates = (personalizedCandidates + explorationList)
                                    .filter { it.videoId !in excludedIds }
                                    .distinctBy { it.videoId }
                            )
                        } else null

                        val mixed = ForYouFeedMixer.rankAndMix(
                            personalizedCandidates = personalizedCandidates,
                            explorationCandidates = explorationList,
                            signals = signals,
                            excludedIds = excludedIds,
                            aiRankedIds = aiRankedIds,
                            visibleCount = ForYouConfig.INITIAL_VISIBLE_COUNT
                        )

                        if (mixed.visible.isNotEmpty()) {
                            cachedForYouPool = mixed.fullPool
                            shownForYouIds.addAll(mixed.visible.map { it.videoId })
                            trimShownSet(shownForYouIds)
                            _homeState.value = _homeState.value.copy(
                                recommendedVideos = mixed.visible,
                                recommendedTopic = keywords.take(3).joinToString(" · "),
                                isForYouLoading = false
                            )
                            preferences.saveForYouCache(
                                pool = cachedForYouPool,
                                cachedKeywords = cachedForYouKeywords,
                                cachedKeywordsAtMs = cachedForYouKeywordsAtMs,
                                recentKeywordsUsed = recentForYouKeywords,
                                shownFeedIds = (shownHomeIds + shownForYouIds).toList()
                            )
                        } else {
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

    /**
     * Endless "For You" prefetch: triggered before the user reaches the end of the in-memory
     * For You list. Drains unseen ranked pool first, then fetches & AI-ranks the next batch
     * with ~25% exploration and zero repeats.
     */
    fun loadMoreForYou() {
        val current = _homeState.value
        if (current.isForYouLoading || current.isForYouPaginating || forYouPaginateJob?.isActive == true) return

        forYouPaginateJob = viewModelScope.launch {
            _homeState.value = _homeState.value.copy(isForYouPaginating = true)
            try {
                val existingIds = _homeState.value.recommendedVideos.map { it.videoId }.toSet()
                val homeIds = _homeState.value.videos.map { it.videoId }.toSet()
                val playedIds = playedTelemetry.value.map { it.videoId }.toSet()
                val excludedIds = existingIds + homeIds + shownForYouIds + playedIds

                // 1. Drain unseen items already ranked in cachedForYouPool
                val unseenFromPool = cachedForYouPool.filter { it.videoId !in excludedIds }
                if (unseenFromPool.size >= ForYouConfig.PAGE_BATCH_SIZE) {
                    val nextSlice = unseenFromPool.take(ForYouConfig.PAGE_BATCH_SIZE)
                    shownForYouIds.addAll(nextSlice.map { it.videoId })
                    trimShownSet(shownForYouIds)
                    _homeState.value = _homeState.value.copy(
                        recommendedVideos = (_homeState.value.recommendedVideos + nextSlice).distinctBy { it.videoId },
                        isForYouPaginating = false
                    )
                    return@launch
                }

                // 2. Fetch and rank a fresh batch using updated signals + new non-repeating keywords
                forYouExpansionStep++
                val signals = buildCurrentForYouSignals()
                val profileJson = ForYouProfileStore.buildProfileJson(signals)
                val nextKeywords = forYouLlmClient.generateKeywords(profileJson)
                    ?: ForYouProfileStore.extractFallbackKeywords(
                        signals = signals,
                        cachedKeywords = emptyList(),
                        step = forYouExpansionStep + forYouRotationStep
                    )
                recentForYouKeywords = (nextKeywords + recentForYouKeywords)
                    .distinctBy { it.lowercase() }
                    .take(ForYouConfig.MAX_RECENT_KEYWORDS)

                val perKeywordLists = forYouSearchClient.searchAllParallel(nextKeywords)
                val personalizedLists = if (perKeywordLists.size > 1) perKeywordLists.dropLast(1) else perKeywordLists
                val explorationList = if (perKeywordLists.size > 1) perKeywordLists.last() else emptyList()
                val personalizedCandidates = (unseenFromPool + personalizedLists.flatten()).distinctBy { it.videoId }

                val aiRankedIds = if (personalizedCandidates.size >= 2) {
                    forYouLlmClient.rerankCandidates(
                        profileJson = profileJson,
                        candidates = (personalizedCandidates + explorationList)
                            .filter { it.videoId !in excludedIds }
                            .distinctBy { it.videoId }
                    )
                } else null

                val mixed = ForYouFeedMixer.rankAndMix(
                    personalizedCandidates = personalizedCandidates,
                    explorationCandidates = explorationList,
                    signals = signals,
                    excludedIds = excludedIds,
                    aiRankedIds = aiRankedIds,
                    visibleCount = ForYouConfig.PAGE_BATCH_SIZE
                )

                val appended = mixed.visible.filter { it.videoId !in existingIds && it.videoId !in homeIds }
                if (appended.isNotEmpty()) {
                    cachedForYouPool = (cachedForYouPool + mixed.fullPool).distinctBy { it.videoId }.takeLast(80)
                    shownForYouIds.addAll(appended.map { it.videoId })
                    trimShownSet(shownForYouIds)
                    _homeState.value = _homeState.value.copy(
                        recommendedVideos = (_homeState.value.recommendedVideos + appended).distinctBy { it.videoId },
                        isForYouPaginating = false
                    )
                    preferences.saveShownFeedIds((shownHomeIds + shownForYouIds).toList())
                } else {
                    _homeState.value = _homeState.value.copy(isForYouPaginating = false)
                }
            } finally {
                _homeState.value = _homeState.value.copy(isForYouPaginating = false)
            }
        }
    }

    /**
     * Truly endless, related Home feed scroll:
     * Uses YouTube continuation + related-to-watched + smart discovery batches,
     * excluding already-shown & played IDs so scrolling never repeats.
     */
    fun loadMoreHome() {
        val current = _homeState.value
        if (current.isPaginating || current.isLoading || current.isSearchActive) return

        viewModelScope.launch {
            _homeState.value = current.copy(isPaginating = true)
            runCatching {
                val existingIds = _homeState.value.videos.map { it.videoId }.toSet()
                val recIds = _homeState.value.recommendedVideos.map { it.videoId }.toSet()
                val playedIds = playedTelemetry.value.map { it.videoId }.toSet()
                val strictExcluded = existingIds + recIds + playedIds + shownHomeIds
                var newVideos = emptyList<VideoItem>()
                var nextToken: String? = current.continuationToken

                if (!nextToken.isNullOrBlank()) {
                    val next = repository.loadHomeFeed(continuation = nextToken)
                    newVideos = next.videos.filter { it.videoId !in strictExcluded }
                    nextToken = next.continuationToken
                }

                // If continuation ran out or returned too few unseen videos, fetch related/smart discovery batch
                if (newVideos.size < 4) {
                    val smartQuery = pickNextHomeDiscoveryQuery()
                    if (smartQuery != null) {
                        val discovered = repository.searchVideos(smartQuery)
                        val smartNew = discovered.videos.filter { it.videoId !in strictExcluded }
                        val smartFallback = if (smartNew.isEmpty()) {
                            discovered.videos.filter { it.videoId !in existingIds }
                        } else emptyList()
                        newVideos = (newVideos + smartNew + smartFallback).distinctBy { it.videoId }
                        if (nextToken == null) nextToken = discovered.continuationToken
                    }
                }

                val signals = buildCurrentForYouSignals()
                val rankedBatch = newVideos.sortedByDescending {
                    ForYouFeedMixer.scoreCandidateLocally(it, signals) + kotlin.random.Random.nextDouble(0.0, 2.0)
                }

                if (rankedBatch.isNotEmpty()) {
                    shownHomeIds.addAll(rankedBatch.map { it.videoId })
                    trimShownSet(shownHomeIds)
                    preferences.saveShownFeedIds((shownHomeIds + shownForYouIds).toList())
                }

                _homeState.value = _homeState.value.copy(
                    videos = (_homeState.value.videos + rankedBatch).distinctBy { it.videoId },
                    continuationToken = nextToken,
                    isPaginating = false
                )
            }.onFailure {
                _homeState.value = _homeState.value.copy(isPaginating = false)
            }
        }
    }

    private fun pickNextHomeDiscoveryQuery(): String? {
        val genericChannels = setOf("youtube", "youtube creator", "unknown", "")
        val candidates = buildList {
            // 1. Recent search queries (rotated per refresh)
            recentSearches.value.take(6).forEach { q ->
                add(q)
                add("$q latest")
                add("$q mix")
            }
            // 2. Active chip context
            activeHomeChip?.let { chip ->
                if (!chip.fallbackQuery.isNullOrBlank()) add("${chip.fallbackQuery} new")
                else if (chip.title.isNotBlank() && !chip.title.equals("All", ignoreCase = true) && !chip.title.equals("For You", ignoreCase = true)) {
                    add("${chip.title} trending videos")
                }
            }
            // 3. Liked, strongly watched & favorited channels + ForYou keywords
            likedVideosHistory.values.toList().asReversed().take(6).forEach { v ->
                val shortTitle = v.title.split(" ").filter { it.length > 2 }.take(3).joinToString(" ")
                if (shortTitle.isNotBlank()) add(shortTitle)
                if (v.channelName.isNotBlank() && v.channelName.lowercase() !in genericChannels) add("${v.channelName} latest")
            }
            playedTelemetry.value
                .sortedByDescending { it.watchedSec }
                .map { it.channel.trim() }
                .filter { it.lowercase() !in genericChannels }
                .distinctBy { it.lowercase() }
                .forEach { ch -> add("$ch videos") }
            favorites.value.map { it.channelName.trim() }
                .filter { it.lowercase() !in genericChannels }
                .distinctBy { it.lowercase() }
                .forEach { ch -> add("$ch best") }
            cachedForYouKeywords.forEach { add(it) }
            watchHistory.value.take(8).forEach { v ->
                val shortTitle = v.title.split(" ").filter { it.length > 2 }.take(3).joinToString(" ")
                if (shortTitle.isNotBlank()) add(shortTitle)
            }
            // 4. Channels from current feed for infinite organic expansion
            _homeState.value.videos.takeLast(12)
                .map { it.channelName.trim() }
                .filter { it.lowercase() !in genericChannels }
                .distinct()
                .forEach { ch -> add("$ch latest") }
        }.distinctBy { it.trim().lowercase() }

        if (candidates.isNotEmpty()) {
            val startIdx = homeSeedRotationStep % candidates.size
            val rotated = candidates.drop(startIdx) + candidates.take(startIdx)
            for (q in rotated) {
                val clean = q.trim()
                if (clean.length >= 2 && usedHomeExpansionQueries.add(clean.lowercase())) {
                    return clean
                }
            }
        }

        val evergreenTopics = ForYouConfig.DEFAULT_COLD_START_KEYWORDS
        val topicIdx = (homeExpansionStep + homeSeedRotationStep) % evergreenTopics.size
        val topic = evergreenTopics[topicIdx]
        val cycle = homeExpansionStep / evergreenTopics.size
        homeExpansionStep++
        val finalQuery = if (cycle == 0) topic else "$topic part ${cycle + 1}"
        usedHomeExpansionQueries.add(finalQuery.lowercase())
        return finalQuery
    }

    fun playVideo(video: VideoItem, expandPlayer: Boolean = true) {
        if (video.videoId.isNotBlank()) {
            shownHomeIds.add(video.videoId)
            shownForYouIds.add(video.videoId)
            trimShownSet(shownHomeIds)
            trimShownSet(shownForYouIds)
            viewModelScope.launch { preferences.saveShownFeedIds((shownHomeIds + shownForYouIds).toList()) }
        }
        val telemetry = playedTelemetry.value.firstOrNull { it.videoId == video.videoId }
        val resumeMs = if (
            telemetry != null &&
            telemetry.durationSec >= 60L &&
            telemetry.watchedSec >= 15L &&
            telemetry.watchedSec < (telemetry.durationSec * 0.92).toLong()
        ) {
            telemetry.watchedSec * 1000L
        } else 0L
        viewModelScope.launch { preferences.recordPlayedTelemetry(video, 0L, 0L) }
        if (settings.value.isSignedIn && _homeState.value.recommendedVideos.isEmpty()) {
            refreshUsageRecommendations(isFirstLoad = true)
        }
        viewModelScope.launch { preferences.recordHistory(video) }
        playerController.playVideo(
            video = video,
            preferredQualityHeight = playerController.effectivePreferredQualityHeight(),
            initialSeekMs = resumeMs
        )
        if (expandPlayer) _isPlayerExpanded.value = true
    }

    fun enqueuePlayNext(video: VideoItem) = playerController.enqueuePlayNext(video)
    fun enqueueLast(video: VideoItem) = playerController.enqueueLast(video)
    fun removeFromQueue(videoId: String) = playerController.removeFromQueue(videoId)
    fun shuffleUpNext() = playerController.shuffleUpNext()
    fun clearManualQueue() = playerController.clearManualQueue()
    fun clearResumeToast() = playerController.clearResumeToast()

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
    fun setUpNextLayoutMode(mode: FeedLayoutMode) = viewModelScope.launch { preferences.setUpNextLayoutMode(mode) }
    fun setSearchLayoutMode(mode: FeedLayoutMode) = viewModelScope.launch { preferences.setSearchLayoutMode(mode) }

    fun loadCommentsForVideo(videoId: String, forceReload: Boolean = false) {
        val cleanId = videoId.trim()
        if (cleanId.isBlank()) return
        val current = _commentsState.value
        if (!forceReload && current.videoId == cleanId && (current.comments.isNotEmpty() || current.isLoading || current.commentsDisabled)) {
            return
        }
        commentsLoadJob?.cancel()
        commentsTopToken = null
        commentsNewestToken = null
        commentsCreateParams = null
        _commentsState.value = CommentsUiState(
            videoId = cleanId,
            sortMode = CommentSortMode.TOP,
            isLoading = true
        )
        commentsLoadJob = viewModelScope.launch {
            runCatching {
                repository.loadComments(cleanId, sortMode = CommentSortMode.TOP)
            }.onSuccess { page ->
                commentsTopToken = page.topSortToken
                commentsNewestToken = page.newestSortToken
                commentsCreateParams = page.createCommentParams
                _commentsState.value = _commentsState.value.copy(
                    totalCountText = page.totalCountText,
                    comments = page.comments,
                    continuationToken = page.continuationToken,
                    commentsDisabled = page.commentsDisabled,
                    isLoading = false,
                    errorMessage = null
                )
            }.onFailure {
                _commentsState.value = _commentsState.value.copy(
                    isLoading = false,
                    errorMessage = "Could not load comments. Please try again."
                )
            }
        }
    }

    fun switchCommentSort(mode: CommentSortMode) {
        val current = _commentsState.value
        if (current.videoId.isBlank() || current.sortMode == mode) return
        commentsLoadJob?.cancel()
        _commentsState.value = current.copy(
            sortMode = mode,
            comments = emptyList(),
            continuationToken = null,
            isLoading = true,
            isPaginating = false,
            errorMessage = null,
            expandedReplyIds = emptySet()
        )
        val sortToken = if (mode == CommentSortMode.NEWEST) commentsNewestToken else commentsTopToken
        commentsLoadJob = viewModelScope.launch {
            runCatching {
                repository.loadComments(
                    videoId = current.videoId,
                    sortMode = mode,
                    continuation = sortToken
                )
            }.onSuccess { page ->
                if (page.topSortToken != null) commentsTopToken = page.topSortToken
                if (page.newestSortToken != null) commentsNewestToken = page.newestSortToken
                if (page.createCommentParams != null) commentsCreateParams = page.createCommentParams
                _commentsState.value = _commentsState.value.copy(
                    totalCountText = page.totalCountText.ifBlank { current.totalCountText },
                    comments = page.comments,
                    continuationToken = page.continuationToken,
                    commentsDisabled = page.commentsDisabled,
                    isLoading = false,
                    errorMessage = null
                )
            }.onFailure {
                _commentsState.value = _commentsState.value.copy(
                    isLoading = false,
                    errorMessage = "Could not load comments. Please try again."
                )
            }
        }
    }

    fun loadMoreComments() {
        val current = _commentsState.value
        val token = current.continuationToken
        if (current.videoId.isBlank() || token.isNullOrBlank() || current.isLoading || current.isPaginating) return
        _commentsState.value = current.copy(isPaginating = true)
        viewModelScope.launch {
            runCatching {
                repository.loadComments(
                    videoId = current.videoId,
                    sortMode = current.sortMode,
                    continuation = token
                )
            }.onSuccess { page ->
                _commentsState.value = _commentsState.value.copy(
                    comments = (_commentsState.value.comments + page.comments).distinctBy { it.commentId },
                    continuationToken = page.continuationToken,
                    isPaginating = false
                )
            }.onFailure {
                _commentsState.value = _commentsState.value.copy(isPaginating = false)
            }
        }
    }

    fun toggleCommentReplies(comment: CommentItem) {
        val current = _commentsState.value
        val id = comment.commentId
        if (id in current.expandedReplyIds) {
            _commentsState.value = current.copy(expandedReplyIds = current.expandedReplyIds - id)
            return
        }
        val alreadyLoaded = current.repliesByCommentId[id] != null
        _commentsState.value = current.copy(
            expandedReplyIds = current.expandedReplyIds + id,
            loadingReplyIds = if (alreadyLoaded) current.loadingReplyIds else current.loadingReplyIds + id
        )
        if (alreadyLoaded) return
        val token = comment.repliesContinuationToken
        if (token.isNullOrBlank()) {
            _commentsState.value = _commentsState.value.copy(
                loadingReplyIds = _commentsState.value.loadingReplyIds - id,
                repliesByCommentId = _commentsState.value.repliesByCommentId + (id to emptyList())
            )
            return
        }
        viewModelScope.launch {
            val replies = repository.loadCommentReplies(token)
            _commentsState.value = _commentsState.value.copy(
                loadingReplyIds = _commentsState.value.loadingReplyIds - id,
                repliesByCommentId = _commentsState.value.repliesByCommentId + (id to replies)
            )
        }
    }

    fun toggleLikeComment(comment: CommentItem) {
        if (!settings.value.isSignedIn) return
        val id = comment.commentId
        val updated = _commentsState.value.comments.map { item ->
            if (item.commentId == id) item.copy(isLikedByMe = !item.isLikedByMe) else item
        }
        _commentsState.value = _commentsState.value.copy(comments = updated)
        val params = comment.likeActionParams
        if (!params.isNullOrBlank()) {
            viewModelScope.launch { repository.likeComment(params) }
        }
    }

    fun postComment(text: String) {
        if (!settings.value.isSignedIn) return
        val clean = text.trim()
        if (clean.isBlank()) return
        val current = _commentsState.value
        val params = commentsCreateParams
        val optimistic = CommentItem(
            commentId = "local_${System.currentTimeMillis()}",
            authorName = settings.value.userDisplayName.ifBlank { "You" },
            authorAvatarUrl = settings.value.userAvatarUrl,
            publishedTimeText = "Just now",
            text = clean,
            likeCount = 0L,
            replyCount = 0
        )
        _commentsState.value = current.copy(
            isPosting = true,
            comments = listOf(optimistic) + current.comments
        )
        viewModelScope.launch {
            if (!params.isNullOrBlank()) {
                repository.postComment(params, clean)
            }
            _commentsState.value = _commentsState.value.copy(isPosting = false)
        }
    }
    fun setDynamicThumbnailUi(enabled: Boolean) = viewModelScope.launch { preferences.setDynamicThumbnailUi(enabled) }
    fun setLiquidGlassBlur(enabled: Boolean) = viewModelScope.launch { preferences.setLiquidGlassBlur(enabled) }
    fun setBeatSync(enabled: Boolean) = viewModelScope.launch { preferences.setBeatSync(enabled) }
    fun setBackgroundPlay(enabled: Boolean) = viewModelScope.launch { preferences.setBackgroundPlay(enabled) }
    fun setAutoPip(enabled: Boolean) = viewModelScope.launch { preferences.setAutoPip(enabled) }
    fun setPreferredQuality(height: Int) = viewModelScope.launch { preferences.setPreferredQuality(height) }
    fun setStreamEngine(engine: StreamEngine) = viewModelScope.launch { preferences.setStreamEngine(engine) }
    fun setSponsorBlock(enabled: Boolean) = viewModelScope.launch { preferences.setSponsorBlock(enabled) }
    fun setReturnYouTubeDislike(enabled: Boolean) = viewModelScope.launch { preferences.setReturnYouTubeDislike(enabled) }
    fun setAmoledBlack(enabled: Boolean) = viewModelScope.launch { preferences.setAmoledBlack(enabled) }
    fun setCustomAccentHex(hex: String) = viewModelScope.launch { preferences.setCustomAccentHex(hex) }
    fun setCompactNavOnScroll(enabled: Boolean) = viewModelScope.launch { preferences.setCompactNavOnScroll(enabled) }
    fun setShowHomeFollowing(enabled: Boolean) = viewModelScope.launch { preferences.setShowHomeFollowing(enabled) }
    fun setShowHomeQuickPicks(enabled: Boolean) = viewModelScope.launch { preferences.setShowHomeQuickPicks(enabled) }
    fun setShowHomeForYou(enabled: Boolean) = viewModelScope.launch { preferences.setShowHomeForYou(enabled) }
    fun setShowHomeSpotifyMix(enabled: Boolean) = viewModelScope.launch { preferences.setShowHomeSpotifyMix(enabled) }
    fun setWifiQuality(height: Int) = viewModelScope.launch { preferences.setWifiQuality(height) }
    fun setMobileQuality(height: Int) = viewModelScope.launch { preferences.setMobileQuality(height) }
    fun setDeArrow(enabled: Boolean) = viewModelScope.launch { preferences.setDeArrow(enabled) }
    fun setVocalRemover(enabled: Boolean) = viewModelScope.launch { preferences.setVocalRemover(enabled) }
    fun setCrossfadeSeconds(seconds: Int) = viewModelScope.launch { preferences.setCrossfadeSeconds(seconds) }
    fun setSeekIntervalSeconds(seconds: Int) = viewModelScope.launch { preferences.setSeekIntervalSeconds(seconds) }
    fun setCloudflareDns(enabled: Boolean) = viewModelScope.launch { preferences.setCloudflareDns(enabled) }
    fun setFloatingBottomNav(enabled: Boolean) = viewModelScope.launch { preferences.setFloatingBottomNav(enabled) }
    fun setCardCornerRadiusDp(dp: Int) = viewModelScope.launch { preferences.setCardCornerRadiusDp(dp) }
    fun setListItemDensity(density: ListItemDensity) = viewModelScope.launch { preferences.setListItemDensity(density) }
    fun setShowChannelAvatars(enabled: Boolean) = viewModelScope.launch { preferences.setShowChannelAvatars(enabled) }
    fun setShowViewCounts(enabled: Boolean) = viewModelScope.launch { preferences.setShowViewCounts(enabled) }
    fun setShowDurationBadges(enabled: Boolean) = viewModelScope.launch { preferences.setShowDurationBadges(enabled) }
    fun setShowGlassOnListItems(enabled: Boolean) = viewModelScope.launch { preferences.setShowGlassOnListItems(enabled) }
    fun setSpatialAudioMode(mode: SpatialAudioMode) = viewModelScope.launch { preferences.setSpatialAudioMode(mode) }
    fun setReverbAmount(amount: Float) = viewModelScope.launch { preferences.setReverbAmount(amount) }
    fun setHeadphoneProfileId(id: String) = viewModelScope.launch { preferences.setHeadphoneProfileId(id) }
    fun setSkipSilence(enabled: Boolean) = viewModelScope.launch { preferences.setSkipSilence(enabled) }
    fun setCaptionsEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setCaptionsEnabled(enabled) }
    fun setRepeatMode(mode: RepeatModeOption) = viewModelScope.launch { preferences.setRepeatMode(mode) }
    fun setAutoplayEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setAutoplayEnabled(enabled) }
    suspend fun exportSettingsBackup(): String = preferences.exportBackupJson()
    suspend fun importSettingsBackup(raw: String): Boolean = preferences.importBackupJson(raw)

    fun importSpotifyLink(rawUrl: String) {
        if (rawUrl.isBlank()) return
        viewModelScope.launch {
            _spotifyImportStatus.value = "Reading Spotify link..."
            runCatching {
                val (playlistName, videos) = spotifyImporter.importTracksToVideos(
                    rawUrl = rawUrl,
                    searchYouTube = { q -> repository.searchVideos(q).videos },
                    onProgress = { done, total, title ->
                        _spotifyImportStatus.value = "Importing $done/$total: $title"
                    }
                )
                if (videos.isEmpty()) {
                    _spotifyImportStatus.value = "No matching tracks found on YouTube."
                } else {
                    preferences.createPlaylistWithVideos(playlistName, videos)
                    _spotifyImportStatus.value = "Imported ${videos.size} tracks into '$playlistName'"
                }
            }.onFailure { err ->
                _spotifyImportStatus.value = err.message ?: "Spotify import failed."
            }
            kotlinx.coroutines.delay(4000L)
            _spotifyImportStatus.value = null
        }
    }
}
