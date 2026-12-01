package com.suvo.playtube.player

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqualizerUiState(
    val enabled: Boolean = false,
    val bandsDb: List<Float> = List(EqAudioProcessor.BAND_FREQS.size) { 0f },
    val preset: String = "Flat",
    val preampDb: Float = 0f,      // "Gain"  -12..+12 dB
    val bass: Float = 0f,          // 0..1
    val loudness: Float = 0f,      // 0..1
    val widen: Float = 0f,         // 0..1 (Virtualizer)
    val limiter: Boolean = true
)

object EqPresets {
    val all: LinkedHashMap<String, FloatArray> = linkedMapOf(
        "Flat" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Bass Boost" to floatArrayOf(6f, 5.5f, 4.5f, 3f, 1.5f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Bass Reducer" to floatArrayOf(-6f, -5f, -4f, -2f, -1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Treble Boost" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 1f, 2.5f, 3.5f, 4.5f, 5.5f, 6f),
        "Vocal" to floatArrayOf(-3f, -3f, -2f, -1f, 1f, 3f, 4f, 3f, 2f, 0f, -1f, -2f),
        "Rock" to floatArrayOf(5f, 4f, 3f, 1.5f, -1f, -2f, -0.5f, 1.5f, 3f, 4f, 4.5f, 4.5f),
        "Pop" to floatArrayOf(-1.5f, -0.5f, 1f, 2.5f, 3.5f, 3f, 1.5f, 0f, -1f, -1.5f, -1.5f, -2f),
        "Hip Hop" to floatArrayOf(6f, 5.5f, 4f, 3f, 0.5f, -0.5f, 0.5f, 0f, 1f, 2f, 2.5f, 3f),
        "Electronic" to floatArrayOf(5f, 4.5f, 3.5f, 0f, -1f, 0f, 1.5f, 3f, 3.5f, 4f, 4.5f, 4.5f),
        "Dance" to floatArrayOf(6f, 5f, 3.5f, 0f, 0f, -1.5f, -2f, -1f, 1f, 3f, 3.5f, 3f),
        "Jazz" to floatArrayOf(3f, 2.5f, 1.5f, 2f, -1.5f, -1.5f, 0f, 1.5f, 2.5f, 3f, 3.5f, 3.5f),
        "Acoustic" to floatArrayOf(4f, 3.5f, 3f, 1.5f, 2f, 1.5f, 2.5f, 3f, 3f, 2.5f, 2f, 1.5f),
        "Classical" to floatArrayOf(3f, 2.5f, 2f, 1.5f, 0f, 0f, 0f, 0f, -1.5f, -2.5f, -3f, -3.5f),
        "Heavy Metal" to floatArrayOf(5f, 4f, 0f, -1f, -3f, 0f, 2f, 4f, 5f, 5f, 4.5f, 4f),
        "Relaxed" to floatArrayOf(2.5f, 2f, 1.5f, 0.5f, 0f, -0.5f, -1f, -1.5f, -2f, -2.5f, -3f, -3.5f)
    )
}

/**
 * Holds the equalizer settings, persists them, and pushes them into the DSP processor that sits in
 * ExoPlayer's audio pipeline. No audio session / vendor effect needed.
 */
class EqualizerController(context: Context) {

    val processor = EqAudioProcessor()
    private val sp = context.applicationContext.getSharedPreferences("playtube_eq", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<EqualizerUiState> = _state.asStateFlow()

    init { push() }

    fun setEnabled(enabled: Boolean) = update { it.copy(enabled = enabled) }

    fun selectPreset(name: String) {
        val values = EqPresets.all[name] ?: return
        update { it.copy(preset = name, bandsDb = values.toList()) }
    }

    fun setBand(index: Int, db: Float) = update { s ->
        val list = s.bandsDb.toMutableList()
        if (index in list.indices) list[index] = db.coerceIn(-MAX_BAND_DB, MAX_BAND_DB)
        s.copy(bandsDb = list, preset = matchPreset(list))
    }

    fun setPreamp(db: Float) = update { it.copy(preampDb = db.coerceIn(-12f, 12f)) }
    fun setBass(v: Float) = update { it.copy(bass = v.coerceIn(0f, 1f)) }
    fun setLoudness(v: Float) = update { it.copy(loudness = v.coerceIn(0f, 1f)) }
    fun setWiden(v: Float) = update { it.copy(widen = v.coerceIn(0f, 1f)) }
    fun setLimiter(on: Boolean) = update { it.copy(limiter = on) }

    fun resetAll() = update { EqualizerUiState(enabled = it.enabled) }

    private fun matchPreset(bands: List<Float>): String {
        EqPresets.all.forEach { (name, v) ->
            if (v.indices.all { kotlin.math.abs(v[it] - bands[it]) < 0.01f }) return name
        }
        return "Custom"
    }

    private inline fun update(block: (EqualizerUiState) -> EqualizerUiState) {
        _state.value = block(_state.value)
        push()
        save()
    }

    private fun push() {
        val s = _state.value
        processor.setParams(
            EqParams(s.enabled, s.bandsDb.toFloatArray(), s.preampDb, s.loudness, s.bass, s.widen, s.limiter)
        )
    }

    private fun save() {
        val s = _state.value
        sp.edit()
            .putBoolean("enabled", s.enabled)
            .putString("bands", s.bandsDb.joinToString(","))
            .putString("preset", s.preset)
            .putFloat("preamp", s.preampDb)
            .putFloat("bass", s.bass)
            .putFloat("loud", s.loudness)
            .putFloat("widen", s.widen)
            .putBoolean("limiter", s.limiter)
            .apply()
    }

    private fun load(): EqualizerUiState {
        val bands = sp.getString("bands", null)?.split(",")?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == EqAudioProcessor.BAND_FREQS.size }
            ?: List(EqAudioProcessor.BAND_FREQS.size) { 0f }
        return EqualizerUiState(
            enabled = sp.getBoolean("enabled", false),
            bandsDb = bands,
            preset = sp.getString("preset", "Flat") ?: "Flat",
            preampDb = sp.getFloat("preamp", 0f),
            bass = sp.getFloat("bass", 0f),
            loudness = sp.getFloat("loud", 0f),
            widen = sp.getFloat("widen", 0f),
            limiter = sp.getBoolean("limiter", true)
        )
    }

    companion object {
        const val MAX_BAND_DB = 12f
    }
}
