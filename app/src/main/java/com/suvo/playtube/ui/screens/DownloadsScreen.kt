package com.suvo.playtube.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.DownloadRecord
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.LocalPlaylist
import com.suvo.playtube.data.model.PlayedVideoTelemetry
import com.suvo.playtube.data.model.PlaylistSummary
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.ui.components.WindowedLazyList
import com.suvo.playtube.ui.components.rememberWindowedListState
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidChip
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidListItemContainer
import com.suvo.playtube.ui.theme.LiquidPillButton
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.LocalOverlayHost
import com.suvo.playtube.ui.theme.PlayTubeTokens

private enum class LibraryTab(val label: String) {
    PLAYLISTS("Playlists"),
    FAVORITES("Favorites"),
    DOWNLOADS("Downloads"),
    HISTORY("History")
}

private sealed interface LibraryHubItem {
    val key: String
    data class Section(override val key: String, val title: String) : LibraryHubItem
    data class LocalPl(val playlist: LocalPlaylist) : LibraryHubItem {
        override val key: String = "lpl_${playlist.id}"
    }
    data class YtPl(val playlist: PlaylistSummary) : LibraryHubItem {
        override val key: String = "ypl_${playlist.playlistId}"
    }
    data class FavVideo(val video: VideoItem, val index: Int) : LibraryHubItem {
        override val key: String = "fav_${video.videoId}_$index"
    }
    data class DlRecord(val record: DownloadRecord) : LibraryHubItem {
        override val key: String = "dl_${record.videoId}"
    }
    data class HistVideo(val video: VideoItem) : LibraryHubItem {
        override val key: String = "hist_${video.videoId}"
    }
}

