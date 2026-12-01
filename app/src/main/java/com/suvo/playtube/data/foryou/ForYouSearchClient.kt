package com.suvo.playtube.data.foryou

import com.suvo.playtube.data.innertube.InnerTubeClient
import com.suvo.playtube.data.innertube.YouTubeParser
import com.suvo.playtube.data.model.VideoItem
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class ForYouSearchClient(
    private val innerTubeClient: InnerTubeClient
) {
    /**
     * Runs up to 4 keyword searches in parallel (allSettled semantics: if 1 fails, others still return).
     * Uses InnerTube search with Jina fallback so candidates load reliably even if one endpoint throttles.
     */
    suspend fun searchAllParallel(keywords: List<String>): List<List<VideoItem>> = coroutineScope {
        keywords.take(4).map { kw ->
            async {
                val primary = runCatching {
                    val resp = innerTubeClient.searchVideos(kw)
                    YouTubeParser.parseSearchResponse(resp).videos.take(ForYouConfig.POOL_SIZE_PER_KW)
                }.getOrDefault(emptyList())

                if (primary.isNotEmpty()) {
                    primary
                } else {
                    runCatching {
                        innerTubeClient.fetchJinaSearchVideos(kw).take(ForYouConfig.POOL_SIZE_PER_KW)
                    }.getOrDefault(emptyList())
                }
            }
        }.awaitAll()
    }
}
