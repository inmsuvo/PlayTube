package com.suvo.playtube.data.extras

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class SponsorSegment(
    val startMs: Long,
    val endMs: Long,
    val category: String
) {
    val displayLabel: String
        get() = when (category) {
            "sponsor" -> "Sponsor"
            "intro" -> "Intro"
            "outro" -> "Outro"
            "selfpromo" -> "Self-Promo"
            "interaction" -> "Interaction"
            else -> "Segment"
        }
}

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class LyricsResult(
    val syncedLines: List<LyricLine> = emptyList(),
    val plainLyrics: String = "",
    val trackTitle: String = "",
    val artistName: String = ""
) {
    val isSynced: Boolean get() = syncedLines.isNotEmpty()
}

/**
 * Lightweight client for SponsorBlock segment skipping, Return YouTube Dislike counts,
 * and LRCLIB synced lyrics — all fetched lazily over OkHttp with in-memory caching.
 */
class SuvoExtrasClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val sponsorCache = ConcurrentHashMap<String, List<SponsorSegment>>()
    private val dislikeCache = ConcurrentHashMap<String, Long>()
    private val lyricsCache = ConcurrentHashMap<String, LyricsResult>()
    private val deArrowCache = ConcurrentHashMap<String, String>()

    suspend fun fetchSponsorSegments(videoId: String): List<SponsorSegment> = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext emptyList()
        sponsorCache[videoId]?.let { return@withContext it }

        val categories = URLEncoder.encode(
            """["sponsor","intro","outro","selfpromo","interaction"]""",
            "UTF-8"
        )
        val url = "https://sponsor.ajay.app/api/skipSegments?videoID=$videoId&categories=$categories"
        val segments = runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "PlayTube/2.1 Android")
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use emptyList()
                val arr = json.parseToJsonElement(body).jsonArray
                arr.mapNotNull { el ->
                    val obj = el as? JsonObject ?: return@mapNotNull null
                    val seg = obj["segment"] as? JsonArray ?: return@mapNotNull null
                    if (seg.size < 2) return@mapNotNull null
                    val startSec = seg[0].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
                    val endSec = seg[1].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
                    val cat = obj["category"]?.jsonPrimitive?.contentOrNull ?: "sponsor"
                    if (endSec > startSec + 0.5) {
                        SponsorSegment(
                            startMs = (startSec * 1000.0).toLong(),
                            endMs = (endSec * 1000.0).toLong(),
                            category = cat
                        )
                    } else null
                }.sortedBy { it.startMs }
            }
        }.getOrDefault(emptyList())

        sponsorCache[videoId] = segments
        segments
    }

    suspend fun fetchDeArrowTitle(videoId: String): String? = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext null
        deArrowCache[videoId]?.let { return@withContext it.ifBlank { null } }
        val cleanTitle = runCatching {
            val req = Request.Builder()
                .url("https://sponsor.ajay.app/api/branding?videoID=$videoId")
                .header("User-Agent", "PlayTube/2.1 Android")
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use ""
                val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val titles = (obj["titles"] as? JsonArray).orEmpty()
                val best = titles.mapNotNull { it as? JsonObject }
                    .firstOrNull { (it["votes"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0) >= 0 }
                best?.get("title")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            }
        }.getOrDefault("")
        deArrowCache[videoId] = cleanTitle
        cleanTitle.ifBlank { null }
    }

    suspend fun fetchDislikeCount(videoId: String): Long = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext -1L
        dislikeCache[videoId]?.let { return@withContext it }

        val count = runCatching {
            val req = Request.Builder()
                .url("https://returnyoutubedislikeapi.com/votes?videoId=$videoId")
                .header("User-Agent", "PlayTube/2.1 Android")
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use -1L
                val body = resp.body?.string().orEmpty()
                val obj = json.parseToJsonElement(body).jsonObject
                obj["dislikes"]?.jsonPrimitive?.longOrNull ?: -1L
            }
        }.getOrDefault(-1L)

        if (count >= 0L) {
            dislikeCache[videoId] = count
        }
        count
    }

    suspend fun fetchLyrics(
        videoId: String,
        rawTitle: String,
        rawArtist: String,
        durationSec: Long
    ): LyricsResult? = withContext(Dispatchers.IO) {
        if (videoId.isBlank() && rawTitle.isBlank()) return@withContext null
        lyricsCache[videoId]?.let { return@withContext it }

        val cleanTitle = cleanTrackTitle(rawTitle)
        val cleanArtist = rawArtist
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\bVEVO\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\bOfficial\b""", RegexOption.IGNORE_CASE), "")
            .trim()

        val titleOnly = cleanTitle.substringAfter(" - ", cleanTitle).trim()
        val queries = listOf(
            if (cleanTitle.contains("-")) cleanTitle else "$cleanTitle $cleanArtist".trim(),
            cleanTitle,
            titleOnly
        ).map { it.trim() }.filter { it.length >= 2 }.distinct()

        var result: LyricsResult? = null
        for (q in queries) {
            result = runCatching {
                val encoded = URLEncoder.encode(q, "UTF-8")
                val req = Request.Builder()
                    .url("https://lrclib.net/api/search?q=$encoded")
                    .header("User-Agent", "PlayTube/2.1 Android")
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string().orEmpty()
                    val arr = json.parseToJsonElement(body).jsonArray
                    val candidates = arr.mapNotNull { it as? JsonObject }
                    if (candidates.isEmpty()) return@use null

                    val best = candidates.minByOrNull { obj ->
                        val hasSynced = !obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
                        val hasPlain = !obj["plainLyrics"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
                        val dur = obj["duration"]?.jsonPrimitive?.doubleOrNull?.toLong() ?: durationSec
                        val durDiff = if (durationSec > 0L) kotlin.math.abs(dur - durationSec) else 0L
                        (when {
                            hasSynced -> 0L
                            hasPlain -> 500L
                            else -> 5000L
                        }) + durDiff
                    } ?: candidates.first()

                    val syncedRaw = best["syncedLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val plainRaw = best["plainLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val parsedLines = parseLrc(syncedRaw)
                    if (parsedLines.isEmpty() && plainRaw.isBlank()) return@use null

                    LyricsResult(
                        syncedLines = parsedLines,
                        plainLyrics = plainRaw,
                        trackTitle = best["trackName"]?.jsonPrimitive?.contentOrNull ?: cleanTitle,
                        artistName = best["artistName"]?.jsonPrimitive?.contentOrNull ?: cleanArtist
                    )
                }
            }.getOrNull()
            if (result != null) break
        }

        if (result != null && videoId.isNotBlank()) {
            lyricsCache[videoId] = result
        }
        result
    }

    private fun cleanTrackTitle(raw: String): String {
        return raw
            .replace(Regex("""[\(\[][^\)\]]*(official|video|audio|lyrics?|lyric|hd|4k|8k|mv|slowed|reverb|bass|full|feat|ft\.|remix|ultra|sped|prod|visualizer)[^\)\]]*[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\|.*$"""), "")
            .replace(Regex("""\s*(feat\.|ft\.)\s+.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[^\p{L}\p{N}\s\-'&]"""), " ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
    }

    private fun parseLrc(raw: String): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        val lineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
        val out = mutableListOf<LyricLine>()
        raw.lineSequence().forEach { line ->
            val m = lineRegex.find(line.trim()) ?: return@forEach
            val min = m.groupValues[1].toLongOrNull() ?: return@forEach
            val sec = m.groupValues[2].toLongOrNull() ?: return@forEach
            val fracStr = m.groupValues[3]
            val ms = when (fracStr.length) {
                0 -> 0L
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                else -> fracStr.take(3).toLongOrNull() ?: 0L
            }
            val text = m.groupValues[4].trim()
            if (text.isNotEmpty()) {
                out += LyricLine(timeMs = (min * 60L + sec) * 1000L + ms, text = text)
            }
        }
        return out.sortedBy { it.timeMs }
    }
}
