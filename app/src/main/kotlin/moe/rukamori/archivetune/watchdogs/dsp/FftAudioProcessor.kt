package moe.rukamori.archivetune.watchdogs.dsp

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder

@OptIn(UnstableApi::class)
class FftAudioProcessor(
    private val ringBuffer: PcmRingBuffer = PcmRingBuffer(),
) : BaseAudioProcessor() {
    @Volatile
    var sampleRateHz: Int = DEFAULT_SAMPLE_RATE
        private set

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val supported =
            when (inputAudioFormat.encoding) {
                C.ENCODING_PCM_16BIT,
                C.ENCODING_PCM_24BIT,
                C.ENCODING_PCM_32BIT,
                C.ENCODING_PCM_FLOAT,
                -> inputAudioFormat.channelCount > 0 && inputAudioFormat.sampleRate > 0

                else -> false
            }
        if (!supported) {
            return AudioFormat.NOT_SET
        }
        sampleRateHz = inputAudioFormat.sampleRate
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        captureToRingBuffer(inputBuffer.duplicate())

        val outBuffer = replaceOutputBuffer(remaining)
        outBuffer.put(inputBuffer)
        outBuffer.flip()
    }

    override fun onFlush() {
        ringBuffer.clear()
    }

    override fun onReset() {
        ringBuffer.clear()
    }

    fun readLatestSamples(destination: FloatArray) {
        ringBuffer.readLatest(destination)
    }

    private fun captureToRingBuffer(readOnly: ByteBuffer) {
        readOnly.order(ByteOrder.LITTLE_ENDIAN)
        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                val frameBytes = channels * 2
                while (readOnly.remaining() >= frameBytes) {
                    var sum = 0f
                    for (ch in 0 until channels) {
                        sum += readOnly.short.toFloat() / 32768f
                    }
                    ringBuffer.writeSample((sum / channels).coerceIn(-1f, 1f))
                }
            }

            C.ENCODING_PCM_24BIT -> {
                val frameBytes = channels * 3
                while (readOnly.remaining() >= frameBytes) {
                    var sum = 0f
                    for (ch in 0 until channels) {
                        val b0 = readOnly.get().toInt() and 0xFF
                        val b1 = readOnly.get().toInt() and 0xFF
                        val b2 = readOnly.get().toInt()
                        val raw = (b2 shl 16) or (b1 shl 8) or b0
                        sum += raw.toFloat() / 8_388_608f
                    }
                    ringBuffer.writeSample((sum / channels).coerceIn(-1f, 1f))
                }
            }

            C.ENCODING_PCM_32BIT -> {
                val frameBytes = channels * 4
                while (readOnly.remaining() >= frameBytes) {
                    var sum = 0f
                    for (ch in 0 until channels) {
                        sum += (readOnly.int.toDouble() / 2_147_483_648.0).toFloat()
                    }
                    ringBuffer.writeSample((sum / channels).coerceIn(-1f, 1f))
                }
            }

            C.ENCODING_PCM_FLOAT -> {
                val frameBytes = channels * 4
                while (readOnly.remaining() >= frameBytes) {
                    var sum = 0f
                    for (ch in 0 until channels) {
                        sum += readOnly.float
                    }
                    ringBuffer.writeSample((sum / channels).coerceIn(-1f, 1f))
                }
            }
        }
    }

    companion object {
        const val DEFAULT_SAMPLE_RATE = 48_000
    }
}
