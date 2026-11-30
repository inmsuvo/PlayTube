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
    val attachedSessionId: Int = 0,
    val statusText: String = "Play a video to attach Equalizer",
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

    fun attachToSession(audioSessionId: Int, force: Boolean = false) {
        if (audioSessionId <= 0) return
        if (!force && audioSessionId == attachedSessionId && equalizer != null) {
            applyCurrentState()
            return
        }
        release()
        attachedSessionId = audioSessionId

        runCatching {
            val eq = Equalizer(100, audioSessionId)
            val bass = runCatching { BassBoost(100, audioSessionId) }.getOrNull()
            val loud = runCatching { LoudnessEnhancer(audioSessionId) }.getOrNull()
            equalizer = eq
            bassBoost = bass
            loudnessEnhancer = loud

            val range = eq.bandLevelRange
            val presets = (0 until eq.numberOfPresets).map { eq.getPresetName(it.toShort()) }
            val existingBands = _state.value.bands
            val bands = (0 until eq.numberOfBands).map { i ->
                val savedLevel = existingBands.getOrNull(i)?.levelMb
                val level = savedLevel ?: eq.getBandLevel(i.toShort()).toInt()
                if (savedLevel != null) {
                    runCatching { eq.setBandLevel(i.toShort(), level.toShort()) }
                }
                EqBandUi(
                    index = i,
                    centerFreqHz = eq.getCenterFreq(i.toShort()) / 1000,
                    levelMb = level
                )
            }
            _state.value = _state.value.copy(
                attachedSessionId = audioSessionId,
                statusText = "Active on Audio Session #$audioSessionId",
                minLevelMb = range[0].toInt(),
                maxLevelMb = range[1].toInt(),
                presets = presets,
                bands = bands
            )
            applyCurrentState()
        }.onFailure { err ->
            _state.value = _state.value.copy(
                statusText = "Hardware EQ unavailable (${err.message ?: "use System EQ"})"
            )
        }
    }

    fun setEnabled(enabled: Boolean, currentSessionId: Int = attachedSessionId) {
        _state.value = _state.value.copy(enabled = enabled)
        if (equalizer == null && currentSessionId > 0) {
            attachToSession(currentSessionId, force = true)
        } else {
            applyCurrentState()
        }
    }

    fun selectPreset(presetIndex: Int, currentSessionId: Int = attachedSessionId) {
        if (equalizer == null && currentSessionId > 0) attachToSession(currentSessionId, force = true)
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = true
            eq.usePreset(presetIndex.toShort())
            val bands = (0 until eq.numberOfBands).map { i ->
                EqBandUi(
                    index = i,
                    centerFreqHz = eq.getCenterFreq(i.toShort()) / 1000,
                    levelMb = eq.getBandLevel(i.toShort()).toInt()
                )
            }
            _state.value = _state.value.copy(enabled = true, selectedPreset = presetIndex, bands = bands)
        }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int, currentSessionId: Int = attachedSessionId) {
        if (equalizer == null && currentSessionId > 0) attachToSession(currentSessionId, force = true)
        val eq = equalizer ?: return
        val clamped = levelMb.coerceIn(_state.value.minLevelMb, _state.value.maxLevelMb)
        runCatching {
            eq.enabled = _state.value.enabled
            eq.setBandLevel(bandIndex.toShort(), clamped.toShort())
            val updated = _state.value.bands.map {
                if (it.index == bandIndex) it.copy(levelMb = clamped) else it
            }
            _state.value = _state.value.copy(bands = updated)
        }
    }

    fun setBassBoost(strength: Int, currentSessionId: Int = attachedSessionId) {
        if (equalizer == null && currentSessionId > 0) attachToSession(currentSessionId, force = true)
        val clamped = strength.coerceIn(0, 1000)
        _state.value = _state.value.copy(bassBoostStrength = clamped)
        runCatching {
            bassBoost?.setStrength(clamped.toShort())
            bassBoost?.enabled = _state.value.enabled && clamped > 0
        }
    }

    fun setLoudnessGain(gainMb: Int, currentSessionId: Int = attachedSessionId) {
        if (equalizer == null && currentSessionId > 0) attachToSession(currentSessionId, force = true)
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
            s.bands.forEach { b ->
                equalizer?.setBandLevel(b.index.toShort(), b.levelMb.toShort())
            }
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
