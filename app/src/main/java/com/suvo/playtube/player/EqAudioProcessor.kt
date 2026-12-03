package com.suvo.playtube.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Immutable snapshot of every audio-effect setting, handed to the audio thread. */
class EqParams(
    val enabled: Boolean,
    val bandsDb: FloatArray,
    val preampDb: Float,
    val loudness: Float,   // 0..1 -> up to +9 dB extra gain (the limiter keeps it clean)
    val bass: Float,       // 0..1 -> low shelf up to +10 dB @ 110 Hz
    val widen: Float,      // 0..1 stereo widening (virtualizer-like)
    val limiter: Boolean
)

/**
 * Real 12-band parametric EQ + bass shelf + gain + stereo widen + limiter running directly in
 * ExoPlayer's audio pipeline (works on every device, no dependency on the vendor Equalizer effect).
 */
@OptIn(UnstableApi::class)
class EqAudioProcessor : BaseAudioProcessor() {

    @Volatile private var params: EqParams? = null
    private var applied: EqParams? = null

    private var sampleRate = 44100
    private var channels = 2
    private var isFloat = false

    // Filter slots: 0..11 = peaking bands, 12 = bass low-shelf.
    private val slots = BAND_FREQS.size + 1
    private val active = BooleanArray(slots)
    private val b0 = DoubleArray(slots)
    private val b1 = DoubleArray(slots)
    private val b2 = DoubleArray(slots)
    private val a1 = DoubleArray(slots)
    private val a2 = DoubleArray(slots)
    private var z1 = Array(slots) { DoubleArray(MAX_CH) }
    private var z2 = Array(slots) { DoubleArray(MAX_CH) }

    private var preGain = 1f
    private var widenAmount = 0f
    private var limiterOn = true
    private var processing = false
    private var limGain = 1f
    private var releaseCoef = 0.0005f
    @Volatile var vocalRemoverEnabled: Boolean = false
    @Volatile var spatialMode: Int = 0 // 0=Off, 1=Studio, 2=Cinema
    @Volatile var reverbAmount: Float = 0f // 0..1
    @Volatile var headphoneCorrectionDb: FloatArray = FloatArray(BAND_FREQS.size)
    private var appliedCorrectionRef: FloatArray? = null
    private var vocalBassLp = 0f
    private var vocalBassAlpha = 0.02f

    // Lightweight stereo delay lines for Spatial Audio Haas crossfeed & Schroeder Reverb
    private var revBufL = FloatArray(4096)
    private var revBufR = FloatArray(4096)
    private var revIdx = 0
    private var haasBuf = FloatArray(128)
    private var haasIdx = 0

