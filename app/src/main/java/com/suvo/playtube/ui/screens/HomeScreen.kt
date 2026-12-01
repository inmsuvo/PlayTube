package com.suvo.playtube.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.FilterChipItem
import com.suvo.playtube.data.model.SubscribedChannel
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.ui.theme.FasterPullToRefreshBox
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.GlassPopupAction
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalAmbientBackdrop
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalOverlayHost
import com.suvo.playtube.ui.theme.LocalScreenBackdrop
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.ShimmerSkeletonBox
import com.suvo.playtube.ui.theme.SuvoGlassIconButton
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.horizontalFadingEdge
import com.suvo.playtube.ui.theme.verticalFadingEdge
import com.suvo.playtube.viewmodel.HomeUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    layoutMode: FeedLayoutMode,
    isSignedIn: Boolean,
    userAvatarUrl: String = "",
    favoriteIds: Set<String>,
    recentSearches: List<String> = emptyList(),
    onSelectChip: (FilterChipItem) -> Unit,
    onToggleLayout: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String?) -> Unit,
    onPullRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onLoadMoreSearch: () -> Unit = {},
    onChannelClick: (SubscribedChannel) -> Unit = {},
    onOpenSignIn: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onPlayAudioClick: (VideoItem) -> Unit,
    onShareClick: (VideoItem) -> Unit,
    onDownloadClick: (VideoItem) -> Unit
) {
    val overlayHost = LocalOverlayHost.current
    val palette = LocalDynamicPalette.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val openVideoMenu: (VideoItem, Offset) -> Unit = { video, anchor ->
        val isFav = video.videoId in favoriteIds
        overlayHost.showPopup(
            anchorInWindow = anchor,
            actions = listOf(
                GlassPopupAction(
                    label = if (isFav) "Remove Favorite" else "Add to Favorites",
                    icon = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    onClick = { onToggleFavorite(video) }
                ),
                GlassPopupAction(
                    label = "Share Video",
                    icon = Icons.Rounded.Share,
                    onClick = { onShareClick(video) }
                ),
                GlassPopupAction(
                    label = "Background Audio",
                    icon = Icons.Rounded.Headphones,
                    onClick = { onPlayAudioClick(video) }
                ),
                GlassPopupAction(
                    label = "Download Offline",
                    icon = Icons.Rounded.Download,
                    onClick = { onDownloadClick(video) }
                )
            )
        )
    }

    val openAllChannelsSheet: () -> Unit = {
        overlayHost.showSheet("Subscribed Channels") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.subscribedChannels.forEach { ch ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(G2SquircleShape(16.dp))
                            .background(palette.surfaceLow.copy(alpha = 0.72f))
                            .clickable {
                                overlayHost.dismiss()
                                onChannelClick(ch)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelAvatarCircle(avatarUrl = ch.avatarUrl, name = ch.name, sizeDp = 42)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ch.subscriberCountText.isNotBlank()) {
                                Text(
                                    text = ch.subscriberCountText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val listState = rememberLazyListState()

    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24 }
    }
    val topBarAlpha by animateFloatAsState(
        targetValue = if (scrolled || state.isSearchActive) 0.90f else 0f,
        animationSpec = tween(280),
        label = "topBarAlpha"
    )

    val shouldPaginateHome by remember(state.isSearchActive, state.videos.size) {
        derivedStateOf {
            if (state.isSearchActive) return@derivedStateOf false
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 4 && lastVisible >= total - 4
        }
    }

    val shouldPaginateSearch by remember(state.isSearchActive, state.searchResults.size) {
        derivedStateOf {
            if (!state.isSearchActive || state.searchResults.isEmpty()) return@derivedStateOf false
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 2 && lastVisible >= total - 3
        }
    }

    LaunchedEffect(shouldPaginateHome, state.videos.size) {
        if (shouldPaginateHome) onLoadMore()
    }

    LaunchedEffect(shouldPaginateSearch, state.searchResults.size) {
        if (shouldPaginateSearch) onLoadMoreSearch()
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val isRefreshingNow = state.isRefreshing || state.isSearching
    val ambientBackdrop = LocalAmbientBackdrop.current
    val homeFeedBackdrop = rememberLayerBackdrop()
    val topBarBackdrop = if (ambientBackdrop != null) {
        rememberCombinedBackdrop(ambientBackdrop, homeFeedBackdrop)
    } else {
        homeFeedBackdrop
    }

    val runSearch: (String?) -> Unit = { override ->
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onSubmitSearch(override)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        FasterPullToRefreshBox(
            isRefreshing = isRefreshingNow,
            onRefresh = {
                if (state.isSearchActive && state.searchQuery.isNotBlank()) runSearch(null)
                else onPullRefresh()
            },
            indicatorTopOffset = statusTop + 72.dp,
            triggerDistance = 60.dp,
            contentDownMaxDistance = 100.dp,
            contentDownTightness = 0.7f,
            indicatorDownTightness = 0.2f,
            modifier = Modifier.fillMaxSize().layerBackdrop(homeFeedBackdrop)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().verticalFadingEdge(topFade = 24.dp, bottomFade = 36.dp),
                contentPadding = PaddingValues(top = statusTop + 76.dp, bottom = 168.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (state.isSearchActive) {
                    if (state.isSearching && state.searchResults.isEmpty()) {
                        item(key = "search_skeleton") { SearchSkeletonFeed() }
                    } else if (state.searchResults.isNotEmpty()) {
                        items(state.searchResults, key = { "sr_${it.videoId}" }) { video ->
                            SearchVideoCard(
                                video = video,
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    onVideoClick(video)
                                },
                                onMoreClick = { anchor -> openVideoMenu(video, anchor) }
                            )
                        }
                        if (state.isSearchPaginating) {
                            item(key = "search_paginate_skeleton") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(116.dp), cornerRadius = 22.dp)
                                    ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(116.dp), cornerRadius = 22.dp)
                                }
                            }
                        }
                    } else if (recentSearches.isNotEmpty() && state.searchQuery.isBlank()) {
                        item(key = "recent_searches_header") {
                            Text(
                                text = "Recent Searches",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = PlayTubeTokens.HorizontalPadding)
                            )
                        }
                        items(recentSearches.take(8), key = { "recent_$it" }) { recent ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayTubeTokens.HorizontalPadding)
                                    .clip(G2SquircleShape(16.dp))
                                    .background(palette.surfaceLow.copy(alpha = 0.72f))
                                    .clickable { runSearch(recent) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                Icon(
                                    imageVector = Icons.Rounded.NorthWest,
                                    contentDescription = "Fill query",
                                    tint = palette.primary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onSearchQueryChange(recent) }
                                )
                            }
                        }
                    }
                } else {
                    if (state.chips.isNotEmpty()) {
                        item(key = "chips_row") {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth().horizontalFadingEdge(startFade = 14.dp, endFade = 24.dp),
                                contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(state.chips, key = { it.title }) { chip ->
                                    val selected = chip.title == state.selectedChipTitle
                                    SuvoGlassSurface(
                                        cornerRadius = PlayTubeTokens.PillRadius,
                                        elevated = selected,
                                        useAmbientBackdrop = true,
                                        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                                        onClick = { onSelectChip(chip) }
                                    ) {
                                        Text(
                                            text = chip.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) palette.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Task 3c: Horizontal row of subscribed channels with "See more" (ONLY when signed in)
                    if (isSignedIn && state.subscribedChannels.isNotEmpty()) {
                        item(key = "subs_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Subscriptions",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                SuvoGlassSurface(
                                    cornerRadius = PlayTubeTokens.PillRadius,
                                    elevated = false,
                                    useAmbientBackdrop = true,
                                    liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                                    onClick = openAllChannelsSheet
                                ) {
                                    Text(
                                        text = "See more",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        item(key = "subs_row") {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth().horizontalFadingEdge(startFade = 14.dp, endFade = 24.dp),
                                contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(state.subscribedChannels.take(15), key = { "sub_${it.channelId}" }) { channel ->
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
                        }
                    }

                    if (state.isLoading && state.videos.isEmpty()) {
                        item(key = "skeleton_loader") { HomeSkeletonFeed() }
                    } else if (state.error != null && state.videos.isEmpty()) {
                        item(key = "error_box") {
                            SuvoGlassSurface(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                onClick = onPullRefresh
                            ) {
                                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(state.error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Pull down or tap to retry", style = MaterialTheme.typography.labelMedium, color = palette.primary)
                                }
                            }
                        }
                    } else if (state.videos.isNotEmpty()) {
                        val heroVideos = state.videos.take(6)
                        val quickRail = state.videos.drop(6).take(8)
                        val restVideos = state.videos.drop(14).ifEmpty { state.videos.drop(6) }

                        item(key = "m3_hero_carousel") {
                            val carouselState = rememberCarouselState { heroVideos.size }
                            HorizontalMultiBrowseCarousel(
                                state = carouselState,
                                preferredItemWidth = 286.dp,
                                itemSpacing = 10.dp,
                                contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding),
                                modifier = Modifier.fillMaxWidth().height(216.dp).horizontalFadingEdge(startFade = 10.dp, endFade = 18.dp)
                            ) { index ->
                                val video = heroVideos[index]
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
                                    if (video.durationText.isNotBlank()) {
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
                                            text = listOf(video.channelName, video.viewCountText).filter { it.isNotBlank() }.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.80f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(quickRail, key = { "rail_${it.videoId}" }) { video ->
                                        CompactRailCard(video = video, onClick = { onVideoClick(video) })
                                    }
                                }
                            }
                        }

                        // Task 3c: Advanced personalized "For You" rail shown ONLY when logged in
                        if (isSignedIn) {
                            if (state.isForYouLoading && state.recommendedVideos.isEmpty()) {
                                item(key = "for_you_skeleton") {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "For You",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.padding(horizontal = PlayTubeTokens.HorizontalPadding)
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(110.dp), cornerRadius = 18.dp)
                                            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(110.dp), cornerRadius = 18.dp)
                                        }
                                    }
                                }
                            } else if (state.recommendedVideos.isNotEmpty()) {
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
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth().horizontalFadingEdge(startFade = 14.dp, endFade = 24.dp),
                                        contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(state.recommendedVideos, key = { "fy_${it.videoId}" }) { video ->
                                            CompactRailCard(video = video, onClick = { onVideoClick(video) })
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "discover_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Discover", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                SuvoGlassSurface(
                                    cornerRadius = PlayTubeTokens.PillRadius,
                                    elevated = true,
                                    liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                                    onClick = onToggleLayout
                                ) {
                                    AnimatedContent(
                                        targetState = layoutMode,
                                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                                        label = "layoutIcon"
                                    ) { mode ->
                                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (mode == FeedLayoutMode.GRID) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                                                contentDescription = "Switch Layout",
                                                tint = palette.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (mode == FeedLayoutMode.GRID) "Grid" else "List", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                                        }
                                    }
                                }
                            }
                        }

                        if (layoutMode == FeedLayoutMode.GRID) {
                            val pairs = restVideos.chunked(2)
                            items(pairs, key = { row -> row.joinToString("_") { it.videoId } }) { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { video ->
                                        GridVideoCard(
                                            video = video,
                                            onClick = { onVideoClick(video) },
                                            onMoreClick = { anchor -> openVideoMenu(video, anchor) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        } else {
                            items(restVideos, key = { "list_${it.videoId}" }) { video ->
                                EditorialListRow(video = video, onClick = { onVideoClick(video) }, onMoreClick = { anchor -> openVideoMenu(video, anchor) })
                            }
                        }
                    }

                    if (state.isPaginating) {
                        item(key = "paginate_skeleton") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(140.dp))
                                ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(140.dp))
                            }
                        }
                    }
                }
            }
        }

        // Progressive Top Bar + Inline Compact Search + Autocomplete
        CompositionLocalProvider(LocalScreenBackdrop provides topBarBackdrop) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(3f)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                palette.surfaceHigh.copy(alpha = topBarAlpha),
                                palette.surfaceHigh.copy(alpha = topBarAlpha * 0.72f),
                                Color.Transparent
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (!state.isSearchActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SuvoGlassIconButton(onClick = onOpenSignIn, useLiveBackdrop = true) {
                            if (isSignedIn && userAvatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = userAvatarUrl,
                                    contentDescription = "Profile",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(30.dp).clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "Account",
                                    tint = if (isSignedIn) palette.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Text("PlayTube", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                        SuvoGlassIconButton(onClick = { onToggleSearch(true) }, useLiveBackdrop = true) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                } else {
                    val searchFocusRequester = remember { FocusRequester() }
                    LaunchedEffect(state.isSearchActive) {
                        if (state.isSearchActive && state.searchResults.isEmpty() && state.searchQuery.isEmpty()) {
                            runCatching { searchFocusRequester.requestFocus() }
                            keyboardController?.show()
                        }
                    }
                    SuvoGlassSurface(
                        cornerRadius = PlayTubeTokens.FieldRadius,
                        elevated = true,
                        useLiveBackdrop = true,
                        liquidStyle = LiquidStyle(pressScale = 3.dp, maxDragScale = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                runCatching { searchFocusRequester.requestFocus() }
                                keyboardController?.show()
                            }
                    ) {
                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (state.searchQuery.isEmpty()) {
                                    Text("Search videos, music, channels...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                BasicTextField(
                                    value = state.searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(palette.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = {
                                        runSearch(null)
                                    }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFocusRequester)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (state.searchQuery.isNotEmpty()) {
                                        onSearchQueryChange("")
                                        runCatching { searchFocusRequester.requestFocus() }
                                        keyboardController?.show()
                                    } else {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                        onToggleSearch(false)
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close Search", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = state.suggestions.isNotEmpty(),
                        enter = fadeIn(tween(160)) + expandVertically(),
                        exit = fadeOut(tween(140)) + shrinkVertically()
                    ) {
                        SuvoGlassSurface(
                            cornerRadius = 22.dp,
                            elevated = true,
                            useLiveBackdrop = true,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                state.suggestions.forEach { keyword ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { runSearch(keyword) }
                                            .padding(horizontal = 16.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(keyword, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Icon(Icons.Rounded.NorthWest, contentDescription = "Fill", tint = palette.primary, modifier = Modifier.size(16.dp).clickable { onSearchQueryChange(keyword) })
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
private fun ChannelAvatarCircle(
    avatarUrl: String?,
    name: String,
    sizeDp: Int
) {
    val palette = LocalDynamicPalette.current
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(palette.surfaceHigh)
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = name,
                tint = palette.primary,
                modifier = Modifier.size((sizeDp * 0.5f).dp)
            )
        }
    }
}

@Composable
private fun SearchVideoCard(
    video: VideoItem,
    onClick: () -> Unit,
    onMoreClick: (Offset) -> Unit
) {
    val palette = LocalDynamicPalette.current
    var moreAnchor by remember { mutableStateOf(Offset.Zero) }

    SuvoGlassSurface(
        cornerRadius = 22.dp,
        elevated = false,
        useAmbientBackdrop = true,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayTubeTokens.HorizontalPadding)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(palette.surfaceHigh)
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0x99000000))
                            )
                        )
                )
                if (video.durationText.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(G2SquircleShape(8.dp))
                            .background(if (video.isLive) palette.primary else Color(0xCC0A0A0D))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = video.durationText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (video.isLive) Color(0xFF17130B) else Color.White
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                ChannelAvatarCircle(
                    avatarUrl = video.channelAvatarUrl,
                    name = video.channelName,
                    sizeDp = 36
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val meta = listOf(video.channelName, video.viewCountText, video.publishedText)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onMoreClick(moreAnchor) },
                    modifier = Modifier
                        .size(32.dp)
                        .onGloballyPositioned { moreAnchor = it.positionInWindow() }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchSkeletonFeed() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = PlayTubeTokens.HorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        repeat(3) {
            ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(232.dp), cornerRadius = 22.dp)
        }
    }
}

@Composable
private fun CompactRailCard(video: VideoItem, onClick: () -> Unit) {
    val palette = LocalDynamicPalette.current

    Column(modifier = Modifier.width(172.dp).clickable(onClick = onClick)) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(G2SquircleShape(18.dp)).background(palette.surfaceLow)) {
            AsyncImage(model = video.thumbnailUrl, contentDescription = video.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (video.durationText.isNotBlank()) {
                Box(modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(G2SquircleShape(8.dp)).background(Color(0xB3000000)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text(video.durationText, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(video.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(video.channelName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun GridVideoCard(video: VideoItem, onClick: () -> Unit, onMoreClick: (Offset) -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalDynamicPalette.current

    Column(
        modifier = modifier
            .clip(G2SquircleShape(20.dp))
            .background(palette.surfaceLow.copy(alpha = 0.80f))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
            AsyncImage(model = video.thumbnailUrl, contentDescription = video.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (video.durationText.isNotBlank()) {
                Box(modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(G2SquircleShape(8.dp)).background(Color(0xCC000000)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text(video.durationText, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
        Column(modifier = Modifier.padding(10.dp)) {
            Text(video.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(video.channelName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                var moreAnchor by remember { mutableStateOf(Offset.Zero) }
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "More",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(30.dp)
                        .padding(5.dp)
                        .onGloballyPositioned { moreAnchor = it.positionInWindow() }
                        .clickable { onMoreClick(moreAnchor) }
                )
            }
        }
    }
}

@Composable
private fun EditorialListRow(video: VideoItem, onClick: () -> Unit, onMoreClick: (Offset) -> Unit) {
    val palette = LocalDynamicPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayTubeTokens.HorizontalPadding)
            .clip(G2SquircleShape(20.dp))
            .background(palette.surfaceLow.copy(alpha = 0.80f))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(136.dp).aspectRatio(16f / 9f).clip(G2SquircleShape(14.dp)).background(palette.surfaceHigh)) {
            AsyncImage(model = video.thumbnailUrl, contentDescription = video.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (video.durationText.isNotBlank()) {
                Box(modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp).clip(G2SquircleShape(6.dp)).background(Color(0xCC000000)).padding(horizontal = 5.dp, vertical = 2.dp)) {
                    Text(video.durationText, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(video.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(4.dp))
            Text(listOf(video.channelName, video.viewCountText).filter { it.isNotBlank() }.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        var moreAnchor by remember { mutableStateOf(Offset.Zero) }
        IconButton(
            onClick = { onMoreClick(moreAnchor) },
            modifier = Modifier
                .size(32.dp)
                .onGloballyPositioned { moreAnchor = it.positionInWindow() }
        ) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun HomeSkeletonFeed() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = PlayTubeTokens.HorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(210.dp), cornerRadius = 28.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(110.dp), cornerRadius = 18.dp)
            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(110.dp), cornerRadius = 18.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(150.dp), cornerRadius = 20.dp)
            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(150.dp), cornerRadius = 20.dp)
        }
    }
}
