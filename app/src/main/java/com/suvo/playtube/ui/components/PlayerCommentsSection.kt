package com.suvo.playtube.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.CommentItem
import com.suvo.playtube.data.model.CommentSortMode
import com.suvo.playtube.data.model.CommentsUiState
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidListItemContainer
import com.suvo.playtube.ui.theme.LiquidPillButton
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.ShimmerSkeletonBox
import com.suvo.playtube.ui.theme.verticalFadingEdge
import kotlin.math.roundToInt

/**
 * Collapsed liquid glass Comments preview card shown below the action buttons in PlayerScreen.
 * Tapping it opens the full Comments bottom sheet.
 */
@Composable
fun CollapsedCommentsCard(
    commentsState: CommentsUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current
    val topComment = commentsState.comments.firstOrNull()
    val countLabel = commentsState.totalCountText.ifBlank {
        if (commentsState.comments.isNotEmpty()) "${commentsState.comments.size}" else ""
    }

    LiquidListItemContainer(
        cornerRadius = 20.dp,
        elevated = true,
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Comments",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (countLabel.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "View all",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.primary
                )
            }

            when {
                commentsState.isLoading && topComment == null -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ShimmerSkeletonBox(modifier = Modifier.size(28.dp), cornerRadius = 14.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth(0.45f).height(10.dp), cornerRadius = 6.dp)
                            ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(12.dp), cornerRadius = 6.dp)
                        }
                    }
                }

                commentsState.commentsDisabled -> {
                    Text(
                        text = "Comments are turned off for this video.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                topComment != null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        CommentAvatar(
                            avatarUrl = topComment.authorAvatarUrl,
                            authorName = topComment.authorName,
                            sizeDp = 28
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = topComment.authorName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = topComment.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                commentsState.errorMessage != null -> {
                    Text(
                        text = "Tap to load comments.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                else -> {
                    Text(
                        text = "No comments yet. Be the first to comment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Full comments bottom sheet body using ONLY LiquidPillButton, LiquidIconButton,
 * LiquidListItemContainer, and the shared WindowedLazyList.
 */
@Composable
fun CommentsBottomSheetContent(
    commentsState: CommentsUiState,
    isSignedIn: Boolean,
    onSwitchSort: (CommentSortMode) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onToggleReplies: (CommentItem) -> Unit,
    onToggleLikeComment: (CommentItem) -> Unit,
    onPostComment: (String) -> Unit,
    onRequestSignIn: (String) -> Unit
) {
    val palette = LocalDynamicPalette.current
    val windowedState = rememberWindowedListState(key = "comments_${commentsState.videoId}_${commentsState.sortMode}")
    var draftComment by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top / Newest sort toggle using LiquidPillButton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidPillButton(
                label = CommentSortMode.TOP.label,
                active = commentsState.sortMode == CommentSortMode.TOP,
                onClick = { onSwitchSort(CommentSortMode.TOP) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
            )
            LiquidPillButton(
                label = CommentSortMode.NEWEST.label,
                active = commentsState.sortMode == CommentSortMode.NEWEST,
                onClick = { onSwitchSort(CommentSortMode.NEWEST) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
            )
        }

        // Write a comment input (requires sign-in; guests get sign-in prompt)
        if (!commentsState.commentsDisabled) {
            LiquidListItemContainer(
                cornerRadius = PlayTubeTokens.PillRadius,
                elevated = true,
                onClick = if (!isSignedIn) {
                    { onRequestSignIn("Sign in with your YouTube account to post comments.") }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (!isSignedIn) {
                            Text(
                                text = "Sign in to add a comment...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            if (draftComment.isEmpty()) {
                                Text(
                                    text = "Add a comment...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = draftComment,
                                onValueChange = { draftComment = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                cursorBrush = SolidColor(palette.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = {
                                    val clean = draftComment.trim()
                                    if (clean.isNotEmpty() && !commentsState.isPosting) {
                                        onPostComment(clean)
                                        draftComment = ""
                                    }
                                }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    LiquidIconButton(
                        onClick = {
                            if (!isSignedIn) {
                                onRequestSignIn("Sign in with your YouTube account to post comments.")
                            } else {
                                val clean = draftComment.trim()
                                if (clean.isNotEmpty() && !commentsState.isPosting) {
                                    onPostComment(clean)
                                    draftComment = ""
                                }
                            }
                        },
                        size = 32.dp,
                        active = draftComment.isNotBlank() && isSignedIn
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Post comment",
                            tint = if (draftComment.isNotBlank() && isSignedIn) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        when {
            commentsState.isLoading && commentsState.comments.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    repeat(4) {
                        ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(72.dp), cornerRadius = 18.dp)
                    }
                }
            }

            commentsState.commentsDisabled -> {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Comments are turned off for this video.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            commentsState.errorMessage != null && commentsState.comments.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = commentsState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LiquidPillButton(
                        label = "Retry",
                        icon = Icons.Rounded.Refresh,
                        active = true,
                        onClick = onRetry,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            commentsState.comments.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No comments yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            else -> {
                WindowedLazyList(
                    items = commentsState.comments,
                    itemKey = { "cmt_${it.commentId}" },
                    state = windowedState,
                    layoutMode = FeedLayoutMode.LIST,
                    estimatedListItemHeightDp = 112,
                    onLoadMore = if (!commentsState.continuationToken.isNullOrBlank()) onLoadMore else null,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(350.dp)
                        .verticalFadingEdge(topFade = 10.dp, bottomFade = 16.dp),
                    footerContent = {
                        if (commentsState.isPaginating) {
                            item(key = "comments_paginate_shimmer") {
                                ShimmerSkeletonBox(
                                    modifier = Modifier.fillMaxWidth().height(68.dp),
                                    cornerRadius = 18.dp
                                )
                            }
                        }
                    }
                ) { comment ->
                    CommentRowItem(
                        comment = comment,
                        isSignedIn = isSignedIn,
                        repliesExpanded = comment.commentId in commentsState.expandedReplyIds,
                        isLoadingReplies = comment.commentId in commentsState.loadingReplyIds,
                        replies = commentsState.repliesByCommentId[comment.commentId].orEmpty(),
                        onToggleReplies = { onToggleReplies(comment) },
                        onToggleLike = { target ->
                            if (isSignedIn) onToggleLikeComment(target)
                            else onRequestSignIn("Sign in with your YouTube account to like comments.")
                        }
                    )
                }
            }
        }
    }
}

/**
 * Real YouTube-style fixed Comments panel filling the entire lower area below the 16:9 video player.
 * Header + Top/Newest sort chips + full-height scrollable comment list + pinned bottom input bar.
 */
@Composable
fun YouTubeCommentsPanel(
    commentsState: CommentsUiState,
    isSignedIn: Boolean,
    onClose: () -> Unit,
    onSwitchSort: (CommentSortMode) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onToggleReplies: (CommentItem) -> Unit,
    onToggleLikeComment: (CommentItem) -> Unit,
    onPostComment: (String) -> Unit,
    onRequestSignIn: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current
    val windowedState = rememberWindowedListState(key = "yt_panel_comments_${commentsState.videoId}_${commentsState.sortMode}")
    var draftComment by remember { mutableStateOf("") }
    val cleanCount = commentsState.totalCountText
        .replace(Regex("(?i)\\s*comments?"), "")
        .trim()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Subtle drag bar pill + Header row (Comments  <count>   [X])
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Comments",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (cleanCount.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = cleanCount,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close comments",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // YouTube-style Top / Newest sort chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(CommentSortMode.TOP, CommentSortMode.NEWEST).forEach { mode ->
                val active = commentsState.sortMode == mode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.09f)
                        )
                        .clickable { onSwitchSort(mode) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Subtle guideline hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.08f))
        )

        // Full-height comments list filling all remaining space down to the pinned input bar
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                commentsState.isLoading && commentsState.comments.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        repeat(6) {
                            ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(74.dp), cornerRadius = 16.dp)
                        }
                    }
                }

                commentsState.commentsDisabled -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Comments are turned off for this video.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                commentsState.errorMessage != null && commentsState.comments.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = commentsState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LiquidPillButton(
                            label = "Retry",
                            icon = Icons.Rounded.Refresh,
                            active = true,
                            onClick = onRetry,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                commentsState.comments.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No comments yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    WindowedLazyList(
                        items = commentsState.comments,
                        itemKey = { "ytcmt_${it.commentId}" },
                        state = windowedState,
                        layoutMode = FeedLayoutMode.LIST,
                        estimatedListItemHeightDp = 112,
                        onLoadMore = if (!commentsState.continuationToken.isNullOrBlank()) onLoadMore else null,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalFadingEdge(topFade = 8.dp, bottomFade = 12.dp),
                        footerContent = {
                            if (commentsState.isPaginating) {
                                item(key = "ytcomments_paginate_shimmer") {
                                    ShimmerSkeletonBox(
                                        modifier = Modifier.fillMaxWidth().height(68.dp),
                                        cornerRadius = 16.dp
                                    )
                                }
                            }
                        }
                    ) { comment ->
                        CommentRowItem(
                            comment = comment,
                            isSignedIn = isSignedIn,
                            repliesExpanded = comment.commentId in commentsState.expandedReplyIds,
                            isLoadingReplies = comment.commentId in commentsState.loadingReplyIds,
                            replies = commentsState.repliesByCommentId[comment.commentId].orEmpty(),
                            onToggleReplies = { onToggleReplies(comment) },
                            onToggleLike = { target ->
                                if (isSignedIn) onToggleLikeComment(target)
                                else onRequestSignIn("Sign in with your YouTube account to like comments.")
                            }
                        )
                    }
                }
            }
        }

        // Pinned bottom "Add a comment..." input bar (exact YouTube placement)
        if (!commentsState.commentsDisabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.09f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .then(
                            if (!isSignedIn) {
                                Modifier.clickable { onRequestSignIn("Sign in with your YouTube account to post comments.") }
                            } else Modifier
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (!isSignedIn) {
                        Text(
                            text = "Add a comment...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    } else {
                        if (draftComment.isEmpty()) {
                            Text(
                                text = "Add a comment...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = draftComment,
                            onValueChange = { draftComment = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(palette.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                val clean = draftComment.trim()
                                if (clean.isNotEmpty() && !commentsState.isPosting) {
                                    onPostComment(clean)
                                    draftComment = ""
                                }
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (draftComment.isNotBlank() && isSignedIn) palette.primary.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .clickable {
                            if (!isSignedIn) {
                                onRequestSignIn("Sign in with your YouTube account to post comments.")
                            } else {
                                val clean = draftComment.trim()
                                if (clean.isNotEmpty() && !commentsState.isPosting) {
                                    onPostComment(clean)
                                    draftComment = ""
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Post comment",
                        tint = if (draftComment.isNotBlank() && isSignedIn) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentRowItem(
    comment: CommentItem,
    isSignedIn: Boolean,
    repliesExpanded: Boolean,
    isLoadingReplies: Boolean,
    replies: List<CommentItem>,
    onToggleReplies: () -> Unit,
    onToggleLike: (CommentItem) -> Unit
) {
    val palette = LocalDynamicPalette.current
    var textExpanded by remember(comment.commentId) { mutableStateOf(false) }
    val isLongText = comment.text.length > 140 || comment.text.count { it == '\n' } >= 2

    val likeDisplay = remember(comment.likeCount, comment.likeCountText, comment.isLikedByMe) {
        when {
            comment.likeCount > 0L -> formatCommentCount(comment.likeCount + if (comment.isLikedByMe) 1L else 0L)
            comment.likeCountText.isNotBlank() -> comment.likeCountText
            comment.isLikedByMe -> "1"
            else -> "Like"
        }
    }

    LiquidListItemContainer(
        cornerRadius = 20.dp,
        elevated = false,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(
                            width = 1.dp,
                            color = palette.primary.copy(alpha = 0.35f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    CommentAvatar(
                        avatarUrl = comment.authorAvatarUrl,
                        authorName = comment.authorName,
                        sizeDp = 34
                    )
                }
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = comment.authorName,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (comment.publishedTimeText.isNotBlank()) {
                            Text(
                                text = "• ${comment.publishedTimeText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = comment.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (textExpanded) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(enabled = isLongText) { textExpanded = !textExpanded }
                    )
                    if (isLongText) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (textExpanded) "Show less" else "Read more",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary,
                            modifier = Modifier.clickable { textExpanded = !textExpanded }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidPillButton(
                    label = likeDisplay,
                    icon = if (comment.isLikedByMe) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                    active = comment.isLikedByMe,
                    onClick = { onToggleLike(comment) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                )

                if (comment.replyCount > 0) {
                    LiquidPillButton(
                        label = "Replies (${comment.replyCount})",
                        icon = if (repliesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        active = repliesExpanded,
                        onClick = onToggleReplies,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (repliesExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 28.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when {
                        isLoadingReplies && replies.isEmpty() -> {
                            ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(52.dp), cornerRadius = 14.dp)
                        }
                        replies.isEmpty() -> {
                            Text(
                                text = "No replies available.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> {
                            replies.forEach { reply ->
                                LiquidListItemContainer(
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        CommentAvatar(
                                            avatarUrl = reply.authorAvatarUrl,
                                            authorName = reply.authorName,
                                            sizeDp = 26
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = reply.authorName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (reply.publishedTimeText.isNotBlank()) {
                                                    Text(
                                                        text = "• ${reply.publishedTimeText}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = reply.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentAvatar(
    avatarUrl: String?,
    authorName: String,
    sizeDp: Int
) {
    val palette = LocalDynamicPalette.current
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(palette.surfaceHigh)
            .border(0.8.dp, Color.White.copy(alpha = 0.20f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = authorName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = authorName,
                tint = palette.primary,
                modifier = Modifier.size((sizeDp * 0.52f).dp)
            )
        }
    }
}

private fun formatCommentCount(count: Long): String {
    if (count <= 0L) return ""
    return when {
        count >= 1_000_000_000L -> formatScaled(count / 1_000_000_000.0, "B")
        count >= 1_000_000L -> formatScaled(count / 1_000_000.0, "M")
        count >= 1_000L -> formatScaled(count / 1_000.0, "K")
        else -> count.toString()
    }
}

private fun formatScaled(value: Double, suffix: String): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    return if (rounded >= 10.0 || rounded % 1.0 == 0.0) {
        "${rounded.toLong()}$suffix"
    } else {
        "${"%.1f".format(java.util.Locale.US, rounded)}$suffix"
    }
}
