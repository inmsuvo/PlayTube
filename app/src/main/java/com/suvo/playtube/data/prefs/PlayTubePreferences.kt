package com.suvo.playtube.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.data.model.UiThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "playtube_settings")

class PlayTubePreferences(private val context: Context) {

    private object Keys {
        val UI_STYLE = stringPreferencesKey("ui_theme_style")
        val DYNAMIC_THUMBNAIL = booleanPreferencesKey("dynamic_thumbnail_ui")
        val BG_PLAY = booleanPreferencesKey("background_play_enabled")
        val AUTO_PIP = booleanPreferencesKey("auto_pip_on_leave")
        val QUALITY = intPreferencesKey("preferred_quality_height")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = intPreferencesKey("eq_preset_index")
        val BASS_BOOST = intPreferencesKey("bass_boost_strength")
        val LOUDNESS = intPreferencesKey("loudness_gain_mb")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            uiThemeStyle = runCatching {
                UiThemeStyle.valueOf(prefs[Keys.UI_STYLE] ?: UiThemeStyle.LIQUID_GLASS.name)
            }.getOrDefault(UiThemeStyle.LIQUID_GLASS),
            dynamicThumbnailUi = prefs[Keys.DYNAMIC_THUMBNAIL] ?: true,
            backgroundPlayEnabled = prefs[Keys.BG_PLAY] ?: true,
            autoPipOnLeave = prefs[Keys.AUTO_PIP] ?: true,
            preferredQualityHeight = prefs[Keys.QUALITY] ?: 720,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPresetIndex = prefs[Keys.EQ_PRESET] ?: 0,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
            loudnessGainMb = prefs[Keys.LOUDNESS] ?: 0
        )
    }

    suspend fun setUiThemeStyle(style: UiThemeStyle) {
        context.dataStore.edit { it[Keys.UI_STYLE] = style.name }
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

    suspend fun saveEqualizerState(enabled: Boolean, preset: Int, bass: Int, loudness: Int) {
        context.dataStore.edit {
            it[Keys.EQ_ENABLED] = enabled
            it[Keys.EQ_PRESET] = preset
            it[Keys.BASS_BOOST] = bass
            it[Keys.LOUDNESS] = loudness
        }
    }
}
