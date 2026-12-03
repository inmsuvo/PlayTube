package com.suvo.playtube.data.repository

import com.suvo.playtube.data.innertube.InnerTubeClient
import com.suvo.playtube.data.innertube.StreamResolver
import com.suvo.playtube.data.innertube.CommentsParser
import com.suvo.playtube.data.innertube.YouTubeParser
import com.suvo.playtube.data.model.CommentItem
import com.suvo.playtube.data.model.CommentSortMode
import com.suvo.playtube.data.model.CommentsPageResult
import com.suvo.playtube.data.model.FilterChipItem
import com.suvo.playtube.data.model.HomeFeedResult
import com.suvo.playtube.data.model.PlaylistSummary
import com.suvo.playtube.data.model.SubscribedChannel
import com.suvo.playtube.data.model.ResolvedStream
import com.suvo.playtube.data.model.StreamEngine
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

    fun setOAuthToken(token: String) {
        innerTubeClient.oauthAccessToken = token
    }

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
        if (innerTubeClient.cookie.isBlank() && innerTubeClient.oauthAccessToken.isBlank()) return emptyList()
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
        val cleanedStream = fromStream
            .filter { it.videoId.isNotBlank() && it.videoId != video.videoId }
            .distinctBy { it.videoId }
        if (cleanedStream.size >= 3) return cleanedStream

        val nextParsed = runCatching {
            val response = innerTubeClient.getRelatedNext(video.videoId)
            YouTubeParser.parseRelatedVideos(response)
                .filter { it.videoId.isNotBlank() && it.videoId != video.videoId }
                .distinctBy { it.videoId }
        }.getOrDefault(emptyList())
        if (nextParsed.isNotEmpty()) {
            return (cleanedStream + nextParsed).distinctBy { it.videoId }
        }

        val seedQuery = "${video.channelName} ${video.title.split(" ").take(3).joinToString(" ")}".trim()
        val searchFallback = runCatching {
            searchVideos(seedQuery).videos
                .filter { it.videoId.isNotBlank() && it.videoId != video.videoId }
                .distinctBy { it.videoId }
        }.getOrDefault(emptyList())
        return (cleanedStream + searchFallback).distinctBy { it.videoId }
    }

    suspend fun loadSubscribedChannels(): List<SubscribedChannel> {
        if (innerTubeClient.cookie.isBlank() && innerTubeClient.oauthAccessToken.isBlank()) return emptyList()
        return runCatching {
            val resp = innerTubeClient.browseSubscribedChannels()
            val direct = YouTubeParser.parseSubscribedChannels(resp)
            if (direct.isNotEmpty()) return@runCatching direct
            // On TV OAuth, FEsubscriptions returns subscribed videos; derive channels from them if channel tiles are absent
            val videos = YouTubeParser.parseHomeResponse(resp).videos
            videos
                .filter { it.channelName.isNotBlank() && it.channelName != "YouTube" }
                .distinctBy { it.channelId.ifBlank { it.channelName.lowercase() } }
                .map { v ->
                    SubscribedChannel(
                        channelId = v.channelId.ifBlank { v.channelName },
                        name = v.channelName,
                        avatarUrl = v.channelAvatarUrl.orEmpty().ifBlank { v.thumbnailUrl }
                    )
                }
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
        if (innerTubeClient.cookie.isBlank() && innerTubeClient.oauthAccessToken.isBlank()) return false
        innerTubeClient.likeVideo(videoId)
        true
    }.getOrDefault(false)

    suspend fun dislikeVideo(videoId: String): Boolean = runCatching {
        if (innerTubeClient.cookie.isBlank() && innerTubeClient.oauthAccessToken.isBlank()) return false
        innerTubeClient.dislikeVideo(videoId)
        true
    }.getOrDefault(false)

    suspend fun removeLikeVideo(videoId: String): Boolean = runCatching {
        if (innerTubeClient.cookie.isBlank() && innerTubeClient.oauthAccessToken.isBlank()) return false
        innerTubeClient.removeLikeVideo(videoId)
        true
    }.getOrDefault(false)

    suspend fun subscribeChannel(channelId: String): Boolean = runCatching {
        if ((innerTubeClient.cookie.isBlank() && innerTubeClient.oauthAccessToken.isBlank()) || channelId.isBlank()) return false
        innerTubeClient.subscribeChannel(channelId)
        true
    }.getOrDefault(false)

    suspend fun unsubscribeChannel(channelId: String): Boolean = runCatching {
        if ((innerTubeClient.cookie.isBlank() && innerTubeClient.oauthAccessToken.isBlank()) || channelId.isBlank()) return false
        innerTubeClient.unsubscribeChannel(channelId)
        true
    }.getOrDefault(false)

    suspend fun loadComments(
        videoId: String,
        sortMode: CommentSortMode = CommentSortMode.TOP,
        continuation: String? = null
    ): CommentsPageResult {
        if (videoId.isBlank()) return CommentsPageResult()
        if (!continuation.isNullOrBlank()) {
            val resp = innerTubeClient.getNextContinuation(continuation)
            return CommentsParser.parseCommentsPage(resp)
        }
        val nextResp = innerTubeClient.getRelatedNext(videoId)
        val entry = CommentsParser.extractEntryPoint(nextResp)
        if (entry.commentsDisabled) {
            return CommentsPageResult(totalCountText = entry.totalCountText, commentsDisabled = true)
        }
        val initialToken = entry.initialContinuationToken ?: return CommentsPageResult(totalCountText = entry.totalCountText)
        val firstResp = innerTubeClient.getNextContinuation(initialToken)
        val firstPage = CommentsParser.parseCommentsPage(firstResp)
        val mergedCount = firstPage.totalCountText.ifBlank { entry.totalCountText }

        if (sortMode == CommentSortMode.NEWEST && !firstPage.newestSortToken.isNullOrBlank()) {
            val newestResp = innerTubeClient.getNextContinuation(firstPage.newestSortToken)
            val newestPage = CommentsParser.parseCommentsPage(newestResp)
            return newestPage.copy(
                totalCountText = newestPage.totalCountText.ifBlank { mergedCount },
                topSortToken = newestPage.topSortToken ?: firstPage.topSortToken,
                newestSortToken = newestPage.newestSortToken ?: firstPage.newestSortToken,
                createCommentParams = newestPage.createCommentParams ?: firstPage.createCommentParams
            )
        }
        return firstPage.copy(totalCountText = mergedCount)
    }

    suspend fun loadCommentReplies(continuationToken: String): List<CommentItem> {
        if (continuationToken.isBlank()) return emptyList()
        return runCatching {
            val resp = innerTubeClient.getNextContinuation(continuationToken)
            CommentsParser.parseCommentsPage(resp).comments
        }.getOrDefault(emptyList())
    }

    suspend fun postComment(createCommentParams: String, text: String): Boolean = runCatching {
        if (innerTubeClient.cookie.isBlank() || createCommentParams.isBlank() || text.isBlank()) return false
        innerTubeClient.createComment(createCommentParams, text)
        true
    }.getOrDefault(false)

    suspend fun likeComment(actionParams: String): Boolean = runCatching {
        if (innerTubeClient.cookie.isBlank() || actionParams.isBlank()) return false
        innerTubeClient.performCommentAction(actionParams)
        true
    }.getOrDefault(false)

    fun setStreamEngine(engine: StreamEngine) {
        streamResolver.setEngine(engine)
    }

    suspend fun resolveStream(videoId: String, forceRefresh: Boolean = false): ResolvedStream {
        return streamResolver.resolve(videoId, forceRefresh)
    }
}