/**
 * Redesigned Library Hub skeleton:
 * - Clean 2x2 Quick Hub Grid (Favorites, Downloads, History, Playlists)
 * - Segmented tab pills so users jump straight to any collection (zero endless flat dump)
 * - Tapping a local playlist opens the dedicated PlaylistDetailScreen
 */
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
    onImportSpotify: (String) -> Unit = {},
    onOpenPlaylist: (LocalPlaylist) -> Unit = {},
    playedTelemetry: List<PlayedVideoTelemetry> = emptyList()
) {
    val palette = LocalDynamicPalette.current
    val overlayHost = LocalOverlayHost.current
    var activeTab by remember { mutableStateOf(LibraryTab.PLAYLISTS) }
    val windowedState = rememberWindowedListState(key = "library_hub_${activeTab.name}")

    val openCreateDialog: () -> Unit = {
        overlayHost.showInputDialog(
            title = "New playlist",
            placeholder = "Playlist name",
            confirmLabel = "Create",
            dismissLabel = "Cancel",
            onConfirm = { name -> onCreatePlaylist(name) }
        )
    }

    val rows = remember(activeTab, favorites, localPlaylists, youtubePlaylists, downloads, history) {
        buildList<LibraryHubItem> {
            when (activeTab) {
                LibraryTab.PLAYLISTS -> {
                    if (localPlaylists.isNotEmpty()) {
                        add(LibraryHubItem.Section("sec_local", "Your Playlists"))
                        localPlaylists.forEach { add(LibraryHubItem.LocalPl(it)) }
                    }
                    if (youtubePlaylists.isNotEmpty()) {
                        add(LibraryHubItem.Section("sec_yt", "YouTube Playlists"))
                        youtubePlaylists.forEach { add(LibraryHubItem.YtPl(it)) }
                    }
                }
                LibraryTab.FAVORITES -> {
                    favorites.forEachIndexed { idx, vid ->
                        add(LibraryHubItem.FavVideo(vid, idx))
                    }
                }
                LibraryTab.DOWNLOADS -> {
                    downloads.forEach { add(LibraryHubItem.DlRecord(it)) }
                }
                LibraryTab.HISTORY -> {
                    history.forEach { add(LibraryHubItem.HistVideo(it)) }
                }
            }
        }
    }

    val totalPlaylists = localPlaylists.size + youtubePlaylists.size

    Box(modifier = Modifier.fillMaxSize()) {
        WindowedLazyList(
            items = rows,
            itemKey = { it.key },
            state = windowedState,
            layoutMode = FeedLayoutMode.LIST,
            estimatedListItemHeightDp = 76,
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(
                start = PlayTubeTokens.HorizontalPadding,
                end = PlayTubeTokens.HorizontalPadding,
                top = 14.dp,
                bottom = 164.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            headerContent = {
                item(key = "lib_hdr") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Library",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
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
                            LiquidIconButton(onClick = openCreateDialog) {
                                Icon(Icons.Rounded.Add, contentDescription = "New Playlist", tint = palette.primary)
                            }
                        }
                    }
                }

                if (!spotifyImportStatus.isNullOrBlank()) {
                    item(key = "lib_spotify_banner") {
                        LiquidListItemContainer(cornerRadius = 18.dp, elevated = true, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(spotifyImportStatus, style = MaterialTheme.typography.bodySmall, color = palette.primary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (spotifyImportStatus.startsWith("Reading") || spotifyImportStatus.startsWith("Importing")) {
                                    LinearProgressIndicator(color = palette.primary, modifier = Modifier.fillMaxWidth().height(3.dp))
                                }
                            }
                        }
                    }
                }

                if (playedTelemetry.isNotEmpty()) {
                    item(key = "lib_stats_card") {
                        val totalTracks = playedTelemetry.size
                        val totalSec = playedTelemetry.sumOf { it.watchedSec.coerceAtLeast(0L) }
                        val watchLabel = when {
                            totalSec >= 3600L -> "${totalSec / 3600L}h ${(totalSec % 3600L) / 60L}m"
                            totalSec >= 60L -> "${totalSec / 60L}m"
                            else -> "${totalSec}s"
                        }
                        val topChannel = playedTelemetry
                            .map { it.channel.trim() }
                            .filter { it.isNotBlank() }
                            .groupingBy { it }
                            .eachCount()
                            .maxByOrNull { it.value }
                            ?.key ?: "—"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(G2SquircleShape(18.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Played", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$totalTracks", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Watch time", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(watchLabel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                            }
                            Column(modifier = Modifier.weight(1.4f)) {
                                Text("Top creator", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = topChannel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 2x2 Quick Hub Grid
                item(key = "lib_hub_grid") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LibraryHubCard(
                                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                iconTint = palette.primary,
                                title = "Playlists",
                                countText = "$totalPlaylists collections",
                                selected = activeTab == LibraryTab.PLAYLISTS,
                                onClick = { activeTab = LibraryTab.PLAYLISTS },
                                modifier = Modifier.weight(1f)
                            )
                            LibraryHubCard(
                                icon = Icons.Rounded.Favorite,
                                iconTint = Color(0xFFF43F5E),
                                title = "Favorites",
                                countText = "${favorites.size} saved",
                                selected = activeTab == LibraryTab.FAVORITES,
                                onClick = { activeTab = LibraryTab.FAVORITES },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LibraryHubCard(
                                icon = Icons.Rounded.Download,
                                iconTint = Color(0xFF10B981),
                                title = "Downloads",
                                countText = "${downloads.size} offline",
                                selected = activeTab == LibraryTab.DOWNLOADS,
                                onClick = { activeTab = LibraryTab.DOWNLOADS },
                                modifier = Modifier.weight(1f)
                            )
                            LibraryHubCard(
                                icon = Icons.Rounded.History,
                                iconTint = Color(0xFF38BDF8),
                                title = "History",
                                countText = "${history.size} watched",
                                selected = activeTab == LibraryTab.HISTORY,
                                onClick = { activeTab = LibraryTab.HISTORY },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Segmented section pills
                item(key = "lib_tabs") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LibraryTab.entries.forEach { tab ->
                            LiquidChip(
                                label = tab.label,
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                if (activeTab == LibraryTab.FAVORITES && favorites.isNotEmpty()) {
                    item(key = "lib_fav_actions") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidPillButton(
                                label = "Play All",
                                icon = Icons.Rounded.PlayArrow,
                                active = true,
                                onClick = { onPlayPlaylist(favorites) },
                                modifier = Modifier.weight(1f)
                            )
                            LiquidPillButton(
                                label = "Shuffle",
                                icon = Icons.Rounded.Shuffle,
                                active = false,
                                onClick = { onPlayPlaylist(favorites.shuffled()) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (rows.isEmpty()) {
                    item(key = "lib_empty_${activeTab.name}") {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val msg = when (activeTab) {
                                LibraryTab.PLAYLISTS -> "Tap + to create a playlist or import from Spotify."
                                LibraryTab.FAVORITES -> "Tap the heart on any video to save it here."
                                LibraryTab.DOWNLOADS -> "No offline downloads yet."
                                LibraryTab.HISTORY -> "Videos you watch will show up here."
                            }
                            Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        ) { item ->
            when (item) {
                is LibraryHubItem.Section -> {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                is LibraryHubItem.LocalPl -> {
                    val pl = item.playlist
                    val cover = pl.videos.firstOrNull()?.thumbnailUrl
                    LiquidListItemContainer(
                        cornerRadius = PlayTubeTokens.RowRadius,
                        liquidStyle = LiquidStyle(pressScale = 3.dp, maxDragScale = 3.dp),
                        onClick = { onOpenPlaylist(pl) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(G2SquircleShape(14.dp))
                                    .background(palette.surfaceHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!cover.isNullOrBlank()) {
                                    AsyncImage(model = cover, contentDescription = pl.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = palette.primary)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${pl.videos.size} ${if (pl.videos.size == 1) "track" else "tracks"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (pl.videos.isNotEmpty()) {
                                LiquidIconButton(onClick = { onPlayPlaylist(pl.videos) }, size = 34.dp, active = true) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = palette.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                is LibraryHubItem.YtPl -> {
                    val pl = item.playlist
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
                                Text(pl.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.primary)
                        }
                    }
                }
                is LibraryHubItem.FavVideo -> {
                    LibraryVideoRow(
                        video = item.video,
                        onPlay = { onPlayPlaylistAt(favorites, item.index) },
                        onRemove = { onRemoveFavorite(item.video) },
                        removeLabel = "Remove from Favorites"
                    )
                }
                is LibraryHubItem.DlRecord -> {
                    val dl = item.record
                    LiquidListItemContainer(
                        cornerRadius = PlayTubeTokens.RowRadius,
                        onClick = {
                            onPlayVideo(VideoItem(dl.videoId, dl.title, dl.channelName, thumbnailUrl = dl.thumbnailUrl))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = dl.thumbnailUrl,
                                contentDescription = dl.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(width = 88.dp, height = 50.dp).clip(G2SquircleShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dl.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${dl.channelName} • ${dl.percentDownloaded.toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(progress = { (dl.percentDownloaded / 100f).coerceIn(0f, 1f) }, color = palette.primary, modifier = Modifier.fillMaxWidth())
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            LiquidIconButton(onClick = { onDeleteDownload(dl.videoId) }, size = 34.dp) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                is LibraryHubItem.HistVideo -> {
                    LibraryVideoRow(
                        video = item.video,
                        onPlay = { onPlayVideo(item.video) },
                        onRemove = null,
                        removeLabel = ""
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryHubCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    countText: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidListItemContainer(
        cornerRadius = 20.dp,
        elevated = selected,
        liquidStyle = LiquidStyle(pressScale = 3.dp, maxDragScale = 3.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(G2SquircleShape(11.dp))
                    .background(iconTint.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(countText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LibraryVideoRow(
    video: VideoItem,
    onPlay: () -> Unit,
    onRemove: (() -> Unit)?,
    removeLabel: String
) {
    LiquidListItemContainer(
        cornerRadius = 16.dp,
        onClick = onPlay,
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
                modifier = Modifier.size(width = 82.dp, height = 46.dp).clip(G2SquircleShape(10.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(video.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(video.channelName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (onRemove != null) {
                Spacer(modifier = Modifier.width(6.dp))
                LiquidIconButton(onClick = onRemove, size = 32.dp) {
                    Icon(Icons.Rounded.Close, contentDescription = removeLabel, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
