package com.madshfk.diary.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioSwitch

/** Короткая вибрация нажатия с силой 0..1 (амплитуда 1..255). */
fun performTapHaptic(context: Context, enabled: Boolean, strength: Float) {
    if (!enabled || strength <= 0f) return
    val s = strength.coerceIn(0f, 1f)
    runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            val amp = (s * 255f).toInt().coerceIn(1, 255)
            val duration = (6f + 18f * s).toLong().coerceIn(4L, 30L)
            vibrator.vibrate(VibrationEffect.createOneShot(duration, amp))
        }
    }
}

@Composable
fun rememberTapHaptic(): () -> Unit {
    val context = LocalContext.current
    val appearance = LocalAppearance.current
    return remember(context, appearance.hapticsEnabled, appearance.hapticStrength) {
        { performTapHaptic(context, appearance.hapticsEnabled, appearance.hapticStrength) }
    }
}

@Composable
fun DiaryFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    val tap = rememberTapHaptic()
    val appearance = LocalAppearance.current
    if (useGlasmioGlass(appearance)) {
        GlasmioButton(
            onClick = {
                tap()
                onClick()
            },
            modifier = modifier,
            size = GlasmioButtonSize.Small,
            emphasis = if (selected) GlassEmphasis.Prominent else GlassEmphasis.Regular
        ) {
            label()
        }
        return
    }
    FilterChip(
        selected = selected,
        onClick = {
            tap()
            onClick()
        },
        label = label,
        modifier = modifier,
        shape = shape
    )
}

@Composable
fun DiarySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    val tap = rememberTapHaptic()
    var lastStep by remember { mutableIntStateOf(-1) }
    if (useGlasmioGlass(LocalAppearance.current)) {
        GlasmioSlider(
            value = value,
            onValueChange = { v ->
                val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
                val step = (((v - valueRange.start) / span) * 28f).toInt()
                if (step != lastStep) {
                    lastStep = step
                    tap()
                }
                onValueChange(v)
            },
            modifier = modifier,
            valueRange = valueRange,
            enabled = enabled
        )
        return
    }
    Slider(
        value = value,
        onValueChange = { v ->
            val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
            val step = (((v - valueRange.start) / span) * 28f).toInt()
            if (step != lastStep) {
                lastStep = step
                tap()
            }
            onValueChange(v)
        },
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange
    )
}

/** Переключатель с виброоткликом: Miuix Switch или Glasmio Switch. */
@Composable
fun DiarySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tap = rememberTapHaptic()
    val appearance = LocalAppearance.current
    if (useGlasmioGlass(appearance)) {
        GlasmioSwitch(
            checked = checked,
            onCheckedChange = { value ->
                if (enabled) tap()
                onCheckedChange(value)
            },
            modifier = modifier,
            enabled = enabled
        )
    } else if (isGlasmioDesign(appearance)) {
        androidx.compose.material3.Switch(
            checked = checked,
            onCheckedChange = { value ->
                if (enabled) tap()
                onCheckedChange(value)
            },
            modifier = modifier,
            enabled = enabled
        )
    } else {
        top.yukonga.miuix.kmp.basic.Switch(
            checked = checked,
            onCheckedChange = { value ->
                if (enabled) tap()
                onCheckedChange(value)
            },
            modifier = modifier,
            enabled = enabled,
            colors = top.yukonga.miuix.kmp.basic.SwitchDefaults.switchColors(
                checkedThumbColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onPrimary,
                uncheckedThumbColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onSurface,
                checkedTrackColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.primary,
                uncheckedTrackColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.32f),
                disabledCheckedThumbColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.disabledOnPrimary,
                disabledUncheckedThumbColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.disabledOnSecondary,
                disabledCheckedTrackColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.disabledPrimary,
                disabledUncheckedTrackColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.disabledSecondary
            )
        )
    }
}
