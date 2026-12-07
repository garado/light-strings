package dev.garado.strings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

private val REFERENCE_PITCH_KEY = intPreferencesKey("reference_pitch")
private val NOTE_DISPLAY_KEY = stringPreferencesKey("note_display")
private val HAPTIC_ENABLED_KEY = booleanPreferencesKey("haptic_enabled")

object StringsPreferences {

    suspend fun load(dataStore: DataStore<Preferences>) {
        val prefs = dataStore.data.first()
        prefs[REFERENCE_PITCH_KEY]?.let { StringsState.setReferencePitch(it) }
        prefs[NOTE_DISPLAY_KEY]
            ?.let { name -> NoteDisplay.entries.firstOrNull { it.name == name } }
            ?.let { StringsState.setNoteDisplay(it) }
        prefs[HAPTIC_ENABLED_KEY]?.let { StringsState.setHapticEnabled(it) }
    }

    suspend fun setReferencePitch(dataStore: DataStore<Preferences>, value: Int) {
        dataStore.edit { it[REFERENCE_PITCH_KEY] = value }
    }

    suspend fun setNoteDisplay(dataStore: DataStore<Preferences>, value: NoteDisplay) {
        dataStore.edit { it[NOTE_DISPLAY_KEY] = value.name }
    }

    suspend fun setHapticEnabled(dataStore: DataStore<Preferences>, value: Boolean) {
        dataStore.edit { it[HAPTIC_ENABLED_KEY] = value }
    }
}
