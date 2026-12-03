package com.suvo.playtube.data.innertube

import com.suvo.playtube.data.model.ResolvedStream
import com.suvo.playtube.data.model.CaptionTrack
import com.suvo.playtube.data.model.StreamEngine
import com.suvo.playtube.data.model.StreamOption
import com.suvo.playtube.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class StreamResolver(
    private val innerTubeClient: InnerTubeClient
) {
    private val cache = ConcurrentHashMap<String, ResolvedStream>()

    @Volatile
    var activeEngine: StreamEngine = StreamEngine.MULTI_CLIENT_RING
        private set

    fun setEngine(engine: StreamEngine) {
        if (activeEngine != engine) {
            activeEngine = engine
            cache.clear()
        }
    }

    init {
        ensureNewPipeInitialized()
    }

    suspend fun fetchGuestKioskFeed(): List<VideoItem> = withContext(Dispatchers.IO) {
        runCatching {
            val kioskExtractor = ServiceList.YouTube.kioskList.defaultKioskExtractor
            kioskExtractor.fetchPage()
            kioskExtractor.initialPage.items
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { mapStreamInfoItem(it) }
        }.getOrDefault(emptyList())
    }

    suspend fun resolve(videoId: String, forceRefresh: Boolean = false): ResolvedStream {
        if (!forceRefresh) {
            cache[videoId]?.takeIf { it.expiresAtEpochMs > System.currentTimeMillis() }?.let {
                return it
            }
        }
        val resolved = when (activeEngine) {
            StreamEngine.STANDARD -> {
                runCatching { retryOnDns { resolveViaNewPipe(videoId) } }
                    .recoverCatching { resolveViaInnerTubeIos(videoId) }
                    .recoverCatching { resolveViaInnerTubeAndroid(videoId) }
                    .recoverCatching { resolveViaMultiClientRing(videoId) }
                    .getOrThrow()
            }
            StreamEngine.MULTI_CLIENT_RING -> {
                runCatching { retryOnDns { resolveViaMultiClientRing(videoId) } }
                    .recoverCatching { resolveViaNewPipe(videoId) }
                    .getOrThrow()
            }
        }

        cache[videoId] = resolved
        return resolved
    }

    /**
     * Suvo Multi-Client Ring: cycles sequentially across multiple InnerTube client profiles
     * (ANDROID_VR -> TV_EMBEDDED -> IOS -> ANDROID_MUSIC -> ANDROID -> WEB_EMBEDDED) and extracts
     * both muxed and adaptive HD/4K video+audio streams.
     */
    private suspend fun resolveViaMultiClientRing(videoId: String): ResolvedStream {
        val ring: List<Pair<String, suspend () -> JsonObject>> = listOf(
            "com.google.ios.youtube/1.02 (RealityDevice17,1; U; CPU OS 26_5 like Mac OS X)" to { innerTubeClient.playerVisionOs(videoId) },
            "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip" to { innerTubeClient.playerAndroidVr(videoId) },
            "com.google.ios.youtube/21.26.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X)" to { innerTubeClient.playerIosModern(videoId) },
            "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/Version" to { innerTubeClient.playerTv(videoId) },
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36" to { innerTubeClient.playerWebEmbedded(videoId) },
            InnerTubeClient.ANDROID_USER_AGENT to { innerTubeClient.playerAndroid(videoId) }
        )
        var lastError: Throwable? = null
        for ((ua, call) in ring) {
            val attempt = runCatching { parseInnerTubePlayerResponse(videoId, call(), ua) }
            if (attempt.isSuccess) return attempt.getOrThrow()
            lastError = attempt.exceptionOrNull()
        }
        throw (lastError ?: IllegalStateException("Multi-Client Ring could not extract streams for $videoId"))
    }


    private fun extractCaptions(root: JsonObject): List<CaptionTrack> {
        val list = root["captions"]?.jsonObject
            ?.get("playerCaptionsTracklistRenderer")?.jsonObject
            ?.get("captionTracks") as? JsonArray ?: return emptyList()
        return list.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val baseUrl = obj["baseUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val lang = obj["languageCode"]?.jsonPrimitive?.contentOrNull ?: "en"
            val nameObj = obj["name"]?.jsonObject
            val label = nameObj?.get("simpleText")?.jsonPrimitive?.contentOrNull
                ?: (nameObj?.get("runs") as? JsonArray)?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                ?: lang.uppercase()
            val vttUrl = if (baseUrl.contains("fmt=")) baseUrl else "$baseUrl&fmt=vtt"
            CaptionTrack(languageCode = lang, label = label, baseUrl = vttUrl)
        }.distinctBy { it.languageCode }
    }

    private fun parseInnerTubePlayerResponse(videoId: String, root: JsonObject, ua: String): ResolvedStream {
        val details = root["videoDetails"]?.jsonObject
        val streamingData = root["streamingData"]?.jsonObject
            ?: throw IllegalStateException("Client returned no streamingData")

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
                audioUrl = null,
                mimeType = item["mimeType"]?.jsonPrimitive?.contentOrNull?.substringBefore(";") ?: "video/mp4",
                isMuxed = true,
                userAgent = ua
            )
        }
        if (bestAudio != null) {
            adaptive.mapNotNull { it as? JsonObject }.forEach { item ->
                val mime = item["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (!mime.startsWith("video/")) return@forEach
                val u = item["url"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                val h = item["height"]?.jsonPrimitive?.intOrNull ?: return@forEach
                val qLabel = item["qualityLabel"]?.jsonPrimitive?.contentOrNull ?: "${h}p"
                options += StreamOption(
                    label = "$qLabel HD",
                    height = h,
                    videoUrl = u,
                    audioUrl = bestAudio,
                    mimeType = mime.substringBefore(";"),
                    isMuxed = false,
                    userAgent = ua
                )
            }
        }

        val sorted = options
            .sortedWith(compareByDescending<StreamOption> { it.isMuxed }.thenByDescending { it.height })
            .distinctBy { it.height }
            .sortedByDescending { it.height }

        if (sorted.isEmpty() && hls.isNullOrBlank() && bestAudio.isNullOrBlank()) {
            throw IllegalStateException("Client returned no playable URLs")
        }

        val captions = extractCaptions(root)
        return ResolvedStream(
            videoId = videoId,
            title = details?.get("title")?.jsonPrimitive?.contentOrNull.orEmpty(),
            channelName = details?.get("author")?.jsonPrimitive?.contentOrNull.orEmpty(),
            channelId = details?.get("channelId")?.jsonPrimitive?.contentOrNull.orEmpty(),
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            audioOnlyUrl = bestAudio,
            hlsUrl = hls,
            videoOptions = sorted,
            captionTracks = captions,
            userAgent = ua,
            isLive = details?.get("isLiveContent")?.jsonPrimitive?.contentOrNull == "true"
        )
    }

    private suspend fun <T> retryOnDns(block: suspend () -> T): T {
        val backoffs = longArrayOf(600L, 1400L, 2400L)
        var lastError: Throwable? = null
        for (attempt in 0..backoffs.size) {
            try {
                return block()
            } catch (t: Throwable) {
                lastError = t
                val msg = t.message.orEmpty()
                val transient = t is java.net.UnknownHostException ||
                    t.cause is java.net.UnknownHostException ||
                    t is java.io.IOException ||
                    msg.contains("Unable to resolve host", ignoreCase = true)
                if (transient && attempt < backoffs.size) {
                    delay(backoffs[attempt])
                } else {
                    throw t
                }
            }
        }
        throw (lastError ?: IllegalStateException("Stream resolution failed"))
    }

    private suspend fun resolveViaNewPipe(videoId: String): ResolvedStream = withContext(Dispatchers.IO) {
        val url = "https://m.youtube.com/watch?v=$videoId"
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
                val res = stream.getResolution().orEmpty()
                val h = res.filter { it.isDigit() }.toIntOrNull() ?: 360
                options += StreamOption(
                    label = res.ifBlank { "${h}p" },
                    height = h,
                    videoUrl = stream.content,
                    audioUrl = null,
                    mimeType = stream.format?.mimeType ?: "video/mp4",
                    isMuxed = true,
                    userAgent = NEWPIPE_USER_AGENT
                )
            }

        if (bestAudio != null) {
            extractor.videoOnlyStreams
                .filter { !it.content.isNullOrBlank() }
                .forEach { stream ->
                    val res = stream.getResolution().orEmpty()
                    val h = res.filter { it.isDigit() }.toIntOrNull() ?: 720
                    options += StreamOption(
                        label = "${res.ifBlank { "${h}p" }} HD",
                        height = h,
                        videoUrl = stream.content,
                        audioUrl = bestAudio,
                        mimeType = stream.format?.mimeType ?: "video/mp4",
                        isMuxed = false,
                        userAgent = NEWPIPE_USER_AGENT
                    )
                }
        }

        val sorted = options
            .sortedWith(compareByDescending<StreamOption> { it.isMuxed }.thenByDescending { it.height })
            .distinctBy { it.height }
            .sortedByDescending { it.height }

        val related = runCatching {
            extractor.relatedItems?.items
                .orEmpty()
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { mapStreamInfoItem(it) }
                .filter { it.videoId != videoId }
        }.getOrDefault(emptyList())

        val hls = extractor.hlsUrl.takeIf { it.isNotBlank() }
        if (sorted.isEmpty() && hls == null && bestAudio == null) {
            throw IllegalStateException("No playable streams extracted by NewPipe for $videoId")
        }

        val uploaderChannelId = extractChannelId(extractor.uploaderUrl)
        val extractedLikeCount = runCatching { extractor.likeCount }.getOrDefault(-1L)

        ResolvedStream(
            videoId = videoId,
            title = extractor.name.orEmpty(),
            channelName = extractor.uploaderName.orEmpty(),
            channelId = uploaderChannelId,
            thumbnailUrl = extractor.thumbnails.maxByOrNull { it.width }?.url
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            audioOnlyUrl = bestAudio,
            hlsUrl = hls,
            videoOptions = sorted,
            relatedVideos = related,
            likeCount = extractedLikeCount,
            userAgent = NEWPIPE_USER_AGENT,
            isLive = hls != null && sorted.isEmpty()
        )
    }

    private suspend fun resolveViaInnerTubeIos(videoId: String): ResolvedStream {
        val root = innerTubeClient.playerIos(videoId)
        val details = root["videoDetails"]?.jsonObject
        val streamingData = root["streamingData"]?.jsonObject
            ?: throw IllegalStateException("iOS client returned no streamingData")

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
                isMuxed = true,
                userAgent = InnerTubeClient.IOS_USER_AGENT
            )
        }
        if (options.isEmpty() && hls.isNullOrBlank() && bestAudio.isNullOrBlank()) {
            throw IllegalStateException("iOS client returned no playable URLs")
        }
        return ResolvedStream(
            videoId = videoId,
            title = details?.get("title")?.jsonPrimitive?.contentOrNull.orEmpty(),
            channelName = details?.get("author")?.jsonPrimitive?.contentOrNull.orEmpty(),
            channelId = details?.get("channelId")?.jsonPrimitive?.contentOrNull.orEmpty(),
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            audioOnlyUrl = bestAudio,
            hlsUrl = hls,
            videoOptions = options.distinctBy { it.height }.sortedByDescending { it.height },
            userAgent = InnerTubeClient.IOS_USER_AGENT,
            isLive = details?.get("isLiveContent")?.jsonPrimitive?.contentOrNull == "true"
        )
    }

    private suspend fun resolveViaInnerTubeAndroid(videoId: String): ResolvedStream {
        val root = innerTubeClient.playerAndroid(videoId)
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
                isMuxed = true,
                userAgent = InnerTubeClient.ANDROID_USER_AGENT
            )
        }
        if (options.isEmpty() && hls == null && bestAudio == null) {
            throw IllegalStateException("YouTube refused playback for this video")
        }
        return ResolvedStream(
            videoId = videoId,
            title = details?.get("title")?.jsonPrimitive?.contentOrNull.orEmpty(),
            channelName = details?.get("author")?.jsonPrimitive?.contentOrNull.orEmpty(),
            channelId = details?.get("channelId")?.jsonPrimitive?.contentOrNull.orEmpty(),
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            audioOnlyUrl = bestAudio,
            hlsUrl = hls,
            videoOptions = options.distinctBy { it.height }.sortedByDescending { it.height },
            userAgent = InnerTubeClient.ANDROID_USER_AGENT,
            isLive = details?.get("isLiveContent")?.jsonPrimitive?.contentOrNull == "true"
        )
    }

    private fun mapStreamInfoItem(item: StreamInfoItem): VideoItem? {
        if (item.isShortFormContent) return null
        if (item.url.orEmpty().contains("/shorts/", ignoreCase = true)) return null
        if (item.duration in 1L..65L) return null
        val titleStr = item.name.orEmpty()
        if (titleStr.contains("#shorts", ignoreCase = true) || titleStr.contains("#short", ignoreCase = true)) return null
        val id = extractVideoId(item.url) ?: return null
        return VideoItem(
            videoId = id,
            title = item.name.orEmpty(),
            channelName = item.uploaderName.orEmpty().ifBlank { "YouTube" },
            channelId = extractChannelId(item.uploaderUrl),
            channelAvatarUrl = item.uploaderAvatars.lastOrNull()?.url,
            thumbnailUrl = item.thumbnails.maxByOrNull { it.width }?.url
                ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg",
            durationText = formatDuration(item.duration),
            viewCountText = formatViews(item.viewCount),
            publishedText = item.textualUploadDate.orEmpty()
        )
    }

    private fun extractChannelId(url: String?): String {
        if (url.isNullOrBlank()) return ""
        return Regex("/channel/(UC[a-zA-Z0-9_-]{20,})").find(url)?.groupValues?.get(1).orEmpty()
    }

    private fun extractVideoId(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return Regex("(?:v=|youtu\\.be/|shorts/)([a-zA-Z0-9_-]{11})").find(url)?.groupValues?.get(1)
    }

    private fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return ""
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    private fun formatViews(views: Long): String {
        if (views <= 0L) return ""
        return when {
            views >= 1_000_000 -> String.format(Locale.US, "%.1fM views", views / 1_000_000.0)
            views >= 1_000 -> String.format(Locale.US, "%.1fK views", views / 1_000.0)
            else -> "$views views"
        }
    }

    companion object {
        const val NEWPIPE_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

        @Volatile
        private var initialized = false

        fun ensureNewPipeInitialized() {
            if (initialized) return
            synchronized(this) {
                if (initialized) return
                val country = Locale.getDefault().country.ifBlank { "IN" }
                NewPipe.init(
                    OkHttpNewPipeDownloader(),
                    Localization.fromLocale(Locale.getDefault()),
                    ContentCountry(country)
                )
                initialized = true
            }
        }
    }
}

private class OkHttpNewPipeDownloader : Downloader() {
    private val client = OkHttpClient.Builder()
        .readTimeout(20, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    override fun execute(request: org.schabi.newpipe.extractor.downloader.Request): Response {
        val builder = Request.Builder()
            .url(request.url())
            .header("User-Agent", StreamResolver.NEWPIPE_USER_AGENT)

        request.headers().forEach { (k, values) ->
            if (!k.equals("User-Agent", ignoreCase = true)) {
                values.forEach { v -> builder.addHeader(k, v) }
            }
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
