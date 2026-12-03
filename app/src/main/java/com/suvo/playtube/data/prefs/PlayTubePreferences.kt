package com.suvo.playtube.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.LocalPlaylist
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
        val BG_PLAY = booleanPreferencesKey("background_play_enabled")
        val AUTO_PIP = booleanPreferencesKey("auto_pip_on_leave")
        val QUALITY = intPreferencesKey("preferred_quality_height")
        val STREAM_ENGINE = stringPreferencesKey("stream_engine")
        val SPONSOR_BLOCK = booleanPreferencesKey("sponsor_block_enabled")
        val RETURN_YT_DISLIKE = booleanPreferencesKey("return_yt_dislike_enabled")
        val YT_COOKIE = stringPreferencesKey("youtube_cookie")
        val YT_OAUTH_TOKEN = stringPreferencesKey("youtube_oauth_token")
        val YT_OAUTH_REFRESH = stringPreferencesKey("youtube_oauth_refresh")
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
            beatSyncEnabled = prefs[Keys.BEAT_SYNC] ?: false,
            userDisplayName = prefs[Keys.USER_DISPLAY_NAME].orEmpty(),
            userAvatarUrl = prefs[Keys.USER_AVATAR_URL].orEmpty(),
            backgroundPlayEnabled = prefs[Keys.BG_PLAY] ?: true,
            autoPipOnLeave = prefs[Keys.AUTO_PIP] ?: true,
            preferredQualityHeight = prefs[Keys.QUALITY] ?: 720,
            streamEngine = runCatching {
                StreamEngine.valueOf(prefs[Keys.STREAM_ENGINE] ?: StreamEngine.STANDARD.name)
            }.getOrDefault(StreamEngine.STANDARD),
            sponsorBlockEnabled = prefs[Keys.SPONSOR_BLOCK] ?: true,
            returnYouTubeDislikeEnabled = prefs[Keys.RETURN_YT_DISLIKE] ?: true,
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
        return ForYouDiskCache(pool, cachedKw, cachedKwAt, recentKw)
    }

    suspend fun saveForYouCache(
        pool: List<VideoItem>,
        cachedKeywords: List<String>,
        cachedKeywordsAtMs: Long,
        recentKeywordsUsed: List<String>
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FOR_YOU_POOL] = json.encodeToString(pool.take(30))
            prefs[Keys.FOR_YOU_CACHED_KW] = json.encodeToString(cachedKeywords.take(3))
            prefs[Keys.FOR_YOU_CACHED_KW_AT] = cachedKeywordsAtMs
            prefs[Keys.FOR_YOU_RECENT_KW] = json.encodeToString(recentKeywordsUsed.take(6))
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
    val recentKeywordsUsed: List<String> = emptyList()
)
