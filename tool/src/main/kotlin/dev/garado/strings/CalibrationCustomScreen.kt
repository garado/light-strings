package dev.garado.strings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.launch

private const val MAX_HZ_DIGITS = 3
private val INVALID_SUBMIT_BUZZ_DURATION = 150.milliseconds

class CalibrationCustomScreen(
    private val sealedActivity: SealedLightActivity,
) : SimpleLightScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val currentReferencePitch by StringsState.referencePitch.collectAsState()
        val themeColors by LightThemeController.colors.collectAsState()
        var draft by remember { mutableStateOf(currentReferencePitch.toString()) }
        var hasEdited by remember { mutableStateOf(false) }
        val coroutineScope = rememberCoroutineScope()

        fun submit() {
            val hz = draft.toIntOrNull()?.takeIf { it in MIN_REFERENCE_PITCH..MAX_REFERENCE_PITCH }
            if (hz == null) {
                sealedActivity.vibrator.vibrate(INVALID_SUBMIT_BUZZ_DURATION)
                return
            }
            StringsState.setReferencePitch(hz)
            coroutineScope.launch { StringsPreferences.setReferencePitch(lightContext.dataStore, hz) }
            // skip back past CalibrationScreen straight to Settings
            goBack()
            goBack()
        }

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                LightTopBar(center = LightTopBarCenter.Text("Custom Reference Pitch"))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LightText(
                        text = "$draft",
                        variant = LightTextVariant.Title,
                        align = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 4.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(2.dp)
                            .background(LightThemeTokens.colors.content),
                    )
                }

                NumericKeypad(
                    onDigit = { digit ->
                        if (!hasEdited) {
                            draft = digit
                            hasEdited = true
                        } else if (draft.length < MAX_HZ_DIGITS) {
                            draft += digit
                        }
                    },
                    onBackspace = {
                        hasEdited = true
                        draft = draft.dropLast(1)
                    },
                    onSubmit = { submit() },
                )
            }
        }
    }
}
