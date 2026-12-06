package dev.garado.strings

import com.thelightphone.sdk.audio.CaptureConfig
import com.thelightphone.sdk.audio.LightAudio
import com.thelightphone.sdk.audio.MicSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

private const val SAMPLE_RATE = 44_100
private const val BUFFER_FRAMES = 4096
private const val SILENCE_TIMEOUT_MS = 3_000L

/** Wires mic capture through [PitchDetector] and [PitchSmoother] into [StringsState]. */
class TunerEngine(audio: LightAudio) {
    private val capture = audio.newCapture(
        CaptureConfig(sampleRate = SAMPLE_RATE, bufferFrames = BUFFER_FRAMES, source = MicSource.Mic),
    )
    private val smoother = PitchSmoother()

    private var captureJob: Job? = null
    private var silenceJob: Job? = null

    fun start(scope: CoroutineScope) {
        if (captureJob?.isActive == true) return
        captureJob = capture.asFlow()
            .mapNotNull(::processBuffer)
            .flowOn(Dispatchers.Default)
            .catch { StringsState.setPitchResult(null) }
            .onEach { result ->
                StringsState.setPitchResult(result)
                silenceJob?.cancel()
                silenceJob = scope.launch {
                    delay(SILENCE_TIMEOUT_MS)
                    StringsState.setPitchResult(null)
                }
            }
            .launchIn(scope)
    }

    fun stop() {
        captureJob?.cancel()
        captureJob = null
        silenceJob?.cancel()
        silenceJob = null
        smoother.reset()
        StringsState.setPitchResult(null)
    }

    private fun processBuffer(samples: ShortArray): PitchResult? {
        val frequency = PitchDetector.detectFrequency(
            FloatArray(samples.size) { samples[it] / 32768f },
            SAMPLE_RATE,
        )
        if (frequency <= 0) return null
        return smoother.process(frequency, StringsState.referencePitch.value)
    }
}
