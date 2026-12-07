package dev.garado.strings

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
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
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.verticalGridUnitsAsDp
import kotlin.math.abs
import kotlinx.coroutines.launch

private const val IN_TUNE_THRESHOLD_CENTS = 5
private const val BIG_NOTE_TEXT_SCALE = 1.3f

// make the big note display bigger than the maximum sdk font size
private fun Modifier.scaledLayoutSize(scale: Float) = this.layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val width = (placeable.width * scale).roundToInt()
    val height = (placeable.height * scale).roundToInt()
    layout(width, height) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

// every element on the main screen has a fixed position
private const val BIG_NOTE_TOP_OFFSET = 4.6f
private const val HZ_DISPLAY_TOP_OFFSET = 14f
private const val REFERENCE_PITCH_TOP_OFFSET = 16.5f
private const val TUNER_GAUGE_BOTTOM_OFFSET = 8f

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
        val micPermissionChecked by StringsState.micPermissionChecked.collectAsState()
        val pitchResult by StringsState.pitchResult.collectAsState()
        val referencePitch by StringsState.referencePitch.collectAsState()
        val noteDisplay by StringsState.noteDisplay.collectAsState()
        val hapticEnabled by StringsState.hapticEnabled.collectAsState()
        val themeColors by LightThemeController.colors.collectAsState()
        val permissionLauncher = rememberPermissionRequestLauncher(Manifest.permission.RECORD_AUDIO)
        var wasInTune by remember { mutableStateOf(false) }
        var preferencesLoaded by remember { mutableStateOf(false) }

        // trigger haptic the moment that pitch settles within the in-tune threshold
        LaunchedEffect(pitchResult, hapticEnabled) {
            val inTune = pitchResult != null && abs(pitchResult!!.cents) <= IN_TUNE_THRESHOLD_CENTS
            if (inTune && !wasInTune && hapticEnabled) sealedActivity.vibrator.click()
            wasInTune = inTune
        }

        LaunchedEffect(micPermissionChecked, micPermissionGranted) {
            if (micPermissionChecked && !micPermissionGranted) permissionLauncher?.launch()
        }

        // load persisted settings once, then persist after every change
        LaunchedEffect(Unit) {
            StringsPreferences.load(lightContext.dataStore)
            preferencesLoaded = true
        }
        LaunchedEffect(referencePitch, preferencesLoaded) {
            if (preferencesLoaded) StringsPreferences.setReferencePitch(lightContext.dataStore, referencePitch)
        }
        LaunchedEffect(noteDisplay, preferencesLoaded) {
            if (preferencesLoaded) StringsPreferences.setNoteDisplay(lightContext.dataStore, noteDisplay)
        }
        LaunchedEffect(hapticEnabled, preferencesLoaded) {
            if (preferencesLoaded) StringsPreferences.setHapticEnabled(lightContext.dataStore, hapticEnabled)
        }

        LightTheme(colors = themeColors) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                // big note
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = BIG_NOTE_TOP_OFFSET.verticalGridUnitsAsDp()),
                ) {
                    val displayNote = pitchResult?.let { toDisplayNote(it.note, noteDisplay) } ?: "─"
                    // Use smaller separate LightText for accidental
                    val noteLetter = displayNote.take(1)
                    val accidental = displayNote.drop(1)

                    Row(verticalAlignment = Alignment.Bottom) {
                        LightText(
                            text = noteLetter,
                            variant = LightTextVariant.Title,
                            modifier = Modifier.scaledLayoutSize(BIG_NOTE_TEXT_SCALE),
                        )
                        if (accidental.isNotEmpty()) {
                            LightText(
                                text = accidental,
                                variant = LightTextVariant.Heading,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }
                    if (pitchResult != null) {
                        LightText(
                            text = pitchResult!!.octave.toString(),
                            variant = LightTextVariant.Heading,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 14.dp),
                        )
                    }
                }

                // Hz display
                LightText(
                    text = pitchResult?.let { "%.1f Hz".format(it.frequency) } ?: "─",
                    variant = LightTextVariant.Copy,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = HZ_DISPLAY_TOP_OFFSET.verticalGridUnitsAsDp()),
                )

                // reference pitch
                LightText(
                    text = "A4 = $referencePitch Hz",
                    variant = LightTextVariant.Fine,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = REFERENCE_PITCH_TOP_OFFSET.verticalGridUnitsAsDp()),
                )

                // tuner gauge
                TunerGauge(
                    cents = pitchResult?.cents,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 32.dp)
                        .padding(bottom = TUNER_GAUGE_BOTTOM_OFFSET.gridUnitsAsDp()),
                )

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
