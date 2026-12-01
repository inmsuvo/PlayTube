package com.suvo.playtube.data.model

enum class CommentSortMode(val label: String) {
    TOP("Top"),
    NEWEST("Newest")
}

data class CommentItem(
    val commentId: String,
    val authorName: String,
    val authorAvatarUrl: String = "",
    val publishedTimeText: String = "",
    val text: String,
    val likeCount: Long = 0L,
    val likeCountText: String = "",
    val replyCount: Int = 0,
    val repliesContinuationToken: String? = null,
    val likeActionParams: String? = null,
    val isLikedByMe: Boolean = false
)

data class CommentsPageResult(
    val comments: List<CommentItem> = emptyList(),
    val totalCountText: String = "",
    val continuationToken: String? = null,
    val topSortToken: String? = null,
    val newestSortToken: String? = null,
    val createCommentParams: String? = null,
    val commentsDisabled: Boolean = false
)

data class CommentsUiState(
    val videoId: String = "",
    val totalCountText: String = "",
    val sortMode: CommentSortMode = CommentSortMode.TOP,
    val comments: List<CommentItem> = emptyList(),
    val continuationToken: String? = null,
    val isLoading: Boolean = false,
    val isPaginating: Boolean = false,
    val isPosting: Boolean = false,
    val commentsDisabled: Boolean = false,
    val errorMessage: String? = null,
    val expandedReplyIds: Set<String> = emptySet(),
    val repliesByCommentId: Map<String, List<CommentItem>> = emptyMap(),
    val loadingReplyIds: Set<String> = emptySet()
)
