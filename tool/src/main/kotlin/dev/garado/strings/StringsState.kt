package dev.garado.strings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NoteDisplay { SHARP, FLAT }

private val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

// use unicode symbols bc ascii ones don't display w/ a good size
private val SHARP_DISPLAY_NOTES = listOf("C", "C", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
private val FLAT_DISPLAY_NOTES = listOf("C", "D♭", "D", "E♭", "E", "F", "G♭", "G", "A♭", "A", "B♭", "B")

fun toDisplayNote(note: String, display: NoteDisplay): String {
    val idx = NOTE_NAMES.indexOf(note)
    if (idx == -1) return note
    return if (display == NoteDisplay.FLAT) FLAT_DISPLAY_NOTES[idx] else SHARP_DISPLAY_NOTES[idx]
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

    private val _micPermissionChecked = MutableStateFlow(false)
    val micPermissionChecked: StateFlow<Boolean> = _micPermissionChecked.asStateFlow()

    fun setMicPermissionGranted(value: Boolean) {
        _micPermissionGranted.value = value
        _micPermissionChecked.value = true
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
