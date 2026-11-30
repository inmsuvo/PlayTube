package com.suvo.playtube.data.innertube

import com.suvo.playtube.data.model.ResolvedStream
import com.suvo.playtube.data.model.StreamOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.localization.Localization
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class StreamResolver(
    private val innerTubeClient: InnerTubeClient
) {
    private val cache = ConcurrentHashMap<String, ResolvedStream>()

    init {
        ensureNewPipeInitialized()
    }

    suspend fun resolve(videoId: String, forceRefresh: Boolean = false): ResolvedStream {
        if (!forceRefresh) {
            cache[videoId]?.takeIf { it.expiresAtEpochMs > System.currentTimeMillis() }?.let {
                return it
            }
        }

        val resolved = runCatching { resolveViaNewPipe(videoId) }
            .recoverCatching { resolveViaInnerTubeVr(videoId) }
            .getOrThrow()

        cache[videoId] = resolved
        return resolved
    }

    private suspend fun resolveViaNewPipe(videoId: String): ResolvedStream = withContext(Dispatchers.IO) {
        val url = "https://www.youtube.com/watch?v=$videoId"
        val extractor = ServiceList.YouTube.getStreamExtractor(url)
        extractor.fetchPage()

        val bestAudio = extractor.audioStreams
            .filter { !it.content.isNullOrBlank() }
            .maxByOrNull { it.averageBitrate }
            ?.content

        val options = mutableListOf<StreamOption>()

        extractor.videoStreams
            .filter { !it.content.isNullOrBlank() }
            .forEach { stream ->
                val h = stream.resolution.filter { it.isDigit() }.toIntOrNull() ?: 360
                options += StreamOption(
                    label = stream.resolution.ifBlank { "${h}p" },
                    height = h,
                    videoUrl = stream.content,
                    audioUrl = null,
                    mimeType = stream.format?.mimeType ?: "video/mp4",
                    isMuxed = true
                )
            }

        if (bestAudio != null) {
            extractor.videoOnlyStreams
                .filter { !it.content.isNullOrBlank() }
                .forEach { stream ->
                    val h = stream.resolution.filter { it.isDigit() }.toIntOrNull() ?: 720
                    options += StreamOption(
                        label = "${stream.resolution.ifBlank { "${h}p" }} HD",
                        height = h,
                        videoUrl = stream.content,
                        audioUrl = bestAudio,
                        mimeType = stream.format?.mimeType ?: "video/mp4",
                        isMuxed = false
                    )
                }
        }

        val sorted = options
            .distinctBy { it.height }
            .sortedByDescending { it.height }

        val hls = extractor.hlsUrl?.takeIf { it.isNotBlank() }
        if (sorted.isEmpty() && hls == null && bestAudio == null) {
            throw IllegalStateException("No playable streams extracted for $videoId")
        }

        ResolvedStream(
            videoId = videoId,
            title = extractor.name.orEmpty(),
            channelName = extractor.uploaderName.orEmpty(),
            thumbnailUrl = extractor.thumbnails.maxByOrNull { it.width }?.url
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            audioOnlyUrl = bestAudio,
            hlsUrl = hls,
            videoOptions = sorted,
            isLive = hls != null && sorted.isEmpty()
        )
    }

    private suspend fun resolveViaInnerTubeVr(videoId: String): ResolvedStream {
        val root = innerTubeClient.playerAndroidVr(videoId)
        val details = root["videoDetails"]?.jsonObject
        val streamingData = root["streamingData"]?.jsonObject
            ?: throw IllegalStateException("No streamingData returned for $videoId")

        val hls = streamingData["hlsManifestUrl"]?.jsonPrimitive?.contentOrNull
        val formats = (streamingData["formats"] as? JsonArray).orEmpty()
        val adaptive = (streamingData["adaptiveFormats"] as? JsonArray).orEmpty()

        val bestAudio = adaptive
            .mapNotNull { it as? JsonObject }
            .filter {
                val mime = it["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty()
                mime.startsWith("audio/") && !it["url"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
            }
            .maxByOrNull { it["bitrate"]?.jsonPrimitive?.intOrNull ?: 0 }
            ?.get("url")?.jsonPrimitive?.contentOrNull

        val options = mutableListOf<StreamOption>()

        formats.mapNotNull { it as? JsonObject }.forEach { item ->
            val u = item["url"]?.jsonPrimitive?.contentOrNull ?: return@forEach
            val h = item["height"]?.jsonPrimitive?.intOrNull ?: 360
            options += StreamOption(
                label = item["qualityLabel"]?.jsonPrimitive?.contentOrNull ?: "${h}p",
                height = h,
                videoUrl = u,
                isMuxed = true
            )
        }

        if (bestAudio != null) {
            adaptive.mapNotNull { it as? JsonObject }.forEach { item ->
                val mime = item["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val u = item["url"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                if (!mime.startsWith("video/")) return@forEach
                val h = item["height"]?.jsonPrimitive?.intOrNull ?: 720
                options += StreamOption(
                    label = item["qualityLabel"]?.jsonPrimitive?.contentOrNull ?: "${h}p",
                    height = h,
                    videoUrl = u,
                    audioUrl = bestAudio,
                    mimeType = mime.substringBefore(";"),
                    isMuxed = false
                )
            }
        }

        return ResolvedStream(
            videoId = videoId,
            title = details?.get("title")?.jsonPrimitive?.contentOrNull.orEmpty(),
            channelName = details?.get("author")?.jsonPrimitive?.contentOrNull.orEmpty(),
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            audioOnlyUrl = bestAudio,
            hlsUrl = hls,
            videoOptions = options.distinctBy { it.height }.sortedByDescending { it.height },
            isLive = details?.get("isLiveContent")?.jsonPrimitive?.contentOrNull == "true"
        )
    }

    companion object {
        @Volatile
        private var initialized = false

        fun ensureNewPipeInitialized() {
            if (initialized) return
            synchronized(this) {
                if (initialized) return
                NewPipe.init(OkHttpNewPipeDownloader(), Localization.DEFAULT)
                initialized = true
            }
        }
    }
}

private class OkHttpNewPipeDownloader : Downloader() {
    private val client = OkHttpClient.Builder()
        .readTimeout(20, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun execute(request: org.schabi.newpipe.extractor.downloader.Request): Response {
        val builder = Request.Builder()
            .url(request.url())
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"
            )

        request.headers().forEach { (k, values) ->
            values.forEach { v -> builder.addHeader(k, v) }
        }

        val data = request.dataToSend()
        if (request.httpMethod().equals("POST", ignoreCase = true)) {
            builder.post((data ?: ByteArray(0)).toRequestBody())
        } else {
            builder.method(request.httpMethod(), null)
        }

        client.newCall(builder.build()).execute().use { resp ->
            val bodyStr = resp.body?.string()
            return Response(
                resp.code,
                resp.message,
                resp.headers.toMultimap(),
                bodyStr,
                resp.request.url.toString()
            )
        }
    }
}
