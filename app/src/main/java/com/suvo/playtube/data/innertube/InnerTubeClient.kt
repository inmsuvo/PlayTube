package com.suvo.playtube.data.innertube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

class InnerTubeClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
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

    private fun buildAuthorizationHeader(rawCookie: String, origin: String = "https://www.youtube.com"): String? {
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
                .url("https://www.youtube.com/sw.js_data")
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
            val url = "https://suggestqueries-clients6.youtube.com/complete/search?client=firefox&ds=yt&q=$encoded"
            val req = Request.Builder().url(url).header("User-Agent", WEB_USER_AGENT).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val root = json.parseToJsonElement(body) as? JsonArray ?: return@use emptyList()
                val suggestions = root.getOrNull(1)?.jsonArray ?: return@use emptyList()
                suggestions.mapNotNull { it.jsonPrimitive.contentOrNull }.take(8)
            }
        }.getOrDefault(emptyList())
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

    suspend fun browseHome(params: String? = null, continuation: String? = null): JsonObject = postInnerTube(
        endpoint = "browse",
        payload = buildJsonObject {
            put("context", webContext())
            if (continuation != null) {
                put("continuation", continuation)
            } else {
                put("browseId", "FEwhat_to_watch")
                if (!params.isNullOrBlank()) put("params", params)
            }
        },
        includeAuth = true
    )

    suspend fun browseTrending(): JsonObject = postInnerTube(
        endpoint = "browse",
        payload = buildJsonObject {
            put("context", webContext())
            put("browseId", "FEtrending")
        },
        includeAuth = false
    )


    suspend fun fetchAccountProfile(): Pair<String?, String?> = withContext(Dispatchers.IO) {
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
            put("context", webContext())
            put("browseId", "FEplaylist_aggregation")
        },
        includeAuth = true
    )

    suspend fun browsePlaylist(playlistId: String): JsonObject {
        val id = if (playlistId.startsWith("VL")) playlistId else "VL$playlistId"
        return postInnerTube(
            endpoint = "browse",
            payload = buildJsonObject {
                put("context", webContext())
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

    private suspend fun postInnerTube(
        endpoint: String,
        payload: JsonObject,
        userAgent: String = WEB_USER_AGENT,
        extraHeaders: Map<String, String> = emptyMap(),
        includeAuth: Boolean = true
    ): JsonObject = withContext(Dispatchers.IO) {
        val url = "https://www.youtube.com/youtubei/v1/$endpoint?prettyPrint=false"
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Content-Type", "application/json")
            .header("Origin", "https://www.youtube.com")
            .header("Referer", "https://www.youtube.com/")
            .post(payload.toString().toRequestBody(jsonMediaType))

        extraHeaders.forEach { (k, v) -> builder.header(k, v) }

        val currentCookie = cookie
        if (includeAuth && currentCookie.isNotBlank()) {
            builder.header("Cookie", currentCookie)
            builder.header("X-Origin", "https://www.youtube.com")
            builder.header("X-Goog-AuthUser", "0")
            buildAuthorizationHeader(currentCookie)?.let { auth ->
                builder.header("Authorization", auth)
            }
        }

        httpClient.newCall(builder.build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful || body.isBlank()) {
                throw IllegalStateException("InnerTube $endpoint failed: HTTP ${response.code}")
            }
            json.parseToJsonElement(body) as JsonObject
        }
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
