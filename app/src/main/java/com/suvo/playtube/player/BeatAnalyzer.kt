package com.suvo.playtube.player

import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Normalized (0..1) energy of the currently playing audio. */
data class BeatLevels(
    val bass: Float = 0f,
    val mid: Float = 0f,
    val high: Float = 0f
)

/**
 * Reads the FFT of ExoPlayer's audio session via android.media.audiofx.Visualizer and exposes
 * normalized bass / mid / high levels. Needs RECORD_AUDIO. Supports multiple lifecycle owners
 * (e.g. MainActivity and EqualizerActivity) so switching between screens never kills the active capture.
 */
class BeatAnalyzer {

    private var visualizer: Visualizer? = null
    private var attachedSession = 0
    private var wanted = false
    private var wantedSession = 0
    private val activeOwners = HashSet<String>()

    private var peakBass = MIN_PEAK
    private var peakMid = MIN_PEAK
    private var peakHigh = MIN_PEAK
    private var sBass = 0f
    private var sMid = 0f
    private var sHigh = 0f

    private val _levels = MutableStateFlow(BeatLevels())
    val levels: StateFlow<BeatLevels> = _levels.asStateFlow()

    @Synchronized
    fun setConsumerActive(owner: String, active: Boolean, audioSessionId: Int) {
        if (active && audioSessionId > 0) {
            activeOwners.add(owner)
            wantedSession = audioSessionId
        } else {
            activeOwners.remove(owner)
        }
        val shouldRun = activeOwners.isNotEmpty() && wantedSession > 0
        wanted = shouldRun
        if (!shouldRun) {
            stopInternal()
            return
        }
        if (visualizer != null && attachedSession == wantedSession) return
        stopInternal()
        startInternal(wantedSession)
    }

    @Synchronized
    fun update(active: Boolean, audioSessionId: Int) {
        setConsumerActive("default", active, audioSessionId)
    }

    /** Call when ExoPlayer reports a new audio session id. */
    @Synchronized
    fun onSessionChanged(audioSessionId: Int) {
        if (activeOwners.isNotEmpty() && audioSessionId > 0) {
            wantedSession = audioSessionId
            if (visualizer != null && attachedSession == audioSessionId) return
            stopInternal()
            startInternal(audioSessionId)
        }
    }

    private fun startInternal(sessionId: Int) {
        runCatching {
            val v = Visualizer(sessionId)
            v.enabled = false
            val range = Visualizer.getCaptureSizeRange()
            v.captureSize = 1024.coerceIn(range[0], range[1])
            val rate = min(Visualizer.getMaxCaptureRate(), CAPTURE_RATE_MILLIHZ)
            v.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, samplingRate: Int) = Unit
                    override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, samplingRate: Int) {
                        if (fft != null) processFft(fft, samplingRate)
                    }
                },
                rate,
                false,
                true
            )
            v.enabled = true
            visualizer = v
            attachedSession = sessionId
        }.onFailure {
            visualizer = null
            attachedSession = 0
        }
    }

    private fun stopInternal() {
        visualizer?.let { v ->
            runCatching { v.enabled = false }
            runCatching { v.setDataCaptureListener(null, 0, false, false) }
            runCatching { v.release() }
        }
        visualizer = null
        attachedSession = 0
        peakBass = MIN_PEAK; peakMid = MIN_PEAK; peakHigh = MIN_PEAK
        sBass = 0f; sMid = 0f; sHigh = 0f
        _levels.value = BeatLevels()
    }

    private fun processFft(fft: ByteArray, samplingRateMilliHz: Int) {
        val n = fft.size
        if (n < 8 || samplingRateMilliHz <= 0) return
        val binHz = (samplingRateMilliHz / 1000f) / n
        var bass = 0f
        var mid = 0f
        var high = 0f
        var midSum = 0f
        var midCount = 0
        var highSum = 0f
        var highCount = 0
        var k = 1
        while (k < n / 2) {
            val re = fft[2 * k].toInt()
            val im = fft[2 * k + 1].toInt()
            val mag = sqrt((re * re + im * im).toFloat())
            val hz = k * binHz
            when {
                hz < 25f -> Unit
                hz < 150f -> bass = max(bass, mag)
                hz < 2000f -> { midSum += mag; midCount++ }
                hz < 10000f -> { highSum += mag; highCount++ }
            }
            k++
        }
        if (midCount > 0) mid = midSum / midCount * 2.2f
        if (highCount > 0) high = highSum / highCount * 3.0f

        peakBass = max(peakBass * PEAK_DECAY, max(bass, MIN_PEAK))
        peakMid = max(peakMid * PEAK_DECAY, max(mid, MIN_PEAK))
        peakHigh = max(peakHigh * PEAK_DECAY, max(high, MIN_PEAK))

        sBass = smooth(sBass, contrast(bass / peakBass))
        sMid = smooth(sMid, contrast(mid / peakMid))
        sHigh = smooth(sHigh, contrast(high / peakHigh))
        _levels.value = BeatLevels(sBass, sMid, sHigh)
    }

    private fun contrast(x: Float): Float = ((x - 0.3f) / 0.7f).coerceIn(0f, 1f)

    private fun smooth(prev: Float, target: Float): Float =
        if (target > prev) prev + (target - prev) * 0.75f else prev + (target - prev) * 0.22f

    private companion object {
        const val MIN_PEAK = 12f
        const val PEAK_DECAY = 0.992f
        const val CAPTURE_RATE_MILLIHZ = 25_000
    }
}
