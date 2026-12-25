package com.madshfk.diary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Gradient blur strip along the top or bottom edge of the screen, built with Miuix
 * progressive backdrop blur. The blur is strongest at the very edge and fades to a
 * sharp, full-resolution image toward the middle. Purely visual: touches pass through.
 */
@Composable
fun EdgeBlurStrip(
    backdrop: Backdrop?,
    isTop: Boolean,
    heightPx: Int,
    blurStrength: Float,
    quickMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (heightPx <= 0) return
    val heightDp = with(LocalDensity.current) { heightPx.toDp() }
    val clamped = blurStrength.coerceIn(0f, 1f)
    val surface = MiuixTheme.colorScheme.surface
    val canBlur = !quickMode && backdrop != null && isRuntimeShaderSupported()

    if (!canBlur) {
        val colors = if (isTop) {
            listOf(surface.copy(alpha = 0.50f), Color.Transparent)
        } else {
            listOf(Color.Transparent, surface.copy(alpha = 0.50f))
        }
        Box(
            modifier
                .fillMaxWidth()
                .height(heightDp)
                .background(Brush.verticalGradient(colors))
        )
        return
    }

    val blurColors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(color = surface.copy(alpha = 0.14f + 0.34f * clamped))
        ),
        saturation = 1.12f
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(heightDp)
            .progressiveTextureBlur(
                backdrop = backdrop,
                shape = RectangleShape,
                blurRadius = 4f + 26f * clamped,
                gradient = if (isTop) ProgressiveBlur.Top else ProgressiveBlur.Bottom,
                colors = blurColors
            )
    )
}
