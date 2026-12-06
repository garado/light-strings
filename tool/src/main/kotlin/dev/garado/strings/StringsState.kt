package dev.garado.strings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NoteDisplay { SHARP, FLAT }

private val SHARP_NOTES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
private val FLAT_NOTES = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")

fun toDisplayNote(note: String, display: NoteDisplay): String {
    val idx = SHARP_NOTES.indexOf(note)
    if (idx == -1) return note
    return if (display == NoteDisplay.FLAT) FLAT_NOTES[idx] else note
}

data class PitchResult(
    val note: String,
    val octave: Int,
    val frequency: Float,
    val cents: Int,
)

const val MIN_REFERENCE_PITCH = 400
const val MAX_REFERENCE_PITCH = 480
private const val DEFAULT_REFERENCE_PITCH = 440

object StringsState {
    private val _pitchResult = MutableStateFlow<PitchResult?>(null)
    val pitchResult: StateFlow<PitchResult?> = _pitchResult.asStateFlow()

    private val _referencePitch = MutableStateFlow(DEFAULT_REFERENCE_PITCH)
    val referencePitch: StateFlow<Int> = _referencePitch.asStateFlow()

    private val _noteDisplay = MutableStateFlow(NoteDisplay.SHARP)
    val noteDisplay: StateFlow<NoteDisplay> = _noteDisplay.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(true)
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    private val _micPermissionGranted = MutableStateFlow(false)
    val micPermissionGranted: StateFlow<Boolean> = _micPermissionGranted.asStateFlow()

    fun setMicPermissionGranted(value: Boolean) {
        _micPermissionGranted.value = value
    }

    fun setPitchResult(value: PitchResult?) {
        _pitchResult.value = value
    }

    fun setReferencePitch(value: Int) {
        _referencePitch.value = value.coerceIn(MIN_REFERENCE_PITCH, MAX_REFERENCE_PITCH)
    }

    fun setNoteDisplay(value: NoteDisplay) {
        _noteDisplay.value = value
    }

    fun setHapticEnabled(value: Boolean) {
        _hapticEnabled.value = value
    }
}
