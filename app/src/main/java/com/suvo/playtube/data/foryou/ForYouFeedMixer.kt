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
        explorationRatio: Double = ForYouConfig.EXPLORATION_RATIO,
        freshnessSeed: Long = System.currentTimeMillis()
    ): MixedForYouFeed {
        val seen = LinkedHashSet<String>()
        val freshPersonalized = personalizedCandidates.filter { v ->
            v.videoId.isNotBlank() && v.videoId !in excludedIds && seen.add(v.videoId)
        }
        val freshExploration = explorationCandidates.filter { v ->
            v.videoId.isNotBlank() && v.videoId !in excludedIds && seen.add(v.videoId)
        }

        // Only recycle excluded items as a trailing fallback (never ahead of unseen videos!)
        val fallbackPersonalized = if (freshPersonalized.size < visibleCount) {
            personalizedCandidates.filter { v -> v.videoId.isNotBlank() && seen.add(v.videoId) }
        } else emptyList()
        val fallbackExploration = if (freshExploration.size < 4) {
            explorationCandidates.filter { v -> v.videoId.isNotBlank() && seen.add(v.videoId) }
        } else emptyList()

        val aiRankPosition: Map<String, Int> = aiRankedIds
            ?.withIndex()
            ?.associate { it.value to it.index }
            .orEmpty()
        val usedAi = aiRankPosition.isNotEmpty()

        val rng = kotlin.random.Random(freshnessSeed)
        fun scoreWithJitter(video: VideoItem): Double {
            return scoreCandidateLocally(video, signals) + rng.nextDouble(0.0, 2.2)
        }

        val freshPScore = freshPersonalized.associate { it.videoId to scoreWithJitter(it) }
        val freshEScore = freshExploration.associate { it.videoId to scoreWithJitter(it) }
        val fbPScore = fallbackPersonalized.associate { it.videoId to scoreWithJitter(it) }
        val fbEScore = fallbackExploration.associate { it.videoId to scoreWithJitter(it) }

        val scoredPersonalized = freshPersonalized.sortedWith(
            compareBy<VideoItem> { aiRankPosition[it.videoId] ?: Int.MAX_VALUE }
                .thenByDescending { freshPScore[it.videoId] ?: 0.0 }
        )
        val scoredExploration = freshExploration.sortedWith(
            compareBy<VideoItem> { aiRankPosition[it.videoId] ?: Int.MAX_VALUE }
                .thenByDescending { freshEScore[it.videoId] ?: 0.0 }
        )
        val scoredFallbackP = fallbackPersonalized.sortedByDescending { fbPScore[it.videoId] ?: 0.0 }
        val scoredFallbackE = fallbackExploration.sortedByDescending { fbEScore[it.videoId] ?: 0.0 }

        val diversifiedPersonalized = enforceChannelDiversity(scoredPersonalized, maxPerChannelInWindow = 2)
        val diversifiedExploration = enforceChannelDiversity(scoredExploration, maxPerChannelInWindow = 1)
        val freshMixed = interleaveWithExploration(
            personalized = diversifiedPersonalized,
            exploration = diversifiedExploration,
            explorationRatio = explorationRatio
        )
        val fallbackMixed = interleaveWithExploration(
            personalized = enforceChannelDiversity(scoredFallbackP, maxPerChannelInWindow = 2),
            exploration = enforceChannelDiversity(scoredFallbackE, maxPerChannelInWindow = 1),
            explorationRatio = explorationRatio
        )
        val combined = (freshMixed + fallbackMixed).distinctBy { it.videoId }

        return MixedForYouFeed(
            visible = combined.take(visibleCount),
            fullPool = combined,
            usedAiRerank = usedAi
        )
    }

    /**
     * Merges Home/trending feed with personalized related-to-watched, user-interest search picks,
     * and exploration picks. Unseen videos always appear first, already-seen/watched videos are
     * pushed to the back, and channel diversity prevents clustered repeats.
     */
    fun mixHomeFeed(
        baseFeed: List<VideoItem>,
        relatedToRecent: List<VideoItem>,
        personalizedSearch: List<VideoItem>,
        signals: ForYouActivitySignals,
        excludedIds: Set<String>,
        spotifyFeed: List<VideoItem> = emptyList(),
        freshnessSeed: Long = System.currentTimeMillis()
    ): List<VideoItem> {
        val rng = kotlin.random.Random(freshnessSeed)
        val seen = LinkedHashSet<String>()

        fun takeUnique(source: List<VideoItem>, skipExcluded: Boolean): List<VideoItem> =
            source.filter { v ->
                v.videoId.isNotBlank() &&
                    (!skipExcluded || v.videoId !in excludedIds) &&
                    seen.add(v.videoId)
            }

        // First collect truly unseen items prioritized by relevance
        val freshRelated = takeUnique(relatedToRecent, skipExcluded = true)
            .sortedByDescending { scoreCandidateLocally(it, signals) + rng.nextDouble(0.0, 2.5) }
        val freshSpotify = takeUnique(spotifyFeed, skipExcluded = true)
            .shuffled(rng)
        val freshPersonalized = takeUnique(personalizedSearch, skipExcluded = true)
            .sortedByDescending { scoreCandidateLocally(it, signals) + rng.nextDouble(0.0, 2.5) }
        val freshBase = takeUnique(baseFeed, skipExcluded = true)
            .sortedByDescending { scoreCandidateLocally(it, signals) + rng.nextDouble(0.0, 3.0) }

        val freshCombined = mutableListOf<VideoItem>()
        val rIter = freshRelated.iterator()
        val sIter = freshSpotify.iterator()
        val pIter = freshPersonalized.iterator()
        val bIter = freshBase.iterator()
        while (rIter.hasNext() || sIter.hasNext() || pIter.hasNext() || bIter.hasNext()) {
            // Interleave: related -> personalized -> spotify -> home/trending -> related -> base
            if (rIter.hasNext()) freshCombined += rIter.next()
            if (pIter.hasNext()) freshCombined += pIter.next()
            if (sIter.hasNext()) freshCombined += sIter.next()
            if (bIter.hasNext()) freshCombined += bIter.next()
            if (rIter.hasNext()) freshCombined += rIter.next()
            if (bIter.hasNext()) freshCombined += bIter.next()
        }

        val diversifiedFresh = enforceChannelDiversity(freshCombined, maxPerChannelInWindow = 2)

        // Trailing recycled fallback (shuffled) only if fresh pool is small
        val fallbackPool = if (diversifiedFresh.size < 20) {
            (relatedToRecent + spotifyFeed + personalizedSearch + baseFeed)
                .filter { v -> v.videoId.isNotBlank() && seen.add(v.videoId) }
                .shuffled(rng)
        } else emptyList()

        return (diversifiedFresh + fallbackPool).distinctBy { it.videoId }
    }

    /**
     * Builds a non-looping Up Next queue by mixing YouTube related videos with Spotify tracks
     * while strictly pushing already-played session IDs out of the front of the queue.
     */
    fun mixUpNextQueue(
        currentVideoId: String,
        youtubeRelated: List<VideoItem>,
        spotifyTracks: List<VideoItem>,
        sessionPlayedIds: Set<String>
    ): List<VideoItem> {
        val seen = LinkedHashSet<String>()
        if (currentVideoId.isNotBlank()) seen.add(currentVideoId)

        val freshYt = youtubeRelated.filter { v ->
            v.videoId.isNotBlank() && v.videoId !in sessionPlayedIds && seen.add(v.videoId)
        }
        val freshSp = spotifyTracks.filter { v ->
            v.videoId.isNotBlank() && v.videoId !in sessionPlayedIds && seen.add(v.videoId)
        }

        val mixed = mutableListOf<VideoItem>()
        val yIter = freshYt.iterator()
        val sIter = freshSp.iterator()
        while (yIter.hasNext() || sIter.hasNext()) {
            repeat(2) { if (yIter.hasNext()) mixed += yIter.next() }
            if (sIter.hasNext()) mixed += sIter.next()
        }

        val diversified = enforceChannelDiversity(mixed, maxPerChannelInWindow = 2)

        // Only append already-played items as trailing fallback if fewer than 6 fresh tracks remain
        val fallback = if (diversified.size < 6) {
            (youtubeRelated + spotifyTracks).filter { v ->
                v.videoId.isNotBlank() && v.videoId != currentVideoId && seen.add(v.videoId)
            }
        } else emptyList()

        return (diversified + fallback).distinctBy { it.videoId }
    }

    /**
     * Local deterministic scoring fallback using all in-app signals:
     * watch duration/ratio, watch history, liked & favorite videos, followed channels,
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
                val weight = if (ratio >= 0.6) 3.8 else 2.0
                score += overlap * weight
                if (sameChannel) score += weight * 1.6
            }
        }

        // 1b. Watch history (helps immediately when a user taps videos even with short telemetry)
        signals.watchHistory.take(8).forEachIndexed { idx, hist ->
            val recency = (8 - idx) * 0.25
            val hTokens = ForYouProfileStore.extractTopicTokens(hist.title, maxTokens = 8).map { it.lowercase() }.toSet()
            score += titleTokens.intersect(hTokens).size * (1.2 + recency)
            if (channelLower.isNotBlank() && channelLower == hist.channelName.trim().lowercase()) {
                score += 2.2 + recency
            }
        }

        // 2. Liked videos & favorites (strong positive signal)
        for (liked in signals.likedVideos) {
            val tokens = ForYouProfileStore.extractTopicTokens(liked.title, maxTokens = 8).map { it.lowercase() }.toSet()
            score += titleTokens.intersect(tokens).size * 3.2
            if (channelLower.isNotBlank() && channelLower == liked.channelName.trim().lowercase()) {
                score += 4.8
            }
        }
        for (fav in signals.favoriteMeta) {
            val tokens = ForYouProfileStore.extractTopicTokens(fav.title, maxTokens = 8).map { it.lowercase() }.toSet()
            score += titleTokens.intersect(tokens).size * 2.8
            if (channelLower.isNotBlank() && channelLower == fav.channel.trim().lowercase()) {
                score += 4.2
            }
        }

        // 3. Followed channels boost
        val followedMatch = signals.followedChannels.any { ch ->
            (video.channelId.isNotBlank() && video.channelId == ch.channelId) ||
                (channelLower.isNotBlank() && channelLower == ch.name.trim().lowercase())
        }
        if (followedMatch) score += 5.2

        // 4. Recent searches boost
        signals.recentSearches.take(6).forEachIndexed { idx, query ->
            val recencyWeight = (6 - idx).toDouble() * 0.65
            val qTokens = ForYouProfileStore.extractTopicTokens(query, maxTokens = 6).map { it.lowercase() }.toSet()
            score += titleTokens.intersect(qTokens).size * recencyWeight
            if (channelLower.isNotBlank() && query.contains(channelLower, ignoreCase = true)) {
                score += recencyWeight * 1.6
            }
        }

        // 5. Time-of-day mood alignment
        val moodTokens = TIME_OF_DAY_MOOD_TOKENS[signals.timeOfDay].orEmpty()
        score += titleTokens.intersect(moodTokens).size * 1.5

        return score
    }

    private fun enforceChannelDiversity(items: List<VideoItem>, maxPerChannelInWindow: Int = 2): List<VideoItem> {
        if (items.size <= 2) return items
        val remaining = items.toMutableList()
        val result = mutableListOf<VideoItem>()
        val windowSize = 10
        while (remaining.isNotEmpty()) {
            val lastChannel = result.lastOrNull()?.channelName?.trim()?.lowercase()
            val recentWindow = result.takeLast(windowSize)
            val pickIdx = remaining.indexOfFirst { cand ->
                val ch = cand.channelName.trim().lowercase()
                if (ch.isBlank()) return@indexOfFirst true
                val countInWindow = recentWindow.count { it.channelName.trim().lowercase() == ch }
                ch != lastChannel && countInWindow < maxPerChannelInWindow
            }.takeIf { it >= 0 }
                ?: remaining.indexOfFirst { it.channelName.trim().lowercase() != lastChannel }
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
            .coerceAtLeast(1)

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
