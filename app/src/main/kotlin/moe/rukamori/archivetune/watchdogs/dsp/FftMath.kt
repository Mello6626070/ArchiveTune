package moe.rukamori.archivetune.watchdogs.dsp

import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

class PcmRingBuffer(
    val capacity: Int = DEFAULT_CAPACITY,
) {
    init {
        require(capacity > 0) { "Capacity must be positive" }
    }

    private val buffer = FloatArray(capacity)
    private val writeCount = AtomicLong(0L)

    fun writeSample(sample: Float) {
        val pos = writeCount.get()
        buffer[(pos % capacity).toInt()] = sample
        writeCount.lazySet(pos + 1L)
    }

    fun readLatest(destination: FloatArray) {
        val outCount = destination.size
        if (outCount == 0) return

        val totalWritten = writeCount.get()
        if (totalWritten <= 0L) {
            destination.fill(0f)
            return
        }

        val available = min(totalWritten, capacity.toLong()).toInt()
        val zeroPrefix = (outCount - available).coerceAtLeast(0)
        for (i in 0 until zeroPrefix) {
            destination[i] = 0f
        }

        val toCopy = min(outCount, available)
        val startLogical = totalWritten - toCopy
        val dstStart = outCount - toCopy
        for (i in 0 until toCopy) {
            val idx = ((startLogical + i) % capacity).toInt()
            destination[dstStart + i] = buffer[idx]
        }
    }

    fun clear() {
        buffer.fill(0f)
        writeCount.set(0L)
    }

    companion object {
        const val DEFAULT_CAPACITY = 4096
    }
}

object FftMath {
    const val FFT_SIZE = 1024
    const val BAND_COUNT = 16
    private const val MIN_FREQ_HZ = 31f
    private const val MAX_FREQ_HZ = 16_000f
    private const val FLOOR_DB = -60f

