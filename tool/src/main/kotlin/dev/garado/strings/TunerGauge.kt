package dev.garado.strings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.thelightphone.sdk.ui.LightThemeTokens
import kotlin.math.abs
import kotlin.math.floor

private const val N_TICKS = 25
private const val IN_TUNE_CENTS = 5
private val TICK_WIDTH = 2.dp
private val MAX_TICK_HEIGHT = 40.dp
private val MIN_TICK_HEIGHT = 16.dp
private const val IDLE_OPACITY = 0.15f

private const val SPRING_STIFFNESS = 60f
private const val SPRING_DAMPING_RATIO = 0.52f

@Composable
fun TunerGauge(cents: Int?, modifier: Modifier = Modifier) {
    val tint = LightThemeTokens.colors.content
    val centerTick = (N_TICKS - 1) / 2f

    val target = when {
        cents == null -> centerTick
        abs(cents) <= IN_TUNE_CENTS -> centerTick + 0.001f
        else -> (cents + 50) / 100f * (N_TICKS - 1)
    }

    val animatedTick by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(
            dampingRatio = SPRING_DAMPING_RATIO,
            stiffness = SPRING_STIFFNESS,
        ),
        label = "tunerGaugeTick",
    )

    val activeTick = if (cents == null) null else animatedTick

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(MAX_TICK_HEIGHT),
    ) {
        val maxHeightPx = MAX_TICK_HEIGHT.toPx()
        val minHeightPx = MIN_TICK_HEIGHT.toPx()
        val strokePx = TICK_WIDTH.toPx()
        val tickSpacing = size.width / (N_TICKS - 1)
        val centerIndex = (N_TICKS - 1) / 2

        for (i in 0 until N_TICKS) {
            val tickHeight = if (i == centerIndex) maxHeightPx else minHeightPx
            val x = i * tickSpacing
            val top = (maxHeightPx - tickHeight) / 2f

            val opacity = if (activeTick == null) {
                IDLE_OPACITY
            } else when {
                i < activeTick -> 1f
                i < activeTick + 1 -> (activeTick - floor(activeTick)).coerceAtLeast(IDLE_OPACITY)
                else -> IDLE_OPACITY
            }

            drawLine(
                color = tint.copy(alpha = opacity),
                start = Offset(x, top),
                end = Offset(x, top + tickHeight),
                strokeWidth = strokePx,
            )
        }
    }
}
