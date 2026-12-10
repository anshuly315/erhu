package com.maxrave.media3.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.maxrave.domain.data.player.SoundTuning
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val PCM16_MIN = -32_768.0
private const val PCM16_MAX = 32_767.0

/** The limiter holds peaks to −0.3 dBFS. */
private const val LIMIT_CEILING = PCM16_MAX * 0.966

/** How fast the limiter lets go after a peak. */
private const val LIMIT_RELEASE_MS = 120.0

/**
 * Tone (bass and treble shelves), balance, stereo width and a peak limiter, in one pass.
 *
 * Sits right after [EqualizerAudioProcessor] and follows its rules: PCM 16-bit only, the setting
 * is read on every buffer and compared by identity, a neutral setting copies the buffer straight
 * through, and filter history survives a change so moving a slider mid-song does not click.
 *
 * The shelves are the Audio EQ Cookbook's low and high shelf with S = 1. Width works on mid/side:
 * side × width, so 0 folds to mono and 2 doubles the stereo spread. Balance only ever turns one
 * side DOWN, never the other up, so it cannot clip. The limiter has no look-ahead: it takes the
 * gain down at once on a peak over the ceiling and lets it back up over [LIMIT_RELEASE_MS], which
 * keeps a +12 dB bass boost from turning into hard clipping.
 */
