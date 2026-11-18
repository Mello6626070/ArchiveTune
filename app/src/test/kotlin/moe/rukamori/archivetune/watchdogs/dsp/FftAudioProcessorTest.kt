package moe.rukamori.archivetune.watchdogs.dsp

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

class FftAudioProcessorTest {
    @Test
    fun `PcmRingBuffer wraps around and reads latest samples in order`() {
        val ring = PcmRingBuffer(capacity = 8)
        for (i in 1..12) {
            ring.writeSample(i.toFloat())
        }

        val latest = FloatArray(6)
        ring.readLatest(latest)

        assertArrayEquals(
            floatArrayOf(7f, 8f, 9f, 10f, 11f, 12f),
            latest,
            1e-5f,
        )
    }

    @Test
    fun `FftMath peaks in low mid and high bands for 100Hz 1kHz and 8kHz sine waves`() {
        val sampleRate = 48_000
        val lowWave = generateSine(freqHz = 100f, sampleRate = sampleRate, count = FftMath.FFT_SIZE)
        val midWave = generateSine(freqHz = 1_000f, sampleRate = sampleRate, count = FftMath.FFT_SIZE)
        val highWave = generateSine(freqHz = 8_000f, sampleRate = sampleRate, count = FftMath.FFT_SIZE)

        val lowBands = FftMath.computeLogBands(lowWave, sampleRate)
        val midBands = FftMath.computeLogBands(midWave, sampleRate)
        val highBands = FftMath.computeLogBands(highWave, sampleRate)

        assertEquals(FftMath.BAND_COUNT, lowBands.size)
        val lowPeakIndex = lowBands.indices.maxByOrNull { lowBands[it] } ?: -1
        val midPeakIndex = midBands.indices.maxByOrNull { midBands[it] } ?: -1
        val highPeakIndex = highBands.indices.maxByOrNull { highBands[it] } ?: -1

        assertTrue("Expected low peak near low bands, got $lowPeakIndex", lowPeakIndex in 0..4)
        assertTrue("Expected mid peak near middle bands, got $midPeakIndex", midPeakIndex in 6..10)
        assertTrue("Expected high peak near high bands, got $highPeakIndex", highPeakIndex in 12..15)
        assertTrue(lowBands.all { it in 0f..1f })
    }

    @Test
    fun `FftAudioProcessor forwards PCM 16bit bytes unmodified and fills ring buffer`() {
        val ring = PcmRingBuffer(capacity = 1024)
        val processor = FftAudioProcessor(ring)
        val format = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)
        processor.configure(format)
        processor.flush()

        val sampleCount = 64
        val input = ByteBuffer.allocateDirect(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
        val expectedBytes = ByteArray(sampleCount * 2)
        for (i in 0 until sampleCount) {
            val s = (sin(2.0 * PI * 1000.0 * (i / 2) / 48_000.0) * 16_000.0).toInt().toShort()
            input.putShort(s)
        }
        input.flip()
        input.duplicate().get(expectedBytes)

        processor.queueInput(input)
        val output = processor.getOutput()
        val actualBytes = ByteArray(output.remaining())
        output.get(actualBytes)

        assertArrayEquals(expectedBytes, actualBytes)

        val captured = FloatArray(32)
        ring.readLatest(captured)
        assertTrue(captured.any { kotlin.math.abs(it) > 0.05f })
    }

    @Test
    fun `FftAudioProcessor forwards PCM float bytes unmodified and fills ring buffer`() {
        val ring = PcmRingBuffer(capacity = 1024)
        val processor = FftAudioProcessor(ring)
        val format = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT)
        processor.configure(format)
        processor.flush()

        val sampleCount = 64
        val input = ByteBuffer.allocateDirect(sampleCount * 4).order(ByteOrder.LITTLE_ENDIAN)
        val expectedBytes = ByteArray(sampleCount * 4)
        for (i in 0 until sampleCount) {
            val v = sin(2.0 * PI * 440.0 * (i / 2) / 48_000.0).toFloat() * 0.5f
            input.putFloat(v)
        }
        input.flip()
        input.duplicate().get(expectedBytes)

        processor.queueInput(input)
        val output = processor.getOutput()
        val actualBytes = ByteArray(output.remaining())
        output.get(actualBytes)

        assertArrayEquals(expectedBytes, actualBytes)

        val captured = FloatArray(32)
        ring.readLatest(captured)
        assertTrue(captured.any { kotlin.math.abs(it) > 0.05f })
    }

    @Test
    fun `FftAudioProcessor forwards PCM 24bit bytes unmodified and fills ring buffer`() {
        val ring = PcmRingBuffer(capacity = 1024)
        val processor = FftAudioProcessor(ring)
        val format = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_24BIT)
        processor.configure(format)
        processor.flush()

        val sampleCount = 64
        val input = ByteBuffer.allocateDirect(sampleCount * 3).order(ByteOrder.LITTLE_ENDIAN)
        val expectedBytes = ByteArray(sampleCount * 3)
        for (i in 0 until sampleCount) {
            val v = (sin(2.0 * PI * 1000.0 * (i / 2) / 48_000.0) * 4_000_000.0).toInt()
            input.put((v and 0xFF).toByte())
            input.put(((v shr 8) and 0xFF).toByte())
            input.put(((v shr 16) and 0xFF).toByte())
        }
        input.flip()
        input.duplicate().get(expectedBytes)

        processor.queueInput(input)
        val output = processor.getOutput()
        val actualBytes = ByteArray(output.remaining())
        output.get(actualBytes)

        assertArrayEquals(expectedBytes, actualBytes)

        val captured = FloatArray(32)
        ring.readLatest(captured)
        assertTrue(captured.any { kotlin.math.abs(it) > 0.05f })
    }

    private fun generateSine(
        freqHz: Float,
        sampleRate: Int,
        count: Int,
    ): FloatArray =
        FloatArray(count) { i ->
            sin(2.0 * PI * freqHz * i / sampleRate).toFloat() * 0.8f
        }
}
