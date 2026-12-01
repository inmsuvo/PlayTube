package com.suvo.playtube.data.foryou

import com.suvo.playtube.data.model.FavoriteMeta
import com.suvo.playtube.data.model.PlayedVideoTelemetry
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlin.math.roundToInt

object ForYouProfileStore {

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
        return buildString {
            played5.take(5).forEach { p ->
                val ratioBucket = (computeWatchRatio(p.durationSec, p.watchedSec) * 10.0).roundToInt()
                append(p.videoId).append(':').append(ratioBucket).append(',')
            }
            append('|')
            fav5.take(5).forEach { f ->
                append(f.videoId).append(',')
            }
        }
    }

    fun buildProfileJson(
        played5: List<PlayedVideoTelemetry>,
        fav5: List<FavoriteMeta>,
        recentKeywordsUsed: List<String>
    ): String {
        return buildJsonObject {
            putJsonArray("played_5videos") {
                played5.take(5).forEach { p ->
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
            putJsonArray("favourite_latest_5videos") {
                fav5.take(5).forEach { f ->
                    addJsonObject {
                        put("title", f.title)
                        put("channel", f.channel)
                        put("added_at", f.addedAtIso)
                    }
                }
            }
            putJsonArray("recent_keywords_used") {
                recentKeywordsUsed.take(ForYouConfig.MAX_RECENT_KEYWORDS).forEach { kw ->
                    add(kw)
                }
            }
        }.toString()
    }

    fun extractFallbackKeywords(
        played5: List<PlayedVideoTelemetry>,
        fav5: List<FavoriteMeta>,
        cachedKeywords: List<String>
    ): List<String> {
        if (cachedKeywords.size == 3) return cachedKeywords

        val out = mutableListOf<String>()
        val stopWords = setOf(
            "the", "and", "for", "with", "official", "video", "full", "hd", "4k", "8k",
            "new", "2024", "2025", "2026", "shorts", "short", "live", "youtube"
        )

        // Prefer strongly watched (>= 0.15 ratio) or favorited items
        val strongPlayed = played5.filter { it.durationSec <= 0L || computeWatchRatio(it.durationSec, it.watchedSec) >= 0.15 }
        for (p in strongPlayed) {
            val words = p.title
                .replace(Regex("[^A-Za-z0-9\\u0980-\\u09FF\\u0900-\\u097F\\s]"), " ")
                .split(Regex("""\s+"""))
                .filter { it.length >= 3 && it.lowercase() !in stopWords }
                .take(3)
            val kw = words.joinToString(" ").trim()
            if (kw.split(" ").size in 2..6 && out.none { it.equals(kw, ignoreCase = true) }) {
                out += kw
            }
            if (out.size >= 2) break
        }

        for (f in fav5) {
            val words = f.title
                .replace(Regex("[^A-Za-z0-9\\u0980-\\u09FF\\u0900-\\u097F\\s]"), " ")
                .split(Regex("""\s+"""))
                .filter { it.length >= 3 && it.lowercase() !in stopWords }
                .take(3)
            val kw = words.joinToString(" ").trim()
            if (kw.split(" ").size in 2..6 && out.none { it.equals(kw, ignoreCase = true) }) {
                out += kw
            }
            if (out.size >= 3) break
        }

        for (def in ForYouConfig.DEFAULT_COLD_START_KEYWORDS) {
            if (out.size >= 3) break
            if (out.none { it.equals(def, ignoreCase = true) }) out += def
        }
        return out.take(3)
    }
}
