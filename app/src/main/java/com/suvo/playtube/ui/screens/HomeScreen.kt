package com.suvo.playtube.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.items
import com.suvo.playtube.ui.components.VoiceSearchErrorBanner
import com.suvo.playtube.ui.components.VoiceSearchMicButton
import com.suvo.playtube.ui.components.WindowedLazyList
import com.suvo.playtube.ui.components.WindowedLazyRow
import com.suvo.playtube.ui.components.rememberWindowedListState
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.suvo.playtube.ui.theme.suvoBackdropSource
import com.suvo.playtube.ui.theme.rememberCombinedSuvoBackdrop
import com.suvo.playtube.ui.theme.rememberSuvoBackdrop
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
import com.suvo.playtube.ui.theme.LocalUiCustomization
import com.suvo.playtube.data.model.ListItemDensity
import com.suvo.playtube.ui.theme.LocalOverlayHost
import com.suvo.playtube.ui.theme.LocalScreenBackdrop
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.ShimmerSkeletonBox
import com.suvo.playtube.ui.theme.LiquidChip
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidListItemContainer
import com.suvo.playtube.ui.theme.LiquidPillButton
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.horizontalFadingEdge
import com.suvo.playtube.ui.theme.verticalFadingEdge
import com.suvo.playtube.viewmodel.HomeUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    layoutMode: FeedLayoutMode,
    searchLayoutMode: FeedLayoutMode = FeedLayoutMode.LIST,
    isSignedIn: Boolean,
    userAvatarUrl: String = "",
    favoriteIds: Set<String>,
    recentSearches: List<String> = emptyList(),
    spotifyMixVideos: List<VideoItem> = emptyList(),
    showHomeFollowing: Boolean = true,
    showHomeQuickPicks: Boolean = true,
    showHomeForYou: Boolean = true,
    showHomeSpotifyMix: Boolean = true,
    onImportSpotify: (String) -> Unit = {},
    onSelectChip: (FilterChipItem) -> Unit,
    onToggleLayout: () -> Unit,
    onToggleSearchLayout: () -> Unit = {},
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String?) -> Unit,
    onPullRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onLoadMoreForYou: () -> Unit = {},
    onLoadMoreSearch: () -> Unit = {},
    onChannelClick: (SubscribedChannel) -> Unit = {},
    onOpenSignIn: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onPlayAudioClick: (VideoItem) -> Unit,
    onShareClick: (VideoItem) -> Unit,
    onDownloadClick: (VideoItem) -> Unit,
    onOpenSearchTab: (() -> Unit)? = null,
    onPlayNext: (VideoItem) -> Unit = {},
    onAddToQueue: (VideoItem) -> Unit = {}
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
                    label = "Play Next",
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    tint = palette.primary,
                    onClick = { onPlayNext(video) }
                ),
                GlassPopupAction(
                    label = "Add to Queue",
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    onClick = { onAddToQueue(video) }
                ),
                GlassPopupAction(
                    label = if (isFav) "Remove Favorite" else "Add to Favorites",
                    icon = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    onClick = { onToggleFavorite(video) }
                ),
                GlassPopupAction(
                    label = "Background Audio",
                    icon = Icons.Rounded.Headphones,
                    onClick = { onPlayAudioClick(video) }
                ),
                GlassPopupAction(
                    label = "Share Video",
                    icon = Icons.Rounded.Share,
                    onClick = { onShareClick(video) }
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
        if (isSignedIn) {
            overlayHost.showSheet(title = "Following", scrollable = false) {
                var channelFilter by remember { mutableStateOf("") }
                val sheetWindowedState = rememberWindowedListState(key = "following_sheet")
                val filteredChannels = remember(state.subscribedChannels, channelFilter) {
                    val q = channelFilter.trim()
                    if (q.isEmpty()) state.subscribedChannels
                    else state.subscribedChannels.filter { ch ->
                        ch.name.contains(q, ignoreCase = true) ||
                            ch.subscriberCountText.contains(q, ignoreCase = true) ||
                            ch.channelId.contains(q, ignoreCase = true)
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidListItemContainer(
                        cornerRadius = PlayTubeTokens.PillRadius,
                        elevated = true,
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
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (channelFilter.isEmpty()) {
                                    Text(
                                        text = "Search channels by name or handle...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = channelFilter,
                                    onValueChange = { channelFilter = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                    cursorBrush = SolidColor(palette.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (channelFilter.isNotEmpty()) {
                                LiquidIconButton(
                                    onClick = { channelFilter = "" },
                                    size = 28.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear filter",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (filteredChannels.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No channels found",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        val uniqueChannels = remember(filteredChannels) {
                            filteredChannels.distinctBy { it.channelId.ifBlank { it.name.trim().lowercase() } }
                        }
                        WindowedLazyList(
                            items = uniqueChannels,
                            itemKey = { "sheet_ch_${it.channelId.ifBlank { it.name.trim().lowercase() }}" },
                            state = sheetWindowedState,
                            layoutMode = FeedLayoutMode.LIST,
                            estimatedListItemHeightDp = 66,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                                .verticalFadingEdge(topFade = 10.dp, bottomFade = 16.dp)
                        ) { ch ->
                            LiquidListItemContainer(
                                cornerRadius = 16.dp,
                                onClick = {
                                    overlayHost.dismiss()
                                    onChannelClick(ch)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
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
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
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

    val homeWindowedState = rememberWindowedListState(key = "home_feed_windowed")
    val searchWindowedState = rememberWindowedListState(key = "search_feed_windowed")

    val scrolled by remember(state.isSearchActive) {
        derivedStateOf {
            if (state.isSearchActive) searchWindowedState.isScrolled else homeWindowedState.isScrolled
        }
    }
    val topBarAlpha by animateFloatAsState(
        targetValue = if (scrolled || state.isSearchActive) 0.90f else 0f,
        animationSpec = tween(280),
        label = "topBarAlpha"
    )

    var voiceErrorMessage by remember { mutableStateOf<String?>(null) }
    var showFilterBar by remember { mutableStateOf(false) }
    val headerChipsRowState = rememberWindowedListState(key = "home_header_chips_row")
    LaunchedEffect(state.isSearchActive) {
        if (state.isSearchActive) showFilterBar = false
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val isRefreshingNow = state.isRefreshing || state.isSearching
    val ambientBackdrop = LocalAmbientBackdrop.current
    val homeFeedBackdrop = rememberSuvoBackdrop()
    val topBarBackdrop = if (ambientBackdrop != null) {
        rememberCombinedSuvoBackdrop(ambientBackdrop, homeFeedBackdrop)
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
            modifier = Modifier.fillMaxSize().suvoBackdropSource(homeFeedBackdrop)
        ) {
            if (state.isSearchActive) {
                SearchResultsWindowedFeed(
                    state = state,
                    searchLayoutMode = searchLayoutMode,
                    windowedState = searchWindowedState,
                    recentSearches = recentSearches,
                    statusTop = statusTop,
                    onToggleSearchLayout = onToggleSearchLayout,
                    onSearchQueryChange = onSearchQueryChange,
                    onRunSearch = runSearch,
                    onLoadMoreSearch = onLoadMoreSearch,
                    onVideoClick = { video ->
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onVideoClick(video)
                    },
                    onMoreClick = openVideoMenu
                )
            } else {
                HomeMainWindowedFeed(
                    state = state,
                    layoutMode = layoutMode,
                    isSignedIn = isSignedIn,
                    windowedState = homeWindowedState,
                    statusTop = statusTop,
                    onSelectChip = onSelectChip,
                    onToggleLayout = onToggleLayout,
                    onPullRefresh = onPullRefresh,
                    onLoadMore = onLoadMore,
                    onLoadMoreForYou = onLoadMoreForYou,
                    onChannelClick = onChannelClick,
                    spotifyMixVideos = spotifyMixVideos,
                    showHomeFollowing = showHomeFollowing,
                    showHomeQuickPicks = showHomeQuickPicks,
                    showHomeForYou = showHomeForYou,
                    showHomeSpotifyMix = showHomeSpotifyMix,
                    onOpenSpotifyImport = {
                        overlayHost.showInputDialog(
                            title = "Import from Spotify",
                            placeholder = "Paste Spotify playlist, album, or track link",
                            confirmLabel = "Import",
                            onConfirm = onImportSpotify
                        )
                    },
                    onOpenAllChannels = openAllChannelsSheet,
                    onVideoClick = onVideoClick,
                    onMoreClick = openVideoMenu
                )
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
                    val hasChips = state.chips.isNotEmpty()
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (showFilterBar) 180f else 0f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
                        label = "filterChevron"
                    )
                    val activeFilterLabel = state.selectedChipTitle
                        ?.takeIf { it.isNotBlank() && !it.equals("All", ignoreCase = true) }

                    Row(
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LiquidIconButton(onClick = onOpenSignIn, useLiveBackdrop = true) {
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

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(G2SquircleShape(18.dp))
                                .clickable(
                                    enabled = hasChips,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    showFilterBar = !showFilterBar
                                }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "PlayTube",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (hasChips) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Toggle filters",
                                        tint = if (showFilterBar || activeFilterLabel != null) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer { rotationZ = chevronRotation }
                                    )
                                }
                            }
                            if (activeFilterLabel != null) {
                                Text(
                                    text = activeFilterLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primary,
                                    maxLines = 1
                                )
                            }
                        }

                        LiquidIconButton(
                            onClick = {
                                showFilterBar = false
                                if (onOpenSearchTab != null) onOpenSearchTab() else onToggleSearch(true)
                            },
                            useLiveBackdrop = true
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showFilterBar && hasChips,
                        enter = expandVertically(
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                            expandFrom = Alignment.Top
                        ) + slideInVertically(
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
                        ) { -it / 2 } + fadeIn(tween(200)),
                        exit = shrinkVertically(
                            animationSpec = tween(220),
                            shrinkTowards = Alignment.Top
                        ) + slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(160))
                    ) {
                        WindowedLazyRow(
                            items = state.chips,
                            itemKey = { "header_chip_${it.title}" },
                            state = headerChipsRowState,
                            estimatedItemWidthDp = 96,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp)
                                .horizontalFadingEdge(startFade = 12.dp, endFade = 20.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) { chip ->
                            LiquidChip(
                                label = chip.title,
                                selected = chip.title == state.selectedChipTitle,
                                useLiveBackdrop = true,
                                onClick = {
                                    onSelectChip(chip)
                                    showFilterBar = false
                                }
                            )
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
                            VoiceSearchMicButton(
                                onSpeechResult = { spoken ->
                                    voiceErrorMessage = null
                                    onSearchQueryChange(spoken)
                                    runSearch(spoken)
                                },
                                onVoiceError = { err -> voiceErrorMessage = err }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            LiquidIconButton(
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
                                size = 34.dp,
                                useLiveBackdrop = true
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close Search", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    VoiceSearchErrorBanner(
                        message = voiceErrorMessage,
                        onClear = { voiceErrorMessage = null }
                    )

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
                                        LiquidIconButton(onClick = { onSearchQueryChange(keyword) }, size = 28.dp, useLiveBackdrop = true) {
                                            Icon(Icons.Rounded.NorthWest, contentDescription = "Fill", tint = palette.primary, modifier = Modifier.size(15.dp))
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
internal fun ChannelAvatarCircle(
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
internal fun SearchVideoCard(
    video: VideoItem,
    onClick: () -> Unit,
    onMoreClick: (Offset) -> Unit
) {
    val palette = LocalDynamicPalette.current
    val uiCustom = LocalUiCustomization.current
    val cardPad = when (uiCustom.listItemDensity) {
        ListItemDensity.COMPACT -> 8.dp
        ListItemDensity.COMFORTABLE -> 12.dp
        ListItemDensity.SPACIOUS -> 16.dp
    }
    var moreAnchor by remember { mutableStateOf(Offset.Zero) }

    LiquidListItemContainer(
        cornerRadius = uiCustom.cardCornerRadiusDp.dp,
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
                if (uiCustom.showDurationBadges && video.durationText.isNotBlank()) {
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
                    .padding(horizontal = cardPad, vertical = cardPad),
                verticalAlignment = Alignment.Top
            ) {
                if (uiCustom.showChannelAvatars) {
                    ChannelAvatarCircle(
                        avatarUrl = video.channelAvatarUrl,
                        name = video.channelName,
                        sizeDp = 36
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val meta = (if (uiCustom.showViewCounts) listOf(video.channelName, video.viewCountText, video.publishedText) else listOf(video.channelName))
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
                LiquidIconButton(
                    onClick = { onMoreClick(moreAnchor) },
                    size = 32.dp,
                    modifier = Modifier.onGloballyPositioned { moreAnchor = it.positionInWindow() }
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
internal fun SearchSkeletonFeed() {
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
internal fun CompactRailCard(video: VideoItem, onClick: () -> Unit) {
    val palette = LocalDynamicPalette.current
    val uiCustom = LocalUiCustomization.current

    Column(modifier = Modifier.width(172.dp).clickable(onClick = onClick)) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(G2SquircleShape(uiCustom.cardCornerRadiusDp.coerceAtMost(22).dp)).background(palette.surfaceLow)) {
            AsyncImage(model = video.thumbnailUrl, contentDescription = video.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (uiCustom.showDurationBadges && video.durationText.isNotBlank()) {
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
internal fun GridVideoCard(video: VideoItem, onClick: () -> Unit, onMoreClick: (Offset) -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalDynamicPalette.current
    val uiCustom = LocalUiCustomization.current
    val cardPad = when (uiCustom.listItemDensity) {
        ListItemDensity.COMPACT -> 7.dp
        ListItemDensity.COMFORTABLE -> 10.dp
        ListItemDensity.SPACIOUS -> 14.dp
    }

    LiquidListItemContainer(
        cornerRadius = uiCustom.cardCornerRadiusDp.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
                AsyncImage(model = video.thumbnailUrl, contentDescription = video.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                if (uiCustom.showDurationBadges && video.durationText.isNotBlank()) {
                    Box(modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(G2SquircleShape(8.dp)).background(Color(0xCC000000)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text(video.durationText, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
            Column(modifier = Modifier.padding(cardPad)) {
                Text(video.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(video.channelName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    var moreAnchor by remember { mutableStateOf(Offset.Zero) }
                    LiquidIconButton(
                        onClick = { onMoreClick(moreAnchor) },
                        size = 30.dp,
                        modifier = Modifier.onGloballyPositioned { moreAnchor = it.positionInWindow() }
                    ) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "More",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun EditorialListRow(video: VideoItem, onClick: () -> Unit, onMoreClick: (Offset) -> Unit) {
    val palette = LocalDynamicPalette.current
    val uiCustom = LocalUiCustomization.current
    val rowPad = when (uiCustom.listItemDensity) {
        ListItemDensity.COMPACT -> 6.dp
        ListItemDensity.COMFORTABLE -> 10.dp
        ListItemDensity.SPACIOUS -> 14.dp
    }
    val thumbW = when (uiCustom.listItemDensity) {
        ListItemDensity.COMPACT -> 118.dp
        ListItemDensity.COMFORTABLE -> 136.dp
        ListItemDensity.SPACIOUS -> 152.dp
    }

    LiquidListItemContainer(
        cornerRadius = uiCustom.cardCornerRadiusDp.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayTubeTokens.HorizontalPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(rowPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.width(thumbW).aspectRatio(16f / 9f).clip(G2SquircleShape((uiCustom.cardCornerRadiusDp - 6).coerceAtLeast(8).dp)).background(palette.surfaceHigh)) {
                AsyncImage(model = video.thumbnailUrl, contentDescription = video.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                if (uiCustom.showDurationBadges && video.durationText.isNotBlank()) {
                    Box(modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp).clip(G2SquircleShape(6.dp)).background(Color(0xCC000000)).padding(horizontal = 5.dp, vertical = 2.dp)) {
                        Text(video.durationText, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(video.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(4.dp))
                val metaParts = if (uiCustom.showViewCounts) listOf(video.channelName, video.viewCountText) else listOf(video.channelName)
                Text(metaParts.filter { it.isNotBlank() }.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            var moreAnchor by remember { mutableStateOf(Offset.Zero) }
            LiquidIconButton(
                onClick = { onMoreClick(moreAnchor) },
                size = 32.dp,
                modifier = Modifier.onGloballyPositioned { moreAnchor = it.positionInWindow() }
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun HomeSkeletonFeed() {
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
