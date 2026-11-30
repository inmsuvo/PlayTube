package com.suvo.playtube.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqBandUi(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int
)

data class EqualizerUiState(
    val enabled: Boolean = false,
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val presets: List<String> = emptyList(),
    val selectedPreset: Int = 0,
    val bands: List<EqBandUi> = emptyList(),
    val bassBoostStrength: Int = 0,
    val loudnessGainMb: Int = 0
)

class EqualizerController {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerUiState())
    val state: StateFlow<EqualizerUiState> = _state.asStateFlow()

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            val bass = BassBoost(0, audioSessionId)
            val loud = LoudnessEnhancer(audioSessionId)
            equalizer = eq
            bassBoost = bass
            loudnessEnhancer = loud

            val range = eq.bandLevelRange
            val presets = (0 until eq.numberOfPresets).map { eq.getPresetName(it.toShort()) }
            val bands = (0 until eq.numberOfBands).map { i ->
                EqBandUi(
                    index = i,
                    centerFreqHz = eq.getCenterFreq(i.toShort()) / 1000,
                    levelMb = eq.getBandLevel(i.toShort()).toInt()
                )
            }
            _state.value = _state.value.copy(
                minLevelMb = range[0].toInt(),
                maxLevelMb = range[1].toInt(),
                presets = presets,
                bands = bands
            )
            applyCurrentState()
        }
    }

    fun setEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(enabled = enabled)
        applyCurrentState()
    }

    fun selectPreset(presetIndex: Int) {
        val eq = equalizer ?: return
        runCatching {
            eq.usePreset(presetIndex.toShort())
            val bands = (0 until eq.numberOfBands).map { i ->
                EqBandUi(
                    index = i,
                    centerFreqHz = eq.getCenterFreq(i.toShort()) / 1000,
                    levelMb = eq.getBandLevel(i.toShort()).toInt()
                )
            }
            _state.value = _state.value.copy(selectedPreset = presetIndex, bands = bands)
        }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val eq = equalizer ?: return
        runCatching {
            eq.setBandLevel(bandIndex.toShort(), levelMb.toShort())
            val updated = _state.value.bands.map {
                if (it.index == bandIndex) it.copy(levelMb = levelMb) else it
            }
            _state.value = _state.value.copy(bands = updated)
        }
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.value = _state.value.copy(bassBoostStrength = clamped)
        runCatching {
            bassBoost?.setStrength(clamped.toShort())
            bassBoost?.enabled = _state.value.enabled && clamped > 0
        }
    }

    fun setLoudnessGain(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 1500)
        _state.value = _state.value.copy(loudnessGainMb = clamped)
        runCatching {
            loudnessEnhancer?.setTargetGain(clamped)
            loudnessEnhancer?.enabled = _state.value.enabled && clamped > 0
        }
    }

    private fun applyCurrentState() {
        val s = _state.value
        runCatching {
            equalizer?.enabled = s.enabled
            bassBoost?.enabled = s.enabled && s.bassBoostStrength > 0
            if (s.bassBoostStrength > 0) bassBoost?.setStrength(s.bassBoostStrength.toShort())
            loudnessEnhancer?.enabled = s.enabled && s.loudnessGainMb > 0
            if (s.loudnessGainMb > 0) loudnessEnhancer?.setTargetGain(s.loudnessGainMb)
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        attachedSessionId = 0
    }
}
