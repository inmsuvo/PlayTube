package com.suvo.playtube.data.foryou

import com.suvo.playtube.data.model.VideoItem

data class MixedForYouFeed(
    val visible: List<VideoItem>,
    val fullPool: List<VideoItem>
)

object ForYouFeedMixer {

    fun mixRoundRobin(
        perKeywordLists: List<List<VideoItem>>,
        excludedIds: Set<String>,
        visibleCount: Int = ForYouConfig.INITIAL_VISIBLE_COUNT
    ): MixedForYouFeed {
        val seen = LinkedHashSet<String>()
        val pool = mutableListOf<VideoItem>()
        val maxLen = perKeywordLists.maxOfOrNull { it.size } ?: 0

        for (idx in 0 until maxLen) {
            for (list in perKeywordLists) {
                val item = list.getOrNull(idx) ?: continue
                if (item.videoId in excludedIds) continue
                if (seen.add(item.videoId)) {
                    pool += item
                }
            }
        }

        // If strict exclusion filtered everything out, fall back to deduped raw results
        val finalPool = pool.ifEmpty {
            perKeywordLists.flatten().distinctBy { it.videoId }
        }

        return MixedForYouFeed(
            visible = finalPool.take(visibleCount),
            fullPool = finalPool
        )
    }

    fun reshuffleUnseen(
        cachedPool: List<VideoItem>,
        shownIds: Set<String>,
        excludedIds: Set<String>,
        visibleCount: Int = ForYouConfig.INITIAL_VISIBLE_COUNT
    ): List<VideoItem> {
        val unseen = cachedPool
            .filter { it.videoId !in shownIds && it.videoId !in excludedIds }
            .shuffled()
        if (unseen.size >= visibleCount) return unseen.take(visibleCount)
        val filler = cachedPool
            .filter { it.videoId !in excludedIds && unseen.none { u -> u.videoId == it.videoId } }
            .shuffled()
        return (unseen + filler).take(visibleCount)
    }
}
