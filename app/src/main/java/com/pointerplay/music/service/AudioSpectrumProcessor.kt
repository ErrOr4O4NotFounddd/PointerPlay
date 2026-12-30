package com.pointerplay.music.service

import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

/**
 * Lightweight shared bus delivering real-time FFT spectrum bar magnitudes (0f..1f)
 * strictly while a visualizer UI consumer is subscribed (zero CPU overhead otherwise).
 */
object AudioVisualizerBus {
    const val BAR_COUNT = 26

    private val consumerCount = AtomicInteger(0)
    private val _spectrum = MutableStateFlow(FloatArray(BAR_COUNT))
    val spectrum: StateFlow<FloatArray> = _spectrum.asStateFlow()

    val hasActiveConsumer: Boolean
        get() = consumerCount.get() > 0

    fun registerConsumer() {
        consumerCount.incrementAndGet()
    }

    fun unregisterConsumer() {
        val next = consumerCount.decrementAndGet()
        if (next <= 0) {
            consumerCount.set(0)
            _spectrum.value = FloatArray(BAR_COUNT)
        }
    }

    internal fun publish(levels: FloatArray) {
        if (consumerCount.get() > 0) {
            _spectrum.value = levels
        }
    }

    internal fun clear() {
        _spectrum.value = FloatArray(BAR_COUNT)
    }
}

/**
 * Zero-permission Media3 [BaseAudioProcessor] that taps decoded PCM audio directly from ExoPlayer,
 * leaves the output stream bit-identical, and runs an allocation-free radix-2 FFT throttled to
 * ~40fps ONLY while [AudioVisualizerBus.hasActiveConsumer] is true.
 */
@OptIn(UnstableApi::class)
class AudioSpectrumProcessor : BaseAudioProcessor() {

    private var channelCount = 2
    private var sampleRate = 44_100
    private var encoding = C.ENCODING_PCM_16BIT

    private val windowSamples = FloatArray(FFT_SIZE)
    private val hannWindow = FloatArray(FFT_SIZE) { i ->
        (0.5 - 0.5 * cos(2.0 * PI * i / (FFT_SIZE - 1))).toFloat()
    }
    private val fftReal = FloatArray(FFT_SIZE)
    private val fftImag = FloatArray(FFT_SIZE)
    private val magnitudes = FloatArray(FFT_SIZE / 2)
    private val rawBands = FloatArray(AudioVisualizerBus.BAR_COUNT)
    private val smoothedBands = FloatArray(AudioVisualizerBus.BAR_COUNT)

    private var bandBinStarts = IntArray(AudioVisualizerBus.BAR_COUNT)
    private var bandBinEnds = IntArray(AudioVisualizerBus.BAR_COUNT)
    private var writePos = 0
    private var lastEmitMs = 0L

    init {
        rebuildBandBins(sampleRate)
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        encoding = inputAudioFormat.encoding
        rebuildBandBins(sampleRate)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val shouldAnalyze = AudioVisualizerBus.hasActiveConsumer &&
            (encoding == C.ENCODING_PCM_16BIT || encoding == C.ENCODING_PCM_FLOAT)

        if (shouldAnalyze) {
            val tapBuffer = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            analyzePcm(tapBuffer)
        }

        // Copy audio straight through untouched so playback quality & latency are unaffected.
        val output = replaceOutputBuffer(remaining)
        output.put(inputBuffer)
        output.flip()
    }

    override fun onFlush() {
        writePos = 0
        windowSamples.fill(0f)
        smoothedBands.fill(0f)
        lastEmitMs = 0L
        AudioVisualizerBus.clear()
    }

    override fun onReset() {
        writePos = 0
        windowSamples.fill(0f)
        smoothedBands.fill(0f)
        lastEmitMs = 0L
        AudioVisualizerBus.clear()
    }

    private fun analyzePcm(buffer: ByteBuffer) {
        val channels = channelCount
        if (encoding == C.ENCODING_PCM_16BIT) {
            val frameBytes = channels * 2
            while (buffer.remaining() >= frameBytes) {
                var sum = 0f
                for (c in 0 until channels) {
                    sum += buffer.short.toFloat() / 32768f
                }
                pushMonoSample(sum / channels)
            }
        } else {
            val frameBytes = channels * 4
            while (buffer.remaining() >= frameBytes) {
                var sum = 0f
                for (c in 0 until channels) {
                    sum += buffer.float.coerceIn(-1f, 1f)
                }
                pushMonoSample(sum / channels)
            }
        }

        val nowMs = SystemClock.elapsedRealtime()
        if (nowMs - lastEmitMs >= EMIT_INTERVAL_MS) {
            lastEmitMs = nowMs
            computeAndPublishSpectrum()
        }
    }

    private fun pushMonoSample(sample: Float) {
        windowSamples[writePos] = sample
        writePos += 1
        if (writePos >= FFT_SIZE) {
            writePos = 0
            val nowMs = SystemClock.elapsedRealtime()
            if (nowMs - lastEmitMs >= EMIT_INTERVAL_MS) {
                lastEmitMs = nowMs
                computeAndPublishSpectrum()
            }
        }
    }

