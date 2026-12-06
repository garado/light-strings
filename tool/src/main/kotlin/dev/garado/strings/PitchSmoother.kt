package dev.garado.strings

private const val EMA_SMOOTHING = 0.3
private val OCTAVE_HALVE_RATIO = 1.8..2.2
private val OCTAVE_DOUBLE_RATIO = 0.45..0.55

/** EMA-smoothing + octave jump corrections */
class PitchSmoother {
    private var lastFrequency = 0.0
    private var lastNote: String? = null
    private var smoothedCents = 0.0

    fun reset() {
        lastFrequency = 0.0
        lastNote = null
        smoothedCents = 0.0
    }

    /** Takes a raw detected frequency in Hz (> 0) and returns a smoothed PitchResult */
    fun process(frequency: Double, referencePitch: Int): PitchResult {
        val corrected = correctOctave(frequency)
        lastFrequency = corrected

        val raw = PitchDetector.toPitchResult(corrected, referencePitch)
        smoothedCents = if (raw.note != lastNote) {
            raw.cents.toDouble()
        } else {
            smoothedCents * (1 - EMA_SMOOTHING) + raw.cents * EMA_SMOOTHING
        }
        lastNote = raw.note

        return raw.copy(cents = Math.round(smoothedCents).toInt())
    }

    // the new reading is roughly double or half the last one, it is probably a wrong octave, not a
    // real pitch change. ignore  it
    private fun correctOctave(frequency: Double): Double {
        if (lastFrequency <= 0) return frequency
        val ratio = frequency / lastFrequency
        return when {
            ratio in OCTAVE_HALVE_RATIO -> frequency / 2.0
            ratio in OCTAVE_DOUBLE_RATIO -> frequency * 2.0
            else -> frequency
        }
    }
}
