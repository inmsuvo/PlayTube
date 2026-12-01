package com.suvo.playtube.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.DownloadRecord
import com.suvo.playtube.data.model.LocalPlaylist
import com.suvo.playtube.data.model.PlaylistSummary
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidListItemContainer
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalOverlayHost
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.verticalFadingEdge

@Composable
fun DownloadsScreen(
    favorites: List<VideoItem>,
    localPlaylists: List<LocalPlaylist>,
    youtubePlaylists: List<PlaylistSummary>,
    downloads: List<DownloadRecord>,
    history: List<VideoItem>,
    onPlayVideo: (VideoItem) -> Unit,
    onPlayPlaylist: (List<VideoItem>) -> Unit,
    onPlayPlaylistAt: (List<VideoItem>, Int) -> Unit,
    onPlayYoutubePlaylist: (String) -> Unit,
    onRemoveFavorite: (VideoItem) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onRemoveFromPlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onDeleteDownload: (String) -> Unit
) {
    val palette = LocalDynamicPalette.current
    val overlayHost = LocalOverlayHost.current
    var favoritesExpanded by remember { mutableStateOf(true) }
    var expandedPlaylistIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val openCreateDialog: () -> Unit = {
        overlayHost.showInputDialog(
            title = "New playlist",
            placeholder = "Playlist name",
            confirmLabel = "Create",
            dismissLabel = "Cancel",
            onConfirm = { name -> onCreatePlaylist(name) }
        )
    }

    val openRenameDialog: (LocalPlaylist) -> Unit = { pl ->
        overlayHost.showInputDialog(
            title = "Rename playlist",
            placeholder = "Playlist name",
            initialValue = pl.name,
            confirmLabel = "Save",
            dismissLabel = "Cancel",
            onConfirm = { newName -> onRenamePlaylist(pl.id, newName) }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalFadingEdge(topFade = 24.dp, bottomFade = 40.dp),
            contentPadding = PaddingValues(
                start = PlayTubeTokens.HorizontalPadding,
                end = PlayTubeTokens.HorizontalPadding,
                top = 14.dp,
                bottom = 164.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Library", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                    LiquidIconButton(onClick = { openCreateDialog() }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New Playlist", tint = palette.primary)
                    }
                }
            }

            item(key = "favorites_card") {
                LiquidListItemContainer(
                    cornerRadius = PlayTubeTokens.CardRadius,
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (favorites.isNotEmpty()) favoritesExpanded = !favoritesExpanded
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(G2SquircleShape(15.dp))
                                    .background(palette.primary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = palette.primary, modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Favorites", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = if (favorites.isEmpty()) "Tap the heart on any video to save it here"
                                    else "${favorites.size} ${if (favorites.size == 1) "video" else "videos"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (favorites.isNotEmpty()) {
                                LiquidIconButton(
                                    onClick = { onPlayPlaylist(favorites) },
                                    size = 36.dp,
                                    active = true
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play all favorites", tint = palette.primary, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (favoritesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (favoritesExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = favorites.isNotEmpty() && favoritesExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                                Spacer(modifier = Modifier.height(2.dp))
                                favorites.forEachIndexed { idx, video ->
                                    LibraryVideoItemRow(
                                        video = video,
                                        onPlay = { onPlayPlaylistAt(favorites, idx) },
                                        onRemove = { onRemoveFavorite(video) },
                                        removeContentDescription = "Remove from Favorites"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                LiquidListItemContainer(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = palette.primary)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("Offline Downloads", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("${downloads.size} videos saved", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (localPlaylists.isNotEmpty()) {
                item { Text("Your Playlists", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground) }
                items(localPlaylists, key = { it.id }) { pl ->
                    val isExpanded = pl.id in expandedPlaylistIds
                    LiquidListItemContainer(
                        cornerRadius = PlayTubeTokens.RowRadius,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedPlaylistIds = if (isExpanded) {
                                            expandedPlaylistIds - pl.id
                                        } else {
                                            expandedPlaylistIds + pl.id
                                        }
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(G2SquircleShape(14.dp))
                                        .background(palette.surfaceHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = palette.primary)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        pl.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${pl.videos.size} ${if (pl.videos.size == 1) "video" else "videos"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (pl.videos.isNotEmpty()) {
                                    LiquidIconButton(
                                        onClick = { onPlayPlaylist(pl.videos) },
                                        size = 34.dp,
                                        active = true
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play playlist", tint = palette.primary, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                LiquidIconButton(
                                    onClick = { openRenameDialog(pl) },
                                    size = 34.dp
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                LiquidIconButton(
                                    onClick = { onDeletePlaylist(pl.id) },
                                    size = 34.dp
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnimatedVisibility(
                                visible = isExpanded,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                                    Spacer(modifier = Modifier.height(2.dp))
                                    if (pl.videos.isEmpty()) {
                                        Text(
                                            text = "No videos in this playlist yet",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                        )
                                    } else {
                                        pl.videos.forEachIndexed { idx, video ->
                                            LibraryVideoItemRow(
                                                video = video,
                                                onPlay = { onPlayPlaylistAt(pl.videos, idx) },
                                                onRemove = { onRemoveFromPlaylist(pl.id, video.videoId) },
                                                removeContentDescription = "Remove from playlist"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (youtubePlaylists.isNotEmpty()) {
                item { Text("YouTube Playlists", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground) }
                items(youtubePlaylists, key = { it.playlistId }) { pl ->
                    LiquidListItemContainer(
                        cornerRadius = PlayTubeTokens.RowRadius,
                        liquidStyle = LiquidStyle(pressScale = 3.dp, maxDragScale = 3.dp),
                        onClick = { onPlayYoutubePlaylist(pl.playlistId) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = pl.thumbnailUrl,
                                contentDescription = pl.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(width = 76.dp, height = 48.dp).clip(G2SquircleShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(pl.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.primary)
                        }
                    }
                }
            }

            if (downloads.isNotEmpty()) {
                item { Text("Offline Downloads", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground) }
                items(downloads, key = { it.videoId }) { item ->
                    LiquidListItemContainer(
                        cornerRadius = PlayTubeTokens.RowRadius,
                        onClick = {
                            onPlayVideo(VideoItem(item.videoId, item.title, item.channelName, thumbnailUrl = item.thumbnailUrl))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = item.thumbnailUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(width = 92.dp, height = 54.dp).clip(G2SquircleShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${item.channelName} • ${item.percentDownloaded.toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(progress = { (item.percentDownloaded / 100f).coerceIn(0f, 1f) }, color = palette.primary, modifier = Modifier.fillMaxWidth())
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            LiquidIconButton(onClick = { onDeleteDownload(item.videoId) }, size = 34.dp) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item { Text("Recently Played", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground) }
                items(history.take(10), key = { "hist_${it.videoId}" }) { video ->
                    LiquidListItemContainer(
                        cornerRadius = PlayTubeTokens.RowRadius,
                        onClick = { onPlayVideo(video) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = video.thumbnailUrl,
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(width = 88.dp, height = 50.dp).clip(G2SquircleShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(video.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(video.channelName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryVideoItemRow(
    video: VideoItem,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    removeContentDescription: String
) {
    LiquidListItemContainer(
        cornerRadius = 14.dp,
        onClick = onPlay,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 76.dp, height = 44.dp)
                    .clip(G2SquircleShape(9.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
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
            Spacer(modifier = Modifier.width(6.dp))
            LiquidIconButton(
                onClick = onRemove,
                size = 32.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = removeContentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