    private fun computeAndPublishSpectrum() {
        // Fill real buffer in chronological order starting at writePos with Hann windowing.
        var readIdx = writePos
        for (i in 0 until FFT_SIZE) {
            fftReal[i] = windowSamples[readIdx] * hannWindow[i]
            fftImag[i] = 0f
            readIdx += 1
            if (readIdx >= FFT_SIZE) readIdx = 0
        }

        fftInPlace(fftReal, fftImag)

        val half = FFT_SIZE / 2
        val normScale = 2f / FFT_SIZE
        for (k in 1 until half) {
            magnitudes[k] = hypot(fftReal[k], fftImag[k]) * normScale
        }

        val count = AudioVisualizerBus.BAR_COUNT
        for (b in 0 until count) {
            val start = bandBinStarts[b]
            val end = bandBinEnds[b]
            var peak = 0f
            var energySum = 0f
            var bins = 0
            for (k in start..end) {
                val m = magnitudes[k]
                if (m > peak) peak = m
                energySum += m
                bins += 1
            }
            val avg = if (bins > 0) energySum / bins else 0f
            // Blend RMS-like average and bin peak for punchy kicks + articulate vocals.
            val combined = avg * 0.55f + peak * 0.45f
            // Gentle treble compensation so higher frequencies animate alongside bass.
            val tiltBoost = 1.0f + (b.toFloat() / count) * 2.15f
            val boosted = combined * tiltBoost * 2.4f
            // Soft log-style compression into 0f..1f so quiet & loud tracks both look lively.
            val perceptual = if (boosted <= 0.002f) {
                0f
            } else {
                (ln(1f + boosted * 7.5f) / ln(8.5f)).coerceIn(0f, 1f)
            }
            rawBands[b] = perceptual
        }

        // Slight spatial smoothing across immediate neighbors + fast attack / gravity decay.
        for (b in 0 until count) {
            val prev = if (b > 0) rawBands[b - 1] else rawBands[b]
            val next = if (b < count - 1) rawBands[b + 1] else rawBands[b]
            val target = (rawBands[b] * 0.76f + prev * 0.12f + next * 0.12f).coerceIn(0f, 1f)
            val current = smoothedBands[b]
            smoothedBands[b] = if (target > current) {
                current + (target - current) * ATTACK_FACTOR
            } else {
                (current - DECAY_STEP).coerceAtLeast(target * 0.85f).coerceAtLeast(0f)
            }
        }

        AudioVisualizerBus.publish(smoothedBands.copyOf())
    }

    private fun rebuildBandBins(rateHz: Int) {
        val count = AudioVisualizerBus.BAR_COUNT
        val starts = IntArray(count)
        val ends = IntArray(count)
        val nyquist = (rateHz * 0.5).coerceAtLeast(1000.0)
        val minFreq = 45.0
        val maxFreq = nyquist.coerceAtMost(15_500.0)
        val maxBin = (FFT_SIZE / 2) - 1
        val freqPerBin = rateHz.toDouble() / FFT_SIZE

        for (i in 0 until count) {
            val t0 = i.toDouble() / count
            val t1 = (i + 1).toDouble() / count
            val f0 = minFreq * (maxFreq / minFreq).pow(t0)
            val f1 = minFreq * (maxFreq / minFreq).pow(t1)
            val bin0 = (f0 / freqPerBin).toInt().coerceIn(1, maxBin)
            val bin1 = (f1 / freqPerBin).toInt().coerceIn(bin0, maxBin)
            starts[i] = bin0
            ends[i] = bin1
        }
        bandBinStarts = starts
        bandBinEnds = ends
    }

    /**
     * In-place iterative radix-2 Cooley-Tukey FFT (allocation-free).
     */
    private fun fftInPlace(real: FloatArray, imag: FloatArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imag[i]
                imag[i] = imag[j]
                imag[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val halfLen = len shr 1
            val angleStep = (-2.0 * PI / len)
            val wLenR = cos(angleStep).toFloat()
            val wLenI = sin(angleStep).toFloat()
            var start = 0
            while (start < n) {
                var wR = 1f
                var wI = 0f
                for (k in 0 until halfLen) {
                    val uIdx = start + k
                    val vIdx = uIdx + halfLen
                    val vR = real[vIdx] * wR - imag[vIdx] * wI
                    val vI = real[vIdx] * wI + imag[vIdx] * wR
                    real[vIdx] = real[uIdx] - vR
                    imag[vIdx] = imag[uIdx] - vI
                    real[uIdx] += vR
                    imag[uIdx] += vI
                    val nextWR = wR * wLenR - wI * wLenI
                    wI = wR * wLenI + wI * wLenR
                    wR = nextWR
                }
                start += len
            }
            len = len shl 1
        }
    }

    private companion object {
        const val FFT_SIZE = 512
        const val EMIT_INTERVAL_MS = 24L // ~41fps max
        const val ATTACK_FACTOR = 0.68f
        const val DECAY_STEP = 0.085f
    }
}
