package com.suvo.playtube.data.extras

import com.suvo.playtube.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class SpotifyTrackRef(
    val title: String,
    val artist: String,
    val durationMs: Long = 0L
)

data class SpotifyImportBundle(
    val playlistName: String,
    val tracks: List<SpotifyTrackRef>
)

/**
 * Imports public Spotify playlists, albums, or single tracks into PlayTube by parsing
 * Spotify's public embed metadata (__NEXT_DATA__ / oEmbed) and matching each track
 * to PlayTube's YouTube search engine — no Spotify login required.
 */
class SuvoSpotifyImporter {

    private val json = Json { ignoreUnknownKeys = true }
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun parseSpotifyLink(rawInput: String): Pair<String, String>? {
        val trimmed = rawInput.trim()
        val urlRegex = Regex("""open\.spotify\.com/(?:intl-[a-z]{2}/)?(playlist|album|track)/([A-Za-z0-9]+)""")
        urlRegex.find(trimmed)?.let { m ->
            return m.groupValues[1] to m.groupValues[2]
        }
        val uriRegex = Regex("""spotify:(playlist|album|track):([A-Za-z0-9]+)""")
        uriRegex.find(trimmed)?.let { m ->
            return m.groupValues[1] to m.groupValues[2]
        }
        return null
    }

    suspend fun fetchSpotifyBundle(rawUrl: String): SpotifyImportBundle = withContext(Dispatchers.IO) {
        val parsed = parseSpotifyLink(rawUrl)
            ?: throw IllegalArgumentException("Paste a valid Spotify playlist, album, or track link.")
        val (type, id) = parsed

        val embedUrl = "https://open.spotify.com/embed/$type/$id"
        val html = http.newCall(
            Request.Builder()
                .url(embedUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                )
                .build()
        ).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Spotify returned HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }

        val nextDataMatch = Regex(
            """<script id="__NEXT_DATA__" type="application/json">(.*?)</script>""",
            RegexOption.DOT_MATCHES_ALL
        ).find(html)

        if (nextDataMatch != null) {
            val root = json.parseToJsonElement(nextDataMatch.groupValues[1]).jsonObject
            val entity = root["props"]?.jsonObject
                ?.get("pageProps")?.jsonObject
                ?.get("state")?.jsonObject
                ?.get("data")?.jsonObject
                ?.get("entity")?.jsonObject

            if (entity != null) {
                val entityName = entity["name"]?.jsonPrimitive?.contentOrNull
                    ?: entity["title"]?.jsonPrimitive?.contentOrNull
                    ?: "Spotify Import"

                if (type == "track") {
                    val artists = (entity["artists"] as? JsonArray)
                        ?.mapNotNull { (it as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull }
                        ?.joinToString(", ")
                        .orEmpty()
                    val subtitle = artists.ifBlank { entity["subtitle"]?.jsonPrimitive?.contentOrNull.orEmpty() }
                    val dur = entity["duration"]?.jsonPrimitive?.longOrNull ?: 0L
                    return@withContext SpotifyImportBundle(
                        playlistName = entityName,
                        tracks = listOf(SpotifyTrackRef(entityName, subtitle, dur))
                    )
                }

                val trackList = (entity["trackList"] as? JsonArray).orEmpty()
                val tracks = trackList.mapNotNull { el ->
                    val obj = el as? JsonObject ?: return@mapNotNull null
                    val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (title.isBlank()) return@mapNotNull null
                    val artist = obj["subtitle"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val dur = obj["duration"]?.jsonPrimitive?.longOrNull ?: 0L
                    SpotifyTrackRef(title = title, artist = artist, durationMs = dur)
                }
                if (tracks.isNotEmpty()) {
                    return@withContext SpotifyImportBundle(
                        playlistName = entityName,
                        tracks = tracks
                    )
                }
            }
        }

        // Fallback to Spotify oEmbed for single tracks/links
        val oembedUrl = "https://open.spotify.com/oembed?url=${URLEncoder.encode("https://open.spotify.com/$type/$id", "UTF-8")}"
        val oembedTitle = runCatching {
            http.newCall(Request.Builder().url(oembedUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use ""
                val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                obj["title"]?.jsonPrimitive?.contentOrNull.orEmpty()
            }
        }.getOrDefault("")

        if (oembedTitle.isNotBlank()) {
            return@withContext SpotifyImportBundle(
                playlistName = oembedTitle,
                tracks = listOf(SpotifyTrackRef(title = oembedTitle, artist = ""))
            )
        }

        throw IllegalStateException("Could not read tracks from this Spotify link. Make sure the playlist is public.")
    }

    suspend fun importTracksToVideos(
        rawUrl: String,
        maxTracks: Int = 40,
        searchYouTube: suspend (String) -> List<VideoItem>,
        onProgress: (done: Int, total: Int, currentTrack: String) -> Unit
    ): Pair<String, List<VideoItem>> {
        val bundle = fetchSpotifyBundle(rawUrl)
        val targets = bundle.tracks.take(maxTracks)
        val matched = mutableListOf<VideoItem>()
        val seenIds = HashSet<String>()

        targets.forEachIndexed { index, track ->
            onProgress(index, targets.size, track.title)
            val query = "${track.title} ${track.artist} audio".trim()
            val results = runCatching { searchYouTube(query) }.getOrDefault(emptyList())
            val best = results.firstOrNull { it.videoId.isNotBlank() && it.videoId !in seenIds }
            if (best != null) {
                seenIds.add(best.videoId)
                matched += best
            }
        }
        onProgress(targets.size, targets.size, bundle.playlistName)
        return bundle.playlistName to matched
    }
}
