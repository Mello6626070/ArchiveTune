package moe.rukamori.archivetune.watchdogs.dsp

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class SpectrumDisplayMode(
    val label: String,
) {
    BARS("FFT"),
    WAVE("WAVE"),
    OFF("OFF"),
    ;

    fun next(): SpectrumDisplayMode =
        when (this) {
            BARS -> WAVE
            WAVE -> OFF
            OFF -> BARS
        }
}

class VisualizerFrame(
    val bands: FloatArray = FloatArray(FftMath.BAND_COUNT),
    val peaks: FloatArray = FloatArray(FftMath.BAND_COUNT),
    val waveform: FloatArray = FloatArray(WAVEFORM_POINTS),
) {
    companion object {
        const val WAVEFORM_POINTS = 96
        val Empty = VisualizerFrame()
    }
}

class VisualizerEngine(
    private val audioProcessor: FftAudioProcessor,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _frame = MutableStateFlow(VisualizerFrame.Empty)
    val frame: StateFlow<VisualizerFrame> = _frame.asStateFlow()

    @Volatile
    private var isPlaying = false

    @Volatile
    private var isVisible = false

    private var loopJob: Job? = null

    private val pcmScratch = FloatArray(FftMath.FFT_SIZE)
    private val realScratch = FloatArray(FftMath.FFT_SIZE)
    private val imagScratch = FloatArray(FftMath.FFT_SIZE)
    private val rawBands = FloatArray(FftMath.BAND_COUNT)
    private val smoothedBands = FloatArray(FftMath.BAND_COUNT)
    private val peakHold = FloatArray(FftMath.BAND_COUNT)

    fun setPlaying(playing: Boolean) {
        if (isPlaying == playing) return
        isPlaying = playing
        syncLoopState()
    }

    fun setVisible(visible: Boolean) {
        if (isVisible == visible) return
        isVisible = visible
        syncLoopState()
    }

    fun release() {
        loopJob?.cancel()
        loopJob = null
        scope.cancel()
    }

    @Synchronized
    private fun syncLoopState() {
        if (isVisible && isPlaying) {
            if (loopJob?.isActive != true) {
                loopJob = scope.launch { runLoop() }
            }
        } else if (!isVisible) {
            loopJob?.cancel()
            loopJob = null
            smoothedBands.fill(0f)
            peakHold.fill(0f)
            _frame.value = VisualizerFrame.Empty
        }
    }

    private suspend fun runLoop() {
        while (scope.isActive && isVisible) {
            val activeEnergy = stepFrame()
            if (!isPlaying && !activeEnergy) {
                _frame.value = VisualizerFrame.Empty
                break
            }
            delay(FRAME_INTERVAL_MS)
        }
    }

    private fun stepFrame(): Boolean {
        val waveOut = FloatArray(VisualizerFrame.WAVEFORM_POINTS)
        if (isPlaying) {
            audioProcessor.readLatestSamples(pcmScratch)
            FftMath.computeLogBandsInto(
                pcmSamples = pcmScratch,
                sampleRateHz = audioProcessor.sampleRateHz,
                realScratch = realScratch,
                imagScratch = imagScratch,
                outBands = rawBands,
            )

            val stride = (pcmScratch.size / VisualizerFrame.WAVEFORM_POINTS).coerceAtLeast(1)
            for (i in waveOut.indices) {
                waveOut[i] = pcmScratch[(i * stride).coerceAtMost(pcmScratch.lastIndex)]
            }
        } else {
            rawBands.fill(0f)
        }

        var hasEnergy = false
        for (i in 0 until FftMath.BAND_COUNT) {
            val target = rawBands[i]
            val current = smoothedBands[i]
            val next =
                if (target >= current) {
                    current + (target - current) * ATTACK_SMOOTHING
                } else {
                    (current * RELEASE_DECAY).let { if (it < 0.005f) 0f else it }
                }
            smoothedBands[i] = next
            val nextPeak =
                if (next >= peakHold[i]) {
                    next
                } else {
                    (peakHold[i] - PEAK_DROP_STEP).coerceAtLeast(0f)
                }
            peakHold[i] = nextPeak
            if (next > 0.005f || nextPeak > 0.005f) {
                hasEnergy = true
            }
        }

        _frame.value =
            VisualizerFrame(
                bands = smoothedBands.copyOf(),
                peaks = peakHold.copyOf(),
                waveform = waveOut,
            )
        return hasEnergy
    }

    companion object {
        private const val FRAME_INTERVAL_MS = 16L
        private const val ATTACK_SMOOTHING = 0.65f
        private const val RELEASE_DECAY = 0.80f
        private const val PEAK_DROP_STEP = 0.018f
    }
}
