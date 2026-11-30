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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.DownloadRecord
import com.suvo.playtube.data.model.LocalPlaylist
import com.suvo.playtube.data.model.PlaylistSummary
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.SuvoGlassIconButton
import com.suvo.playtube.ui.theme.SuvoGlassSheetOverlay
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.backdropBlurIf

@Composable
fun DownloadsScreen(
    favorites: List<VideoItem>,
    localPlaylists: List<LocalPlaylist>,
    youtubePlaylists: List<PlaylistSummary>,
    downloads: List<DownloadRecord>,
    history: List<VideoItem>,
    cacheSizeMb: Long,
    onPlayVideo: (VideoItem) -> Unit,
    onPlayPlaylist: (List<VideoItem>) -> Unit,
    onPlayYoutubePlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onDeleteDownload: (String) -> Unit
) {
    val palette = LocalDynamicPalette.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .backdropBlurIf(showCreateDialog, radiusPx = 28f)
                .statusBarsPadding(),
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
                    SuvoGlassIconButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New Playlist", tint = palette.primary)
                    }
                }
            }

            // Favorites Hero Card (like SimpMusic Library!)
            item {
                SuvoGlassSurface(
                    cornerRadius = PlayTubeTokens.CardRadius,
                    elevated = true,
                    liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                    onClick = { if (favorites.isNotEmpty()) onPlayPlaylist(favorites) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(52.dp).clip(G2SquircleShape(16.dp)).background(palette.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = palette.primary, modifier = Modifier.size(26.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Favorites", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = if (favorites.isEmpty()) "Tap the heart on any video to save it here" else "${favorites.size} favorite videos • Tap to play all",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (favorites.isNotEmpty()) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.primary)
                        }
                    }
                }
            }

            // Downloads + Progressive Cache 2-Col Bento Row
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SuvoGlassSurface(cornerRadius = 22.dp, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = palette.primary)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Downloaded", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("${downloads.size} videos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    SuvoGlassSurface(cornerRadius = 22.dp, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(Icons.Rounded.Cached, contentDescription = null, tint = palette.primary)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Stream Cache", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("$cacheSizeMb MB cached", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Custom Local Playlists
            if (localPlaylists.isNotEmpty()) {
                item { Text("Your Playlists", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground) }
                items(localPlaylists, key = { it.id }) { pl ->
                    SuvoGlassSurface(
                        cornerRadius = PlayTubeTokens.RowRadius,
                        liquidStyle = LiquidStyle(pressScale = 3.dp, maxDragScale = 3.dp),
                        onClick = { if (pl.videos.isNotEmpty()) onPlayPlaylist(pl.videos) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(48.dp).clip(G2SquircleShape(14.dp)).background(palette.surfaceHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = palette.primary)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("${pl.videos.size} videos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // YouTube Signed-in Playlists
            if (youtubePlaylists.isNotEmpty()) {
                item { Text("YouTube Playlists", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground) }
                items(youtubePlaylists, key = { it.playlistId }) { pl ->
                    SuvoGlassSurface(
                        cornerRadius = PlayTubeTokens.RowRadius,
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

            // Offline Downloads List
            if (downloads.isNotEmpty()) {
                item { Text("Offline Downloads", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground) }
                items(downloads, key = { it.videoId }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(G2SquircleShape(PlayTubeTokens.RowRadius))
                            .background(palette.surfaceLow.copy(alpha = 0.80f))
                            .clickable {
                                onPlayVideo(VideoItem(item.videoId, item.title, item.channelName, thumbnailUrl = item.thumbnailUrl))
                            }
                            .padding(12.dp),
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
                        IconButton(onClick = { onDeleteDownload(item.videoId) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Recently Played History
            if (history.isNotEmpty()) {
                item { Text("Recently Played", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground) }
                items(history.take(10), key = { "hist_${it.videoId}" }) { video ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(G2SquircleShape(PlayTubeTokens.RowRadius))
                            .background(palette.surfaceLow.copy(alpha = 0.78f))
                            .clickable { onPlayVideo(video) }
                            .padding(10.dp),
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

        if (showCreateDialog) {
            Box(modifier = Modifier.fillMaxSize().zIndex(4f)) {
                SuvoGlassSheetOverlay("Create Playlist", onDismiss = { showCreateDialog = false }) {
                    SuvoGlassSurface(cornerRadius = PlayTubeTokens.FieldRadius, elevated = true, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                            if (newPlaylistName.isEmpty()) {
                                Text("Playlist name...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BasicTextField(
                                value = newPlaylistName,
                                onValueChange = { newPlaylistName = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(palette.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SuvoGlassSurface(
                        cornerRadius = PlayTubeTokens.PillRadius,
                        elevated = true,
                        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                        onClick = {
                            if (newPlaylistName.isNotBlank()) {
                                onCreatePlaylist(newPlaylistName)
                                newPlaylistName = ""
                                showCreateDialog = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Create Playlist", color = palette.primary, style = MaterialTheme.typography.titleSmall, modifier = Modifier.align(Alignment.Center).padding(14.dp))
                    }
                }
            }
        }
    }
}
