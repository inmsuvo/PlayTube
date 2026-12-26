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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.SubscribedChannel
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.ui.components.WindowedLazyList
import com.suvo.playtube.ui.components.rememberWindowedListState
import com.suvo.playtube.ui.theme.LiquidGlassIntensity
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidPillButton
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.ShimmerSkeletonBox
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dedicated Channel Profile sub-screen — opens on top of the back stack without overwriting
 * Search results or resetting the Home feed.
 */
@Composable
fun ChannelScreen(
    channel: SubscribedChannel,
    isSubscribed: Boolean,
    onBack: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onPlayAll: (List<VideoItem>) -> Unit,
    onLoadVideos: suspend (SubscribedChannel) -> List<VideoItem>,
    onMoreClick: (VideoItem, Offset) -> Unit = { _, _ -> }
) {
    val palette = LocalDynamicPalette.current
    val safeChannelKey = remember(channel.channelId, channel.name) {
        channel.channelId.ifBlank { channel.name.trim().lowercase().ifBlank { "channel" } }
    }
    var videos by remember(safeChannelKey) { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLoading by remember(safeChannelKey) { mutableStateOf(true) }
    var layoutMode by remember { mutableStateOf(FeedLayoutMode.LIST) }
    val windowedState = rememberWindowedListState(key = "channel_$safeChannelKey")

    LaunchedEffect(safeChannelKey) {
        isLoading = true
        val loaded = try {
            withContext(Dispatchers.IO) { onLoadVideos(channel) }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            emptyList()
        }
        videos = loaded.filter { it.videoId.isNotBlank() }.distinctBy { it.videoId }
        isLoading = false
    }

    val safeHeaderCount = if (isLoading || videos.isEmpty()) 4 else 3

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .clickable(enabled = false) {}
            .statusBarsPadding()
    ) {
        WindowedLazyList(
            items = videos,
            itemKey = { "ch_${safeChannelKey}_${it.videoId}" },
            state = windowedState,
            layoutMode = layoutMode,
            gridColumns = 2,
            gridHorizontalPadding = PlayTubeTokens.HorizontalPadding,
            gridHorizontalSpacing = 12.dp,
            estimatedListItemHeightDp = 104,
            estimatedGridRowHeightDp = 204,
            headerCount = safeHeaderCount,
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            headerContent = {
                item(key = "channel_top_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidIconButton(onClick = onBack, size = 40.dp) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = channel.name.ifBlank { "Channel" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item(key = "channel_hero_card") {
                    SuvoGlassSurface(
                        cornerRadius = 26.dp,
                        elevated = true,
                        intensity = LiquidGlassIntensity.ITEM,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.HorizontalPadding)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ChannelAvatarCircle(
                                    avatarUrl = channel.avatarUrl,
                                    name = channel.name.ifBlank { "Channel" },
                                    sizeDp = 64
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = channel.name.ifBlank { "YouTube Channel" },
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subMeta = channel.subscriberCountText.ifBlank {
                                        if (videos.isNotEmpty()) "${videos.size} videos loaded" else "YouTube Creator"
                                    }
                                    Text(
                                        text = subMeta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LiquidPillButton(
                                    label = if (isSubscribed) "Subscribed" else "Subscribe",
                                    active = isSubscribed,
                                    onClick = onToggleSubscribe,
                                    modifier = Modifier.weight(1f)
                                )
                                if (videos.isNotEmpty()) {
                                    LiquidPillButton(
                                        label = "Play All",
                                        icon = Icons.Rounded.PlayArrow,
                                        active = true,
                                        onClick = { onPlayAll(videos) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "channel_videos_hdr") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Videos",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LiquidPillButton(
                            label = if (layoutMode == FeedLayoutMode.GRID) "Grid" else "List",
                            icon = if (layoutMode == FeedLayoutMode.GRID) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                            active = true,
                            onClick = {
                                layoutMode = if (layoutMode == FeedLayoutMode.GRID) FeedLayoutMode.LIST else FeedLayoutMode.GRID
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                if (isLoading) {
                    item(key = "channel_loading") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = PlayTubeTokens.HorizontalPadding),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            repeat(4) {
                                ShimmerSkeletonBox(modifier = Modifier.fillMaxWidth().height(92.dp), cornerRadius = 18.dp)
                            }
                        }
                    }
                } else if (videos.isEmpty()) {
                    item(key = "channel_empty") {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No videos found for this channel.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            gridItemContent = { video, mod ->
                GridVideoCard(
                    video = video,
                    onClick = { onPlayVideo(video) },
                    onMoreClick = { anchor -> onMoreClick(video, anchor) },
                    modifier = mod
                )
            },
            listItemContent = { video ->
                EditorialListRow(
                    video = video,
                    onClick = { onPlayVideo(video) },
                    onMoreClick = { anchor -> onMoreClick(video, anchor) }
                )
            }
        )
    }
}
