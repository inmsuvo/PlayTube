package com.suvo.playtube.data.repository

import com.suvo.playtube.data.innertube.InnerTubeClient
import com.suvo.playtube.data.innertube.StreamResolver
import com.suvo.playtube.data.innertube.YouTubeParser
import com.suvo.playtube.data.model.FilterChipItem
import com.suvo.playtube.data.model.HomeFeedResult
import com.suvo.playtube.data.model.PlaylistSummary
import com.suvo.playtube.data.model.SubscribedChannel
import com.suvo.playtube.data.model.ResolvedStream
import com.suvo.playtube.data.model.VideoItem

class PlayTubeRepository(
    private val innerTubeClient: InnerTubeClient,
    private val streamResolver: StreamResolver
) {
    private val guestDefaultChips = listOf(
        FilterChipItem("For You", fallbackQuery = null, selected = true),
        FilterChipItem("Music", fallbackQuery = "trending music videos 2026"),
        FilterChipItem("Gaming", fallbackQuery = "trending gaming videos"),
        FilterChipItem("Tech", fallbackQuery = "tech reviews android smartphones"),
        FilterChipItem("Podcasts", fallbackQuery = "popular podcasts full episode"),
        FilterChipItem("Live", fallbackQuery = "live news music stream"),
        FilterChipItem("Movies", fallbackQuery = "official movie trailers 2026")
    )

    fun setCookie(cookie: String) {
        innerTubeClient.cookie = cookie
    }

    suspend fun getSearchSuggestions(query: String): List<String> = innerTubeClient.getSearchSuggestions(query)

    suspend fun loadHomeFeed(chip: FilterChipItem? = null, continuation: String? = null): HomeFeedResult {
        if (chip != null && !chip.fallbackQuery.isNullOrBlank() && chip.browseParams.isNullOrBlank()) {
            val searchFeed = searchVideos(chip.fallbackQuery)
            return searchFeed.copy(chips = guestDefaultChips.map { it.copy(selected = it.title == chip.title) })
        }

        val primary = runCatching {
            val response = innerTubeClient.browseHome(params = chip?.browseParams, continuation = continuation)
            YouTubeParser.parseHomeResponse(response)
        }.getOrNull()

        if (primary != null && primary.videos.isNotEmpty()) return primary
        if (continuation != null) return HomeFeedResult()

        val trending = runCatching {
            val resp = innerTubeClient.browseTrending()
            YouTubeParser.parseHomeResponse(resp)
        }.getOrNull()

        if (trending != null && trending.videos.isNotEmpty()) {
            return trending.copy(chips = if (trending.chips.isNotEmpty()) trending.chips else guestDefaultChips)
        }

        val kioskVideos = streamResolver.fetchGuestKioskFeed()
        if (kioskVideos.isNotEmpty()) return HomeFeedResult(chips = guestDefaultChips, videos = kioskVideos)

        return searchVideos("trending music videos").copy(chips = guestDefaultChips)
    }

    suspend fun loadYoutubePlaylists(): List<PlaylistSummary> {
        if (innerTubeClient.cookie.isBlank()) return emptyList()
        return runCatching {
            val resp = innerTubeClient.browseUserPlaylists()
            YouTubeParser.parseUserPlaylists(resp)
        }.getOrDefault(emptyList())
    }

    suspend fun loadPlaylistVideos(playlistId: String): List<VideoItem> {
        return runCatching {
            val resp = innerTubeClient.browsePlaylist(playlistId)
            YouTubeParser.parseHomeResponse(resp).videos
        }.getOrDefault(emptyList())
    }

    suspend fun searchVideos(query: String, continuation: String? = null): HomeFeedResult {
        val response = innerTubeClient.searchVideos(query = query, continuation = continuation)
        return YouTubeParser.parseSearchResponse(response)
    }

    suspend fun loadRelatedVideos(video: VideoItem, fromStream: List<VideoItem>): List<VideoItem> {
        if (fromStream.isNotEmpty()) return fromStream
        val nextParsed = runCatching {
            val response = innerTubeClient.getRelatedNext(video.videoId)
            YouTubeParser.parseRelatedVideos(response).filter { it.videoId != video.videoId }
        }.getOrDefault(emptyList())
        if (nextParsed.isNotEmpty()) return nextParsed

        val seedQuery = "${video.channelName} ${video.title.split(" ").take(3).joinToString(" ")}".trim()
        return runCatching {
            searchVideos(seedQuery).videos.filter { it.videoId != video.videoId }
        }.getOrDefault(emptyList())
    }

    suspend fun loadSubscribedChannels(): List<SubscribedChannel> {
        if (innerTubeClient.cookie.isBlank()) return emptyList()
        return runCatching {
            val resp = innerTubeClient.browseSubscribedChannels()
            YouTubeParser.parseSubscribedChannels(resp)
        }.getOrDefault(emptyList())
    }

    suspend fun loadChannelVideos(channelId: String): List<VideoItem> {
        if (channelId.isBlank()) return emptyList()
        return runCatching {
            val resp = innerTubeClient.browseChannelVideos(channelId)
            YouTubeParser.parseHomeResponse(resp).videos
        }.getOrDefault(emptyList())
    }

    suspend fun likeVideo(videoId: String): Boolean = runCatching {
        if (innerTubeClient.cookie.isBlank()) return false
        innerTubeClient.likeVideo(videoId)
        true
    }.getOrDefault(false)

    suspend fun dislikeVideo(videoId: String): Boolean = runCatching {
        if (innerTubeClient.cookie.isBlank()) return false
        innerTubeClient.dislikeVideo(videoId)
        true
    }.getOrDefault(false)

    suspend fun removeLikeVideo(videoId: String): Boolean = runCatching {
        if (innerTubeClient.cookie.isBlank()) return false
        innerTubeClient.removeLikeVideo(videoId)
        true
    }.getOrDefault(false)

    suspend fun subscribeChannel(channelId: String): Boolean = runCatching {
        if (innerTubeClient.cookie.isBlank() || channelId.isBlank()) return false
        innerTubeClient.subscribeChannel(channelId)
        true
    }.getOrDefault(false)

    suspend fun unsubscribeChannel(channelId: String): Boolean = runCatching {
        if (innerTubeClient.cookie.isBlank() || channelId.isBlank()) return false
        innerTubeClient.unsubscribeChannel(channelId)
        true
    }.getOrDefault(false)

    suspend fun resolveStream(videoId: String, forceRefresh: Boolean = false): ResolvedStream {
        return streamResolver.resolve(videoId, forceRefresh)
    }
}