    fun setParams(p: EqParams) { params = p }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val enc = inputAudioFormat.encoding
        if ((enc != C.ENCODING_PCM_16BIT && enc != C.ENCODING_PCM_FLOAT) ||
            inputAudioFormat.channelCount !in 1..MAX_CH
        ) {
            return AudioFormat.NOT_SET // processor stays inactive for formats it can't handle
        }
        sampleRate = inputAudioFormat.sampleRate
        channels = inputAudioFormat.channelCount
        isFloat = enc == C.ENCODING_PCM_FLOAT
        releaseCoef = (1.0 - exp(-1.0 / (sampleRate * 0.15))).toFloat()
        vocalBassAlpha = (1.0 - exp(-2.0 * PI * 160.0 / sampleRate)).toFloat()
        clearState()
        applied = null
        return inputAudioFormat
    }

    override fun onFlush() = clearState()
    override fun onReset() = clearState()

    private fun clearState() {
        z1 = Array(slots) { DoubleArray(MAX_CH) }
        z2 = Array(slots) { DoubleArray(MAX_CH) }
        limGain = 1f
        vocalBassLp = 0f
        revBufL.fill(0f)
        revBufR.fill(0f)
        revIdx = 0
        haasBuf.fill(0f)
        haasIdx = 0
    }

    private fun rebuild(p: EqParams) {
        applied = p
        processing = p.enabled
        var anyBand = false
        appliedCorrectionRef = headphoneCorrectionDb
        for (i in BAND_FREQS.indices) {
            val userG = if (p.enabled) p.bandsDb.getOrElse(i) { 0f } else 0f
            val hpG = headphoneCorrectionDb.getOrElse(i) { 0f }
            val g = (userG + hpG).coerceIn(-15f, 15f)
            if (kotlin.math.abs(g) < 0.05f) { active[i] = false; continue }
            peaking(i, BAND_FREQS[i].toDouble(), g.toDouble(), 1.15)
            active[i] = true
            anyBand = true
        }
        val shelfSlot = BAND_FREQS.size
        if (p.bass > 0.01f) {
            lowShelf(shelfSlot, 110.0, (p.bass * 10f).toDouble())
            active[shelfSlot] = true
            anyBand = true
        } else active[shelfSlot] = false
        val gainDb = p.preampDb + p.loudness * 9f
        preGain = 10f.pow(gainDb / 20f)
        widenAmount = if (channels == 2) p.widen else 0f
        limiterOn = p.limiter
        // If nothing changes the signal at all, skip the DSP for zero overhead.
        if (anyBand) processing = true
        if (!anyBand && kotlin.math.abs(gainDb) < 0.05f && widenAmount < 0.01f) processing = false
    }

    private fun peaking(i: Int, f0: Double, gainDb: Double, q: Double) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * f0.coerceAtMost(sampleRate * 0.45) / sampleRate
        val alpha = sin(w0) / (2.0 * q)
        val c = cos(w0)
        val a0 = 1.0 + alpha / a
        b0[i] = (1.0 + alpha * a) / a0
        b1[i] = (-2.0 * c) / a0
        b2[i] = (1.0 - alpha * a) / a0
        a1[i] = (-2.0 * c) / a0
        a2[i] = (1.0 - alpha / a) / a0
    }

    private fun lowShelf(i: Int, f0: Double, gainDb: Double) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * f0 / sampleRate
        val c = cos(w0)
        val alpha = sin(w0) / 2.0 * sqrt(2.0)
        val sa = 2.0 * sqrt(a) * alpha
        val a0 = (a + 1) + (a - 1) * c + sa
        b0[i] = a * ((a + 1) - (a - 1) * c + sa) / a0
        b1[i] = 2 * a * ((a - 1) - (a + 1) * c) / a0
        b2[i] = a * ((a + 1) - (a - 1) * c - sa) / a0
        a1[i] = -2 * ((a - 1) + (a + 1) * c) / a0
        a2[i] = ((a + 1) + (a - 1) * c - sa) / a0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val p = params
        if (p != null && (p !== applied || headphoneCorrectionDb !== appliedCorrectionRef)) rebuild(p)

        val out = replaceOutputBuffer(remaining)
        val karaokeOn = vocalRemoverEnabled && channels >= 2
        val spMode = if (channels >= 2) spatialMode else 0
        val revAmt = reverbAmount.coerceIn(0f, 1f)
        if (!processing && !karaokeOn && spMode == 0 && revAmt < 0.01f) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        val bytesPerSample = if (isFloat) 4 else 2
        val frames = remaining / (bytesPerSample * channels)
        var inPos = inputBuffer.position()
        val frame = FloatArray(channels)

        for (n in 0 until frames) {
            for (ch in 0 until channels) {
                frame[ch] = if (isFloat) inputBuffer.getFloat(inPos) else inputBuffer.getShort(inPos) / 32768f
                inPos += bytesPerSample
            }

            if (processing) {
                for (ch in 0 until channels) {
                    var x = (frame[ch] * preGain).toDouble()
                    for (s in 0 until slots) {
                        if (!active[s]) continue
                        val y = b0[s] * x + z1[s][ch]
                        z1[s][ch] = b1[s] * x - a1[s] * y + z2[s][ch]
                        z2[s][ch] = b2[s] * x - a2[s] * y
                        x = y
                    }
                    frame[ch] = x.toFloat()
                }
            }

            if (karaokeOn) {
                val mid = (frame[0] + frame[1]) * 0.5f
                val side = (frame[0] - frame[1]) * 0.5f
                vocalBassLp += vocalBassAlpha * (mid - vocalBassLp)
                val reducedMid = vocalBassLp + (mid - vocalBassLp) * 0.12f
                frame[0] = (reducedMid + side * 1.15f).coerceIn(-1f, 1f)
                frame[1] = (reducedMid - side * 1.15f).coerceIn(-1f, 1f)
            }

            if (processing && widenAmount > 0.01f) {
                val m = (frame[0] + frame[1]) * 0.5f
                val side = (frame[0] - frame[1]) * 0.5f * (1f + widenAmount * 1.6f)
                frame[0] = m + side
                frame[1] = m - side
            }

            if (spMode > 0) {
                // Studio (1) or Cinema (2) spatial surround via Haas micro-delay + stereo depth
                val delaySamples = if (spMode == 2) 34 else 20
                val readIdx = (haasIdx - delaySamples + haasBuf.size) and (haasBuf.size - 1)
                val delayedR = haasBuf[readIdx]
                haasBuf[haasIdx] = frame[1]
                haasIdx = (haasIdx + 1) and (haasBuf.size - 1)
                val widthBoost = if (spMode == 2) 1.48f else 1.28f
                val crossfeed = if (spMode == 2) 0.24f else 0.14f
                val m = (frame[0] + delayedR) * 0.5f
                val side = (frame[0] - delayedR) * 0.5f * widthBoost
                frame[0] = (m + side + delayedR * crossfeed).coerceIn(-1f, 1f)
                frame[1] = (m - side + frame[0] * crossfeed).coerceIn(-1f, 1f)
            }

            if (revAmt >= 0.01f) {
                val tap1 = (revIdx - 1543 + revBufL.size) and (revBufL.size - 1)
                val tap2 = (revIdx - 2897 + revBufL.size) and (revBufL.size - 1)
                val wetL = (revBufL[tap1] * 0.6f + revBufR[tap2] * 0.4f)
                val wetR = (revBufR[tap1] * 0.6f + revBufL[tap2] * 0.4f)
                val fb = 0.35f + revAmt * 0.28f
                revBufL[revIdx] = (frame[0] + wetL * fb).coerceIn(-1f, 1f)
                if (channels >= 2) {
                    revBufR[revIdx] = (frame[1] + wetR * fb).coerceIn(-1f, 1f)
                }
                revIdx = (revIdx + 1) and (revBufL.size - 1)
                val mix = revAmt * 0.45f
                frame[0] = (frame[0] * (1f - mix * 0.4f) + wetL * mix).coerceIn(-1f, 1f)
                if (channels >= 2) {
                    frame[1] = (frame[1] * (1f - mix * 0.4f) + wetR * mix).coerceIn(-1f, 1f)
                }
            }

            if (limiterOn) {
                var peak = 0f
                for (ch in 0 until channels) peak = max(peak, kotlin.math.abs(frame[ch]))
                val desired = if (peak * limGain > LIMIT_CEILING) LIMIT_CEILING / peak else 1f
                limGain = if (desired < limGain) desired else limGain + (1f - limGain) * releaseCoef
                for (ch in 0 until channels) frame[ch] *= limGain
            }

            for (ch in 0 until channels) {
                val v = frame[ch].coerceIn(-1f, 1f)
                if (isFloat) out.putFloat(v) else out.putShort((v * 32767f).roundToInt().toShort())
            }
        }
        inputBuffer.position(inputBuffer.limit())
        out.flip()
    }

    companion object {
        const val MAX_CH = 8
        const val LIMIT_CEILING = 0.97f
        val BAND_FREQS = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 6000, 8000, 12000, 16000)
    }
}
