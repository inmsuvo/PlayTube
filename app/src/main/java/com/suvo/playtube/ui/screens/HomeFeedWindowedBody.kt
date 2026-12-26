package com.suvo.playtube.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.FilterChipItem
import com.suvo.playtube.data.model.SubscribedChannel
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.ui.components.WindowedLazyList
import com.suvo.playtube.ui.components.WindowedLazyRow
import com.suvo.playtube.ui.components.WindowedListState
import com.suvo.playtube.ui.components.rememberWindowedListState
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidChip
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidListItemContainer
import com.suvo.playtube.ui.theme.LiquidPillButton
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalUiCustomization
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.ShimmerSkeletonBox
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.horizontalFadingEdge
import com.suvo.playtube.ui.theme.verticalFadingEdge
import com.suvo.playtube.viewmodel.HomeUiState

@Composable
internal fun SearchResultsWindowedFeed(
    state: HomeUiState,
    searchLayoutMode: FeedLayoutMode,
    windowedState: WindowedListState,
    recentSearches: List<String>,
    statusTop: Dp,
    onToggleSearchLayout: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRunSearch: (String?) -> Unit,
    onLoadMoreSearch: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onMoreClick: (VideoItem, Offset) -> Unit
) {
    val palette = LocalDynamicPalette.current
    val hasResults = state.searchResults.isNotEmpty()
    val showRecent = !hasResults && !state.isSearching && recentSearches.isNotEmpty() && state.searchQuery.isBlank()
    val headerCount = when {
        state.isSearching && !hasResults -> 1
        hasResults -> 1
        showRecent -> 1 + recentSearches.take(8).size
        else -> 0
    }

    WindowedLazyList(
        items = state.searchResults,
        itemKey = { "sr_${it.videoId}" },
        state = windowedState,
        layoutMode = searchLayoutMode,
        gridColumns = 2,
        gridHorizontalPadding = PlayTubeTokens.HorizontalPadding,
        gridHorizontalSpacing = 12.dp,
        estimatedListItemHeightDp = 248,
        estimatedGridRowHeightDp = 204,
        headerCount = headerCount,
        onLoadMore = if (hasResults) onLoadMoreSearch else null,
        modifier = Modifier
            .fillMaxSize()
            .verticalFadingEdge(topFade = 24.dp, bottomFade = 36.dp),
        contentPadding = PaddingValues(top = statusTop + 76.dp, bottom = 168.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        headerContent = {
            if (state.isSearching && !hasResults) {
                item(key = "search_skeleton") { SearchSkeletonFeed() }
            } else if (hasResults) {
                item(key = "search_results_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Results",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LiquidPillButton(
                            label = if (searchLayoutMode == FeedLayoutMode.GRID) "Grid" else "List",
                            icon = if (searchLayoutMode == FeedLayoutMode.GRID) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                            active = true,
                            onClick = onToggleSearchLayout,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            } else if (showRecent) {
                item(key = "recent_searches_header") {
                    Text(
                        text = "Recent Searches",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = PlayTubeTokens.HorizontalPadding)
                    )
                }
                items(recentSearches.take(8), key = { "recent_$it" }) { recent ->
                    LiquidListItemContainer(
                        cornerRadius = 16.dp,
                        onClick = { onRunSearch(recent) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.HorizontalPadding)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = recent,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            LiquidIconButton(
                                onClick = { onSearchQueryChange(recent) },
                                size = 30.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NorthWest,
                                    contentDescription = "Fill query",
                                    tint = palette.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        footerContent = {
            if (state.isSearchPaginating) {
                item(key = "search_paginate_skeleton") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(116.dp), cornerRadius = 22.dp)
                        ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(116.dp), cornerRadius = 22.dp)
                    }
                }
            }
        },
        gridItemContent = { video, itemMod ->
            GridVideoCard(
                video = video,
                onClick = { onVideoClick(video) },
                onMoreClick = { anchor -> onMoreClick(video, anchor) },
                modifier = itemMod
            )
        },
        listItemContent = { video ->
            SearchVideoCard(
                video = video,
                onClick = { onVideoClick(video) },
                onMoreClick = { anchor -> onMoreClick(video, anchor) }
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeMainWindowedFeed(
    state: HomeUiState,
    layoutMode: FeedLayoutMode,
    isSignedIn: Boolean,
    windowedState: WindowedListState,
    statusTop: Dp,
    onSelectChip: (FilterChipItem) -> Unit,
    onToggleLayout: () -> Unit,
    onPullRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onLoadMoreForYou: () -> Unit,
    onChannelClick: (SubscribedChannel) -> Unit,
    spotifyMixVideos: List<VideoItem> = emptyList(),
    showHomeFollowing: Boolean = true,
    showHomeQuickPicks: Boolean = true,
    showHomeForYou: Boolean = true,
    showHomeSpotifyMix: Boolean = true,
    onOpenSpotifyImport: () -> Unit = {},
    onOpenAllChannels: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onMoreClick: (VideoItem, Offset) -> Unit
) {
    val palette = LocalDynamicPalette.current
    val uiCustom = LocalUiCustomization.current
    val channelsRowState = rememberWindowedListState(key = "home_channels_row")
    val quickRowState = rememberWindowedListState(key = "home_quick_row")
    val forYouRowState = rememberWindowedListState(key = "home_foryou_row")
    val spotifyRowState = rememberWindowedListState(key = "home_spotify_row")

    val hasVideos = state.videos.isNotEmpty()
    val quickRail = if (hasVideos && showHomeQuickPicks) state.videos.take(8) else emptyList()
    val restVideos = if (hasVideos) state.videos.drop(quickRail.size).ifEmpty { state.videos } else state.videos

    val showFollowing = showHomeFollowing && isSignedIn && state.subscribedChannels.isNotEmpty()
    val showFollowingCarousel = showFollowing && (state.followingVideos.isNotEmpty() || state.isFollowingVideosLoading)
    val showForYouSkeleton = showHomeForYou && state.isForYouLoading && state.recommendedVideos.isEmpty()
    val showForYouContent = showHomeForYou && state.recommendedVideos.isNotEmpty()
    val showSpotifyMix = showHomeSpotifyMix && spotifyMixVideos.isNotEmpty()

    var headerCount = 0
    if (showSpotifyMix) headerCount += 2
    if (showFollowing) {
        headerCount += 2
        if (showFollowingCarousel) headerCount += 1
    }
    if (state.isLoading && !hasVideos) {
        headerCount += 1
    } else if (state.error != null && !hasVideos) {
        headerCount += 1
    } else if (hasVideos) {
        if (quickRail.isNotEmpty()) headerCount += 2
        if (showForYouSkeleton) headerCount += 1
        else if (showForYouContent) headerCount += 2
        headerCount += 1 // discover_header
    }

    WindowedLazyList(
        items = restVideos,
        itemKey = { "home_${it.videoId}" },
        state = windowedState,
        layoutMode = layoutMode,
        gridColumns = 2,
        gridHorizontalPadding = PlayTubeTokens.HorizontalPadding,
        gridHorizontalSpacing = 12.dp,
        estimatedListItemHeightDp = 104,
        estimatedGridRowHeightDp = 204,
        headerCount = headerCount,
        onLoadMore = if (hasVideos) onLoadMore else null,
        modifier = Modifier
            .fillMaxSize()
            .verticalFadingEdge(topFade = 24.dp, bottomFade = 36.dp),
        contentPadding = PaddingValues(top = statusTop + 76.dp, bottom = 168.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        headerContent = {
            if (showFollowing) {
                item(key = "subs_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Following",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LiquidPillButton(
                            label = "See more",
                            active = true,
                            onClick = onOpenAllChannels,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                item(key = "subs_row") {
                    val uniqueSubs = remember(state.subscribedChannels) {
                        state.subscribedChannels.distinctBy { it.channelId.ifBlank { it.name.trim().lowercase() } }.take(15)
                    }
                    WindowedLazyRow(
                        items = uniqueSubs,
                        itemKey = { "sub_${it.channelId.ifBlank { it.name.trim().lowercase() }}" },
                        state = channelsRowState,
                        estimatedItemWidthDp = 82,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalFadingEdge(startFade = 14.dp, endFade = 24.dp),
                        contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) { channel ->
                        Column(
                            modifier = Modifier
                                .width(68.dp)
                                .clickable { onChannelClick(channel) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ChannelAvatarCircle(
                                avatarUrl = channel.avatarUrl,
                                name = channel.name,
                                sizeDp = 56
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                if (state.followingVideos.isNotEmpty()) {
                    val followingCards = state.followingVideos
                item(key = "m3_hero_carousel") {
                    val carouselState = rememberCarouselState { followingCards.size }
                    HorizontalMultiBrowseCarousel(
                        state = carouselState,
                        preferredItemWidth = 286.dp,
                        itemSpacing = 10.dp,
                        contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                            .horizontalFadingEdge(startFade = 10.dp, endFade = 18.dp)
                    ) { index ->
                        val video = followingCards[index]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .maskClip(G2SquircleShape(28.dp))
                                .clickable { onVideoClick(video) }
                        ) {
                            AsyncImage(
                                model = video.thumbnailUrl,
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0x33000000), Color(0xE014110B))
                                        )
                                    )
                            )
                            if (uiCustom.showDurationBadges && video.durationText.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .clip(G2SquircleShape(10.dp))
                                        .background(if (video.isLive) palette.primary else Color(0xB3000000))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = video.durationText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (video.isLive) Color(0xFF17130B) else Color.White
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = (if (uiCustom.showViewCounts) listOf(video.channelName, video.viewCountText) else listOf(video.channelName))
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                } else if (state.isFollowingVideosLoading) {
                    item(key = "following_carousel_skeleton") {
                        ShimmerSkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = PlayTubeTokens.HorizontalPadding)
                                .height(216.dp),
                            cornerRadius = 28.dp
                        )
                    }
                }
            }

            if (state.isLoading && !hasVideos) {
                item(key = "skeleton_loader") { HomeSkeletonFeed() }
            } else if (state.error != null && !hasVideos) {
                item(key = "error_box") {
                    SuvoGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                        onClick = onPullRefresh
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(state.error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Pull down or tap to retry", style = MaterialTheme.typography.labelMedium, color = palette.primary)
                        }
                    }
                }
            } else if (hasVideos) {
                if (showSpotifyMix) {
                item(key = "spotify_mix_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Spotify Mix",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LiquidPillButton(
                            label = "Import",
                            active = false,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            onClick = onOpenSpotifyImport
                        )
                    }
                }
                item(key = "spotify_mix_rail") {
                    WindowedLazyRow(
                        items = spotifyMixVideos,
                        itemKey = { "sp_home_${it.videoId}" },
                        state = spotifyRowState,
                        estimatedItemWidthDp = 176,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalFadingEdge(startFade = 14.dp, endFade = 24.dp),
                        contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) { vid ->
                        LiquidListItemContainer(
                            cornerRadius = 18.dp,
                            onClick = { onVideoClick(vid) },
                            modifier = Modifier.width(176.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AsyncImage(
                                    model = vid.thumbnailUrl,
                                    contentDescription = vid.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                                )
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = vid.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = vid.channelName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (quickRail.isNotEmpty()) {
                    item(key = "rail_header") {
                        Text(
                            text = "Quick Picks",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = PlayTubeTokens.HorizontalPadding)
                        )
                    }
                    item(key = "quick_rail") {
                        WindowedLazyRow(
                            items = quickRail,
                            itemKey = { "rail_${it.videoId}" },
                            state = quickRowState,
                            estimatedItemWidthDp = 184,
                            contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) { video ->
                            CompactRailCard(video = video, onClick = { onVideoClick(video) })
                        }
                    }
                }

                if (showForYouSkeleton) {
                    item(key = "for_you_skeleton") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "For You",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = PlayTubeTokens.HorizontalPadding)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(110.dp), cornerRadius = 18.dp)
                                ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(110.dp), cornerRadius = 18.dp)
                            }
                        }
                    }
                } else if (showForYouContent) {
                    item(key = "for_you_header") {
                        Column(modifier = Modifier.padding(horizontal = PlayTubeTokens.HorizontalPadding)) {
                            Text(
                                text = "For You",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (state.recommendedTopic.isNotBlank()) {
                                Text(
                                    text = "AI Picked • ${state.recommendedTopic}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    item(key = "for_you_rail") {
                        WindowedLazyRow(
                            items = state.recommendedVideos,
                            itemKey = { "fy_${it.videoId}" },
                            state = forYouRowState,
                            estimatedItemWidthDp = 184,
                            onLoadMore = onLoadMoreForYou,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalFadingEdge(startFade = 14.dp, endFade = 24.dp),
                            contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            footerContent = {
                                if (state.isForYouPaginating) {
                                    item(key = "fy_loading_more") {
                                        ShimmerSkeletonBox(
                                            modifier = Modifier.width(172.dp).height(97.dp),
                                            cornerRadius = 18.dp
                                        )
                                    }
                                }
                            }
                        ) { video ->
                            CompactRailCard(video = video, onClick = { onVideoClick(video) })
                        }
                    }
                }

                item(key = "discover_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Discover",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LiquidPillButton(
                            label = if (layoutMode == FeedLayoutMode.GRID) "Grid" else "List",
                            icon = if (layoutMode == FeedLayoutMode.GRID) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                            active = true,
                            onClick = onToggleLayout,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        footerContent = {
            if (state.isPaginating) {
                item(key = "paginate_skeleton") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(140.dp))
                        ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(140.dp))
                    }
                }
            }
        },
        gridItemContent = { video, itemMod ->
            GridVideoCard(
                video = video,
                onClick = { onVideoClick(video) },
                onMoreClick = { anchor -> onMoreClick(video, anchor) },
                modifier = itemMod
            )
        },
        listItemContent = { video ->
            EditorialListRow(
                video = video,
                onClick = { onVideoClick(video) },
                onMoreClick = { anchor -> onMoreClick(video, anchor) }
            )
        }
    )
}
