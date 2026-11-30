package com.suvo.playtube.data.innertube

import com.suvo.playtube.data.model.FilterChipItem
import com.suvo.playtube.data.model.HomeFeedResult
import com.suvo.playtube.data.model.VideoItem
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object YouTubeParser {

    fun parseHomeResponse(root: JsonObject): HomeFeedResult {
        val chips = mutableListOf<FilterChipItem>()
        val videos = LinkedHashMap<String, VideoItem>()
        var continuation: String? = null

        walk(root) { obj ->
            obj["chipCloudChipRenderer"]?.jsonObject?.let { chipObj ->
                val title = readText(chipObj["text"])
                val selected = chipObj["isSelected"]?.jsonPrimitive?.booleanOrNull ?: false
                val browseParams = chipObj["navigationEndpoint"]?.jsonObject
                    ?.get("browseEndpoint")?.jsonObject
                    ?.get("params")?.jsonPrimitive?.contentOrNull
                    ?: chipObj["navigationEndpoint"]?.jsonObject
                        ?.get("continuationCommand")?.jsonObject
                        ?.get("token")?.jsonPrimitive?.contentOrNull
                if (title.isNotBlank()) {
                    chips += FilterChipItem(title = title, browseParams = browseParams, selected = selected)
                }
            }

            obj["videoRenderer"]?.jsonObject?.let { v ->
                parseVideoObject(v)?.let { videos.putIfAbsent(it.videoId, it) }
            }

            obj["compactVideoRenderer"]?.jsonObject?.let { v ->
                parseVideoObject(v)?.let { videos.putIfAbsent(it.videoId, it) }
            }

            if (continuation == null) {
                obj["continuationItemRenderer"]?.jsonObject
                    ?.get("continuationEndpoint")?.jsonObject
                    ?.get("continuationCommand")?.jsonObject
                    ?.get("token")?.jsonPrimitive?.contentOrNull
                    ?.let { continuation = it }
            }
        }

        return HomeFeedResult(
            chips = chips.distinctBy { it.title },
            videos = videos.values.toList(),
            continuationToken = continuation
        )
    }

    fun parseSearchResponse(root: JsonObject): HomeFeedResult = parseHomeResponse(root)

    fun parseRelatedVideos(root: JsonObject): List<VideoItem> {
        val list = LinkedHashMap<String, VideoItem>()
        walk(root) { obj ->
            obj["compactVideoRenderer"]?.jsonObject?.let { v ->
                parseVideoObject(v)?.let { list.putIfAbsent(it.videoId, it) }
            }
            obj["lockupViewModel"]?.jsonObject?.let { lockup ->
                val videoId = lockup["contentId"]?.jsonPrimitive?.contentOrNull
                val title = lockup["metadata"]?.jsonObject
                    ?.get("lockupMetadataViewModel")?.jsonObject
                    ?.get("title")?.jsonObject
                    ?.get("content")?.jsonPrimitive?.contentOrNull
                if (!videoId.isNullOrBlank() && !title.isNullOrBlank()) {
                    list.putIfAbsent(
                        videoId,
                        VideoItem(
                            videoId = videoId,
                            title = title,
                            channelName = "YouTube",
                            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                        )
                    )
                }
            }
        }
        return list.values.toList()
    }

    private fun parseVideoObject(obj: JsonObject): VideoItem? {
        val videoId = obj["videoId"]?.jsonPrimitive?.contentOrNull ?: return null
        val title = readText(obj["title"])
        if (title.isBlank()) return null

        val channelName = readText(obj["ownerText"]).ifBlank {
            readText(obj["shortBylineText"]).ifBlank { readText(obj["longBylineText"]) }
        }
        val duration = readText(obj["lengthText"])
        val views = readText(obj["shortViewCountText"]).ifBlank { readText(obj["viewCountText"]) }
        val published = readText(obj["publishedTimeText"])

        val thumbUrl = obj["thumbnail"]?.jsonObject
            ?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject
            ?.get("url")?.jsonPrimitive?.contentOrNull
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        val avatarUrl = obj["channelThumbnailSupportedRenderers"]?.jsonObject
            ?.get("channelThumbnailWithLinkRenderer")?.jsonObject
            ?.get("thumbnail")?.jsonObject
            ?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject
            ?.get("url")?.jsonPrimitive?.contentOrNull

        val isLive = duration.isBlank() && views.contains("watching", ignoreCase = true)

        return VideoItem(
            videoId = videoId,
            title = title,
            channelName = channelName.ifBlank { "YouTube Creator" },
            channelAvatarUrl = avatarUrl,
            thumbnailUrl = thumbUrl,
            durationText = if (isLive) "LIVE" else duration,
            viewCountText = views,
            publishedText = published,
            isLive = isLive
        )
    }

    private fun readText(element: JsonElement?): String {
        val obj = element as? JsonObject ?: return ""
        obj["simpleText"]?.jsonPrimitive?.contentOrNull?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return ""
        return runs.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }.joinToString("")
    }

    private fun walk(element: JsonElement, visitor: (JsonObject) -> Unit) {
        when (element) {
            is JsonObject -> {
                visitor(element)
                element.values.forEach { walk(it, visitor) }
            }
            is JsonArray -> element.forEach { walk(it, visitor) }
            else -> Unit
        }
    }
}
