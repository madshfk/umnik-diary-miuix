package com.madshfk.diary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * Gradient blur strip along the top or bottom edge of the screen.
 * The blur is strongest at the very edge and fades to nothing toward the center.
 * The strip is purely visual: it has no pointer input, so taps and scrolls pass through.
 */
@Composable
fun EdgeBlurStrip(
    hazeState: HazeState,
    isTop: Boolean,
    heightPx: Int,
    blurStrength: Float,
    quickMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (heightPx <= 0) return
    val heightDp = with(LocalDensity.current) { heightPx.toDp() }
    val clamped = blurStrength.coerceIn(0f, 1f)
    val surface = MaterialTheme.colorScheme.surface

    if (quickMode) {
        val colors = if (isTop) {
            listOf(surface.copy(alpha = 0.45f), Color.Transparent)
        } else {
            listOf(Color.Transparent, surface.copy(alpha = 0.45f))
        }
        Box(
            modifier
                .fillMaxWidth()
                .height(heightDp)
                .background(Brush.verticalGradient(colors))
        )
        return
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(heightDp)
            .hazeChild(state = hazeState) {
                blurRadius = (4f + 26f * clamped).dp
                backgroundColor = Color.Transparent
                tints = listOf(HazeTint(surface.copy(alpha = 0.10f + 0.20f * clamped)))
                fallbackTint = HazeTint(surface.copy(alpha = 0.82f))
                noiseFactor = 0.03f
                progressive = if (isTop) {
                    HazeProgressive.verticalGradient(
                        startY = 0f,
                        startIntensity = 1f,
                        endY = heightPx.toFloat(),
                        endIntensity = 0f
                    )
                } else {
                    HazeProgressive.verticalGradient(
                        startY = 0f,
                        startIntensity = 0f,
                        endY = heightPx.toFloat(),
                        endIntensity = 1f
                    )
                }
            }
    )
}