@UnstableApi
class SoundTuningAudioProcessor(
    private val tuning: () -> SoundTuning,
) : BaseAudioProcessor() {
    private var sampleRate = 0
    private var channelCount = 0
    private var applied: SoundTuning? = null
    private var bypass = true

    // b0, b1, b2, a1, a2 for the bass shelf then the treble shelf.
    private val coefficients = DoubleArray(10)

    // x1, x2, y1, y2 per shelf per channel.
    private var state = DoubleArray(0)
    private var shelves = false

    private var sideGain = 1.0
    private var leftGain = 1.0
    private var rightGain = 1.0
    private var limiter = false
    private var limiterGain = 1.0
    private var releaseCoef = 0.0

    private var frame = DoubleArray(0)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) return AudioProcessor.AudioFormat.NOT_SET
        sampleRate = inputAudioFormat.sampleRate
        channelCount = inputAudioFormat.channelCount
        state = DoubleArray(2 * 4 * channelCount)
        frame = DoubleArray(channelCount)
        releaseCoef = exp(-1.0 / (LIMIT_RELEASE_MS / 1000.0 * sampleRate))
        applied = null
        return inputAudioFormat
    }

    override fun onFlush() {
        state.fill(0.0)
        limiterGain = 1.0
    }

    override fun onReset() {
        state = DoubleArray(0)
        frame = DoubleArray(0)
        applied = null
        sampleRate = 0
        channelCount = 0
        bypass = true
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val output = replaceOutputBuffer(remaining)
        sync()
        if (bypass || channelCount == 0) {
            output.put(inputBuffer)
            output.flip()
            return
        }
        inputBuffer.order(ByteOrder.nativeOrder())
        val bytesPerFrame = 2 * channelCount
        while (inputBuffer.remaining() >= bytesPerFrame) {
            for (c in 0 until channelCount) {
                var x = inputBuffer.short.toDouble()
                if (shelves) x = shelve(x, c)
                frame[c] = x
            }
            if (channelCount == 2) {
                val mid = (frame[0] + frame[1]) * 0.5
                val side = (frame[0] - frame[1]) * 0.5 * sideGain
                frame[0] = (mid + side) * leftGain
                frame[1] = (mid - side) * rightGain
            }
            if (limiter) {
                var peak = 0.0
                for (c in 0 until channelCount) peak = maxOf(peak, abs(frame[c]))
                val target = if (peak * limiterGain > LIMIT_CEILING) LIMIT_CEILING / peak else 1.0
                limiterGain =
                    if (target < limiterGain) target else target - (target - limiterGain) * releaseCoef
                for (c in 0 until channelCount) frame[c] *= limiterGain
            }
            for (c in 0 until channelCount) {
                output.putShort(frame[c].coerceIn(PCM16_MIN, PCM16_MAX).toInt().toShort())
            }
        }
        while (inputBuffer.hasRemaining()) output.put(inputBuffer.get())
        output.flip()
    }

    private fun sync() {
        val next = tuning()
        if (next === applied) return
        applied = next
        if (sampleRate <= 0 || channelCount <= 0 || next.isNeutral) {
            if (!bypass) state.fill(0.0)
            bypass = true
            return
        }
        val nyquist = sampleRate / 2.0
        val treble = if (SoundTuning.TREBLE_HZ < nyquist) next.trebleDb.toDouble() else 0.0
        shelves = next.bassDb != 0f || treble != 0.0
        writeShelf(0, SoundTuning.BASS_HZ, next.bassDb.toDouble(), low = true)
        writeShelf(5, SoundTuning.TREBLE_HZ.coerceAtMost(nyquist * 0.9), treble, low = false)
        sideGain = next.width.toDouble()
        leftGain = if (next.balance > 0f) 1.0 - next.balance else 1.0
        rightGain = if (next.balance < 0f) 1.0 + next.balance else 1.0
        if (!limiter && next.limiter) limiterGain = 1.0
        limiter = next.limiter
        bypass = false
    }

    /** Cookbook shelving filter with shelf slope S = 1. */
    private fun writeShelf(
        offset: Int,
        f0: Double,
        gainDb: Double,
        low: Boolean,
    ) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * f0 / sampleRate
        val cosW = cos(w0)
        val alpha = sin(w0) / 2.0 * sqrt(2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        val b0: Double
        val b1: Double
        val b2: Double
        val a0: Double
        val a1: Double
        val a2: Double
        if (low) {
            b0 = a * ((a + 1) - (a - 1) * cosW + twoSqrtAAlpha)
            b1 = 2 * a * ((a - 1) - (a + 1) * cosW)
            b2 = a * ((a + 1) - (a - 1) * cosW - twoSqrtAAlpha)
            a0 = (a + 1) + (a - 1) * cosW + twoSqrtAAlpha
            a1 = -2 * ((a - 1) + (a + 1) * cosW)
            a2 = (a + 1) + (a - 1) * cosW - twoSqrtAAlpha
        } else {
            b0 = a * ((a + 1) + (a - 1) * cosW + twoSqrtAAlpha)
            b1 = -2 * a * ((a - 1) + (a + 1) * cosW)
            b2 = a * ((a + 1) + (a - 1) * cosW - twoSqrtAAlpha)
            a0 = (a + 1) - (a - 1) * cosW + twoSqrtAAlpha
            a1 = 2 * ((a - 1) - (a + 1) * cosW)
            a2 = (a + 1) - (a - 1) * cosW - twoSqrtAAlpha
        }
        coefficients[offset] = b0 / a0
        coefficients[offset + 1] = b1 / a0
        coefficients[offset + 2] = b2 / a0
        coefficients[offset + 3] = a1 / a0
        coefficients[offset + 4] = a2 / a0
    }

    private fun shelve(
        input: Double,
        channel: Int,
    ): Double {
        var sample = input
        var s = channel * 8
        var c = 0
        repeat(2) {
            val x1 = state[s]
            val x2 = state[s + 1]
            val y1 = state[s + 2]
            val y2 = state[s + 3]
            val out =
                coefficients[c] * sample + coefficients[c + 1] * x1 + coefficients[c + 2] * x2 -
                    coefficients[c + 3] * y1 - coefficients[c + 4] * y2
            state[s] = sample
            state[s + 1] = x1
            state[s + 2] = out
            state[s + 3] = y1
            sample = out
            s += 4
            c += 5
        }
        return sample
    }
}
