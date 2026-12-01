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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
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
import com.suvo.playtube.ui.theme.LocalOverlayHost
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.horizontalFadingEdge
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
    onPlayYoutubePlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit = { _, _ -> },
    onRemoveFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onToggleFavorite: (VideoItem) -> Unit = {},
    onDeleteDownload: (String) -> Unit
) {
    val palette = LocalDynamicPalette.current
    val overlayHost = LocalOverlayHost.current
    var expandedFavorites by remember { mutableStateOf(false) }
    var expandedPlaylistId by remember { mutableStateOf<String?>(null) }

    val openCreateDialog: () -> Unit = {
        overlayHost.showDialog("New Playlist") {
            var name by remember { mutableStateOf("") }
            SuvoGlassSurface(
                cornerRadius = PlayTubeTokens.FieldRadius,
                elevated = true,
                useAmbientBackdrop = true,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                    if (name.isEmpty()) {
                        Text("Playlist name...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(palette.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SuvoGlassSurface(
                    cornerRadius = PlayTubeTokens.PillRadius,
                    elevated = true,
                    useAmbientBackdrop = true,
                    liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                    onClick = { overlayHost.dismiss() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall, modifier = Modifier.align(Alignment.Center).padding(vertical = 14.dp))
                }
                SuvoGlassSurface(
                    cornerRadius = PlayTubeTokens.PillRadius,
                    elevated = true,
                    useAmbientBackdrop = true,
                    liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreatePlaylist(name)
                            overlayHost.dismiss()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("OK", color = palette.primary, style = MaterialTheme.typography.titleSmall, modifier = Modifier.align(Alignment.Center).padding(vertical = 14.dp))
                }
            }
        }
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
                    SuvoGlassIconButton(onClick = { openCreateDialog() }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New Playlist", tint = palette.primary)
                    }
                }
            }

            // Favorites — expand to browse full list without playing
            item {
                SuvoGlassSurface(
                    cornerRadius = PlayTubeTokens.CardRadius,
                    elevated = true,
                    liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                    onClick = { if (favorites.isNotEmpty()) expandedFavorites = !expandedFavorites },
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
                                text = if (favorites.isEmpty()) "Tap the heart on any video to save it here"
                                else "${favorites.size} favorite videos • Tap to ${if (expandedFavorites) "collapse" else "browse"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (favorites.isNotEmpty()) {
                            IconButton(onClick = { onPlayPlaylist(favorites) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play all", tint = palette.primary)
                            }
                        }
                    }
                }
            }
            if (expandedFavorites) {
                items(favorites, key = { "fav_${it.videoId}" }) { video ->
                    LibraryVideoRow(
                        video = video,
                        onPlay = { onPlayVideo(video) },
                        onRemove = { onToggleFavorite(video) }
                    )
                }
            }

            // Offline Downloads Summary Card
            item {
                SuvoGlassSurface(cornerRadius = 22.dp, useAmbientBackdrop = true, modifier = Modifier.fillMaxWidth()) {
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

            // Custom Local Playlists
            if (localPlaylists.isNotEmpty()) {
                item { Text("Your Playlists", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground) }
                items(localPlaylists, key = { it.id }) { pl ->
                    val expanded = expandedPlaylistId == pl.id
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SuvoGlassSurface(
                            cornerRadius = PlayTubeTokens.RowRadius,
                            liquidStyle = LiquidStyle(pressScale = 3.dp, maxDragScale = 3.dp),
                            onClick = { expandedPlaylistId = if (expanded) null else pl.id },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(48.dp).clip(G2SquircleShape(14.dp)).background(palette.surfaceHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = palette.primary)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        "${pl.videos.size} videos • Tap to ${if (expanded) "collapse" else "browse"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (pl.videos.isNotEmpty()) {
                                    IconButton(onClick = { onPlayPlaylist(pl.videos) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play all", tint = palette.primary)
                                    }
                                }
                                IconButton(onClick = {
                                    overlayHost.showDialog("Rename Playlist") {
                                        var name by remember { mutableStateOf(pl.name) }
                                        SuvoGlassSurface(
                                            cornerRadius = PlayTubeTokens.FieldRadius,
                                            elevated = true,
                                            useAmbientBackdrop = true,
                                            modifier = Modifier.fillMaxWidth().height(52.dp)
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                                                BasicTextField(
                                                    value = name,
                                                    onValueChange = { name = it },
                                                    singleLine = true,
                                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                                    cursorBrush = SolidColor(palette.primary),
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            SuvoGlassSurface(
                                                cornerRadius = PlayTubeTokens.PillRadius,
                                                elevated = true,
                                                useAmbientBackdrop = true,
                                                liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                                                onClick = { overlayHost.dismiss() },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall, modifier = Modifier.align(Alignment.Center).padding(vertical = 14.dp))
                                            }
                                            SuvoGlassSurface(
                                                cornerRadius = PlayTubeTokens.PillRadius,
                                                elevated = true,
                                                useAmbientBackdrop = true,
                                                liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                                                onClick = {
                                                    if (name.isNotBlank()) {
                                                        onRenamePlaylist(pl.id, name)
                                                        overlayHost.dismiss()
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Save", color = palette.primary, style = MaterialTheme.typography.titleSmall, modifier = Modifier.align(Alignment.Center).padding(vertical = 14.dp))
                                            }
                                        }
                                    }
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (expanded) {
                            pl.videos.forEach { video ->
                                LibraryVideoRow(
                                    video = video,
                                    onPlay = { onPlayVideo(video) },
                                    onRemove = { onRemoveFromPlaylist(pl.id, video.videoId) }
                                )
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

    }
}


@Composable
private fun LibraryVideoRow(
    video: VideoItem,
    onPlay: () -> Unit,
    onRemove: () -> Unit
) {
    val palette = LocalDynamicPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
            .clip(G2SquircleShape(12.dp))
            .background(palette.surfaceLow.copy(alpha = 0.55f))
            .clickable(onClick = onPlay)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = video.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(width = 72.dp, height = 42.dp).clip(G2SquircleShape(8.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(video.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(video.channelName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

