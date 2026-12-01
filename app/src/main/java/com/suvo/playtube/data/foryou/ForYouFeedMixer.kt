package com.suvo.playtube.data.foryou

import com.suvo.playtube.data.model.VideoItem
import kotlin.math.roundToInt

data class MixedForYouFeed(
    val visible: List<VideoItem>,
    val fullPool: List<VideoItem>,
    val usedAiRerank: Boolean = false
)

object ForYouFeedMixer {

    private val TIME_OF_DAY_MOOD_TOKENS: Map<String, Set<String>> = mapOf(
        "morning" to setOf("morning", "acoustic", "news", "daily", "workout", "energy", "fresh", "motivation", "podcast"),
        "afternoon" to setOf("focus", "study", "lofi", "tech", "review", "tutorial", "coding", "documentary", "vlog"),
        "evening" to setOf("live", "concert", "remix", "phonk", "mix", "music", "highlights", "gaming", "cinema"),
        "night" to setOf("night", "ambient", "chill", "lofi", "relax", "sleep", "piano", "rain", "slowed", "reverb", "8d", "16d")
    )

    /**
     * Deduplicates candidates, excludes already-shown and played videos, ranks candidates
     * (using AI re-ranking order when available, with deterministic local scoring as fallback
     * and tie-breaker), enforces channel diversity, and mixes in ~20% exploration items.
     */
    fun rankAndMix(
        personalizedCandidates: List<VideoItem>,
        explorationCandidates: List<VideoItem>,
        signals: ForYouActivitySignals,
        excludedIds: Set<String>,
        aiRankedIds: List<String>? = null,
        visibleCount: Int = ForYouConfig.INITIAL_VISIBLE_COUNT,
        explorationRatio: Double = ForYouConfig.EXPLORATION_RATIO
    ): MixedForYouFeed {
        val seen = LinkedHashSet<String>()
        val cleanPersonalized = personalizedCandidates.filter { v ->
            v.videoId.isNotBlank() && v.videoId !in excludedIds && seen.add(v.videoId)
        }
        val cleanExploration = explorationCandidates.filter { v ->
            v.videoId.isNotBlank() && v.videoId !in excludedIds && seen.add(v.videoId)
        }

        // If strict exclusion filtered everything, allow deduped raw items not in played/hard-excluded
        val effectivePersonalized = cleanPersonalized.ifEmpty {
            personalizedCandidates.distinctBy { it.videoId }
        }
        val effectiveExploration = cleanExploration.ifEmpty {
            val pIds = effectivePersonalized.map { it.videoId }.toSet()
            explorationCandidates.distinctBy { it.videoId }.filter { it.videoId !in pIds }
        }

        val aiRankPosition: Map<String, Int> = aiRankedIds
            ?.withIndex()
            ?.associate { it.value to it.index }
            .orEmpty()
        val usedAi = aiRankPosition.isNotEmpty()

        val scoredPersonalized = effectivePersonalized.sortedWith(
            compareBy<VideoItem> { aiRankPosition[it.videoId] ?: Int.MAX_VALUE }
                .thenByDescending { scoreCandidateLocally(it, signals) }
        )
        val scoredExploration = effectiveExploration.sortedWith(
            compareBy<VideoItem> { aiRankPosition[it.videoId] ?: Int.MAX_VALUE }
                .thenByDescending { scoreCandidateLocally(it, signals) }
        )

        val diversifiedPersonalized = enforceChannelDiversity(scoredPersonalized)
        val diversifiedExploration = enforceChannelDiversity(scoredExploration)

        // Mix ~20% exploration (1 exploration item for every 4 personalized items)
        val mixed = interleaveWithExploration(
            personalized = diversifiedPersonalized,
            exploration = diversifiedExploration,
            explorationRatio = explorationRatio
        )

        return MixedForYouFeed(
            visible = mixed.take(visibleCount),
            fullPool = mixed,
            usedAiRerank = usedAi
        )
    }

