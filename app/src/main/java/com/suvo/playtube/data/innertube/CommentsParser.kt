package com.suvo.playtube.data.innertube

import com.suvo.playtube.data.model.CommentItem
import com.suvo.playtube.data.model.CommentsPageResult
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

object CommentsParser {

    data class CommentsEntryPoint(
        val initialContinuationToken: String? = null,
        val totalCountText: String = "",
        val commentsDisabled: Boolean = false
    )

    fun extractEntryPoint(nextResponse: JsonObject): CommentsEntryPoint {
        var continuationToken: String? = null
        var totalCount = ""
        var disabled = false

        walk(nextResponse) { obj ->
            // Total comment count from entry point header
            obj["commentsEntryPointHeaderRenderer"]?.jsonObject?.let { header ->
                val count = readText(header["commentCount"]).trim()
                if (count.isNotBlank()) totalCount = count
            }
            obj["commentsHeaderRenderer"]?.jsonObject?.let { header ->
                val count = readText(header["countText"]).trim()
                if (count.isNotBlank() && totalCount.isBlank()) totalCount = count
            }

            // Look for engagement panel for comments
            obj["engagementPanelSectionListRenderer"]?.jsonObject?.let { panel ->
                val targetId = panel["targetId"]?.jsonPrimitive?.contentOrNull
                    ?: panel["panelIdentifier"]?.jsonPrimitive?.contentOrNull
                    ?: ""
                if (targetId.contains("comment", ignoreCase = true)) {
                    val headerCount = readText(
                        panel["header"]?.jsonObject
                            ?.get("engagementPanelTitleHeaderRenderer")?.jsonObject
                            ?.get("contextualInfo")
                    ).trim()
                    if (headerCount.isNotBlank() && totalCount.isBlank()) {
                        totalCount = headerCount
                    }
                    walk(panel) { inner ->
                        if (continuationToken == null) {
                            val token = inner["continuationCommand"]?.jsonObject
                                ?.get("token")?.jsonPrimitive?.contentOrNull
                            if (!token.isNullOrBlank()) continuationToken = token
                        }
                        inner["messageRenderer"]?.jsonObject?.let { msg ->
                            val text = readText(msg["text"])
                            if (text.contains("turned off", ignoreCase = true)) {
                                disabled = true
                            }
                        }
                    }
                }
            }

            // Fallback: itemSectionRenderer with sectionIdentifier = "comment-item-section"
            obj["itemSectionRenderer"]?.jsonObject?.let { section ->
                val id = section["sectionIdentifier"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (id.contains("comment", ignoreCase = true) && continuationToken == null) {
                    walk(section) { inner ->
                        if (continuationToken == null) {
                            val token = inner["continuationCommand"]?.jsonObject
                                ?.get("token")?.jsonPrimitive?.contentOrNull
                            if (!token.isNullOrBlank()) continuationToken = token
                        }
                    }
                }
            }
        }

        return CommentsEntryPoint(
            initialContinuationToken = continuationToken,
            totalCountText = totalCount,
            commentsDisabled = disabled && continuationToken == null
        )
    }

    fun parseCommentsPage(root: JsonObject): CommentsPageResult {
        var totalCountText = ""
        var nextToken: String? = null
        var topToken: String? = null
        var newestToken: String? = null
        var createParams: String? = null
        var disabled = false

        // Index entity payloads (YouTube's modern commentViewModel format)
        val commentPayloads = LinkedHashMap<String, JsonObject>()
        val toolbarPayloads = LinkedHashMap<String, JsonObject>()

        walk(root) { obj ->
            obj["commentEntityPayload"]?.jsonObject?.let { payload ->
                val key = payload["key"]?.jsonPrimitive?.contentOrNull
                    ?: payload["properties"]?.jsonObject?.get("commentId")?.jsonPrimitive?.contentOrNull
                if (!key.isNullOrBlank()) commentPayloads[key] = payload
            }
            obj["engagementToolbarStateEntityPayload"]?.jsonObject?.let { payload ->
                val key = payload["key"]?.jsonPrimitive?.contentOrNull
                if (!key.isNullOrBlank()) toolbarPayloads[key] = payload
            }
            obj["commentsHeaderRenderer"]?.jsonObject?.let { header ->
                val c = readText(header["countText"]).trim()
                if (c.isNotBlank()) totalCountText = c
                header["sortMenu"]?.jsonObject
                    ?.get("sortFilterSubMenuRenderer")?.jsonObject
                    ?.get("subMenuItems")?.jsonArray
                    ?.forEachIndexed { idx, el ->
                        val item = el as? JsonObject ?: return@forEachIndexed
                        val title = item["title"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val tok = item["serviceEndpoint"]?.jsonObject
                            ?.get("continuationCommand")?.jsonObject
                            ?.get("token")?.jsonPrimitive?.contentOrNull
                        if (!tok.isNullOrBlank()) {
                            if (title.contains("newest", ignoreCase = true) || idx == 1) {
                                newestToken = tok
                            } else if (title.contains("top", ignoreCase = true) || idx == 0) {
                                topToken = tok
                            }
                        }
                    }
                if (createParams == null) {
                    walk(header) { inner ->
                        val p = inner["createCommentEndpoint"]?.jsonObject
                            ?.get("createCommentParams")?.jsonPrimitive?.contentOrNull
                        if (!p.isNullOrBlank()) createParams = p
                    }
                }
            }
            obj["messageRenderer"]?.jsonObject?.let { msg ->
                val t = readText(msg["text"])
                if (t.contains("turned off", ignoreCase = true)) disabled = true
            }
        }

        val comments = LinkedHashMap<String, CommentItem>()

        // 1. Parse commentThreadRenderer (both classic commentRenderer and modern commentViewModel)
        walk(root) { obj ->
            val thread = obj["commentThreadRenderer"]?.jsonObject ?: return@walk

            var repliesToken: String? = null
            var replyCountFromThread = 0
            thread["replies"]?.jsonObject?.get("commentRepliesRenderer")?.jsonObject?.let { rr ->
                walk(rr) { inner ->
                    if (repliesToken == null) {
                        val tok = inner["continuationCommand"]?.jsonObject
                            ?.get("token")?.jsonPrimitive?.contentOrNull
                        if (!tok.isNullOrBlank()) repliesToken = tok
                    }
                }
                val viewRepliesText = readText(rr["viewReplies"]?.jsonObject?.get("buttonRenderer")?.jsonObject?.get("text"))
                val parsedCount = Regex("""\d+""").find(viewRepliesText.replace(",", ""))?.value?.toIntOrNull()
                if (parsedCount != null) replyCountFromThread = parsedCount
            }

            // Modern commentViewModel
            val vm = thread["commentViewModel"]?.jsonObject?.get("commentViewModel")?.jsonObject
            if (vm != null) {
                val commentKey = vm["commentKey"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val commentId = vm["commentId"]?.jsonPrimitive?.contentOrNull ?: commentKey
                val payload = commentPayloads[commentKey] ?: commentPayloads[commentId]
                val item = parseCommentFromPayload(
                    commentId = commentId,
                    payload = payload,
                    fallbackReplyCount = replyCountFromThread,
                    repliesToken = repliesToken
                )
                if (item != null) comments.putIfAbsent(item.commentId, item)
                return@walk
            }

            // Classic commentRenderer
            val classic = thread["comment"]?.jsonObject?.get("commentRenderer")?.jsonObject
            if (classic != null) {
                val item = parseClassicCommentRenderer(classic, replyCountFromThread, repliesToken)
                if (item != null) comments.putIfAbsent(item.commentId, item)
            }
        }

        // 2. Fallback: standalone commentViewModel / commentRenderer (used in replies responses)
        if (comments.isEmpty()) {
            walk(root) { obj ->
                obj["commentViewModel"]?.jsonObject?.let { wrapper ->
                    val vm = wrapper["commentViewModel"]?.jsonObject ?: wrapper
                    val commentKey = vm["commentKey"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val commentId = vm["commentId"]?.jsonPrimitive?.contentOrNull ?: commentKey
                    val payload = commentPayloads[commentKey] ?: commentPayloads[commentId]
                    val item = parseCommentFromPayload(commentId, payload, 0, null)
                    if (item != null) comments.putIfAbsent(item.commentId, item)
                }
                obj["commentRenderer"]?.jsonObject?.let { classic ->
                    val item = parseClassicCommentRenderer(classic, 0, null)
                    if (item != null) comments.putIfAbsent(item.commentId, item)
                }
            }
        }

        // 3. Extract next page continuation token (ignoring reply continuation tokens)
        val replyTokens = comments.values.mapNotNull { it.repliesContinuationToken }.toSet()
        walk(root) { obj ->
            val contItem = obj["continuationItemRenderer"]?.jsonObject ?: return@walk
            val tok = contItem["continuationEndpoint"]?.jsonObject
                ?.get("continuationCommand")?.jsonObject
                ?.get("token")?.jsonPrimitive?.contentOrNull
            if (!tok.isNullOrBlank() && tok !in replyTokens && nextToken == null) {
                nextToken = tok
            }
        }

        return CommentsPageResult(
            comments = comments.values.toList(),
            totalCountText = totalCountText,
            continuationToken = nextToken,
            topSortToken = topToken,
            newestSortToken = newestToken,
            createCommentParams = createParams,
            commentsDisabled = disabled && comments.isEmpty()
        )
    }

    private fun parseCommentFromPayload(
        commentId: String,
        payload: JsonObject?,
        fallbackReplyCount: Int,
        repliesToken: String?
    ): CommentItem? {
        if (payload == null) return null
        val props = payload["properties"]?.jsonObject ?: return null
        val author = payload["author"]?.jsonObject
        val toolbar = payload["toolbar"]?.jsonObject

        val id = props["commentId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: commentId.takeIf { it.isNotBlank() }
            ?: return null
        val contentText = props["content"]?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
            ?.trim()
            .orEmpty()
        if (contentText.isBlank()) return null

        val authorName = author?.get("displayName")?.jsonPrimitive?.contentOrNull
            ?.trim()
            ?.ifBlank { "YouTube User" }
            ?: "YouTube User"
        val rawAvatar = author?.get("avatarThumbnailUrl")?.jsonPrimitive?.contentOrNull
            ?: payload["avatar"]?.jsonObject?.get("image")?.jsonObject?.get("sources")?.jsonArray
                ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
            ?: ""
        val avatarUrl = if (rawAvatar.startsWith("//")) "https:$rawAvatar" else rawAvatar
        val published = props["publishedTime"]?.jsonPrimitive?.contentOrNull.orEmpty()

        val likeCountText = toolbar?.get("likeCountNotliked")?.jsonPrimitive?.contentOrNull
            ?.trim()
            ?: toolbar?.get("likeCountA11y")?.jsonPrimitive?.contentOrNull.orEmpty()
        val likeCount = parseCompactLong(likeCountText)
        val replyCountText = toolbar?.get("replyCount")?.jsonPrimitive?.contentOrNull.orEmpty()
        val replyCount = Regex("""\d+""").find(replyCountText.replace(",", ""))?.value?.toIntOrNull()
            ?: fallbackReplyCount

        var likeAction: String? = null
        walk(payload) { inner ->
            if (likeAction == null) {
                val action = inner["performCommentActionEndpoint"]?.jsonObject
                    ?.get("action")?.jsonPrimitive?.contentOrNull
                if (!action.isNullOrBlank()) likeAction = action
            }
        }

        return CommentItem(
            commentId = id,
            authorName = authorName,
            authorAvatarUrl = avatarUrl,
            publishedTimeText = published,
            text = contentText,
            likeCount = likeCount,
            likeCountText = likeCountText,
            replyCount = replyCount,
            repliesContinuationToken = repliesToken,
            likeActionParams = likeAction
        )
    }

    private fun parseClassicCommentRenderer(
        obj: JsonObject,
        fallbackReplyCount: Int,
        repliesToken: String?
    ): CommentItem? {
        val id = obj["commentId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        val text = readText(obj["contentText"]).trim()
        if (text.isBlank()) return null
        val author = readText(obj["authorText"]).trim().ifBlank { "YouTube User" }
        val rawAvatar = obj["authorThumbnail"]?.jsonObject?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
        val avatarUrl = if (rawAvatar.startsWith("//")) "https:$rawAvatar" else rawAvatar
        val published = readText(obj["publishedTimeText"]).trim()
        val likeText = readText(obj["voteCount"]).trim()
        val likeCount = parseCompactLong(likeText)
        val replyCount = obj["replyCount"]?.jsonPrimitive?.intOrNull ?: fallbackReplyCount

        var likeAction: String? = null
        walk(obj["actionButtons"]) { inner ->
            if (likeAction == null) {
                val action = inner["performCommentActionEndpoint"]?.jsonObject
                    ?.get("action")?.jsonPrimitive?.contentOrNull
                if (!action.isNullOrBlank()) likeAction = action
            }
        }

        return CommentItem(
            commentId = id,
            authorName = author,
            authorAvatarUrl = avatarUrl,
            publishedTimeText = published,
            text = text,
            likeCount = likeCount,
            likeCountText = likeText,
            replyCount = replyCount,
            repliesContinuationToken = repliesToken,
            likeActionParams = likeAction
        )
    }

    private fun parseCompactLong(text: String): Long {
        val clean = text.trim().uppercase().replace(",", "")
        if (clean.isBlank()) return 0L
        val match = Regex("""^(\d+(?:\.\d+)?)\s*([KMB])?""").find(clean) ?: return 0L
        val num = match.groupValues[1].toDoubleOrNull() ?: return 0L
        val mult = when (match.groupValues[2]) {
            "K" -> 1_000.0
            "M" -> 1_000_000.0
            "B" -> 1_000_000_000.0
            else -> 1.0
        }
        return (num * mult).toLong()
    }

    private fun readText(el: JsonElement?): String {
        val obj = el as? JsonObject ?: return ""
        obj["simpleText"]?.jsonPrimitive?.contentOrNull?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return ""
        return runs.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }
            .joinToString("")
    }

    private fun walk(el: JsonElement?, visitor: (JsonObject) -> Unit) {
        when (el) {
            is JsonObject -> {
                visitor(el)
                el.values.forEach { walk(it, visitor) }
            }
            is JsonArray -> el.forEach { walk(it, visitor) }
            else -> Unit
        }
    }
}
