package com.suvo.playtube.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.LocalPlaylist
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.ui.components.WindowedLazyList
import com.suvo.playtube.ui.components.rememberWindowedListState
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidListItemContainer
import com.suvo.playtube.ui.theme.LiquidPillButton
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.SuvoGlassSurface

/**
 * Dedicated Playlist Detail sub-screen opened from the Library Hub.
 */
@Composable
fun PlaylistDetailScreen(
    playlist: LocalPlaylist,
    onBack: () -> Unit,
    onPlayAll: (List<VideoItem>, Int) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onRemoveVideo: (String) -> Unit
) {
    val palette = LocalDynamicPalette.current
    val windowedState = rememberWindowedListState(key = "playlist_detail_${playlist.id}")
    val coverThumb = playlist.videos.firstOrNull()?.thumbnailUrl

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        WindowedLazyList(
            items = playlist.videos,
            itemKey = { "pld_${playlist.id}_${it.videoId}" },
            state = windowedState,
            layoutMode = FeedLayoutMode.LIST,
            estimatedListItemHeightDp = 74,
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = PlayTubeTokens.HorizontalPadding,
                end = PlayTubeTokens.HorizontalPadding,
                top = 8.dp,
                bottom = 148.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            headerContent = {
                item(key = "pld_top_bar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidIconButton(onClick = onBack, size = 40.dp) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        LiquidIconButton(onClick = onRename, size = 36.dp) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        LiquidIconButton(onClick = onDelete, size = 36.dp) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                item(key = "pld_hero") {
                    SuvoGlassSurface(
                        cornerRadius = 26.dp,
                        elevated = true,
                        useAmbientBackdrop = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(G2SquircleShape(18.dp))
                                        .background(palette.surfaceHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!coverThumb.isNullOrBlank()) {
                                        AsyncImage(
                                            model = coverThumb,
                                            contentDescription = playlist.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.PlaylistPlay,
                                            contentDescription = null,
                                            tint = palette.primary,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${playlist.videos.size} ${if (playlist.videos.size == 1) "track" else "tracks"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (playlist.videos.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LiquidPillButton(
                                        label = "Play All",
                                        icon = Icons.Rounded.PlayArrow,
                                        active = true,
                                        onClick = { onPlayAll(playlist.videos, 0) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiquidPillButton(
                                        label = "Shuffle",
                                        icon = Icons.Rounded.Shuffle,
                                        active = false,
                                        onClick = { onPlayAll(playlist.videos.shuffled(), 0) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (playlist.videos.isEmpty()) {
                    item(key = "pld_empty") {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No tracks in this playlist yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        ) { video ->
            val idx = playlist.videos.indexOfFirst { it.videoId == video.videoId }.coerceAtLeast(0)
            LiquidListItemContainer(
                cornerRadius = 16.dp,
                onClick = { onPlayAll(playlist.videos, idx) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 84.dp, height = 48.dp)
                            .clip(G2SquircleShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = video.channelName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LiquidIconButton(
                        onClick = { onRemoveVideo(video.videoId) },
                        size = 32.dp
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Remove",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
