package com.suvo.playtube.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.FilterChipItem
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.ShimmerSkeletonBox
import com.suvo.playtube.ui.theme.SuvoGlassIconButton
import com.suvo.playtube.ui.theme.SuvoGlassSheetOverlay
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.backdropBlurIf
import com.suvo.playtube.viewmodel.HomeUiState

@Composable
fun HomeScreen(
    state: HomeUiState,
    layoutMode: FeedLayoutMode,
    isSignedIn: Boolean,
    onSelectChip: (FilterChipItem) -> Unit,
    onToggleLayout: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String?) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenSignIn: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onPlayAudioClick: (VideoItem) -> Unit,
    onDownloadClick: (VideoItem) -> Unit
) {
    val palette = LocalDynamicPalette.current
    val listState = rememberLazyListState()
    var menuVideo by remember { mutableStateOf<VideoItem?>(null) }

    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24 }
    }
    val topBarAlpha by animateFloatAsState(
        targetValue = if (scrolled || state.isSearchActive) 0.92f else 0f,
        animationSpec = tween(280),
        label = "topBarAlpha"
    )

    val shouldPaginate by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 4 && lastVisible >= total - 3
        }
    }

    LaunchedEffect(shouldPaginate) {
        if (shouldPaginate) onLoadMore()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // z0: Full-bleed edge-to-edge scrolling content (blurs when sheet is open)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .backdropBlurIf(menuVideo != null, radiusPx = 28f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.ambientTop, palette.background, palette.background)
                    )
                )
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 104.dp, bottom = 160.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (state.isSearchActive) {
                    if (state.isSearching) {
                        item(key = "search_skeleton") { HomeSkeletonFeed() }
                    } else if (state.searchResults.isNotEmpty()) {
                        item(key = "search_title") {
                            Text(
                                text = "Results for \"${state.searchQuery}\"",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = PlayTubeTokens.HorizontalPadding)
                            )
                        }
                        items(state.searchResults, key = { "sr_${it.videoId}" }) { video ->
                            EditorialListRow(
                                video = video,
                                onClick = { onVideoClick(video) },
                                onMoreClick = { menuVideo = video }
                            )
                        }
                    }
                } else {
                    if (state.chips.isNotEmpty()) {
                        item(key = "chips_row") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(state.chips, key = { it.title }) { chip ->
                                    val selected = chip.title == state.selectedChipTitle
                                    SuvoGlassSurface(
                                        cornerRadius = PlayTubeTokens.PillRadius,
                                        elevated = selected,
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

                    if (state.isLoading && state.videos.isEmpty()) {
                        item(key = "skeleton_loader") { HomeSkeletonFeed() }
                    } else if (state.error != null && state.videos.isEmpty()) {
                        item(key = "error_box") {
                            SuvoGlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                onClick = onRefresh
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(state.error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Tap to retry", style = MaterialTheme.typography.labelMedium, color = palette.primary)
                                }
                            }
                        }
                    } else if (state.videos.isNotEmpty()) {
                        val heroVideos = state.videos.take(4)
                        val quickRail = state.videos.drop(4).take(8)
                        val restVideos = state.videos.drop(12).ifEmpty { state.videos.drop(4) }

                        // 1. Featured Spotlight Horizontal Carousel
                        item(key = "hero_carousel") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = PlayTubeTokens.HorizontalPadding),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(heroVideos, key = { "hero_${it.videoId}" }) { video ->
                                    FeaturedHeroCard(
                                        video = video,
                                        onClick = { onVideoClick(video) },
                                        onMoreClick = { menuVideo = video }
                                    )
                                }
                            }
                        }

                        // 2. Quick Picks Horizontal Rail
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
                                        CompactRailCard(
                                            video = video,
                                            onClick = { onVideoClick(video) }
                                        )
                                    }
                                }
                            }
                        }

                        // 3. Discover Section with Grid / List Switcher
                        item(key = "discover_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Discover",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                SuvoGlassSurface(
                                    cornerRadius = PlayTubeTokens.PillRadius,
                                    elevated = true,
                                    liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                                    onClick = onToggleLayout
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (layoutMode == FeedLayoutMode.GRID) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                                            contentDescription = "Switch Layout",
                                            tint = palette.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (layoutMode == FeedLayoutMode.GRID) "Grid" else "List",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.primary
                                        )
                                    }
                                }
                            }
                        }

                        if (layoutMode == FeedLayoutMode.GRID) {
                            val pairs = restVideos.chunked(2)
                            items(pairs, key = { row -> row.joinToString("_") { it.videoId } }) { pair ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { video ->
                                        GridVideoCard(
                                            video = video,
                                            onClick = { onVideoClick(video) },
                                            onMoreClick = { menuVideo = video },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        } else {
                            items(restVideos, key = { "list_${it.videoId}" }) { video ->
                                EditorialListRow(
                                    video = video,
                                    onClick = { onVideoClick(video) },
                                    onMoreClick = { menuVideo = video }
                                )
                            }
                        }
                    }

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
                }
            }
        }

        // z2 + z3: Progressive Top Bar + Inline Compact Search + Autocomplete Dropdown
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(3f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SuvoGlassIconButton(onClick = onOpenSignIn) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = "Account",
                            tint = if (isSignedIn) palette.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "PlayTube",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    SuvoGlassIconButton(onClick = { onToggleSearch(true) }) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                SuvoGlassSurface(
                    cornerRadius = PlayTubeTokens.FieldRadius,
                    elevated = true,
                    liquidStyle = LiquidStyle(pressScale = 3.dp, maxDragScale = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (state.searchQuery.isEmpty()) {
                                Text(
                                    text = "Search videos, music, channels...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(palette.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(null) }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        IconButton(onClick = { onToggleSearch(false) }, modifier = Modifier.size(34.dp)) {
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            state.suggestions.forEach { keyword ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSubmitSearch(keyword) }
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = keyword,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.NorthWest,
                                        contentDescription = "Fill",
                                        tint = palette.primary,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onSearchQueryChange(keyword) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // z4: In-screen Glass Sheet Overlay (blurs real Home content behind it!)
        menuVideo?.let { video ->
            Box(modifier = Modifier.fillMaxSize().zIndex(4f)) {
                SuvoGlassSheetOverlay(
                    title = video.title,
                    onDismiss = { menuVideo = null }
                ) {
                    SuvoGlassSurface(
                        cornerRadius = PlayTubeTokens.RowRadius,
                        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                        onClick = {
                            onPlayAudioClick(video)
                            menuVideo = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Headphones, contentDescription = null, tint = palette.primary)
                            Spacer(modifier = Modifier.width(14.dp))
                            Text("Play in Background Audio", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SuvoGlassSurface(
                        cornerRadius = PlayTubeTokens.RowRadius,
                        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                        onClick = {
                            onDownloadClick(video)
                            menuVideo = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = palette.primary)
                            Spacer(modifier = Modifier.width(14.dp))
                            Text("Download for Offline", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedHeroCard(
    video: VideoItem,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val palette = LocalDynamicPalette.current
    val shape = remember { G2SquircleShape(26.dp) }

    Box(
        modifier = Modifier
            .width(308.dp)
            .aspectRatio(16f / 10f)
            .clip(shape)
            .background(palette.surfaceLow)
            .clickable(onClick = onClick)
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
                        colors = listOf(Color.Transparent, Color(0x44000000), Color(0xE614110B))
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
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = listOf(video.channelName, video.viewCountText).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = Color.White)
            }
        }
    }
}

@Composable
private fun CompactRailCard(
    video: VideoItem,
    onClick: () -> Unit
) {
    val palette = LocalDynamicPalette.current
    Column(
        modifier = Modifier
            .width(172.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(G2SquircleShape(18.dp))
                .background(palette.surfaceLow)
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (video.durationText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(G2SquircleShape(8.dp))
                        .background(Color(0xB3000000))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(video.durationText, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = video.title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = video.channelName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GridVideoCard(
    video: VideoItem,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current
    Column(
        modifier = modifier
            .clip(G2SquircleShape(20.dp))
            .background(palette.surfaceLow)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (video.durationText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(G2SquircleShape(8.dp))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(video.durationText, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = video.channelName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(onClick = onMoreClick)
                )
            }
        }
    }
}

@Composable
private fun EditorialListRow(
    video: VideoItem,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val palette = LocalDynamicPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayTubeTokens.HorizontalPadding)
            .clip(G2SquircleShape(20.dp))
            .background(palette.surfaceLow)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(136.dp)
                .aspectRatio(16f / 9f)
                .clip(G2SquircleShape(14.dp))
                .background(palette.surfaceHigh)
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (video.durationText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(G2SquircleShape(6.dp))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(video.durationText, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = listOf(video.channelName, video.viewCountText).filter { it.isNotBlank() }.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onMoreClick, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun HomeSkeletonFeed() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayTubeTokens.HorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(190.dp), cornerRadius = 26.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(110.dp), cornerRadius = 18.dp)
            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(110.dp), cornerRadius = 18.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(150.dp), cornerRadius = 20.dp)
            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(150.dp), cornerRadius = 20.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(150.dp), cornerRadius = 20.dp)
            ShimmerSkeletonBox(modifier = Modifier.weight(1f).height(150.dp), cornerRadius = 20.dp)
        }
    }
}
