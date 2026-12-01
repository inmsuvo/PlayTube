package com.suvo.playtube.player

import android.media.audiofx.Visualizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

data class BeatSyncFrame(
    val active: Boolean = false,
    val bassLevel: Float = 0f,
    val midHighLevel: Float = 0f,
    val bands: List<Float> = List(7) { 0f }
)

class BeatSyncEngine(
    private val scope: CoroutineScope
) {
    private val _frame = MutableStateFlow(BeatSyncFrame())
    val frame: StateFlow<BeatSyncFrame> = _frame.asStateFlow()

    private var visualizer: Visualizer? = null
    private var attachedSessionId: Int = 0
    private var synthJob: Job? = null
    private var smoothedBass = 0f
    private var smoothedMidHigh = 0f
    private val smoothedBands = FloatArray(7) { 0f }

    fun update(
        enabled: Boolean,
        isPlaying: Boolean,
        audioSessionId: Int,
        positionMsProvider: () -> Long,
        speedProvider: () -> Float
    ) {
        if (!enabled || !isPlaying) {
            stopAll()
            return
        }

        // Try real hardware FFT Visualizer if session is valid and permission/device permits
        if (visualizer != null && attachedSessionId == audioSessionId) {
            return
        }
        stopAll()

        val attachedReal = tryAttachVisualizer(audioSessionId)
        if (!attachedReal) {
            startReactiveFallback(positionMsProvider, speedProvider)
        }
    }

    private fun tryAttachVisualizer(audioSessionId: Int): Boolean {
        if (audioSessionId <= 0) return false
        return runCatching {
            val v = Visualizer(audioSessionId).apply {
                captureSize = Visualizer.getCaptureSizeRange()[0].coerceAtLeast(128)
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, samplingRate: Int) = Unit

                        override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, samplingRate: Int) {
                            if (fft == null || fft.size < 32) return
                            processFft(fft)
                        }
                    },
                    (Visualizer.getMaxCaptureRate() / 2).coerceIn(10_000, 20_000),
                    false,
                    true
                )
                enabled = true
            }
            visualizer = v
            attachedSessionId = audioSessionId
            true
        }.getOrElse {
            releaseVisualizer()
            false
        }
    }

    private fun processFft(fft: ByteArray) {
        val bins = fft.size / 2
        // Low-frequency bass bins (1..6)
        var bassSum = 0f
        val bassEnd = minOf(6, bins - 1)
        for (i in 1..bassEnd) {
            val re = fft[2 * i].toFloat()
            val im = fft[2 * i + 1].toFloat()
            bassSum += hypot(re, im)
        }
        val rawBass = ((bassSum / (bassEnd.coerceAtLeast(1) * 42f))).coerceIn(0f, 1f)
        smoothedBass = if (rawBass > smoothedBass) {
            smoothedBass * 0.45f + rawBass * 0.55f
        } else {
            smoothedBass * 0.88f + rawBass * 0.12f
        }

        // 7 log-spaced frequency bands
        val ranges = arrayOf(1..2, 3..5, 6..10, 11..18, 19..28, 29..42, 43..minOf(62, bins - 1))
        val outBands = List(7) { idx ->
            val r = ranges[idx]
            var acc = 0f
            var cnt = 0
            for (b in r.first..minOf(r.last, bins - 1)) {
                val re = fft[2 * b].toFloat()
                val im = fft[2 * b + 1].toFloat()
                acc += hypot(re, im)
                cnt++
            }
            val raw = if (cnt > 0) (acc / (cnt * 36f)).coerceIn(0f, 1f) else 0f
            val prev = smoothedBands[idx]
            val next = if (raw > prev) prev * 0.30f + raw * 0.70f else prev * 0.75f + raw * 0.25f
            smoothedBands[idx] = next
            next
        }

        val rawMidHigh = ((outBands[2] + outBands[3] + outBands[4] + outBands[5] + outBands[6]) / 5f).coerceIn(0f, 1f)
        smoothedMidHigh = smoothedMidHigh * 0.82f + rawMidHigh * 0.18f
        _frame.value = BeatSyncFrame(
            active = true,
            bassLevel = smoothedBass,
            midHighLevel = smoothedMidHigh,
            bands = outBands
        )
    }

    private fun startReactiveFallback(
        positionMsProvider: () -> Long,
        speedProvider: () -> Float
    ) {
        synthJob?.cancel()
        synthJob = scope.launch {
            while (isActive) {
                val posSec = (positionMsProvider().coerceAtLeast(0L) / 1000.0) * speedProvider().coerceIn(0.5f, 2.0f)
                // Organic kick-drum beat envelope (~120 BPM with subtle phrase dynamics)
                val beatPhase = (posSec * 2.0) % 1.0
                val kick = (1.0 - beatPhase).coerceIn(0.0, 1.0).pow(3.2)
                val phrase = 0.68 + 0.32 * sin(posSec * 0.75)
                val rawBass = (kick * phrase).toFloat().coerceIn(0f, 1f)
                smoothedBass = smoothedBass * 0.45f + rawBass * 0.55f

                val outBands = List(7) { idx ->
                    val freqMult = 1.6 + idx * 0.65
                    val wave = 0.5 + 0.5 * sin(posSec * freqMult * Math.PI + idx * 1.15)
                    val bassWeight = if (idx <= 1) 0.72f else if (idx <= 3) 0.45f else 0.25f
                    val raw = (smoothedBass * bassWeight + wave.toFloat() * (1f - bassWeight * 0.65f)).coerceIn(0.08f, 1f)
                    val next = smoothedBands[idx] * 0.42f + raw * 0.58f
                    smoothedBands[idx] = next
                    next
                }

                _frame.value = BeatSyncFrame(
                    active = true,
                    bassLevel = smoothedBass,
                    bands = outBands
                )
                delay(33L) // ~30fps smooth reactive ticks
            }
        }
    }

    private fun releaseVisualizer() {
        runCatching { visualizer?.enabled = false }
        runCatching { visualizer?.release() }
        visualizer = null
        attachedSessionId = 0
    }

    fun stopAll() {
        synthJob?.cancel()
        synthJob = null
        releaseVisualizer()
        smoothedBass = 0f
        smoothedMidHigh = 0f
        for (i in smoothedBands.indices) smoothedBands[i] = 0f
        if (_frame.value.active || _frame.value.bassLevel > 0f) {
            _frame.value = BeatSyncFrame()
        }
    }
}
