package com.suvo.playtube.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.data.model.UiThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "playtube_settings")

class PlayTubePreferences(private val context: Context) {

    private object Keys {
        val UI_STYLE = stringPreferencesKey("ui_theme_style")
        val FEED_LAYOUT = stringPreferencesKey("feed_layout_mode")
        val DYNAMIC_THUMBNAIL = booleanPreferencesKey("dynamic_thumbnail_ui")
        val BG_PLAY = booleanPreferencesKey("background_play_enabled")
        val AUTO_PIP = booleanPreferencesKey("auto_pip_on_leave")
        val QUALITY = intPreferencesKey("preferred_quality_height")
        val YT_COOKIE = stringPreferencesKey("youtube_cookie")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val cookie = prefs[Keys.YT_COOKIE].orEmpty()
        AppSettings(
            uiThemeStyle = runCatching {
                UiThemeStyle.valueOf(prefs[Keys.UI_STYLE] ?: UiThemeStyle.LIQUID_GLASS.name)
            }.getOrDefault(UiThemeStyle.LIQUID_GLASS),
            feedLayoutMode = runCatching {
                FeedLayoutMode.valueOf(prefs[Keys.FEED_LAYOUT] ?: FeedLayoutMode.GRID.name)
            }.getOrDefault(FeedLayoutMode.GRID),
            dynamicThumbnailUi = prefs[Keys.DYNAMIC_THUMBNAIL] ?: true,
            backgroundPlayEnabled = prefs[Keys.BG_PLAY] ?: true,
            autoPipOnLeave = prefs[Keys.AUTO_PIP] ?: true,
            preferredQualityHeight = prefs[Keys.QUALITY] ?: 720,
            youtubeCookie = cookie,
            isSignedIn = cookie.contains("SAPISID=") || cookie.contains("__Secure-3PAPISID=")
        )
    }

    suspend fun setUiThemeStyle(style: UiThemeStyle) {
        context.dataStore.edit { it[Keys.UI_STYLE] = style.name }
    }

    suspend fun setFeedLayoutMode(mode: FeedLayoutMode) {
        context.dataStore.edit { it[Keys.FEED_LAYOUT] = mode.name }
    }

    suspend fun setDynamicThumbnailUi(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_THUMBNAIL] = enabled }
    }

    suspend fun setBackgroundPlay(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BG_PLAY] = enabled }
    }

    suspend fun setAutoPip(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PIP] = enabled }
    }

    suspend fun setPreferredQuality(height: Int) {
        context.dataStore.edit { it[Keys.QUALITY] = height }
    }

    suspend fun setYoutubeCookie(cookie: String) {
        context.dataStore.edit { it[Keys.YT_COOKIE] = cookie }
    }
}
