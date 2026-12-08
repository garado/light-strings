package dev.garado.strings

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.rememberPermissionRequestLauncher
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcon
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextField
import com.thelightphone.sdk.ui.LightTextFieldUnderlineStyle
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.lightClickable
import kotlinx.coroutines.launch

private data class ToggleRow(val label: String, val enabled: Boolean, val onClick: () -> Unit)

class SettingsViewModel : LightViewModel<Unit>() {
    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        viewModelScope.launch { refreshMicPermissionState() }
    }
}

class SettingsScreen(sealedActivity: SealedLightActivity) : LightScreen<Unit, SettingsViewModel>(sealedActivity) {

    override val viewModelClass: Class<SettingsViewModel>
        get() = SettingsViewModel::class.java

    override fun createViewModel(): SettingsViewModel = SettingsViewModel()

    @Composable
    override fun Content() {
        val referencePitch by StringsState.referencePitch.collectAsState()
        val noteDisplay by StringsState.noteDisplay.collectAsState()
        val hapticEnabled by StringsState.hapticEnabled.collectAsState()
        val micPermissionGranted by StringsState.micPermissionGranted.collectAsState()
        val themeColors by LightThemeController.colors.collectAsState()
        val coroutineScope = rememberCoroutineScope()
        val permissionLauncher = rememberPermissionRequestLauncher(Manifest.permission.RECORD_AUDIO)

        val toggleRows = listOf(
            ToggleRow(
                label = "Use Flats",
                enabled = noteDisplay == NoteDisplay.FLAT,
                onClick = {
                    val new = if (noteDisplay == NoteDisplay.FLAT) NoteDisplay.SHARP else NoteDisplay.FLAT
                    StringsState.setNoteDisplay(new)
                    coroutineScope.launch { StringsPreferences.setNoteDisplay(lightContext.dataStore, new) }
                },
            ),
            ToggleRow(
                label = "In-Tune Haptic",
                enabled = hapticEnabled,
                onClick = {
                    val new = !hapticEnabled
                    StringsState.setHapticEnabled(new)
                    coroutineScope.launch { StringsPreferences.setHapticEnabled(lightContext.dataStore, new) }
                },
            ),
        )

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                LightTopBar(center = LightTopBarCenter.Text("Settings (v${BuildConfig.VERSION_NAME})"))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 32.dp),
                ) {
                    item {
                        LightTextField(
                            label = "Microphone Access",
                            value = if (micPermissionGranted) "Granted" else "Denied (tap to allow)",
                            placeholder = "",
                            onClick = { if (!micPermissionGranted) permissionLauncher?.launch() },
                            underlineStyleOverrides = LightTextFieldUnderlineStyle(thickness = 0.dp),
                        )
                    }
                    item {
                        LightTextField(
                            label = "Reference Pitch",
                            value = if (referencePitch == 440) "A440" else "Custom (A$referencePitch)",
                            placeholder = "A440",
                            onClick = { navigateTo(::CalibrationScreen) },
                            underlineStyleOverrides = LightTextFieldUnderlineStyle(thickness = 0.dp),
                        )
                    }
                    items(toggleRows) { row -> ToggleSettingRow(row) }
                }

                LightBottomBar(
                    items = listOf(
                        LightBarButton.LightIcon(
                            icon = LightIcons.MICROPHONE,
                            contentDescription = "Tuner",
                            onClick = { goBack() },
                        ),
                        LightBarButton.LightIcon(
                            icon = LightIcons.SETTINGS,
                            contentDescription = "Settings",
                            onClick = {},
                        ),
                    ),
                )
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(row: ToggleRow) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = row.onClick)
            .padding(vertical = 8.dp),
    ) {
        LightIcon(
            icon = if (row.enabled) LightIcons.TOGGLE_STATE_ON else LightIcons.TOGGLE_STATE_OFF,
            modifier = Modifier.padding(end = 16.dp),
        )
        LightText(text = row.label, variant = LightTextVariant.Copy)
    }
}
