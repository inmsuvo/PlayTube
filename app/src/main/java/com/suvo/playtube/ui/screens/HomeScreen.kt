package com.suvo.playtube.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.FilterChipItem
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeAdaptiveSurface
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.viewmodel.HomeUiState

@Composable
fun HomeScreen(
    state: HomeUiState,
    onSelectChip: (FilterChipItem) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onPlayAudioClick: (VideoItem) -> Unit,
    onDownloadClick: (VideoItem) -> Unit
) {
    val palette = LocalDynamicPalette.current
    val listState = rememberLazyListState()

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.ambientTop, palette.ambientMid, MaterialTheme.colorScheme.background)
                )
            )
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = 148.dp
            ),
            verticalArrangement = Arrangement.spacedBy(PlayTubeTokens.CardSpacing)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(PlayTubeTokens.TopBarHeight)
                        .padding(horizontal = PlayTubeTokens.ScreenHorizontalPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "PlayTube",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            if (state.chips.isNotEmpty()) {
                item(key = "chips") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = PlayTubeTokens.ScreenHorizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.chips, key = { it.title }) { chip ->
                            val selected = chip.title == state.selectedChipTitle
                            PlayTubeAdaptiveSurface(
                                cornerRadius = PlayTubeTokens.PillRadius,
                                elevated = selected,
                                modifier = Modifier.clickable { onSelectChip(chip) }
                            ) {
                                Text(
                                    text = chip.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.accent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (state.isLoading && state.videos.isEmpty()) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = palette.accent)
                    }
                }
            } else if (state.error != null && state.videos.isEmpty()) {
                item(key = "error") {
                    PlayTubeAdaptiveSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.ScreenHorizontalPadding)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = state.error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Tap Refresh to retry",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                                modifier = Modifier.clickable { onRefresh() }
                            )
                        }
                    }
                }
            }

            items(state.videos, key = { it.videoId }) { video ->
                VideoFeedCard(
                    video = video,
                    onClick = { onVideoClick(video) },
                    onPlayAudio = { onPlayAudioClick(video) },
                    onDownload = { onDownloadClick(video) },
                    modifier = Modifier.padding(horizontal = PlayTubeTokens.ScreenHorizontalPadding)
                )
            }

            if (state.isPaginating) {
                item(key = "paginating") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VideoFeedCard(
    video: VideoItem,
    onClick: () -> Unit,
    onPlayAudio: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current

    PlayTubeAdaptiveSurface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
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
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (video.isLive) palette.accent else Color(0xCC0A0B0F))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = video.durationText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = video.channelAvatarUrl ?: video.thumbnailUrl,
                    contentDescription = video.channelName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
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
                IconButton(onClick = onPlayAudio, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = "Audio Background",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onDownload, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
