package com.suvo.playtube.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.ui.components.VoiceSearchErrorBanner
import com.suvo.playtube.ui.components.VoiceSearchMicButton
import com.suvo.playtube.ui.components.WindowedLazyList
import com.suvo.playtube.ui.components.rememberWindowedListState
import com.suvo.playtube.ui.theme.GlassPopupAction
import com.suvo.playtube.ui.theme.LiquidChip
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidListItemContainer
import com.suvo.playtube.ui.theme.LiquidPillButton
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalAmbientBackdrop
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalOverlayHost
import com.suvo.playtube.ui.theme.LocalScreenBackdrop
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.ShimmerSkeletonBox
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.rememberCombinedSuvoBackdrop
import com.suvo.playtube.ui.theme.rememberSuvoBackdrop
import com.suvo.playtube.ui.theme.suvoBackdropSource
import com.suvo.playtube.viewmodel.HomeUiState

private val EXPLORE_CATEGORIES = listOf(
    "Trending" to "trending india today",
    "Music" to "latest music videos india",
    "Gaming" to "gaming highlights 2026",
    "Tech" to "tech reviews smartphones 2026",
    "Podcasts" to "popular hindi podcasts full",
    "Movies" to "official movie trailers 2026",
    "Cricket" to "cricket highlights match",
    "Comedy" to "stand up comedy india",
    "Lofi" to "lofi chill beats mix"
)

/**
 * Dedicated Explore & Search tab — independent from Home so searching never hijacks
 * or clears the user's Home feed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: HomeUiState,
    searchLayoutMode: FeedLayoutMode,
    favoriteIds: Set<String>,
    recentSearches: List<String>,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String?) -> Unit,
    onToggleSearchLayout: () -> Unit,
    onLoadMoreSearch: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onPlayAudioClick: (VideoItem) -> Unit,
    onShareClick: (VideoItem) -> Unit,
    onDownloadClick: (VideoItem) -> Unit
) {
    val palette = LocalDynamicPalette.current
    val overlayHost = LocalOverlayHost.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var voiceErrorMessage by remember { mutableStateOf<String?>(null) }
    val windowedState = rememberWindowedListState(key = "explore_search_windowed")
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val runSearch: (String?) -> Unit = { override ->
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onSubmitSearch(override)
    }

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

    val ambientBackdrop = LocalAmbientBackdrop.current
    val searchFeedBackdrop = rememberSuvoBackdrop()
    val headerBackdrop = if (ambientBackdrop != null) {
        rememberCombinedSuvoBackdrop(ambientBackdrop, searchFeedBackdrop)
    } else {
        searchFeedBackdrop
    }

    val hasResults = state.searchResults.isNotEmpty()
    val showExploreLanding = !hasResults && !state.isSearching

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().suvoBackdropSource(searchFeedBackdrop)) {
            WindowedLazyList(
                items = state.searchResults,
                itemKey = { "exp_${it.videoId}" },
                state = windowedState,
                layoutMode = searchLayoutMode,
                gridColumns = 2,
                gridHorizontalPadding = PlayTubeTokens.HorizontalPadding,
                gridHorizontalSpacing = 12.dp,
                estimatedListItemHeightDp = 248,
                estimatedGridRowHeightDp = 204,
                onLoadMore = if (hasResults) onLoadMoreSearch else null,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = statusTop + 82.dp, bottom = 168.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                headerContent = {
                    if (state.isSearching && !hasResults) {
                        item(key = "exp_search_skel") { SearchSkeletonFeed() }
                    } else if (hasResults) {
                        item(key = "exp_results_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Results",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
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
                    } else if (showExploreLanding) {
                        item(key = "exp_categories") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Explore, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Explore",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EXPLORE_CATEGORIES.forEach { (label, query) ->
                                        LiquidChip(
                                            label = label,
                                            selected = state.searchQuery.equals(query, ignoreCase = true),
                                            onClick = {
                                                onSearchQueryChange(query)
                                                runSearch(query)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        if (recentSearches.isNotEmpty()) {
                            item(key = "exp_recent_hdr") {
                                Text(
                                    text = "Recent Searches",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = PlayTubeTokens.HorizontalPadding, vertical = 4.dp)
                                )
                            }
                            recentSearches.take(10).forEach { recent ->
                                item(key = "exp_recent_$recent") {
                                    LiquidListItemContainer(
                                        cornerRadius = 16.dp,
                                        onClick = {
                                            onSearchQueryChange(recent)
                                            runSearch(recent)
                                        },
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
                        }
                    }
                },
                footerContent = {
                    if (state.isSearchPaginating) {
                        item(key = "exp_pag_skel") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(116.dp), cornerRadius = 22.dp)
                            }
                        }
                    }
                },
                gridItemContent = { video, itemMod ->
                    GridVideoCard(
                        video = video,
                        onClick = { onVideoClick(video) },
                        onMoreClick = { anchor -> openVideoMenu(video, anchor) },
                        modifier = itemMod
                    )
                },
                listItemContent = { video ->
                    SearchVideoCard(
                        video = video,
                        onClick = { onVideoClick(video) },
                        onMoreClick = { anchor -> openVideoMenu(video, anchor) }
                    )
                }
            )
        }

        // Floating glass search header
        CompositionLocalProvider(LocalScreenBackdrop provides headerBackdrop) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(3f)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                palette.surfaceHigh.copy(alpha = 0.88f),
                                palette.surfaceHigh.copy(alpha = 0.56f),
                                Color.Transparent
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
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
                            runCatching { focusRequester.requestFocus() }
                            keyboardController?.show()
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (state.searchQuery.isEmpty()) {
                                Text(
                                    "Search videos, music, channels...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(palette.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { runSearch(null) }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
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
                        if (state.searchQuery.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            LiquidIconButton(
                                onClick = { onSearchQueryChange("") },
                                size = 34.dp,
                                useLiveBackdrop = true
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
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
                                        .clickable {
                                            onSearchQueryChange(keyword)
                                            runSearch(keyword)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        keyword,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiquidIconButton(
                                        onClick = { onSearchQueryChange(keyword) },
                                        size = 28.dp,
                                        useLiveBackdrop = true
                                    ) {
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