    private val hannWindow =
        FloatArray(FFT_SIZE) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
        }

    fun computeLogBands(
        pcmSamples: FloatArray,
        sampleRateHz: Int,
        bandCount: Int = BAND_COUNT,
    ): FloatArray {
        val real = FloatArray(FFT_SIZE)
        val imag = FloatArray(FFT_SIZE)
        val out = FloatArray(bandCount)
        computeLogBandsInto(
            pcmSamples = pcmSamples,
            sampleRateHz = sampleRateHz,
            realScratch = real,
            imagScratch = imag,
            outBands = out,
        )
        return out
    }

    fun computeLogBandsInto(
        pcmSamples: FloatArray,
        sampleRateHz: Int,
        realScratch: FloatArray,
        imagScratch: FloatArray,
        outBands: FloatArray,
    ) {
        require(realScratch.size >= FFT_SIZE && imagScratch.size >= FFT_SIZE)
        realScratch.fill(0f, 0, FFT_SIZE)
        imagScratch.fill(0f, 0, FFT_SIZE)

        val copyCount = min(pcmSamples.size, FFT_SIZE)
        val srcOffset = (pcmSamples.size - copyCount).coerceAtLeast(0)
        val dstOffset = FFT_SIZE - copyCount
        for (i in 0 until copyCount) {
            val idx = dstOffset + i
            realScratch[idx] = pcmSamples[srcOffset + i] * hannWindow[idx]
        }

        fftInPlace(realScratch, imagScratch, FFT_SIZE)

        val safeRate = sampleRateHz.coerceAtLeast(8_000).toFloat()
        val maxFreq = min(MAX_FREQ_HZ, safeRate * 0.48f)
        val nyquistBin = FFT_SIZE / 2 - 1
        val ratio = (maxFreq / MIN_FREQ_HZ).toDouble()
        val bandCount = outBands.size
        val invNorm = 2f / FFT_SIZE

        for (band in 0 until bandCount) {
            val fLow = (MIN_FREQ_HZ * ratio.pow(band.toDouble() / bandCount)).toFloat()
            val fHigh = (MIN_FREQ_HZ * ratio.pow((band + 1).toDouble() / bandCount)).toFloat()

            var binStart = floor(fLow * FFT_SIZE / safeRate).toInt().coerceIn(1, nyquistBin)
            var binEnd = ceil(fHigh * FFT_SIZE / safeRate).toInt().coerceIn(binStart, nyquistBin)
            if (binEnd < binStart) {
                binEnd = binStart
            }

            var peakMag = 0f
            for (bin in binStart..binEnd) {
                val mag = hypot(realScratch[bin], imagScratch[bin]) * invNorm
                if (mag > peakMag) {
                    peakMag = mag
                }
            }

            val db = 20f * log10(max(peakMag, 1e-6f))
            outBands[band] = ((db - FLOOR_DB) / -FLOOR_DB).coerceIn(0f, 1f)
        }
    }

    fun extractSmoothWaveform(
        pcmSamples: FloatArray,
        prevWaveform: FloatArray,
        outWaveform: FloatArray,
        smoothing: Float = 0.28f,
    ) {
        val count = outWaveform.size
        if (count == 0) return
        if (pcmSamples.size < 4) {
            for (i in 0 until count) {
                val prev = if (i < prevWaveform.size) prevWaveform[i] else 0f
                val next = prev * (1f - smoothing)
                outWaveform[i] = if (kotlin.math.abs(next) < 0.002f) 0f else next
            }
            return
        }

        val windowLen = (pcmSamples.size / 2).coerceAtLeast(count)
        val searchLimit = (pcmSamples.size - windowLen).coerceAtLeast(1)
        val hasPrevEnergy = prevWaveform.any { kotlin.math.abs(it) > 0.015f }

        var trigger = 0
        if (!hasPrevEnergy) {
            for (i in 0 until searchLimit) {
                if (pcmSamples[i] <= 0f && pcmSamples[i + 1] > 0f) {
                    trigger = i
                    break
                }
            }
        } else {
            var bestScore = Float.NEGATIVE_INFINITY
            var candidatesChecked = 0
            val coarseStep = (windowLen.toFloat() / 16f).coerceAtLeast(1f)
            for (i in 0 until searchLimit) {
                if (pcmSamples[i] <= 0f && pcmSamples[i + 1] > 0f) {
                    var score = 0f
                    for (k in 0 until 16) {
                        val pcmIdx = (i + (k * coarseStep).toInt()).coerceIn(0, pcmSamples.lastIndex)
                        val prevIdx = ((k * count) / 16).coerceIn(0, prevWaveform.lastIndex)
                        score += pcmSamples[pcmIdx] * prevWaveform[prevIdx]
                    }
                    if (score > bestScore) {
                        bestScore = score
                        trigger = i
                    }
                    candidatesChecked++
                    if (candidatesChecked >= 16) break
                }
            }
        }

        val step = windowLen.toFloat() / count
        val raw = FloatArray(count)
        for (i in 0 until count) {
            val start = (trigger + (i * step).toInt()).coerceIn(0, pcmSamples.lastIndex)
            val end = (trigger + ((i + 1) * step).toInt()).coerceIn(start + 1, pcmSamples.size)
            var sum = 0f
            for (s in start until end) {
                sum += pcmSamples[s]
            }
            raw[i] = (sum / (end - start)).coerceIn(-1f, 1f)
        }

        // 3-pass binomial low-pass removes high-frequency fuzz while preserving wave shape.
        val filtered = FloatArray(count)
        repeat(3) {
            for (i in 0 until count) {
                val left = raw[(i - 1).coerceAtLeast(0)]
                val center = raw[i]
                val right = raw[(i + 1).coerceAtMost(count - 1)]
                filtered[i] = left * 0.25f + center * 0.50f + right * 0.25f
            }
            filtered.copyInto(raw)
        }

        val alpha = smoothing.coerceIn(0f, 1f)
        for (i in 0 until count) {
            val prev = if (i < prevWaveform.size) prevWaveform[i] else 0f
            outWaveform[i] = (prev + (raw[i] - prev) * alpha).coerceIn(-1f, 1f)
        }
    }

    private fun fftInPlace(
        real: FloatArray,
        imag: FloatArray,
        n: Int,
    ) {
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while ((j and bit) != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tmpR = real[i]
                real[i] = real[j]
                real[j] = tmpR
                val tmpI = imag[i]
                imag[i] = imag[j]
                imag[j] = tmpI
            }
        }

        var len = 2
        while (len <= n) {
            val halfLen = len shr 1
            val angleStep = -2.0 * PI / len
            val wLenR = cos(angleStep).toFloat()
            val wLenI = sin(angleStep).toFloat()
            var start = 0
            while (start < n) {
                var wR = 1f
                var wI = 0f
                for (k in 0 until halfLen) {
                    val evenIdx = start + k
                    val oddIdx = evenIdx + halfLen
                    val tR = wR * real[oddIdx] - wI * imag[oddIdx]
                    val tI = wR * imag[oddIdx] + wI * real[oddIdx]
                    real[oddIdx] = real[evenIdx] - tR
                    imag[oddIdx] = imag[evenIdx] - tI
                    real[evenIdx] += tR
                    imag[evenIdx] += tI
                    val nextWR = wR * wLenR - wI * wLenI
                    wI = wR * wLenI + wI * wLenR
                    wR = nextWR
                }
                start += len
            }
            len = len shl 1
        }
    }
}
