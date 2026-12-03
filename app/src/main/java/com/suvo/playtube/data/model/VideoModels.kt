package com.suvo.playtube.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class UiThemeStyle {
    LIQUID_GLASS,
    MATERIAL_COMPOSE,
    AMOLED_MINIMAL,
    NEON_CYBER,
    CLASSIC_TUBE
}

@Serializable
enum class ListItemDensity {
    COMPACT,
    COMFORTABLE,
    SPACIOUS
}

@Serializable
enum class SpatialAudioMode {
    OFF,
    STUDIO,
    CINEMA
}

@Serializable
enum class RepeatModeOption {
    OFF,
    REPEAT_ONE,
    REPEAT_ALL
}

@Serializable
data class CaptionTrack(
    val languageCode: String,
    val label: String,
    val baseUrl: String
)

@Serializable
enum class FeedLayoutMode {
    GRID,
    LIST
}

@Serializable
enum class StreamEngine {
    STANDARD,
    MULTI_CLIENT_RING
}

@Serializable
data class FilterChipItem(
    val title: String,
    val browseParams: String? = null,
    val fallbackQuery: String? = null,
    val selected: Boolean = false
)

@Serializable
data class VideoItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelId: String = "",
    val channelAvatarUrl: String? = null,
    val thumbnailUrl: String,
    val durationText: String = "",
    val viewCountText: String = "",
    val publishedText: String = "",
    val isLive: Boolean = false
)

@Serializable
data class SubscribedChannel(
    val channelId: String,
    val name: String,
    val avatarUrl: String = "",
    val subscriberCountText: String = ""
)

@Serializable
data class PlaylistSummary(
    val playlistId: String,
    val title: String,
    val subtitle: String = "",
    val thumbnailUrl: String = "",
    val videoCount: Int = 0,
    val isLocal: Boolean = false
)

@Serializable
data class LocalPlaylist(
    val id: String,
    val name: String,
    val videos: List<VideoItem> = emptyList()
)

@Serializable
data class HomeFeedResult(
    val chips: List<FilterChipItem> = emptyList(),
    val videos: List<VideoItem> = emptyList(),
    val continuationToken: String? = null
)

@Serializable
data class StreamOption(
    val label: String,
    val height: Int,
    val videoUrl: String,
    val audioUrl: String? = null,
    val mimeType: String = "video/mp4",
    val isMuxed: Boolean = false,
    val userAgent: String = ""
)

data class ResolvedStream(
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelId: String = "",
    val thumbnailUrl: String,
    val audioOnlyUrl: String?,
    val hlsUrl: String?,
    val videoOptions: List<StreamOption>,
    val relatedVideos: List<VideoItem> = emptyList(),
    val captionTracks: List<CaptionTrack> = emptyList(),
    val likeCount: Long = -1L,
    val userAgent: String,
    val isLive: Boolean = false,
    val expiresAtEpochMs: Long = System.currentTimeMillis() + 4L * 60L * 60L * 1000L
)

data class DownloadRecord(
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String,
    val streamUrl: String,
    val state: Int,
    val percentDownloaded: Float,
    val bytesDownloaded: Long
)

data class AppSettings(
    val uiThemeStyle: UiThemeStyle = UiThemeStyle.LIQUID_GLASS,
    val feedLayoutMode: FeedLayoutMode = FeedLayoutMode.GRID,
    val upNextLayoutMode: FeedLayoutMode = FeedLayoutMode.LIST,
    val searchLayoutMode: FeedLayoutMode = FeedLayoutMode.LIST,
    val dynamicThumbnailUi: Boolean = true,
    val liquidGlassBlur: Boolean = false,
    val amoledBlackEnabled: Boolean = false,
    val customAccentHex: String = "",
    val compactNavOnScroll: Boolean = true,
    val beatSyncEnabled: Boolean = false,
    val showHomeFollowing: Boolean = true,
    val showHomeQuickPicks: Boolean = true,
    val showHomeForYou: Boolean = true,
    val showHomeSpotifyMix: Boolean = true,
    val userDisplayName: String = "",
    val userAvatarUrl: String = "",
    val backgroundPlayEnabled: Boolean = true,
    val autoPipOnLeave: Boolean = true,
    val preferredQualityHeight: Int = 720,
    val preferredWifiQualityHeight: Int = 1080,
    val preferredMobileQualityHeight: Int = 480,
    val streamEngine: StreamEngine = StreamEngine.MULTI_CLIENT_RING,
    val sponsorBlockEnabled: Boolean = true,
    val returnYouTubeDislikeEnabled: Boolean = true,
    val deArrowEnabled: Boolean = false,
    val vocalRemoverEnabled: Boolean = false,
    val crossfadeSeconds: Int = 0,
    val seekIntervalSeconds: Int = 10,
    val cloudflareDnsEnabled: Boolean = false,
    val floatingBottomNav: Boolean = true,
    val cardCornerRadiusDp: Int = 20,
    val listItemDensity: ListItemDensity = ListItemDensity.COMFORTABLE,
    val showChannelAvatars: Boolean = true,
    val showViewCounts: Boolean = true,
    val showDurationBadges: Boolean = true,
    val showGlassOnListItems: Boolean = true,
    val spatialAudioMode: SpatialAudioMode = SpatialAudioMode.OFF,
    val reverbAmount: Float = 0f,
    val headphoneProfileId: String = "off",
    val skipSilenceEnabled: Boolean = false,
    val captionsEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val autoplayEnabled: Boolean = true,
    val youtubeCookie: String = "",
    val isSignedIn: Boolean = false
)

@Serializable
data class PlayedVideoTelemetry(
    val videoId: String,
    val title: String,
    val channel: String,
    val durationSec: Long = 0L,
    val watchedSec: Long = 0L,
    val playedAtMs: Long = 0L
)

@Serializable
data class FavoriteMeta(
    val videoId: String,
    val title: String,
    val channel: String,
    val addedAtIso: String
)
