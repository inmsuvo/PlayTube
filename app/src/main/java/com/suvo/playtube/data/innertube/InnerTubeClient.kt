package com.suvo.playtube.data.innertube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale
import java.util.concurrent.TimeUnit

class InnerTubeClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun webContext(): JsonObject = buildJsonObject {
        putJsonObject("client") {
            put("clientName", "WEB")
            put("clientVersion", "2.20250201.00.00")
            put("hl", Locale.getDefault().language.ifBlank { "en" })
            put("gl", Locale.getDefault().country.ifBlank { "IN" })
            put("platform", "DESKTOP")
        }
    }

    private fun androidVrContext(): JsonObject = buildJsonObject {
        putJsonObject("client") {
            put("clientName", "ANDROID_VR")
            put("clientVersion", "1.60.19")
            put("androidSdkVersion", 32)
            put("hl", Locale.getDefault().language.ifBlank { "en" })
            put("gl", Locale.getDefault().country.ifBlank { "IN" })
        }
    }

    suspend fun browseHome(
        params: String? = null,
        continuation: String? = null
    ): JsonObject = postInnerTube(
        endpoint = "browse",
        payload = buildJsonObject {
            put("context", webContext())
            if (continuation != null) {
                put("continuation", continuation)
            } else {
                put("browseId", "FEwhat_to_watch")
                if (!params.isNullOrBlank()) put("params", params)
            }
        }
    )

    suspend fun searchVideos(
        query: String,
        continuation: String? = null
    ): JsonObject = postInnerTube(
        endpoint = "search",
        payload = buildJsonObject {
            put("context", webContext())
            if (continuation != null) {
                put("continuation", continuation)
            } else {
                put("query", query)
                put("params", "EgIQAQ%3D%3D")
            }
        }
    )

    suspend fun getRelatedNext(videoId: String): JsonObject = postInnerTube(
        endpoint = "next",
        payload = buildJsonObject {
            put("context", webContext())
            put("videoId", videoId)
        }
    )

    suspend fun playerAndroidVr(videoId: String): JsonObject = postInnerTube(
        endpoint = "player",
        payload = buildJsonObject {
            put("context", androidVrContext())
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        },
        userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
    )

    private suspend fun postInnerTube(
        endpoint: String,
        payload: JsonObject,
        userAgent: String = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"
    ): JsonObject = withContext(Dispatchers.IO) {
        val url = "https://www.youtube.com/youtubei/v1/$endpoint?prettyPrint=false"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Content-Type", "application/json")
            .header("Origin", "https://www.youtube.com")
            .header("Referer", "https://www.youtube.com/")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful || body.isBlank()) {
                throw IllegalStateException("InnerTube $endpoint failed: HTTP ${response.code}")
            }
            json.parseToJsonElement(body) as JsonObject
        }
    }
}
