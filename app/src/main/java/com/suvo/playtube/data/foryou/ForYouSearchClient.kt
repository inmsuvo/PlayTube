package com.suvo.playtube.data.foryou

import com.suvo.playtube.data.innertube.InnerTubeClient
import com.suvo.playtube.data.model.VideoItem
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class ForYouSearchClient(
    private val innerTubeClient: InnerTubeClient
) {
    /**
     * Runs all keyword searches in parallel (allSettled semantics: if 1 fails, others still return).
     * Returns top POOL_SIZE_PER_KW videos per keyword.
     */
    suspend fun searchAllParallel(keywords: List<String>): List<List<VideoItem>> = coroutineScope {
        keywords.take(3).map { kw ->
            async {
                runCatching {
                    innerTubeClient.fetchJinaSearchVideos(kw).take(ForYouConfig.POOL_SIZE_PER_KW)
                }.getOrDefault(emptyList())
            }
        }.awaitAll()
    }
}
