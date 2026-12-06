package dev.garado.strings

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcon
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.lightClickable

private sealed interface SettingsRow {
    data class Navigation(val label: String, val value: String, val onClick: () -> Unit) : SettingsRow
    data class Toggle(val label: String, val enabled: Boolean, val onClick: () -> Unit) : SettingsRow
}

class SettingsScreen(sealedActivity: SealedLightActivity) : SimpleLightScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val referencePitch by StringsState.referencePitch.collectAsState()
        val noteDisplay by StringsState.noteDisplay.collectAsState()
        val hapticEnabled by StringsState.hapticEnabled.collectAsState()
        val themeColors by LightThemeController.colors.collectAsState()

        val rows = listOf<SettingsRow>(
            SettingsRow.Navigation(
                label = "Reference Pitch",
                value = if (referencePitch == 440) "A440" else "Custom (A$referencePitch)",
                onClick = { navigateTo(::CalibrationScreen) },
            ),
            SettingsRow.Toggle(
                label = "Use Flats",
                enabled = noteDisplay == NoteDisplay.FLAT,
                onClick = {
                    StringsState.setNoteDisplay(
                        if (noteDisplay == NoteDisplay.FLAT) NoteDisplay.SHARP else NoteDisplay.FLAT,
                    )
                },
            ),
            SettingsRow.Toggle(
                label = "In-Tune Haptic",
                enabled = hapticEnabled,
                onClick = { StringsState.setHapticEnabled(!hapticEnabled) },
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
                    items(rows) { row ->
                        when (row) {
                            is SettingsRow.Toggle -> ToggleRow(row)
                            is SettingsRow.Navigation -> NavigationRow(row)
                        }
                    }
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
private fun ToggleRow(row: SettingsRow.Toggle) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = row.onClick)
            .padding(vertical = 12.dp),
    ) {
        LightIcon(
            icon = if (row.enabled) LightIcons.TOGGLE_STATE_ON else LightIcons.TOGGLE_STATE_OFF,
            modifier = Modifier.padding(end = 16.dp),
        )
        LightText(text = row.label, variant = LightTextVariant.Copy)
    }
}

@Composable
private fun NavigationRow(row: SettingsRow.Navigation) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = row.onClick)
            .padding(vertical = 12.dp),
    ) {
        LightText(text = row.label, variant = LightTextVariant.Copy, modifier = Modifier.weight(1f))
        if (row.value.isNotEmpty()) {
            LightText(
                text = row.value,
                variant = LightTextVariant.Fine,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        LightIcon(icon = LightIcons.ARROW_RIGHT)
    }
}
