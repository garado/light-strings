package dev.garado.strings

import kotlin.math.log2
import kotlin.math.round

private val NOTE_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

private const val SILENCE_ENERGY_THRESHOLD = 0.0002
private const val ABSOLUTE_THRESHOLD = 0.25
private const val FALLBACK_THRESHOLD = 0.6

object PitchDetector {

    /**
     * YIN pitch detection algorithm
     * de Cheveigné & Kawahara (2002): https://doi.org/10.1121/1.1458024
     *
     * @return the detected frequency in Hz, or -1.0 if [buffer] is too quiet or no confident pitch
     * could be found
     */
    fun detectFrequency(buffer: FloatArray, sampleRate: Int): Double {
        var energy = 0.0
        for (s in buffer) energy += s * s
        if (energy / buffer.size < SILENCE_ENERGY_THRESHOLD) return -1.0

        val window = buffer.size / 2
        val minLag = sampleRate / 2000
        val maxLag = minOf(window - 1, sampleRate / 50 + 1)

        val diff = DoubleArray(maxLag + 1)
        for (tau in 1..maxLag) {
            var sum = 0.0
            for (j in 0 until window) {
                val d = (buffer[j] - buffer[j + tau]).toDouble()
                sum += d * d
            }
            diff[tau] = sum
        }

        val cmnd = DoubleArray(maxLag + 1)
        cmnd[0] = 1.0
        var running = 0.0
        for (tau in 1..maxLag) {
            running += diff[tau]
            cmnd[tau] = if (running > 0) (diff[tau] * tau) / running else 0.0
        }

        for (tau in minLag..maxLag) {
            if (cmnd[tau] < ABSOLUTE_THRESHOLD) {
                var t = tau
                while (t + 1 <= maxLag && diff[t + 1] < diff[t]) t++
                return sampleRate.toDouble() / parabolicInterp(diff, t, maxLag)
            }
        }

        var minVal = Double.MAX_VALUE
        var minTau = minLag
        for (tau in minLag..maxLag) {
            if (cmnd[tau] < minVal) {
                minVal = cmnd[tau]
                minTau = tau
            }
        }
        if (minVal > FALLBACK_THRESHOLD) return -1.0
        return sampleRate.toDouble() / parabolicInterp(diff, minTau, maxLag)
    }

    private fun parabolicInterp(arr: DoubleArray, tau: Int, max: Int): Double {
        if (tau <= 0 || tau >= max) return tau.toDouble()
        val a = arr[tau - 1]
        val b = arr[tau]
        val c = arr[tau + 1]
        val denom = a - 2 * b + c
        return if (denom == 0.0) tau.toDouble() else tau + (a - c) / (2 * denom)
    }

    /** Converts [frequency] to a [PitchResult], relative to [referencePitch] (A4, in Hz). */
    fun toPitchResult(frequency: Double, referencePitch: Int): PitchResult {
        val midi = 12 * log2(frequency / referencePitch) + 69
        val rounded = round(midi).toInt()
        val cents = round((midi - rounded) * 100).toInt()
        val octave = rounded / 12 - 1
        val noteIndex = ((rounded % 12) + 12) % 12
        return PitchResult(
            note = NOTE_NAMES[noteIndex],
            octave = octave,
            frequency = frequency.toFloat(),
            cents = cents,
        )
    }
}
