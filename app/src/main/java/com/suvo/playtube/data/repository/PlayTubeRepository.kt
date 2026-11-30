package com.suvo.playtube.data.repository

import com.suvo.playtube.data.innertube.InnerTubeClient
import com.suvo.playtube.data.innertube.StreamResolver
import com.suvo.playtube.data.innertube.YouTubeParser
import com.suvo.playtube.data.model.HomeFeedResult
import com.suvo.playtube.data.model.ResolvedStream
import com.suvo.playtube.data.model.VideoItem

class PlayTubeRepository(
    private val innerTubeClient: InnerTubeClient,
    private val streamResolver: StreamResolver
) {
    suspend fun loadHomeFeed(params: String? = null, continuation: String? = null): HomeFeedResult {
        val response = innerTubeClient.browseHome(params = params, continuation = continuation)
        return YouTubeParser.parseHomeResponse(response)
    }

    suspend fun searchVideos(query: String, continuation: String? = null): HomeFeedResult {
        val response = innerTubeClient.searchVideos(query = query, continuation = continuation)
        return YouTubeParser.parseSearchResponse(response)
    }

    suspend fun loadRelatedVideos(videoId: String): List<VideoItem> {
        val response = innerTubeClient.getRelatedNext(videoId)
        return YouTubeParser.parseRelatedVideos(response)
    }

    suspend fun resolveStream(videoId: String, forceRefresh: Boolean = false): ResolvedStream {
        return streamResolver.resolve(videoId, forceRefresh)
    }
}
