package com.suvo.playtube.data.foryou

import com.suvo.playtube.data.model.FavoriteMeta
import com.suvo.playtube.data.model.PlayedVideoTelemetry
import com.suvo.playtube.data.model.SubscribedChannel
import com.suvo.playtube.data.model.VideoItem
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.util.Calendar
import kotlin.math.roundToInt

data class ForYouActivitySignals(
    val playedVideos: List<PlayedVideoTelemetry> = emptyList(),
    val watchHistory: List<VideoItem> = emptyList(),
    val favoriteMeta: List<FavoriteMeta> = emptyList(),
    val likedVideos: List<VideoItem> = emptyList(),
    val followedChannels: List<SubscribedChannel> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val timeOfDay: String = ForYouProfileStore.currentTimeOfDay(),
    val recentKeywordsUsed: List<String> = emptyList()
) {
    val isColdStart: Boolean
        get() = playedVideos.isEmpty() &&
            watchHistory.isEmpty() &&
            favoriteMeta.isEmpty() &&
            likedVideos.isEmpty() &&
            followedChannels.isEmpty() &&
            recentSearches.isEmpty()
}

object ForYouProfileStore {

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "from", "this", "that", "your", "official", "video",
        "audio", "full", "hd", "4k", "8k", "new", "2024", "2025", "2026", "shorts", "short",
        "live", "youtube", "song", "songs", "music", "feat", "ft", "use", "headphone",
        "headphones", "lyrics", "lyric", "status", "whatsapp", "viral", "trending"
    )

    private val GENERIC_CHANNELS = setOf("youtube", "youtube creator", "unknown", "")

    fun currentTimeOfDay(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String {
        return when (hourOfDay) {
            in 5..11 -> "morning"
            in 12..16 -> "afternoon"
            in 17..21 -> "evening"
            else -> "night"
        }
    }

    fun computeWatchRatio(durationSec: Long, watchedSec: Long): Double {
        if (durationSec <= 0L) return 0.0
        val raw = watchedSec.toDouble() / durationSec.toDouble()
        val clamped = raw.coerceIn(0.0, 1.0)
        return (clamped * 100.0).roundToInt() / 100.0
    }

    fun buildProfileHash(
        played5: List<PlayedVideoTelemetry>,
        fav5: List<FavoriteMeta>
    ): String {
        return buildProfileHash(
            ForYouActivitySignals(
                playedVideos = played5,
                favoriteMeta = fav5
            )
        )
    }

    fun buildProfileHash(signals: ForYouActivitySignals): String {
        return buildString {
            signals.playedVideos.take(8).forEach { p ->
                val ratioBucket = (computeWatchRatio(p.durationSec, p.watchedSec) * 10.0).roundToInt()
                append(p.videoId).append(':').append(ratioBucket).append(',')
            }
            append('|')
            signals.favoriteMeta.take(5).forEach { f ->
                append(f.videoId).append(',')
            }
            append('|')
            signals.likedVideos.take(8).forEach { l ->
                append(l.videoId).append(',')
            }
            append('|')
            signals.followedChannels.take(10).forEach { ch ->
                append(ch.channelId).append(',')
            }
            append('|')
            signals.recentSearches.take(5).forEach { q ->
                append(q.trim().lowercase()).append(',')
            }
            append('|')
            signals.watchHistory.take(6).forEach { h ->
                append(h.videoId).append(',')
            }
            append('|').append(signals.timeOfDay)
        }
    }

    fun buildProfileJson(
        played5: List<PlayedVideoTelemetry>,
        fav5: List<FavoriteMeta>,
        recentKeywordsUsed: List<String>
    ): String = buildProfileJson(
        ForYouActivitySignals(
            playedVideos = played5,
            favoriteMeta = fav5,
            recentKeywordsUsed = recentKeywordsUsed
        )
    )

    fun buildProfileJson(signals: ForYouActivitySignals): String {
        val playedChannels = signals.playedVideos
            .filter { it.durationSec <= 0L || computeWatchRatio(it.durationSec, it.watchedSec) >= 0.20 }
            .map { it.channel.trim() }
            .filter { it.lowercase() !in GENERIC_CHANNELS }
            .distinctBy { it.lowercase() }
            .take(8)

        return buildJsonObject {
            put("time_of_day", signals.timeOfDay)
            putJsonArray("played_videos") {
                signals.playedVideos.take(8).forEach { p ->
                    val ratio = computeWatchRatio(p.durationSec, p.watchedSec)
                    addJsonObject {
                        put("title", p.title)
                        put("channel", p.channel)
                        if (p.durationSec > 0L) {
                            put("duration_sec", p.durationSec)
                        } else {
                            put("duration_sec", JsonNull)
                        }
                        put("watched_sec", p.watchedSec.coerceAtLeast(0L))
                        put("watch_ratio", ratio)
                    }
                }
            }
            putJsonArray("liked_and_favorite_videos") {
                val seenIds = HashSet<String>()
                signals.likedVideos.take(6).forEach { v ->
                    if (seenIds.add(v.videoId)) {
                        addJsonObject {
                            put("title", v.title)
                            put("channel", v.channelName)
                            put("signal", "liked")
                        }
                    }
                }
                signals.favoriteMeta.take(6).forEach { f ->
                    if (seenIds.add(f.videoId)) {
                        addJsonObject {
                            put("title", f.title)
                            put("channel", f.channel)
                            put("signal", "favorite")
                            put("added_at", f.addedAtIso)
                        }
                    }
                }
            }
            putJsonArray("followed_channels") {
                signals.followedChannels.take(10).forEach { ch ->
                    add(ch.name)
                }
            }
            putJsonArray("recent_searches") {
                signals.recentSearches.take(6).forEach { q ->
                    add(q)
                }
            }
            putJsonArray("played_channels") {
                playedChannels.forEach { ch -> add(ch) }
            }
            putJsonArray("recent_keywords_used") {
                signals.recentKeywordsUsed.take(ForYouConfig.MAX_RECENT_KEYWORDS).forEach { kw ->
                    add(kw)
                }
            }
        }.toString()
    }

    fun extractTopicTokens(text: String, maxTokens: Int = 4): List<String> {
        return text
            .replace(Regex("[^A-Za-z0-9\\u0980-\\u09FF\\u0900-\\u097F\\s]"), " ")
            .split(Regex("""\s+"""))
            .map { it.trim() }
            .filter { it.length >= 3 && it.lowercase() !in STOP_WORDS }
            .distinctBy { it.lowercase() }
            .take(maxTokens)
    }

    fun pickExplorationKeyword(
        timeOfDay: String,
        recentKeywordsUsed: List<String>,
        step: Int = 0
    ): String {
        val usedLower = recentKeywordsUsed.map { it.trim().lowercase() }.toSet()
        val pool = ForYouConfig.EXPLORATION_BY_TIME_OF_DAY[timeOfDay]
            ?: ForYouConfig.DEFAULT_COLD_START_KEYWORDS
        val fresh = pool.firstOrNull { it.lowercase() !in usedLower }
        if (fresh != null) return fresh
        return pool[step.coerceAtLeast(0) % pool.size]
    }

    fun pickColdStartKeywords(
        recentKeywordsUsed: List<String>,
        timeOfDay: String = currentTimeOfDay(),
        step: Int = 0
    ): List<String> {
        val usedLower = recentKeywordsUsed.map { it.trim().lowercase() }.toSet()
        val freshPool = ForYouConfig.DEFAULT_COLD_START_KEYWORDS
            .filter { it.lowercase() !in usedLower }
            .shuffled()
        val backupPool = ForYouConfig.DEFAULT_COLD_START_KEYWORDS.shuffled()
        val chosen = (freshPool + backupPool).distinctBy { it.lowercase() }.take(3).toMutableList()
        val exploration = pickExplorationKeyword(timeOfDay, recentKeywordsUsed + chosen, step)
        if (chosen.none { it.equals(exploration, ignoreCase = true) }) {
            chosen += exploration
        }
        return chosen.take(4)
    }

    /**
     * Generates personalized + exploration keywords locally from all in-app activity:
     * 1) User's recent search query + channel names of played/watched videos
     * 2) Topic extraction from strongly watched videos & watch history
     * 3) Liked/favorite videos & followed channels
     * 4) Time-of-day exploration keyword (~25% exploration lane)
     * Always avoids [ForYouActivitySignals.recentKeywordsUsed] so repeated refreshes stay fresh.
     */
    fun extractFallbackKeywords(
        signals: ForYouActivitySignals,
        cachedKeywords: List<String> = emptyList(),
        step: Int = 0
    ): List<String> {
        val usedLower = signals.recentKeywordsUsed.map { it.trim().lowercase() }.toHashSet()
        val out = mutableListOf<String>()

        fun tryAdd(raw: String, allowUsed: Boolean = false): Boolean {
            val clean = raw.trim()
                .replace(Regex("""[#"'`.,!?;:()\[\]]"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
            val words = clean.split(" ").filter { it.isNotBlank() }
            if (words.size !in 2..6) return false
            val lower = clean.lowercase()
            if (out.any { it.equals(clean, ignoreCase = true) }) return false
            if (!allowUsed && lower in usedLower) return false
            out += clean
            return true
        }

        val strongPlayed = signals.playedVideos
            .filter { it.durationSec <= 0L || computeWatchRatio(it.durationSec, it.watchedSec) >= 0.25 }
            .sortedByDescending { p ->
                val ratio = if (p.durationSec > 0L) computeWatchRatio(p.durationSec, p.watchedSec) else 0.5
                ratio * 100.0 + (p.playedAtMs / 1_000_000_000.0)
            }

        val historyCandidates = signals.watchHistory
            .filter { it.title.isNotBlank() && it.title != "Loading video..." }

        val topPlayedChannels = (
            strongPlayed.map { it.channel.trim() } +
                historyCandidates.map { it.channelName.trim() }
            )
            .filter { it.lowercase() !in GENERIC_CHANNELS }
            .distinctBy { it.lowercase() }

        // 1. User's recent search query combined with played/watched channel or rotated variation
        val searches = signals.recentSearches.map { it.trim() }.filter { it.isNotBlank() }
        if (searches.isNotEmpty() && topPlayedChannels.isNotEmpty()) {
            val q = searches[step % searches.size]
            val ch = topPlayedChannels[step % topPlayedChannels.size]
            if (!q.contains(ch, ignoreCase = true)) {
                tryAdd("$q $ch")
            }
        }
        if (out.isEmpty() && searches.isNotEmpty()) {
            val variations = listOf("latest", "best", "mix", "2026", "${signals.timeOfDay} mix")
            for (i in searches.indices) {
                val q = searches[(step + i) % searches.size]
                if (tryAdd(q)) break
                val v = variations[(step + i) % variations.size]
                if (tryAdd("$q $v")) break
            }
        }

        // 2. Topic extraction from strongly watched videos (rotated by step)
        if (strongPlayed.isNotEmpty()) {
            val offset = step % strongPlayed.size
            val rotated = strongPlayed.drop(offset) + strongPlayed.take(offset)
            for (p in rotated) {
                if (out.size >= 2) break
                val tokens = extractTopicTokens(p.title, maxTokens = 3)
                val topic = tokens.joinToString(" ")
                if (!tryAdd(topic) && p.channel.isNotBlank() && p.channel.lowercase() !in GENERIC_CHANNELS) {
                    if (!tryAdd("${p.channel} ${tokens.firstOrNull() ?: "latest"}")) {
                        tryAdd("${p.channel} best videos")
                    }
                }
            }
        }

        // 2b. Watch history topics (immediate personalization even before telemetry builds up)
        if (out.size < 2 && historyCandidates.isNotEmpty()) {
            val offset = step % historyCandidates.size
            val rotated = historyCandidates.drop(offset) + historyCandidates.take(offset)
            for (h in rotated) {
                if (out.size >= 2) break
                val tokens = extractTopicTokens(h.title, maxTokens = 3)
                val topic = tokens.joinToString(" ")
                if (!tryAdd(topic) && h.channelName.isNotBlank() && h.channelName.lowercase() !in GENERIC_CHANNELS) {
                    tryAdd("${h.channelName} latest")
                }
            }
        }

        // 3. Liked videos, favorites, and followed channels
        for (liked in signals.likedVideos.shuffled()) {
            if (out.size >= 3) break
            val topic = extractTopicTokens(liked.title, maxTokens = 3).joinToString(" ")
            if (!tryAdd(topic) && liked.channelName.isNotBlank()) {
                tryAdd("${liked.channelName} hits")
            }
        }
        for (fav in signals.favoriteMeta.shuffled()) {
            if (out.size >= 3) break
            val topic = extractTopicTokens(fav.title, maxTokens = 3).joinToString(" ")
            tryAdd(topic)
        }
        if (signals.followedChannels.isNotEmpty()) {
            val rotatedCh = signals.followedChannels.drop(step % signals.followedChannels.size) +
                signals.followedChannels.take(step % signals.followedChannels.size)
            for (ch in rotatedCh) {
                if (out.size >= 3) break
                tryAdd("${ch.name} latest videos")
            }
        }

        // Fill up to 3 from fresh cold-start pool (avoiding recently used)
        if (out.size < 3) {
            for (def in ForYouConfig.DEFAULT_COLD_START_KEYWORDS.shuffled()) {
                if (out.size >= 3) break
                tryAdd(def)
            }
        }

        // Last resort fallback if every keyword was recently used
        if (out.size < 3) {
            for (kw in cachedKeywords) {
                if (out.size >= 3) break
                tryAdd(kw, allowUsed = true)
            }
            for (def in ForYouConfig.DEFAULT_COLD_START_KEYWORDS.shuffled()) {
                if (out.size >= 3) break
                tryAdd(def, allowUsed = true)
            }
        }

        // 4. Always add 1 exploration keyword based on time of day
        val explorationKw = pickExplorationKeyword(signals.timeOfDay, signals.recentKeywordsUsed + out, step)
        if (out.none { it.equals(explorationKw, ignoreCase = true) }) {
            out += explorationKw
        }

        return out.take(4)
    }

    fun extractFallbackKeywords(
        played5: List<PlayedVideoTelemetry>,
        fav5: List<FavoriteMeta>,
        cachedKeywords: List<String>
    ): List<String> = extractFallbackKeywords(
        signals = ForYouActivitySignals(playedVideos = played5, favoriteMeta = fav5),
        cachedKeywords = cachedKeywords
    )
}
