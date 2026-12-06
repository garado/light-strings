package dev.garado.strings

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.audio.DefaultLightAudio
import com.thelightphone.sdk.audio.LightAudio
import com.thelightphone.sdk.checkPermission
import com.thelightphone.sdk.rememberPermissionRequestLauncher
import com.thelightphone.sdk.shared.LightServiceMethod
import com.thelightphone.sdk.shared.asKotlinResult
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import kotlin.math.abs
import kotlinx.coroutines.launch

private const val IN_TUNE_THRESHOLD_CENTS = 5

class HomeViewModel(audio: LightAudio) : LightViewModel<Unit>() {
    private val engine = TunerEngine(audio)

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        viewModelScope.launch {
            refreshMicPermission()
            if (StringsState.micPermissionGranted.value) engine.start(viewModelScope)
        }
    }

    override fun onScreenHide(screen: SimpleLightScreen<Unit>) {
        engine.stop()
    }

    override fun onCleared() {
        engine.stop()
        super.onCleared()
    }

    private suspend fun refreshMicPermission() {
        val granted = checkPermission(Manifest.permission.RECORD_AUDIO).asKotlinResult
            .map { it.permissionResult == LightServiceMethod.GetPermission.Result.Granted }
            .getOrDefault(false)
        StringsState.setMicPermissionGranted(granted)
    }
}

@InitialScreen
class HomeScreen(
    private val sealedActivity: SealedLightActivity,
) : LightScreen<Unit, HomeViewModel>(sealedActivity) {

    override val viewModelClass: Class<HomeViewModel>
        get() = HomeViewModel::class.java

    override fun createViewModel(): HomeViewModel {
        return HomeViewModel(DefaultLightAudio(sealedActivity))
    }

    @Composable
    override fun Content() {
        val micPermissionGranted by StringsState.micPermissionGranted.collectAsState()
        val pitchResult by StringsState.pitchResult.collectAsState()
        val referencePitch by StringsState.referencePitch.collectAsState()
        val noteDisplay by StringsState.noteDisplay.collectAsState()
        val hapticEnabled by StringsState.hapticEnabled.collectAsState()
        val themeColors by LightThemeController.colors.collectAsState()
        val permissionLauncher = rememberPermissionRequestLauncher(Manifest.permission.RECORD_AUDIO)
        var wasInTune by remember { mutableStateOf(false) }

        // trigger haptic the moment pitch settles within the in-tune threshold
        LaunchedEffect(pitchResult, hapticEnabled) {
            val inTune = pitchResult != null && abs(pitchResult!!.cents) <= IN_TUNE_THRESHOLD_CENTS
            if (inTune && !wasInTune && hapticEnabled) sealedActivity.vibrator.click()
            wasInTune = inTune
        }

        LaunchedEffect(micPermissionGranted) {
            if (!micPermissionGranted) permissionLauncher?.launch()
        }

        LightTheme(colors = themeColors) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 16.dp),
                    ) {
                        LightText(
                            text = pitchResult?.let { toDisplayNote(it.note, noteDisplay) } ?: "─",
                            variant = LightTextVariant.Title,
                        )
                        if (pitchResult != null) {
                            LightText(
                                text = pitchResult!!.octave.toString(),
                                variant = LightTextVariant.Heading,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(bottom = 32.dp),
                    ) {
                        LightText(
                            text = pitchResult?.let { "%.1f Hz".format(it.frequency) } ?: "─",
                            variant = LightTextVariant.Copy,
                        )
                        LightText(
                            text = "A4 = $referencePitch Hz",
                            variant = LightTextVariant.Fine,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    TunerGauge(cents = pitchResult?.cents)
                }

                LightBottomBar(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    items = listOf(
                        LightBarButton.LightIcon(
                            icon = LightIcons.MICROPHONE,
                            contentDescription = "Tuner",
                            onClick = {},
                        ),
                        LightBarButton.LightIcon(
                            icon = LightIcons.SETTINGS,
                            contentDescription = "Settings",
                            onClick = { navigateTo(::SettingsScreen) },
                        ),
                    ),
                )
            }
        }
    }
}
