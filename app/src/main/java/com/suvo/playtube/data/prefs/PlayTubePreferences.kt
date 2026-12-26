package com.suvo.playtube.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.LocalPlaylist
import com.suvo.playtube.data.model.ListItemDensity
import com.suvo.playtube.data.model.RepeatModeOption
import com.suvo.playtube.data.model.SpatialAudioMode
import com.suvo.playtube.data.model.StreamEngine
import com.suvo.playtube.data.model.UiThemeStyle
import com.suvo.playtube.data.model.VideoItem
import java.util.TimeZone
import java.util.Locale
import java.util.Date
import java.text.SimpleDateFormat
import com.suvo.playtube.data.model.PlayedVideoTelemetry
import com.suvo.playtube.data.model.FavoriteMeta
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "playtube_settings")

class PlayTubePreferences(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private object Keys {
        val UI_STYLE = stringPreferencesKey("ui_theme_style")
        val FEED_LAYOUT = stringPreferencesKey("feed_layout_mode")
        val UP_NEXT_LAYOUT = stringPreferencesKey("up_next_layout")
        val SEARCH_LAYOUT = stringPreferencesKey("search_layout_mode")
        val DYNAMIC_THUMBNAIL = booleanPreferencesKey("dynamic_thumbnail_ui")
        val LIQUID_GLASS_BLUR = booleanPreferencesKey("liquid_glass_blur")
        val BEAT_SYNC = booleanPreferencesKey("beat_sync_glow")
        val USER_DISPLAY_NAME = stringPreferencesKey("user_display_name")
        val USER_AVATAR_URL = stringPreferencesKey("user_avatar_url")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_json")
        val PLAYED_TELEMETRY = stringPreferencesKey("played_telemetry_json")
        val FAVORITE_META = stringPreferencesKey("favorite_meta_json")
        val FOR_YOU_POOL = stringPreferencesKey("for_you_pool_json")
        val FOR_YOU_CACHED_KW = stringPreferencesKey("for_you_cached_kw_json")
        val FOR_YOU_CACHED_KW_AT = longPreferencesKey("for_you_cached_kw_at")
        val FOR_YOU_RECENT_KW = stringPreferencesKey("for_you_recent_kw_json")
        val SHOWN_FEED_IDS = stringPreferencesKey("shown_feed_ids_json")
        val BG_PLAY = booleanPreferencesKey("background_play_enabled")
        val AUTO_PIP = booleanPreferencesKey("auto_pip_on_leave")
        val QUALITY = intPreferencesKey("preferred_quality_height")
        val STREAM_ENGINE = stringPreferencesKey("stream_engine")
        val SPONSOR_BLOCK = booleanPreferencesKey("sponsor_block_enabled")
        val RETURN_YT_DISLIKE = booleanPreferencesKey("return_yt_dislike_enabled")
        val YT_COOKIE = stringPreferencesKey("youtube_cookie")
        val YT_OAUTH_TOKEN = stringPreferencesKey("youtube_oauth_token")
        val YT_OAUTH_REFRESH = stringPreferencesKey("youtube_oauth_refresh")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black_enabled")
        val CUSTOM_ACCENT_HEX = stringPreferencesKey("custom_accent_hex")
        val COMPACT_NAV_SCROLL = booleanPreferencesKey("compact_nav_on_scroll")
        val SHOW_HOME_FOLLOWING = booleanPreferencesKey("show_home_following")
        val SHOW_HOME_QUICK_PICKS = booleanPreferencesKey("show_home_quick_picks")
        val SHOW_HOME_FOR_YOU = booleanPreferencesKey("show_home_for_you")
        val SHOW_HOME_SPOTIFY = booleanPreferencesKey("show_home_spotify_mix")
        val WIFI_QUALITY = intPreferencesKey("preferred_wifi_quality_height")
        val MOBILE_QUALITY = intPreferencesKey("preferred_mobile_quality_height")
        val DEARROW = booleanPreferencesKey("dearrow_enabled")
        val VOCAL_REMOVER = booleanPreferencesKey("vocal_remover_enabled")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_seconds")
        val SEEK_INTERVAL_SEC = intPreferencesKey("seek_interval_seconds")
        val CLOUDFLARE_DNS = booleanPreferencesKey("cloudflare_dns_enabled")
        val FLOATING_BOTTOM_NAV = booleanPreferencesKey("floating_bottom_nav")
        val CARD_CORNER_RADIUS = intPreferencesKey("card_corner_radius_dp")
        val LIST_DENSITY = stringPreferencesKey("list_item_density")
        val SHOW_CHANNEL_AVATARS = booleanPreferencesKey("show_channel_avatars")
        val SHOW_VIEW_COUNTS = booleanPreferencesKey("show_view_counts")
        val SHOW_DURATION_BADGES = booleanPreferencesKey("show_duration_badges")
        val SHOW_GLASS_LIST_ITEMS = booleanPreferencesKey("show_glass_on_list_items")
        val SPATIAL_AUDIO_MODE = stringPreferencesKey("spatial_audio_mode")
        val REVERB_AMOUNT = floatPreferencesKey("reverb_amount")
        val HEADPHONE_PROFILE_ID = stringPreferencesKey("headphone_profile_id")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence_enabled")
        val CAPTIONS_ENABLED = booleanPreferencesKey("captions_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode_option")
        val AUTOPLAY_ENABLED = booleanPreferencesKey("autoplay_enabled")
        val FAVORITES_JSON = stringPreferencesKey("favorites_json")
        val PLAYLISTS_JSON = stringPreferencesKey("local_playlists_json")
        val HISTORY_JSON = stringPreferencesKey("watch_history_json")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val cookie = prefs[Keys.YT_COOKIE].orEmpty()
        val oauth = prefs[Keys.YT_OAUTH_TOKEN].orEmpty()
        AppSettings(
            uiThemeStyle = runCatching {
                UiThemeStyle.valueOf(prefs[Keys.UI_STYLE] ?: UiThemeStyle.LIQUID_GLASS.name)
            }.getOrDefault(UiThemeStyle.LIQUID_GLASS),
            feedLayoutMode = runCatching {
                FeedLayoutMode.valueOf(prefs[Keys.FEED_LAYOUT] ?: FeedLayoutMode.GRID.name)
            }.getOrDefault(FeedLayoutMode.GRID),
            upNextLayoutMode = runCatching {
                FeedLayoutMode.valueOf(prefs[Keys.UP_NEXT_LAYOUT] ?: FeedLayoutMode.LIST.name)
            }.getOrDefault(FeedLayoutMode.LIST),
            searchLayoutMode = runCatching {
                FeedLayoutMode.valueOf(prefs[Keys.SEARCH_LAYOUT] ?: FeedLayoutMode.LIST.name)
            }.getOrDefault(FeedLayoutMode.LIST),
            dynamicThumbnailUi = prefs[Keys.DYNAMIC_THUMBNAIL] ?: true,
            liquidGlassBlur = prefs[Keys.LIQUID_GLASS_BLUR] ?: false,
            amoledBlackEnabled = prefs[Keys.AMOLED_BLACK] ?: false,
            customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX].orEmpty(),
            compactNavOnScroll = prefs[Keys.COMPACT_NAV_SCROLL] ?: true,
            beatSyncEnabled = prefs[Keys.BEAT_SYNC] ?: false,
            showHomeFollowing = prefs[Keys.SHOW_HOME_FOLLOWING] ?: true,
            showHomeQuickPicks = prefs[Keys.SHOW_HOME_QUICK_PICKS] ?: true,
            showHomeForYou = prefs[Keys.SHOW_HOME_FOR_YOU] ?: true,
            showHomeSpotifyMix = prefs[Keys.SHOW_HOME_SPOTIFY] ?: true,
            userDisplayName = prefs[Keys.USER_DISPLAY_NAME].orEmpty(),
            userAvatarUrl = prefs[Keys.USER_AVATAR_URL].orEmpty(),
            backgroundPlayEnabled = prefs[Keys.BG_PLAY] ?: true,
            autoPipOnLeave = prefs[Keys.AUTO_PIP] ?: true,
            preferredQualityHeight = prefs[Keys.QUALITY] ?: 720,
            preferredWifiQualityHeight = prefs[Keys.WIFI_QUALITY] ?: 1080,
            preferredMobileQualityHeight = prefs[Keys.MOBILE_QUALITY] ?: 480,
            streamEngine = runCatching {
                StreamEngine.valueOf(prefs[Keys.STREAM_ENGINE] ?: StreamEngine.MULTI_CLIENT_RING.name)
            }.getOrDefault(StreamEngine.MULTI_CLIENT_RING),
            sponsorBlockEnabled = prefs[Keys.SPONSOR_BLOCK] ?: true,
            returnYouTubeDislikeEnabled = prefs[Keys.RETURN_YT_DISLIKE] ?: true,
            deArrowEnabled = prefs[Keys.DEARROW] ?: false,
            vocalRemoverEnabled = prefs[Keys.VOCAL_REMOVER] ?: false,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 0,
            seekIntervalSeconds = prefs[Keys.SEEK_INTERVAL_SEC] ?: 10,
            cloudflareDnsEnabled = prefs[Keys.CLOUDFLARE_DNS] ?: false,
            floatingBottomNav = prefs[Keys.FLOATING_BOTTOM_NAV] ?: true,
            cardCornerRadiusDp = prefs[Keys.CARD_CORNER_RADIUS] ?: 20,
            listItemDensity = runCatching {
                ListItemDensity.valueOf(prefs[Keys.LIST_DENSITY] ?: ListItemDensity.COMFORTABLE.name)
            }.getOrDefault(ListItemDensity.COMFORTABLE),
            showChannelAvatars = prefs[Keys.SHOW_CHANNEL_AVATARS] ?: true,
            showViewCounts = prefs[Keys.SHOW_VIEW_COUNTS] ?: true,
            showDurationBadges = prefs[Keys.SHOW_DURATION_BADGES] ?: true,
            showGlassOnListItems = prefs[Keys.SHOW_GLASS_LIST_ITEMS] ?: true,
            spatialAudioMode = runCatching {
                SpatialAudioMode.valueOf(prefs[Keys.SPATIAL_AUDIO_MODE] ?: SpatialAudioMode.OFF.name)
            }.getOrDefault(SpatialAudioMode.OFF),
            reverbAmount = prefs[Keys.REVERB_AMOUNT] ?: 0f,
            headphoneProfileId = prefs[Keys.HEADPHONE_PROFILE_ID] ?: "off",
            skipSilenceEnabled = prefs[Keys.SKIP_SILENCE] ?: false,
            captionsEnabled = prefs[Keys.CAPTIONS_ENABLED] ?: false,
            repeatMode = runCatching {
                RepeatModeOption.valueOf(prefs[Keys.REPEAT_MODE] ?: RepeatModeOption.OFF.name)
            }.getOrDefault(RepeatModeOption.OFF),
            autoplayEnabled = prefs[Keys.AUTOPLAY_ENABLED] ?: true,
            youtubeCookie = cookie,
            isSignedIn = cookie.contains("SAPISID=") || cookie.contains("__Secure-3PAPISID=") || oauth.isNotBlank()
        )
    }

    val favoritesFlow: Flow<List<VideoItem>> = context.dataStore.data.map { prefs ->
        runCatching {
            val raw = prefs[Keys.FAVORITES_JSON].orEmpty()
            if (raw.isBlank()) emptyList() else json.decodeFromString<List<VideoItem>>(raw)
        }.getOrDefault(emptyList())
    }

    val localPlaylistsFlow: Flow<List<LocalPlaylist>> = context.dataStore.data.map { prefs ->
        runCatching {
            val raw = prefs[Keys.PLAYLISTS_JSON].orEmpty()
            if (raw.isBlank()) emptyList() else json.decodeFromString<List<LocalPlaylist>>(raw)
        }.getOrDefault(emptyList())
    }

    val historyFlow: Flow<List<VideoItem>> = context.dataStore.data.map { prefs ->
        runCatching {
            val raw = prefs[Keys.HISTORY_JSON].orEmpty()
            if (raw.isBlank()) emptyList() else json.decodeFromString<List<VideoItem>>(raw)
        }.getOrDefault(emptyList())
    }

    suspend fun toggleFavorite(video: VideoItem) {
        context.dataStore.edit { prefs ->
            val current = runCatching {
                val raw = prefs[Keys.FAVORITES_JSON].orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<VideoItem>>(raw)
            }.getOrDefault(emptyList()).toMutableList()

            val idx = current.indexOfFirst { it.videoId == video.videoId }
            if (idx >= 0) current.removeAt(idx) else current.add(0, video)
            prefs[Keys.FAVORITES_JSON] = json.encodeToString(current)
        }
    }

    suspend fun createPlaylist(name: String, initialVideo: VideoItem? = null) {
        val clean = name.trim()
        if (clean.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = runCatching {
                val raw = prefs[Keys.PLAYLISTS_JSON].orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<LocalPlaylist>>(raw)
            }.getOrDefault(emptyList()).toMutableList()
            current.add(
                0,
                LocalPlaylist(
                    id = UUID.randomUUID().toString(),
                    name = clean,
                    videos = listOfNotNull(initialVideo)
                )
            )
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(current)
        }
    }

    suspend fun addVideoToPlaylist(playlistId: String, video: VideoItem) {
        context.dataStore.edit { prefs ->
            val current = runCatching {
                val raw = prefs[Keys.PLAYLISTS_JSON].orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<LocalPlaylist>>(raw)
            }.getOrDefault(emptyList())
            val updated = current.map { pl ->
                if (pl.id == playlistId && pl.videos.none { it.videoId == video.videoId }) {
                    pl.copy(videos = listOf(video) + pl.videos)
                } else pl
            }
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun removeVideoFromPlaylist(playlistId: String, videoId: String) {
        context.dataStore.edit { prefs ->
            val current = runCatching {
                val raw = prefs[Keys.PLAYLISTS_JSON].orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<LocalPlaylist>>(raw)
            }.getOrDefault(emptyList())
            val updated = current.map { pl ->
                if (pl.id == playlistId) {
                    pl.copy(videos = pl.videos.filterNot { it.videoId == videoId })
                } else pl
            }
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun renamePlaylist(playlistId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = runCatching {
                val raw = prefs[Keys.PLAYLISTS_JSON].orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<LocalPlaylist>>(raw)
            }.getOrDefault(emptyList())
            val updated = current.map { pl ->
                if (pl.id == playlistId) pl.copy(name = clean) else pl
            }
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun deletePlaylist(playlistId: String) {
        context.dataStore.edit { prefs ->
            val current = runCatching {
                val raw = prefs[Keys.PLAYLISTS_JSON].orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<LocalPlaylist>>(raw)
            }.getOrDefault(emptyList())
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(current.filterNot { it.id == playlistId })
        }
    }

    suspend fun recordHistory(video: VideoItem) {
        context.dataStore.edit { prefs ->
            val current = runCatching {
                val raw = prefs[Keys.HISTORY_JSON].orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<VideoItem>>(raw)
            }.getOrDefault(emptyList()).filterNot { it.videoId == video.videoId }
            prefs[Keys.HISTORY_JSON] = json.encodeToString((listOf(video) + current).take(40))
        }
    }

    suspend fun setUiThemeStyle(style: UiThemeStyle) { context.dataStore.edit { it[Keys.UI_STYLE] = style.name } }
    suspend fun setFeedLayoutMode(mode: FeedLayoutMode) { context.dataStore.edit { it[Keys.FEED_LAYOUT] = mode.name } }
    suspend fun setUpNextLayoutMode(mode: FeedLayoutMode) { context.dataStore.edit { it[Keys.UP_NEXT_LAYOUT] = mode.name } }
    suspend fun setSearchLayoutMode(mode: FeedLayoutMode) { context.dataStore.edit { it[Keys.SEARCH_LAYOUT] = mode.name } }
    suspend fun setDynamicThumbnailUi(enabled: Boolean) { context.dataStore.edit { it[Keys.DYNAMIC_THUMBNAIL] = enabled } }
    suspend fun setLiquidGlassBlur(enabled: Boolean) { context.dataStore.edit { it[Keys.LIQUID_GLASS_BLUR] = enabled } }
    suspend fun setBeatSync(enabled: Boolean) { context.dataStore.edit { it[Keys.BEAT_SYNC] = enabled } }


    suspend fun loadForYouCache(): ForYouDiskCache {
        val prefs = context.dataStore.data.first()
        val pool = prefs[Keys.FOR_YOU_POOL]?.let {
            runCatching { json.decodeFromString<List<VideoItem>>(it) }.getOrDefault(emptyList())
        }.orEmpty()
        val cachedKw = prefs[Keys.FOR_YOU_CACHED_KW]?.let {
            runCatching { json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList())
        }.orEmpty()
        val cachedKwAt = prefs[Keys.FOR_YOU_CACHED_KW_AT] ?: 0L
        val recentKw = prefs[Keys.FOR_YOU_RECENT_KW]?.let {
            runCatching { json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList())
        }.orEmpty()
        val shownIds = prefs[Keys.SHOWN_FEED_IDS]?.let {
            runCatching { json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList())
        }.orEmpty()
        return ForYouDiskCache(pool, cachedKw, cachedKwAt, recentKw, shownIds)
    }

    suspend fun saveForYouCache(
        pool: List<VideoItem>,
        cachedKeywords: List<String>,
        cachedKeywordsAtMs: Long,
        recentKeywordsUsed: List<String>,
        shownFeedIds: List<String> = emptyList()
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FOR_YOU_POOL] = json.encodeToString(pool.take(40))
            prefs[Keys.FOR_YOU_CACHED_KW] = json.encodeToString(cachedKeywords.take(4))
            prefs[Keys.FOR_YOU_CACHED_KW_AT] = cachedKeywordsAtMs
            prefs[Keys.FOR_YOU_RECENT_KW] = json.encodeToString(recentKeywordsUsed.take(16))
            if (shownFeedIds.isNotEmpty()) {
                prefs[Keys.SHOWN_FEED_IDS] = json.encodeToString(shownFeedIds.distinct().takeLast(250))
            }
        }
    }

    suspend fun saveShownFeedIds(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.dataStore.edit { prefs ->
            val clean = ids.filter { it.isNotBlank() }.distinct().takeLast(250)
            prefs[Keys.SHOWN_FEED_IDS] = json.encodeToString(clean)
        }
    }

    val playedTelemetryFlow: Flow<List<PlayedVideoTelemetry>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.PLAYED_TELEMETRY].orEmpty()
        if (raw.isBlank()) emptyList() else runCatching { json.decodeFromString<List<PlayedVideoTelemetry>>(raw) }.getOrDefault(emptyList())
    }

    val favoriteMetaFlow: Flow<List<FavoriteMeta>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.FAVORITE_META].orEmpty()
        if (raw.isBlank()) emptyList() else runCatching { json.decodeFromString<List<FavoriteMeta>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun recordPlayedTelemetry(video: VideoItem, durationSec: Long, watchedSec: Long) {
        if (video.videoId.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.PLAYED_TELEMETRY]?.let {
                runCatching { json.decodeFromString<List<PlayedVideoTelemetry>>(it) }.getOrDefault(emptyList())
            }.orEmpty()
            val prev = current.firstOrNull { it.videoId == video.videoId }
            val merged = PlayedVideoTelemetry(
                videoId = video.videoId,
                title = if (video.title == "Loading video..." && prev != null) prev.title else video.title,
                channel = if (video.channelName == "YouTube" && prev != null) prev.channel else video.channelName,
                durationSec = maxOf(durationSec, prev?.durationSec ?: 0L),
                watchedSec = maxOf(watchedSec, prev?.watchedSec ?: 0L),
                playedAtMs = System.currentTimeMillis()
            )
            val updated = (listOf(merged) + current.filterNot { it.videoId == video.videoId }).take(5)
            prefs[Keys.PLAYED_TELEMETRY] = json.encodeToString(updated)
        }
    }

    private fun currentIsoDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    val recentSearchesFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_SEARCHES].orEmpty()
        if (raw.isBlank()) emptyList() else runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun recordSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]?.let {
                runCatching { json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList())
            }.orEmpty()
            val updated = (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }).take(15)
            prefs[Keys.RECENT_SEARCHES] = json.encodeToString(updated)
        }
    }

    suspend fun setUserProfile(name: String, avatarUrl: String) {
        context.dataStore.edit {
            it[Keys.USER_DISPLAY_NAME] = name
            it[Keys.USER_AVATAR_URL] = avatarUrl
        }
    }
    suspend fun setBackgroundPlay(enabled: Boolean) { context.dataStore.edit { it[Keys.BG_PLAY] = enabled } }
    suspend fun setAutoPip(enabled: Boolean) { context.dataStore.edit { it[Keys.AUTO_PIP] = enabled } }
    suspend fun setPreferredQuality(height: Int) { context.dataStore.edit { it[Keys.QUALITY] = height } }
    suspend fun setStreamEngine(engine: StreamEngine) { context.dataStore.edit { it[Keys.STREAM_ENGINE] = engine.name } }
    suspend fun setSponsorBlock(enabled: Boolean) { context.dataStore.edit { it[Keys.SPONSOR_BLOCK] = enabled } }
    suspend fun setReturnYouTubeDislike(enabled: Boolean) { context.dataStore.edit { it[Keys.RETURN_YT_DISLIKE] = enabled } }
    suspend fun setAmoledBlack(enabled: Boolean) { context.dataStore.edit { it[Keys.AMOLED_BLACK] = enabled } }
    suspend fun setCustomAccentHex(hex: String) { context.dataStore.edit { it[Keys.CUSTOM_ACCENT_HEX] = hex.trim() } }
    suspend fun setCompactNavOnScroll(enabled: Boolean) { context.dataStore.edit { it[Keys.COMPACT_NAV_SCROLL] = enabled } }
    suspend fun setShowHomeFollowing(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_HOME_FOLLOWING] = enabled } }
    suspend fun setShowHomeQuickPicks(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_HOME_QUICK_PICKS] = enabled } }
    suspend fun setShowHomeForYou(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_HOME_FOR_YOU] = enabled } }
    suspend fun setShowHomeSpotifyMix(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_HOME_SPOTIFY] = enabled } }
    suspend fun setWifiQuality(height: Int) { context.dataStore.edit { it[Keys.WIFI_QUALITY] = height } }
    suspend fun setMobileQuality(height: Int) { context.dataStore.edit { it[Keys.MOBILE_QUALITY] = height } }
    suspend fun setDeArrow(enabled: Boolean) { context.dataStore.edit { it[Keys.DEARROW] = enabled } }
    suspend fun setVocalRemover(enabled: Boolean) { context.dataStore.edit { it[Keys.VOCAL_REMOVER] = enabled } }
    suspend fun setCrossfadeSeconds(seconds: Int) { context.dataStore.edit { it[Keys.CROSSFADE_SEC] = seconds.coerceIn(0, 10) } }
    suspend fun setSeekIntervalSeconds(seconds: Int) { context.dataStore.edit { it[Keys.SEEK_INTERVAL_SEC] = seconds.coerceIn(5, 30) } }
    suspend fun setCloudflareDns(enabled: Boolean) { context.dataStore.edit { it[Keys.CLOUDFLARE_DNS] = enabled } }
    suspend fun setFloatingBottomNav(enabled: Boolean) { context.dataStore.edit { it[Keys.FLOATING_BOTTOM_NAV] = enabled } }
    suspend fun setCardCornerRadiusDp(dp: Int) { context.dataStore.edit { it[Keys.CARD_CORNER_RADIUS] = dp.coerceIn(8, 32) } }
    suspend fun setListItemDensity(density: ListItemDensity) { context.dataStore.edit { it[Keys.LIST_DENSITY] = density.name } }
    suspend fun setShowChannelAvatars(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_CHANNEL_AVATARS] = enabled } }
    suspend fun setShowViewCounts(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_VIEW_COUNTS] = enabled } }
    suspend fun setShowDurationBadges(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_DURATION_BADGES] = enabled } }
    suspend fun setShowGlassOnListItems(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_GLASS_LIST_ITEMS] = enabled } }
    suspend fun setSpatialAudioMode(mode: SpatialAudioMode) { context.dataStore.edit { it[Keys.SPATIAL_AUDIO_MODE] = mode.name } }
    suspend fun setReverbAmount(amount: Float) { context.dataStore.edit { it[Keys.REVERB_AMOUNT] = amount.coerceIn(0f, 1f) } }
    suspend fun setHeadphoneProfileId(id: String) { context.dataStore.edit { it[Keys.HEADPHONE_PROFILE_ID] = id } }
    suspend fun setSkipSilence(enabled: Boolean) { context.dataStore.edit { it[Keys.SKIP_SILENCE] = enabled } }
    suspend fun setCaptionsEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.CAPTIONS_ENABLED] = enabled } }
    suspend fun setRepeatMode(mode: RepeatModeOption) { context.dataStore.edit { it[Keys.REPEAT_MODE] = mode.name } }
    suspend fun setAutoplayEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.AUTOPLAY_ENABLED] = enabled } }

    suspend fun exportBackupJson(): String {
        val prefs = context.dataStore.data.first()
        val payload = mapOf(
            "uiStyle" to (prefs[Keys.UI_STYLE] ?: UiThemeStyle.LIQUID_GLASS.name),
            "amoled" to (prefs[Keys.AMOLED_BLACK] ?: false).toString(),
            "accent" to prefs[Keys.CUSTOM_ACCENT_HEX].orEmpty(),
            "engine" to (prefs[Keys.STREAM_ENGINE] ?: StreamEngine.MULTI_CLIENT_RING.name),
            "sponsorBlock" to (prefs[Keys.SPONSOR_BLOCK] ?: true).toString(),
            "ryd" to (prefs[Keys.RETURN_YT_DISLIKE] ?: true).toString(),
            "deArrow" to (prefs[Keys.DEARROW] ?: false).toString(),
            "crossfade" to (prefs[Keys.CROSSFADE_SEC] ?: 0).toString(),
            "seekSec" to (prefs[Keys.SEEK_INTERVAL_SEC] ?: 10).toString(),
            "favorites" to prefs[Keys.FAVORITES_JSON].orEmpty(),
            "playlists" to prefs[Keys.PLAYLISTS_JSON].orEmpty()
        )
        return json.encodeToString(payload)
    }

    suspend fun importBackupJson(raw: String): Boolean = runCatching {
        val map = json.decodeFromString<Map<String, String>>(raw.trim())
        context.dataStore.edit { prefs ->
            map["uiStyle"]?.let { prefs[Keys.UI_STYLE] = it }
            map["amoled"]?.toBooleanStrictOrNull()?.let { prefs[Keys.AMOLED_BLACK] = it }
            map["accent"]?.let { prefs[Keys.CUSTOM_ACCENT_HEX] = it }
            map["engine"]?.let { prefs[Keys.STREAM_ENGINE] = it }
            map["sponsorBlock"]?.toBooleanStrictOrNull()?.let { prefs[Keys.SPONSOR_BLOCK] = it }
            map["ryd"]?.toBooleanStrictOrNull()?.let { prefs[Keys.RETURN_YT_DISLIKE] = it }
            map["deArrow"]?.toBooleanStrictOrNull()?.let { prefs[Keys.DEARROW] = it }
            map["crossfade"]?.toIntOrNull()?.let { prefs[Keys.CROSSFADE_SEC] = it }
            map["seekSec"]?.toIntOrNull()?.let { prefs[Keys.SEEK_INTERVAL_SEC] = it }
            map["favorites"]?.takeIf { it.isNotBlank() }?.let { prefs[Keys.FAVORITES_JSON] = it }
            map["playlists"]?.takeIf { it.isNotBlank() }?.let { prefs[Keys.PLAYLISTS_JSON] = it }
        }
        true
    }.getOrDefault(false)
    suspend fun setYoutubeCookie(cookie: String) { context.dataStore.edit { it[Keys.YT_COOKIE] = cookie } }
    suspend fun setYoutubeOAuth(accessToken: String, refreshToken: String) {
        context.dataStore.edit {
            it[Keys.YT_OAUTH_TOKEN] = accessToken
            it[Keys.YT_OAUTH_REFRESH] = refreshToken
        }
    }
    suspend fun getYoutubeOAuthToken(): String = context.dataStore.data.first()[Keys.YT_OAUTH_TOKEN].orEmpty()
    suspend fun getYoutubeOAuthRefreshToken(): String = context.dataStore.data.first()[Keys.YT_OAUTH_REFRESH].orEmpty()

    suspend fun createPlaylistWithVideos(name: String, videos: List<VideoItem>) {
        val clean = name.trim().ifBlank { "Spotify Import" }
        context.dataStore.edit { prefs ->
            val current = runCatching {
                val raw = prefs[Keys.PLAYLISTS_JSON].orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<LocalPlaylist>>(raw)
            }.getOrDefault(emptyList()).toMutableList()
            current.add(
                0,
                LocalPlaylist(
                    id = UUID.randomUUID().toString(),
                    name = clean,
                    videos = videos.distinctBy { it.videoId }
                )
            )
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(current)
        }
    }
}

data class ForYouDiskCache(
    val pool: List<VideoItem> = emptyList(),
    val cachedKeywords: List<String> = emptyList(),
    val cachedKeywordsAtMs: Long = 0L,
    val recentKeywordsUsed: List<String> = emptyList(),
    val shownFeedIds: List<String> = emptyList()
)
