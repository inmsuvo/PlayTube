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
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.DownloadRecord
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.LocalPlaylist
import com.suvo.playtube.data.model.PlaylistSummary
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.ui.components.WindowedLazyList
import com.suvo.playtube.ui.components.rememberWindowedListState
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidPillButton
import com.suvo.playtube.ui.theme.LiquidListItemContainer
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalOverlayHost
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.verticalFadingEdge

private sealed interface LibraryRowItem {
    val stableKey: String

    data class SectionTitle(override val stableKey: String, val title: String) : LibraryRowItem
    data object FavoritesHeader : LibraryRowItem {
        override val stableKey: String = "favorites_header"
    }
    data class FavoriteVideoRow(val video: VideoItem, val index: Int) : LibraryRowItem {
        override val stableKey: String = "fav_vid_${video.videoId}_$index"
    }
    data object DownloadsSummary : LibraryRowItem {
        override val stableKey: String = "downloads_summary"
    }
    data class LocalPlaylistHeader(val playlist: LocalPlaylist, val expanded: Boolean) : LibraryRowItem {
        override val stableKey: String = "local_pl_${playlist.id}"
    }
    data class LocalPlaylistEmpty(val playlistId: String) : LibraryRowItem {
        override val stableKey: String = "local_pl_empty_$playlistId"
    }
    data class LocalPlaylistVideoRow(
        val playlist: LocalPlaylist,
        val video: VideoItem,
        val index: Int
    ) : LibraryRowItem {
        override val stableKey: String = "local_pl_${playlist.id}_vid_${video.videoId}_$index"
    }
    data class YoutubePlaylistRow(val playlist: PlaylistSummary) : LibraryRowItem {
        override val stableKey: String = "yt_pl_${playlist.playlistId}"
    }
    data class DownloadItemRow(val record: DownloadRecord) : LibraryRowItem {
        override val stableKey: String = "dl_${record.videoId}"
    }
    data class HistoryVideoRow(val video: VideoItem) : LibraryRowItem {
        override val stableKey: String = "hist_${video.videoId}"
    }
}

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
    onDeleteDownload: (String) -> Unit,
    spotifyImportStatus: String? = null,
    onImportSpotify: (String) -> Unit = {}
) {
    val palette = LocalDynamicPalette.current
    val overlayHost = LocalOverlayHost.current
    var favoritesExpanded by remember { mutableStateOf(true) }
    var expandedPlaylistIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val windowedState = rememberWindowedListState(key = "library_windowed")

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

    // Flatten all Library sections (Favorites, playlists, downloads, recently played)
    // into one unified dataset driven by the shared WindowedLazyList.
    val libraryRows = remember(
        favorites,
        favoritesExpanded,
        localPlaylists,
        expandedPlaylistIds,
        youtubePlaylists,
        downloads,
        history
    ) {
        buildList<LibraryRowItem> {
            add(LibraryRowItem.FavoritesHeader)
            if (favoritesExpanded && favorites.isNotEmpty()) {
                favorites.forEachIndexed { idx, video ->
                    add(LibraryRowItem.FavoriteVideoRow(video = video, index = idx))
                }
            }

            add(LibraryRowItem.DownloadsSummary)

            if (localPlaylists.isNotEmpty()) {
                add(LibraryRowItem.SectionTitle("sec_local_playlists", "Your Playlists"))
                localPlaylists.forEach { pl ->
                    val expanded = pl.id in expandedPlaylistIds
                    add(LibraryRowItem.LocalPlaylistHeader(playlist = pl, expanded = expanded))
                    if (expanded) {
                        if (pl.videos.isEmpty()) {
                            add(LibraryRowItem.LocalPlaylistEmpty(pl.id))
                        } else {
                            pl.videos.forEachIndexed { idx, video ->
                                add(LibraryRowItem.LocalPlaylistVideoRow(playlist = pl, video = video, index = idx))
                            }
                        }
                    }
                }
            }

            if (youtubePlaylists.isNotEmpty()) {
                add(LibraryRowItem.SectionTitle("sec_yt_playlists", "YouTube Playlists"))
                youtubePlaylists.forEach { pl ->
                    add(LibraryRowItem.YoutubePlaylistRow(pl))
                }
            }

            if (downloads.isNotEmpty()) {
                add(LibraryRowItem.SectionTitle("sec_downloads", "Offline Downloads"))
                downloads.forEach { record ->
                    add(LibraryRowItem.DownloadItemRow(record))
                }
            }

            if (history.isNotEmpty()) {
                add(LibraryRowItem.SectionTitle("sec_history", "Recently Played"))
                history.forEach { video ->
                    add(LibraryRowItem.HistoryVideoRow(video))
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WindowedLazyList(
            items = libraryRows,
            itemKey = { it.stableKey },
            state = windowedState,
            layoutMode = FeedLayoutMode.LIST,
            estimatedListItemHeightDp = 76,
            headerCount = 1,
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
            headerContent = {
                item(key = "library_top_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Library",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidPillButton(
                                label = "Spotify",
                                icon = Icons.Rounded.LibraryMusic,
                                active = spotifyImportStatus != null,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                onClick = {
                                    overlayHost.showInputDialog(
                                        title = "Import from Spotify",
                                        placeholder = "Paste Spotify playlist, album, or track link",
                                        confirmLabel = "Import",
                                        onConfirm = { link -> onImportSpotify(link) }
                                    )
                                }
                            )
                            LiquidIconButton(onClick = { openCreateDialog() }) {
                                Icon(Icons.Rounded.Add, contentDescription = "New Playlist", tint = palette.primary)
                            }
                        }
                    }
                }
                if (!spotifyImportStatus.isNullOrBlank()) {
                    item(key = "spotify_import_banner") {
                        LiquidListItemContainer(
                            cornerRadius = 18.dp,
                            elevated = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = spotifyImportStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.primary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (spotifyImportStatus.startsWith("Reading") || spotifyImportStatus.startsWith("Importing")) {
                                    LinearProgressIndicator(
                                        color = palette.primary,
                                        modifier = Modifier.fillMaxWidth().height(3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { rowItem ->
            when (rowItem) {
                is LibraryRowItem.SectionTitle -> {
                    Text(
                        text = rowItem.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                LibraryRowItem.FavoritesHeader -> {
                    LiquidListItemContainer(
                        cornerRadius = PlayTubeTokens.CardRadius,
                        elevated = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
                                Icon(
                                    Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Favorites",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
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
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "Play all favorites",
                                        tint = palette.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (favoritesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (favoritesExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is LibraryRowItem.FavoriteVideoRow -> {
                    LibraryVideoItemRow(
                        video = rowItem.video,
                        onPlay = { onPlayPlaylistAt(favorites, rowItem.index) },
                        onRemove = { onRemoveFavorite(rowItem.video) },
                        removeContentDescription = "Remove from Favorites",
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                LibraryRowItem.DownloadsSummary -> {
                    LiquidListItemContainer(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = palette.primary)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    "Offline Downloads",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "${downloads.size} videos saved",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is LibraryRowItem.LocalPlaylistHeader -> {
                    val pl = rowItem.playlist
                    val isExpanded = rowItem.expanded
                    LiquidListItemContainer(
                        cornerRadius = PlayTubeTokens.RowRadius,
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
                                Icon(
                                    Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    contentDescription = null,
                                    tint = palette.primary
                                )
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
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "Play playlist",
                                        tint = palette.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            LiquidIconButton(
                                onClick = { openRenameDialog(pl) },
                                size = 34.dp
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Rename playlist",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            LiquidIconButton(
                                onClick = { onDeletePlaylist(pl.id) },
                                size = 34.dp
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete playlist",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                is LibraryRowItem.LocalPlaylistEmpty -> {
                    LiquidListItemContainer(
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp)
                    ) {
                        Text(
                            text = "No videos in this playlist yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                is LibraryRowItem.LocalPlaylistVideoRow -> {
                    LibraryVideoItemRow(
                        video = rowItem.video,
                        onPlay = { onPlayPlaylistAt(rowItem.playlist.videos, rowItem.index) },
                        onRemove = { onRemoveFromPlaylist(rowItem.playlist.id, rowItem.video.videoId) },
                        removeContentDescription = "Remove from playlist",
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                is LibraryRowItem.YoutubePlaylistRow -> {
                    val pl = rowItem.playlist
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
                                Text(
                                    pl.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    pl.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.primary)
                        }
                    }
                }

                is LibraryRowItem.DownloadItemRow -> {
                    val item = rowItem.record
                    LiquidListItemContainer(
                        cornerRadius = PlayTubeTokens.RowRadius,
                        onClick = {
                            onPlayVideo(
                                VideoItem(
                                    item.videoId,
                                    item.title,
                                    item.channelName,
                                    thumbnailUrl = item.thumbnailUrl
                                )
                            )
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
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${item.channelName} • ${item.percentDownloaded.toInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { (item.percentDownloaded / 100f).coerceIn(0f, 1f) },
                                    color = palette.primary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            LiquidIconButton(onClick = { onDeleteDownload(item.videoId) }, size = 34.dp) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                is LibraryRowItem.HistoryVideoRow -> {
                    val video = rowItem.video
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
                                Text(
                                    video.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    video.channelName,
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
}

@Composable
private fun LibraryVideoItemRow(
    video: VideoItem,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    removeContentDescription: String,
    modifier: Modifier = Modifier
) {
    LiquidListItemContainer(
        cornerRadius = 14.dp,
        onClick = onPlay,
        modifier = modifier.fillMaxWidth()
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
