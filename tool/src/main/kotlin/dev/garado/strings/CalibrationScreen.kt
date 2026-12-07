package dev.garado.strings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.lightClickable
import kotlinx.coroutines.launch

private val REFERENCE_PITCH_PRESETS = listOf(415, 440, 442, 443)

class CalibrationScreen(sealedActivity: SealedLightActivity) : SimpleLightScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val referencePitch by StringsState.referencePitch.collectAsState()
        val isCustomSelected = referencePitch !in REFERENCE_PITCH_PRESETS
        val coroutineScope = rememberCoroutineScope()

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                LightTopBar(
                    leftButton = LightBarButton.LightIcon(
                        icon = LightIcons.BACK,
                        onClick = { goBack() },
                        sizeUnits = 1.5f,
                    ),
                    center = LightTopBarCenter.Text("Reference Pitch"),
                )

                Column(modifier = Modifier.padding(horizontal = 32.dp)) {
                    REFERENCE_PITCH_PRESETS.forEach { hz ->
                        LightText(
                            text = "A$hz",
                            variant = LightTextVariant.Heading,
                            underline = referencePitch == hz,
                            modifier = Modifier
                                .lightClickable {
                                StringsState.setReferencePitch(hz)
                                coroutineScope.launch {
                                    StringsPreferences.setReferencePitch(lightContext.dataStore, hz)
                                }
                            }
                                .padding(vertical = 8.dp),
                        )
                    }
                    LightText(
                        text = "Custom",
                        variant = LightTextVariant.Heading,
                        underline = isCustomSelected,
                        modifier = Modifier
                            .lightClickable { navigateTo(::CalibrationCustomScreen) }
                            .padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
}
