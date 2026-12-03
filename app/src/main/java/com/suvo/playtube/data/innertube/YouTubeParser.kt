package com.suvo.playtube.data.innertube

import com.suvo.playtube.data.model.FilterChipItem
import com.suvo.playtube.data.model.HomeFeedResult
import com.suvo.playtube.data.model.PlaylistSummary
import com.suvo.playtube.data.model.SubscribedChannel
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
            obj["gridVideoRenderer"]?.jsonObject?.let { v ->
                parseVideoObject(v)?.let { videos.putIfAbsent(it.videoId, it) }
            }
            obj["playlistVideoRenderer"]?.jsonObject?.let { v ->
                parseVideoObject(v)?.let { videos.putIfAbsent(it.videoId, it) }
            }
            obj["lockupViewModel"]?.jsonObject?.let { lockup ->
                parseLockupViewModel(lockup)?.let { videos.putIfAbsent(it.videoId, it) }
            }
            obj["tileRenderer"]?.jsonObject?.let { tile ->
                parseTileRenderer(tile)?.let { videos.putIfAbsent(it.videoId, it) }
            }

            if (continuation == null) {
                obj["continuationItemRenderer"]?.jsonObject
                    ?.get("continuationEndpoint")?.jsonObject
                    ?.get("continuationCommand")?.jsonObject
                    ?.get("token")?.jsonPrimitive?.contentOrNull
                    ?.let { continuation = it }
                if (continuation == null) {
                    obj["nextContinuationData"]?.jsonObject
                        ?.get("continuation")?.jsonPrimitive?.contentOrNull
                        ?.let { continuation = it }
                }
            }
        }

        return HomeFeedResult(
            chips = chips.distinctBy { it.title },
            videos = videos.values.toList(),
            continuationToken = continuation
        )
    }

    fun parseUserPlaylists(root: JsonObject): List<PlaylistSummary> {
        val result = LinkedHashMap<String, PlaylistSummary>()
        walk(root) { obj ->
            obj["gridPlaylistRenderer"]?.jsonObject?.let { pl ->
                val id = pl["playlistId"]?.jsonPrimitive?.contentOrNull ?: return@let
                val title = readText(pl["title"])
                val count = readText(pl["videoCountShortText"]).filter { it.isDigit() }.toIntOrNull() ?: 0
                val thumb = pl["thumbnail"]?.jsonObject?.get("thumbnails")?.jsonArray
                    ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
                if (title.isNotBlank()) {
                    result.putIfAbsent(id, PlaylistSummary(id, title, "YouTube Playlist", thumb, count, isLocal = false))
                }
            }
            obj["lockupViewModel"]?.jsonObject?.let { lockup ->
                val type = lockup["contentType"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (type.contains("PLAYLIST", ignoreCase = true)) {
                    val id = lockup["contentId"]?.jsonPrimitive?.contentOrNull ?: return@let
                    val title = lockup["metadata"]?.jsonObject?.get("lockupMetadataViewModel")?.jsonObject
                        ?.get("title")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull.orEmpty()
                    val thumb = lockup["contentImage"]?.jsonObject?.get("collectionThumbnailViewModel")?.jsonObject
                        ?.get("primaryThumbnail")?.jsonObject?.get("thumbnailViewModel")?.jsonObject
                        ?.get("image")?.jsonObject?.get("sources")?.jsonArray
                        ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (title.isNotBlank()) {
                        result.putIfAbsent(id, PlaylistSummary(id, title, "YouTube Playlist", thumb, 0, isLocal = false))
                    }
                }
            }
            obj["tileRenderer"]?.jsonObject?.let { tile ->
                val rawBrowseId = tile["onSelectCommand"]?.jsonObject
                    ?.get("browseEndpoint")?.jsonObject
                    ?.get("browseId")?.jsonPrimitive?.contentOrNull.orEmpty()
                val plId = tile["onSelectCommand"]?.jsonObject
                    ?.get("watchPlaylistEndpoint")?.jsonObject
                    ?.get("playlistId")?.jsonPrimitive?.contentOrNull
                    ?: rawBrowseId.removePrefix("VL").takeIf { rawBrowseId.startsWith("VL") || rawBrowseId.startsWith("PL") }
                if (!plId.isNullOrBlank()) {
                    val meta = tile["metadata"]?.jsonObject?.get("tileMetadataRenderer")?.jsonObject
                    val title = readText(meta?.get("title")).trim()
                    val rawThumb = tile["header"]?.jsonObject?.get("tileHeaderRenderer")?.jsonObject
                        ?.get("thumbnail")?.jsonObject?.get("thumbnails")?.jsonArray
                        ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
                    val thumb = if (rawThumb.startsWith("//")) "https:$rawThumb" else rawThumb
                    if (title.isNotBlank()) {
                        result.putIfAbsent(plId, PlaylistSummary(plId, title, "YouTube Playlist", thumb, 0, isLocal = false))
                    }
                }
            }
        }
        return result.values.toList()
    }

    fun parseSubscribedChannels(root: JsonObject): List<SubscribedChannel> {
        val result = LinkedHashMap<String, SubscribedChannel>()
        walk(root) { obj ->
            val renderer = obj["channelRenderer"]?.jsonObject ?: obj["gridChannelRenderer"]?.jsonObject
            if (renderer != null) {
                val id = renderer["channelId"]?.jsonPrimitive?.contentOrNull
                    ?: renderer["navigationEndpoint"]?.jsonObject
                        ?.get("browseEndpoint")?.jsonObject
                        ?.get("browseId")?.jsonPrimitive?.contentOrNull
                    ?: return@walk
                val name = readText(renderer["title"]).trim()
                val rawAvatar = renderer["thumbnail"]?.jsonObject?.get("thumbnails")?.jsonArray
                    ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
                val avatar = if (rawAvatar.startsWith("//")) "https:$rawAvatar" else rawAvatar
                val subCount = readText(renderer["subscriberCountText"]).trim()
                if (id.isNotBlank() && name.isNotBlank()) {
                    result.putIfAbsent(id, SubscribedChannel(id, name, avatar, subCount))
                }
            }
            obj["guideEntryRenderer"]?.jsonObject?.let { entry ->
                val browseId = entry["navigationEndpoint"]?.jsonObject
                    ?.get("browseEndpoint")?.jsonObject
                    ?.get("browseId")?.jsonPrimitive?.contentOrNull.orEmpty()
                if (browseId.startsWith("UC")) {
                    val name = readText(entry["formattedTitle"]).trim()
                    val rawAvatar = entry["thumbnail"]?.jsonObject?.get("thumbnails")?.jsonArray
                        ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
                    val avatar = if (rawAvatar.startsWith("//")) "https:$rawAvatar" else rawAvatar
                    if (name.isNotBlank()) {
                        result.putIfAbsent(browseId, SubscribedChannel(browseId, name, avatar))
                    }
                }
            }
            obj["tileRenderer"]?.jsonObject?.let { tile ->
                val browseId = tile["onSelectCommand"]?.jsonObject
                    ?.get("browseEndpoint")?.jsonObject
                    ?.get("browseId")?.jsonPrimitive?.contentOrNull.orEmpty()
                if (browseId.startsWith("UC")) {
                    val meta = tile["metadata"]?.jsonObject?.get("tileMetadataRenderer")?.jsonObject
                    val name = readText(meta?.get("title")).trim()
                    val rawAvatar = tile["header"]?.jsonObject?.get("tileHeaderRenderer")?.jsonObject
                        ?.get("thumbnail")?.jsonObject?.get("thumbnails")?.jsonArray
                        ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
                    val avatar = if (rawAvatar.startsWith("//")) "https:$rawAvatar" else rawAvatar
                    if (name.isNotBlank()) {
                        result.putIfAbsent(browseId, SubscribedChannel(browseId, name, avatar))
                    }
                }
            }
        }
        return result.values.toList()
    }

    fun parseSearchResponse(root: JsonObject): HomeFeedResult = parseHomeResponse(root)
    fun parseRelatedVideos(root: JsonObject): List<VideoItem> = parseHomeResponse(root).videos


    private fun parseTileRenderer(tile: JsonObject): VideoItem? {
        val watchEndpoint = tile["onSelectCommand"]?.jsonObject?.get("watchEndpoint")?.jsonObject
        val videoId = watchEndpoint?.get("videoId")?.jsonPrimitive?.contentOrNull
            ?: tile["contentId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.length == 11 }
            ?: return null
        if (videoId.isBlank()) return null

        val meta = tile["metadata"]?.jsonObject?.get("tileMetadataRenderer")?.jsonObject
        val title = readText(meta?.get("title")).trim()
        if (title.isBlank()) return null

        val lineTexts = mutableListOf<String>()
        (meta?.get("lines") as? JsonArray)?.forEach { lineEl ->
            val items = (lineEl as? JsonObject)?.get("lineRenderer")?.jsonObject?.get("items") as? JsonArray
            items?.forEach { itemEl ->
                val t = readText((itemEl as? JsonObject)?.get("lineItemRenderer")?.jsonObject?.get("text")).trim()
                if (t.isNotBlank()) lineTexts += t
            }
        }
        val channelName = lineTexts.firstOrNull()?.substringBefore("•")?.trim().orEmpty().ifBlank { "YouTube" }
        val secondary = lineTexts.drop(1).joinToString(" • ")

        val header = tile["header"]?.jsonObject?.get("tileHeaderRenderer")?.jsonObject
        val rawThumb = header?.get("thumbnail")?.jsonObject?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
        val thumb = when {
            rawThumb.startsWith("//") -> "https:$rawThumb"
            rawThumb.isNotBlank() -> rawThumb
            else -> "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        }
        val duration = (header?.get("thumbnailOverlays") as? JsonArray)
            ?.mapNotNull { (it as? JsonObject)?.get("thumbnailOverlayTimeStatusRenderer")?.jsonObject }
            ?.firstOrNull()
            ?.let { readText(it["text"]) }
            .orEmpty()

        return VideoItem(
            videoId = videoId,
            title = title,
            channelName = channelName,
            thumbnailUrl = thumb,
            durationText = duration,
            viewCountText = secondary,
            isLive = duration.equals("LIVE", ignoreCase = true)
        )
    }

    private fun parseLockupViewModel(lockup: JsonObject): VideoItem? {
        val contentType = lockup["contentType"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (contentType.isNotBlank() && !contentType.contains("VIDEO", ignoreCase = true)) return null
        val videoId = lockup["contentId"]?.jsonPrimitive?.contentOrNull ?: return null
        if (videoId.length != 11) return null

        val meta = lockup["metadata"]?.jsonObject?.get("lockupMetadataViewModel")?.jsonObject
        val title = meta?.get("title")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull.orEmpty()
        if (title.isBlank()) return null

        val rows = meta?.get("metadata")?.jsonObject?.get("contentMetadataViewModel")?.jsonObject
            ?.get("metadataRows")?.jsonArray.orEmpty()
        val rowTexts = rows.mapNotNull { row ->
            row.jsonObject["metadataParts"]?.jsonArray
                ?.mapNotNull { it.jsonObject["text"]?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull }
                ?.joinToString(" • ")
        }
        val channel = rowTexts.getOrElse(0) { "YouTube" }
        val viewsAndTime = rowTexts.getOrElse(1) { "" }

        val thumbUrl = lockup["contentImage"]?.jsonObject?.get("thumbnailViewModel")?.jsonObject
            ?.get("image")?.jsonObject?.get("sources")?.jsonArray
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        val duration = lockup["contentImage"]?.jsonObject?.get("thumbnailViewModel")?.jsonObject
            ?.get("overlays")?.jsonArray?.firstNotNullOfOrNull { overlay ->
                overlay.jsonObject["thumbnailOverlayBadgeViewModel"]?.jsonObject
                    ?.get("thumbnailBadges")?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("thumbnailBadgeViewModel")?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            }.orEmpty()

        val avatar = meta?.get("image")?.jsonObject?.get("decoratedAvatarViewModel")?.jsonObject
            ?.get("avatar")?.jsonObject?.get("avatarViewModel")?.jsonObject
            ?.get("image")?.jsonObject?.get("sources")?.jsonArray
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull

        if (isShortDuration(duration) || title.contains("#shorts", ignoreCase = true) || title.contains("#short", ignoreCase = true)) return null
        return VideoItem(
            videoId = videoId,
            title = title,
            channelName = channel.ifBlank { "YouTube" },
            channelAvatarUrl = avatar,
            thumbnailUrl = thumbUrl,
            durationText = duration,
            viewCountText = viewsAndTime,
            isLive = duration.equals("LIVE", ignoreCase = true)
        )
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

        val thumbUrl = obj["thumbnail"]?.jsonObject?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        val avatarUrl = obj["channelThumbnailSupportedRenderers"]?.jsonObject
            ?.get("channelThumbnailWithLinkRenderer")?.jsonObject
            ?.get("thumbnail")?.jsonObject?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull

        val isLive = duration.isBlank() && views.contains("watching", ignoreCase = true)

        if (isShortDuration(duration) || title.contains("#shorts", ignoreCase = true) || title.contains("#short", ignoreCase = true)) return null
        val channelId = obj["channelThumbnailSupportedRenderers"]?.jsonObject
            ?.get("channelThumbnailWithLinkRenderer")?.jsonObject
            ?.get("navigationEndpoint")?.jsonObject
            ?.get("browseEndpoint")?.jsonObject
            ?.get("browseId")?.jsonPrimitive?.contentOrNull
            ?: obj["ownerText"]?.jsonObject?.get("runs")?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("navigationEndpoint")?.jsonObject?.get("browseEndpoint")?.jsonObject
                ?.get("browseId")?.jsonPrimitive?.contentOrNull
            ?: ""

        return VideoItem(
            videoId = videoId,
            title = title,
            channelName = channelName.ifBlank { "YouTube Creator" },
            channelId = channelId,
            channelAvatarUrl = avatarUrl,
            thumbnailUrl = thumbUrl,
            durationText = if (isLive) "LIVE" else duration,
            viewCountText = views,
            publishedText = published,
            isLive = isLive
        )
    }

    private fun isShortDuration(duration: String): Boolean {
        val clean = duration.trim()
        if (clean.isBlank() || clean.equals("LIVE", ignoreCase = true)) return false
        val parts = clean.split(":").mapNotNull { it.toIntOrNull() }
        val totalSec = when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> return false
        }
        return totalSec in 1..65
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