    /**
     * Local deterministic scoring fallback using all in-app signals:
     * watch duration/ratio, liked & favorite videos, followed channels,
     * recent searches, played channel names, and time of day.
     */
    fun scoreCandidateLocally(video: VideoItem, signals: ForYouActivitySignals): Double {
        var score = 0.0
        val titleTokens = ForYouProfileStore.extractTopicTokens(video.title, maxTokens = 12)
            .map { it.lowercase() }
            .toSet()
        val channelLower = video.channelName.trim().lowercase()

        // 1. Played videos weighted by watch ratio (penalize skipped topics < 0.15)
        for (played in signals.playedVideos) {
            val ratio = if (played.durationSec > 0L) {
                ForYouProfileStore.computeWatchRatio(played.durationSec, played.watchedSec)
            } else {
                0.45
            }
            val playedTokens = ForYouProfileStore.extractTopicTokens(played.title, maxTokens = 8)
                .map { it.lowercase() }
                .toSet()
            val overlap = titleTokens.intersect(playedTokens).size
            val sameChannel = channelLower.isNotBlank() && channelLower == played.channel.trim().lowercase()

            if (ratio < 0.15 && played.durationSec > 0L) {
                score -= overlap * 2.5
                if (sameChannel) score -= 3.0
            } else {
                val weight = if (ratio >= 0.6) 3.5 else 1.8
                score += overlap * weight
                if (sameChannel) score += weight * 1.6
            }
        }

        // 2. Liked videos & favorites (strong positive signal)
        for (liked in signals.likedVideos) {
            val tokens = ForYouProfileStore.extractTopicTokens(liked.title, maxTokens = 8).map { it.lowercase() }.toSet()
            score += titleTokens.intersect(tokens).size * 3.0
            if (channelLower.isNotBlank() && channelLower == liked.channelName.trim().lowercase()) {
                score += 4.5
            }
        }
        for (fav in signals.favoriteMeta) {
            val tokens = ForYouProfileStore.extractTopicTokens(fav.title, maxTokens = 8).map { it.lowercase() }.toSet()
            score += titleTokens.intersect(tokens).size * 2.6
            if (channelLower.isNotBlank() && channelLower == fav.channel.trim().lowercase()) {
                score += 4.0
            }
        }

        // 3. Followed channels boost
        val followedMatch = signals.followedChannels.any { ch ->
            (video.channelId.isNotBlank() && video.channelId == ch.channelId) ||
                (channelLower.isNotBlank() && channelLower == ch.name.trim().lowercase())
        }
        if (followedMatch) score += 5.0

        // 4. Recent searches boost
        signals.recentSearches.take(6).forEachIndexed { idx, query ->
            val recencyWeight = (6 - idx).toDouble() * 0.6
            val qTokens = ForYouProfileStore.extractTopicTokens(query, maxTokens = 6).map { it.lowercase() }.toSet()
            score += titleTokens.intersect(qTokens).size * recencyWeight
            if (channelLower.isNotBlank() && query.contains(channelLower, ignoreCase = true)) {
                score += recencyWeight * 1.5
            }
        }

        // 5. Time-of-day mood alignment
        val moodTokens = TIME_OF_DAY_MOOD_TOKENS[signals.timeOfDay].orEmpty()
        score += titleTokens.intersect(moodTokens).size * 1.5

        return score
    }

    private fun enforceChannelDiversity(items: List<VideoItem>): List<VideoItem> {
        if (items.size <= 2) return items
        val remaining = items.toMutableList()
        val result = mutableListOf<VideoItem>()
        while (remaining.isNotEmpty()) {
            val lastChannel = result.lastOrNull()?.channelName?.trim()?.lowercase()
            val pickIdx = remaining.indexOfFirst { it.channelName.trim().lowercase() != lastChannel }
            val chosen = if (pickIdx >= 0) remaining.removeAt(pickIdx) else remaining.removeAt(0)
            result += chosen
        }
        return result
    }

    private fun interleaveWithExploration(
        personalized: List<VideoItem>,
        exploration: List<VideoItem>,
        explorationRatio: Double
    ): List<VideoItem> {
        if (exploration.isEmpty()) return personalized
        if (personalized.isEmpty()) return exploration

        val stride = ((1.0 - explorationRatio) / explorationRatio.coerceIn(0.05, 0.50))
            .roundToInt()
            .coerceAtLeast(1) // 0.20 -> 4 personalized per 1 exploration

        val out = mutableListOf<VideoItem>()
        var pIdx = 0
        var eIdx = 0
        var pSinceExplore = 0

        while (pIdx < personalized.size || eIdx < exploration.size) {
            if (pIdx < personalized.size && (pSinceExplore < stride || eIdx >= exploration.size)) {
                out += personalized[pIdx++]
                pSinceExplore++
            } else if (eIdx < exploration.size) {
                out += exploration[eIdx++]
                pSinceExplore = 0
            }
        }
        return out.distinctBy { it.videoId }
    }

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
