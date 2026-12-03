package com.suvo.playtube.data.innertube

import com.suvo.playtube.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import kotlinx.coroutines.delay
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

class InnerTubeClient(
    val dohDns: SuvoDohDns = SuvoDohDns(),
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .dns(dohDns)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    var cookie: String = ""

    @Volatile
    var oauthAccessToken: String = ""

    private fun randomCpn(): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
        return (1..16).map { chars.random() }.joinToString("")
    }

    @Volatile
    private var cachedVisitorData: String? = null

    private fun parseCookieMap(rawCookie: String): Map<String, String> {
        if (rawCookie.isBlank()) return emptyMap()
        return rawCookie.split(";")
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null
                else part.substring(0, idx).trim() to part.substring(idx + 1).trim()
            }
            .toMap()
    }

    private fun buildAuthorizationHeader(rawCookie: String, origin: String = "https://m.youtube.com"): String? {
        val map = parseCookieMap(rawCookie)
        val sapisid = map["SAPISID"]
        val p1 = map["__Secure-1PAPISID"]
        val p3 = map["__Secure-3PAPISID"]
        val primary = sapisid ?: p3 ?: p1 ?: return null
        val epochSec = System.currentTimeMillis() / 1000L

        val tokens = mutableListOf<String>()
        tokens += "SAPISIDHASH ${epochSec}_${sha1("$epochSec $primary $origin")}"
        if (!p1.isNullOrBlank()) tokens += "SAPISID1PHASH ${epochSec}_${sha1("$epochSec $p1 $origin")}"
        if (!p3.isNullOrBlank()) tokens += "SAPISID3PHASH ${epochSec}_${sha1("$epochSec $p3 $origin")}"
        return tokens.joinToString(" ")
    }

    private fun sha1(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun ensureVisitorData(): String? = withContext(Dispatchers.IO) {
        cachedVisitorData?.let { return@withContext it }
        runCatching {
            val req = Request.Builder()
                .url("https://m.youtube.com/sw.js_data")
                .header("User-Agent", WEB_USER_AGENT)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val match = Regex("\"Cg[a-zA-Z0-9_%-]{10,}\"").find(raw)
                val token = match?.value?.trim('"')
                if (!token.isNullOrBlank()) cachedVisitorData = token
                token
            }
        }.getOrNull()
    }

    suspend fun getSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&hl=bn&q=$encoded"
            val req = Request.Builder().url(url).header("User-Agent", WEB_USER_AGENT).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val root = json.parseToJsonElement(body) as? JsonArray ?: return@use emptyList()
                val suggestions = root.getOrNull(1)?.jsonArray ?: return@use emptyList()
                suggestions.mapNotNull { it.jsonPrimitive.contentOrNull }.take(8)
            }
        }.getOrDefault(emptyList())
    }



    suspend fun fetchKiloLlmKeywords(telemetryJson: String): List<String> = withContext(Dispatchers.IO) {
        runCatching {
            val systemPrompt = """You are a YouTube recommendation engine. Analyze the user's last 5 played videos (compare watched_sec vs duration_sec: high completion_pct means strong interest, low completion_pct means skipped) and latest 5 favorited videos. Return ONLY a raw JSON array of exactly 3 diverse, high-relevance YouTube search keywords (2 to 5 words each) tailored to what they will love next. No explanation, no markdown, no numbering. Example: ["arijit singh lofi slowed", "bengali acoustic indie", "4k cinematic travel vlog"]"""

            val reqBody = buildJsonObject {
                put("model", "kilo-auto/free")
                put("temperature", 0.7)
                put("max_tokens", 120)
                putJsonArray("messages") {
                    addJsonObject {
                        put("role", "system")
                        put("content", systemPrompt)
                    }
                    addJsonObject {
                        put("role", "user")
                        put("content", telemetryJson)
                    }
                }
            }.toString()

            // Strictly NO Authorization header as requested
            val req = Request.Builder()
                .url("https://ai-gateway.kilo.ai/api/v1/chat/completions")
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .post(reqBody.toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val raw = resp.body?.string().orEmpty()
                val root = json.parseToJsonElement(raw) as? JsonObject ?: return@use emptyList()
                val content = (root["choices"] as? JsonArray)
                    ?.firstOrNull()
                    ?.let { (it as? JsonObject)?.get("message") as? JsonObject }
                    ?.get("content")?.jsonPrimitive?.contentOrNull
                    .orEmpty()
                    .trim()
                parseKeywordsFromLlmOutput(content)
            }
        }.getOrDefault(emptyList())
    }

    private fun parseKeywordsFromLlmOutput(rawContent: String): List<String> {
        if (rawContent.isBlank()) return emptyList()
        val cleaned = rawContent
            .replace(Regex("```[a-zA-Z]*"), "")
            .replace("```", "")
            .trim()

        // Try direct JSON array extraction [...]
        val start = cleaned.indexOf('[')
        val end = cleaned.lastIndexOf(']')
        if (start >= 0 && end > start) {
            val arrayStr = cleaned.substring(start, end + 1)
            val parsed = runCatching {
                (json.parseToJsonElement(arrayStr) as? JsonArray)
                    ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }
                    ?.filter { it.length in 2..60 }
                    ?.distinct()
                    ?.take(3)
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }

        // Fallback: split lines/commas
        return cleaned.lines()
            .map { it.replace(Regex("""^[-*•\d.)\s]+"""), "").trim().trim('"', '\'', ',') }
            .filter { it.length in 2..60 }
            .distinct()
            .take(3)
    }

    suspend fun fetchJinaSearchVideos(query: String): List<VideoItem> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
            val url = "https://r.jina.ai/https://m.youtube.com/results?search_query=$encoded"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "text/plain")
                .header("User-Agent", WEB_USER_AGENT)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val markdown = resp.body?.string().orEmpty()
                parseJinaYoutubeMarkdown(markdown)
            }
        }.getOrDefault(emptyList())
    }

    internal fun parseJinaYoutubeMarkdown(markdown: String): List<VideoItem> {
        if (markdown.isBlank()) return emptyList()
        val lines = markdown.lines()
        val headingRegex = Regex("""^###\s+\[([^\]]+)\]\((https?://(?:www\.|m\.)?youtube\.com/watch\?[^)\s]+)""")
        val videoIdRegex = Regex("""[?&]v=([A-Za-z0-9_-]{11})""")
        val chapterTimeRegex = Regex("""[?&]t=\d+""")
        val durationRegex = Regex("""\b(\d{1,2}:\d{2}(?::\d{2})?)\b""")
        val channelRegex = Regex("""^\[([^\]]+)\]\(https?://(?:www\.|m\.)?youtube\.com/(?:@|channel/|c/|user/)[^)]+\)""")
        val viewsRegex = Regex("""^(\d+(?:\.\d+)?[KMB]?\s+(?:watching|\d+[smhdwy]\w*\s+ago|views.*)|LIVE)$""", RegexOption.IGNORE_CASE)

        val seenIds = LinkedHashSet<String>()
        val results = mutableListOf<VideoItem>()

        for (i in lines.indices) {
            val line = lines[i].trim()
            if (!line.startsWith("### [")) continue
            val m = headingRegex.find(line) ?: continue
            val rawTitle = m.groupValues[1].trim()
            val url = m.groupValues[2]

            // Skip ads, chapter links (&t=17s), Shorts, and empty titles
            if (url.contains("googleadservices.com", ignoreCase = true)) continue
            if (url.contains("/shorts/", ignoreCase = true)) continue
            if (chapterTimeRegex.containsMatchIn(url)) continue
            if (rawTitle.isBlank() || rawTitle.contains("#shorts", ignoreCase = true) || rawTitle.contains("#short", ignoreCase = true)) continue

            val videoId = videoIdRegex.find(url)?.groupValues?.getOrNull(1) ?: continue
            if (!seenIds.add(videoId)) continue

            // Look 1-4 lines above for duration (e.g. "41:57 41:57 Now playing")
            var durationText = ""
            for (back in 1..4) {
                val prevIdx = i - back
                if (prevIdx < 0) break
                val prev = lines[prevIdx].trim()
                if (prev.startsWith("### [")) break
                val dm = durationRegex.find(prev)
                if (dm != null) {
                    durationText = dm.groupValues[1]
                    break
                }
            }

            // Skip short-form clips <= 65 seconds
            val durSec = parseDurationToSeconds(durationText)
            if (durSec in 1..65) continue

            // Look 1-10 lines below for channel name & view/time metadata
            var channelName = "YouTube"
            var viewsText = ""
            for (fwd in 1..10) {
                val nextIdx = i + fwd
                if (nextIdx >= lines.size) break
                val next = lines[nextIdx].trim()
                if (next.startsWith("### [") || next.startsWith("## ")) break
                if (channelName == "YouTube") {
                    val cm = channelRegex.find(next)
                    if (cm != null) {
                        channelName = cm.groupValues[1].trim()
                        continue
                    }
                }
                if (viewsText.isBlank() && viewsRegex.matches(next)) {
                    viewsText = next
                }
            }

            results += VideoItem(
                videoId = videoId,
                title = rawTitle,
                channelName = channelName,
                thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                durationText = durationText,
                viewCountText = viewsText
            )
            if (results.size >= 16) break
        }
        return results
    }

    private fun parseDurationToSeconds(text: String): Int {
        if (text.isBlank()) return 0
        val parts = text.split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0
        }
    }

    private suspend fun webContext(): JsonObject {
        val visitor = ensureVisitorData()
        return buildJsonObject {
            putJsonObject("client") {
                put("clientName", "WEB")
                put("clientVersion", "2.20260201.00.00")
                put("hl", Locale.getDefault().language.ifBlank { "en" })
                put("gl", Locale.getDefault().country.ifBlank { "IN" })
                put("platform", "DESKTOP")
                if (!visitor.isNullOrBlank()) put("visitorData", visitor)
            }
        }
    }

    private suspend fun androidContext(): JsonObject {
        val visitor = ensureVisitorData()
        return buildJsonObject {
            putJsonObject("client") {
                put("clientName", "ANDROID")
                put("clientVersion", ANDROID_CLIENT_VERSION)
                put("androidSdkVersion", 30)
                put("osName", "Android")
                put("osVersion", "11")
                put("hl", Locale.getDefault().language.ifBlank { "en" })
                put("gl", Locale.getDefault().country.ifBlank { "IN" })
                if (!visitor.isNullOrBlank()) put("visitorData", visitor)
            }
        }
    }

    private fun isOAuthOnly(): Boolean = cookie.isBlank() && oauthAccessToken.isNotBlank()

    private suspend fun tvContext(): JsonObject {
        val visitor = ensureVisitorData()
        return buildJsonObject {
            putJsonObject("client") {
                put("clientName", "TVHTML5")
                put("clientVersion", "7.20260707.07.00")
                put("hl", Locale.getDefault().language.ifBlank { "en" })
                put("gl", Locale.getDefault().country.ifBlank { "IN" })
                if (!visitor.isNullOrBlank()) put("visitorData", visitor)
            }
        }
    }

    private suspend fun authContext(): JsonObject = if (isOAuthOnly()) tvContext() else webContext()

    suspend fun browseHome(params: String? = null, continuation: String? = null): JsonObject = postInnerTube(
        endpoint = "browse",
        payload = buildJsonObject {
            put("context", authContext())
            if (continuation != null) {
                put("continuation", continuation)
            } else {
                put("browseId", "FEwhat_to_watch")
                if (!params.isNullOrBlank()) put("params", params)
            }
        },
        includeAuth = true,
        useTvOAuth = isOAuthOnly()
    )

    suspend fun browseTrending(): JsonObject = postInnerTube(
        endpoint = "browse",
        payload = buildJsonObject {
            put("context", authContext())
            put("browseId", "FEtrending")
        },
        includeAuth = false
    )


    suspend fun fetchAccountProfile(): Pair<String?, String?> = withContext(Dispatchers.IO) {
        if (isOAuthOnly()) {
            return@withContext runCatching {
                val root = postInnerTube(
                    endpoint = "account/accounts_list",
                    payload = buildJsonObject {
                        put("context", tvContext())
                        putJsonObject("accountReadMask") {
                            put("returnOwner", true)
                            put("returnBrandAccounts", true)
                            put("returnPersonaAccounts", false)
                        }
                    },
                    includeAuth = true,
                    useTvOAuth = true
                )
                var foundName: String? = null
                var foundAvatar: String? = null
                fun walk(el: kotlinx.serialization.json.JsonElement) {
                    when (el) {
                        is JsonObject -> {
                            val item = el["accountItem"] as? JsonObject
                            if (item != null && foundName == null) {
                                val nameObj = item["accountName"] as? JsonObject
                                foundName = nameObj?.get("simpleText")?.jsonPrimitive?.contentOrNull
                                    ?: (nameObj?.get("runs") as? JsonArray)
                                        ?.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }
                                        ?.joinToString("")
                                val thumbs = (item["accountPhoto"] as? JsonObject)?.get("thumbnails") as? JsonArray
                                foundAvatar = (thumbs?.lastOrNull() as? JsonObject)?.get("url")?.jsonPrimitive?.contentOrNull
                            }
                            el.values.forEach { walk(it) }
                        }
                        is JsonArray -> el.forEach { walk(it) }
                        else -> Unit
                    }
                }
                walk(root)
                foundName to foundAvatar
            }.getOrDefault(null to null)
        }
        if (cookie.isBlank()) return@withContext null to null
        runCatching {
            val root = postInnerTube(
                endpoint = "account/account_menu",
                payload = buildJsonObject {
                    put("context", webContext())
                },
                includeAuth = true
            )
            var foundName: String? = null
            var foundAvatar: String? = null

            fun walk(el: kotlinx.serialization.json.JsonElement) {
                when (el) {
                    is JsonObject -> {
                        val header = el["activeAccountHeaderRenderer"] as? JsonObject
                        if (header != null) {
                            val nameObj = header["accountName"] as? JsonObject
                            foundName = nameObj?.get("simpleText")?.jsonPrimitive?.contentOrNull
                                ?: (nameObj?.get("runs") as? JsonArray)
                                    ?.firstOrNull()
                                    ?.let { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }
                            val thumbs = ((header["accountPhoto"] as? JsonObject)?.get("thumbnails") as? JsonArray)
                            foundAvatar = thumbs?.lastOrNull()
                                ?.let { (it as? JsonObject)?.get("url")?.jsonPrimitive?.contentOrNull }
                            if (!foundAvatar.isNullOrBlank()) return
                        }
                        for (v in el.values) {
                            if (!foundAvatar.isNullOrBlank()) return
                            walk(v)
                        }
                    }
                    is JsonArray -> {
                        for (item in el) {
                            if (!foundAvatar.isNullOrBlank()) return
                            walk(item)
                        }
                    }
                    else -> Unit
                }
            }
            walk(root)
            foundName to foundAvatar
        }.getOrDefault(null to null)
    }

    suspend fun browseUserPlaylists(): JsonObject = postInnerTube(
        endpoint = "browse",
        payload = buildJsonObject {
            put("context", authContext())
            put("browseId", if (isOAuthOnly()) "FElibrary" else "FEplaylist_aggregation")
        },
        includeAuth = true,
        useTvOAuth = isOAuthOnly()
    )

    suspend fun browseSubscribedChannels(): JsonObject = postInnerTube(
        endpoint = "browse",
        payload = buildJsonObject {
            put("context", authContext())
            put("browseId", if (isOAuthOnly()) "FEsubscriptions" else "FEchannels")
        },
        includeAuth = true,
        useTvOAuth = isOAuthOnly()
    )

    suspend fun browseChannelVideos(channelId: String): JsonObject = postInnerTube(
        endpoint = "browse",
        payload = buildJsonObject {
            put("context", authContext())
            put("browseId", channelId)
        },
        includeAuth = true,
        useTvOAuth = isOAuthOnly()
    )

    suspend fun likeVideo(videoId: String): JsonObject = postInnerTube(
        endpoint = "like/like",
        payload = buildJsonObject {
            put("context", authContext())
            putJsonObject("target") { put("videoId", videoId) }
        },
        includeAuth = true,
        useTvOAuth = isOAuthOnly()
    )

    suspend fun dislikeVideo(videoId: String): JsonObject = postInnerTube(
        endpoint = "like/dislike",
        payload = buildJsonObject {
            put("context", authContext())
            putJsonObject("target") { put("videoId", videoId) }
        },
        includeAuth = true,
        useTvOAuth = isOAuthOnly()
    )

    suspend fun removeLikeVideo(videoId: String): JsonObject = postInnerTube(
        endpoint = "like/removelike",
        payload = buildJsonObject {
            put("context", authContext())
            putJsonObject("target") { put("videoId", videoId) }
        },
        includeAuth = true,
        useTvOAuth = isOAuthOnly()
    )

    suspend fun subscribeChannel(channelId: String): JsonObject = postInnerTube(
        endpoint = "subscription/subscribe",
        payload = buildJsonObject {
            put("context", authContext())
            putJsonArray("channelIds") { add(JsonPrimitive(channelId)) }
        },
        includeAuth = true,
        useTvOAuth = isOAuthOnly()
    )

    suspend fun unsubscribeChannel(channelId: String): JsonObject = postInnerTube(
        endpoint = "subscription/unsubscribe",
        payload = buildJsonObject {
            put("context", authContext())
            putJsonArray("channelIds") { add(JsonPrimitive(channelId)) }
        },
        includeAuth = true,
        useTvOAuth = isOAuthOnly()
    )

    suspend fun browsePlaylist(playlistId: String): JsonObject {
        val id = if (playlistId.startsWith("VL")) playlistId else "VL$playlistId"
        return postInnerTube(
            endpoint = "browse",
            payload = buildJsonObject {
                put("context", authContext())
                put("browseId", id)
            },
            includeAuth = true
        )
    }

    suspend fun searchVideos(query: String, continuation: String? = null): JsonObject = postInnerTube(
        endpoint = "search",
        payload = buildJsonObject {
            put("context", webContext())
            if (continuation != null) {
                put("continuation", continuation)
            } else {
                put("query", query)
                put("params", "EgIQAQ%3D%3D")
            }
        },
        includeAuth = true
    )

    suspend fun getRelatedNext(videoId: String): JsonObject = postInnerTube(
        endpoint = "next",
        payload = buildJsonObject {
            put("context", webContext())
            put("videoId", videoId)
        },
        includeAuth = true
    )

    suspend fun getNextContinuation(continuation: String): JsonObject = postInnerTube(
        endpoint = "next",
        payload = buildJsonObject {
            put("context", webContext())
            put("continuation", continuation)
        },
        includeAuth = true
    )

    suspend fun createComment(createCommentParams: String, commentText: String): JsonObject = postInnerTube(
        endpoint = "comment/create_comment",
        payload = buildJsonObject {
            put("context", webContext())
            put("createCommentParams", createCommentParams)
            put("commentText", commentText)
        },
        includeAuth = true
    )

    suspend fun performCommentAction(action: String): JsonObject = postInnerTube(
        endpoint = "comment/perform_comment_action",
        payload = buildJsonObject {
            put("context", webContext())
            putJsonArray("actions") {
                add(action)
            }
        },
        includeAuth = true
    )

    suspend fun playerIos(videoId: String): JsonObject = postInnerTube(
        endpoint = "player",
        payload = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "IOS")
                    put("clientVersion", IOS_CLIENT_VERSION)
                    put("deviceMake", "Apple")
                    put("deviceModel", "iPhone16,2")
                    put("osName", "iOS")
                    put("osVersion", "18.3.1.22D72")
                    put("hl", Locale.getDefault().language.ifBlank { "en" })
                    put("gl", Locale.getDefault().country.ifBlank { "IN" })
                }
            }
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        },
        userAgent = IOS_USER_AGENT,
        extraHeaders = mapOf(
            "X-YouTube-Client-Name" to "5",
            "X-YouTube-Client-Version" to IOS_CLIENT_VERSION
        ),
        includeAuth = false
    )

    suspend fun playerAndroid(videoId: String): JsonObject = postInnerTube(
        endpoint = "player",
        payload = buildJsonObject {
            put("context", androidContext())
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        },
        userAgent = ANDROID_USER_AGENT,
        extraHeaders = mapOf(
            "X-YouTube-Client-Name" to "3",
            "X-YouTube-Client-Version" to ANDROID_CLIENT_VERSION
        ),
        includeAuth = false
    )

    suspend fun playerVisionOs(videoId: String): JsonObject {
        val visitor = ensureVisitorData().orEmpty()
        return postInnerTube(
            endpoint = "player",
            payload = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "VISIONOS")
                        put("clientVersion", "1.02")
                        put("clientScreen", "WATCH")
                        put("deviceMake", "Apple")
                        put("deviceModel", "RealityDevice17,1")
                        put("osName", "visionOS")
                        put("osVersion", "26.5")
                        if (visitor.isNotBlank()) put("visitorData", visitor)
                        put("hl", Locale.getDefault().language.ifBlank { "en" })
                        put("gl", Locale.getDefault().country.ifBlank { "IN" })
                    }
                    putJsonObject("user") {
                        put("enableSafetyMode", false)
                        put("lockedSafetyMode", false)
                    }
                }
                put("videoId", videoId)
                put("cpn", randomCpn())
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                putJsonObject("playbackContext") {
                    putJsonObject("contentPlaybackContext") {
                        put("html5Preference", "HTML5_PREF_WANTS")
                        put("isInlinePlaybackNoAd", true)
                    }
                    putJsonObject("devicePlaybackCapabilities") {
                        put("supportsVp9Encoding", true)
                        put("supportXhr", true)
                    }
                }
            },
            userAgent = "com.google.ios.youtube/1.02 (RealityDevice17,1; U; CPU OS 26_5 like Mac OS X)",
            extraHeaders = buildMap {
                put("X-YouTube-Client-Name", "101")
                put("X-YouTube-Client-Version", "1.02")
                put("Origin", "https://www.youtube.com")
                if (visitor.isNotBlank()) put("X-Goog-Visitor-Id", visitor)
            },
            includeAuth = false
        )
    }

    suspend fun playerAndroidVr(videoId: String): JsonObject {
        val visitor = ensureVisitorData().orEmpty()
        return postInnerTube(
            endpoint = "player",
            payload = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "ANDROID_VR")
                        put("clientVersion", "1.65.10")
                        put("clientScreen", "WATCH")
                        put("deviceMake", "Oculus")
                        put("deviceModel", "Quest 3")
                        put("osName", "Android")
                        put("osVersion", "12L")
                        put("androidSdkVersion", 32)
                        if (visitor.isNotBlank()) put("visitorData", visitor)
                        put("hl", Locale.getDefault().language.ifBlank { "en" })
                        put("gl", Locale.getDefault().country.ifBlank { "IN" })
                    }
                    putJsonObject("user") {
                        put("enableSafetyMode", false)
                        put("lockedSafetyMode", false)
                    }
                }
                put("videoId", videoId)
                put("cpn", randomCpn())
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                putJsonObject("playbackContext") {
                    putJsonObject("contentPlaybackContext") {
                        put("html5Preference", "HTML5_PREF_WANTS")
                        put("isInlinePlaybackNoAd", true)
                    }
                    putJsonObject("devicePlaybackCapabilities") {
                        put("supportsVp9Encoding", true)
                        put("supportXhr", true)
                    }
                }
            },
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            extraHeaders = buildMap {
                put("X-YouTube-Client-Name", "28")
                put("X-YouTube-Client-Version", "1.65.10")
                put("Origin", "https://www.youtube.com")
                if (visitor.isNotBlank()) put("X-Goog-Visitor-Id", visitor)
            },
            includeAuth = false
        )
    }

    suspend fun playerTv(videoId: String): JsonObject {
        val visitor = ensureVisitorData().orEmpty()
        return postInnerTube(
            endpoint = "player",
            payload = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "TVHTML5")
                        put("clientVersion", "7.20260707.07.00")
                        put("clientScreen", "WATCH")
                        if (visitor.isNotBlank()) put("visitorData", visitor)
                        put("hl", Locale.getDefault().language.ifBlank { "en" })
                        put("gl", Locale.getDefault().country.ifBlank { "IN" })
                    }
                    putJsonObject("user") {
                        put("enableSafetyMode", false)
                        put("lockedSafetyMode", false)
                    }
                }
                put("videoId", videoId)
                put("cpn", randomCpn())
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                putJsonObject("playbackContext") {
                    putJsonObject("contentPlaybackContext") {
                        put("html5Preference", "HTML5_PREF_WANTS")
                        put("isInlinePlaybackNoAd", true)
                    }
                }
            },
            userAgent = "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/Version",
            extraHeaders = buildMap {
                put("X-YouTube-Client-Name", "7")
                put("X-YouTube-Client-Version", "7.20260707.07.00")
                put("Origin", "https://www.youtube.com")
                if (visitor.isNotBlank()) put("X-Goog-Visitor-Id", visitor)
                if (oauthAccessToken.isNotBlank()) put("Authorization", "Bearer $oauthAccessToken")
            },
            includeAuth = false
        )
    }

    suspend fun playerIosModern(videoId: String): JsonObject {
        val visitor = ensureVisitorData().orEmpty()
        return postInnerTube(
            endpoint = "player",
            payload = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "IOS")
                        put("clientVersion", "21.26.4")
                        put("clientScreen", "WATCH")
                        put("deviceMake", "Apple")
                        put("deviceModel", "iPhone16,2")
                        put("osName", "iOS")
                        put("osVersion", "18.3.2.22D82")
                        if (visitor.isNotBlank()) put("visitorData", visitor)
                        put("hl", Locale.getDefault().language.ifBlank { "en" })
                        put("gl", Locale.getDefault().country.ifBlank { "IN" })
                    }
                }
                put("videoId", videoId)
                put("cpn", randomCpn())
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                putJsonObject("playbackContext") {
                    putJsonObject("contentPlaybackContext") {
                        put("html5Preference", "HTML5_PREF_WANTS")
                        put("isInlinePlaybackNoAd", true)
                    }
                }
            },
            userAgent = "com.google.ios.youtube/21.26.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X)",
            extraHeaders = buildMap {
                put("X-YouTube-Client-Name", "5")
                put("X-YouTube-Client-Version", "21.26.4")
                put("Origin", "https://www.youtube.com")
                if (visitor.isNotBlank()) put("X-Goog-Visitor-Id", visitor)
            },
            includeAuth = false
        )
    }

    suspend fun playerWebEmbedded(videoId: String): JsonObject {
        val visitor = ensureVisitorData().orEmpty()
        return postInnerTube(
            endpoint = "player",
            payload = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "WEB_EMBEDDED_PLAYER")
                        put("clientVersion", "2.20260708.00.00")
                        put("clientScreen", "EMBED")
                        if (visitor.isNotBlank()) put("visitorData", visitor)
                        put("hl", Locale.getDefault().language.ifBlank { "en" })
                        put("gl", Locale.getDefault().country.ifBlank { "IN" })
                    }
                    putJsonObject("thirdParty") {
                        put("embedUrl", "https://www.reddit.com/")
                    }
                }
                put("videoId", videoId)
                put("cpn", randomCpn())
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                putJsonObject("playbackContext") {
                    putJsonObject("contentPlaybackContext") {
                        put("html5Preference", "HTML5_PREF_WANTS")
                        put("isInlinePlaybackNoAd", true)
                    }
                    putJsonObject("devicePlaybackCapabilities") {
                        put("supportsVp9Encoding", true)
                        put("supportXhr", false)
                    }
                }
            },
            userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            extraHeaders = buildMap {
                put("X-YouTube-Client-Name", "56")
                put("X-YouTube-Client-Version", "2.20260708.00.00")
                put("Origin", "https://www.youtube.com")
                if (visitor.isNotBlank()) put("X-Goog-Visitor-Id", visitor)
            },
            includeAuth = false
        )
    }

    private suspend fun postInnerTube(
        endpoint: String,
        payload: JsonObject,
        userAgent: String = WEB_USER_AGENT,
        extraHeaders: Map<String, String> = emptyMap(),
        includeAuth: Boolean = true,
        useTvOAuth: Boolean = false
    ): JsonObject = withContext(Dispatchers.IO) {
        val useOAuth = useTvOAuth && isOAuthOnly()
        val isPlayerCall = endpoint == "player"
        val url = if (useOAuth || isPlayerCall) {
            "https://www.youtube.com/youtubei/v1/$endpoint?prettyPrint=false"
        } else {
            "https://m.youtube.com/youtubei/v1/$endpoint?prettyPrint=false"
        }
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", if (useOAuth) "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/Version" else userAgent)
            .header("Content-Type", "application/json")
            .header("Origin", if (useOAuth || isPlayerCall) "https://www.youtube.com" else "https://m.youtube.com")
            .post(payload.toString().toRequestBody(jsonMediaType))

        if (!isPlayerCall) {
            builder.header("Referer", if (useOAuth) "https://www.youtube.com/tv" else "https://m.youtube.com/")
        }

        if (useOAuth) {
            builder.header("X-YouTube-Client-Name", "7")
            builder.header("X-YouTube-Client-Version", "7.20260707.07.00")
            builder.header("Authorization", "Bearer $oauthAccessToken")
        }

        extraHeaders.forEach { (k, v) -> builder.header(k, v) }

        val currentCookie = cookie
        if (includeAuth && currentCookie.isNotBlank()) {
            builder.header("Cookie", currentCookie)
            builder.header("X-Origin", "https://m.youtube.com")
            builder.header("X-Goog-AuthUser", "0")
            buildAuthorizationHeader(currentCookie)?.let { auth ->
                builder.header("Authorization", auth)
            }
        }

        val request = builder.build()
        var lastErr: IOException? = null
        val delays = longArrayOf(600L, 1500L, 2500L)
        for (attempt in 0..delays.size) {
            try {
                return@withContext httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful || body.isBlank()) {
                        throw IllegalStateException("InnerTube $endpoint failed: HTTP ${response.code}")
                    }
                    json.parseToJsonElement(body) as JsonObject
                }
            } catch (e: IOException) {
                lastErr = e
                if (attempt < delays.size) {
                    delay(delays[attempt])
                }
            }
        }
        throw (lastErr ?: IOException("InnerTube $endpoint network error"))
    }

    companion object {
        const val WEB_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"
        const val ANDROID_CLIENT_VERSION = "21.26.364"
        const val ANDROID_USER_AGENT =
            "com.google.android.youtube/21.26.364 (Linux; U; Android 11) gzip"
        const val IOS_CLIENT_VERSION = "20.10.4"
        const val IOS_USER_AGENT =
            "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_1 like Mac OS X;)"
    }
}
