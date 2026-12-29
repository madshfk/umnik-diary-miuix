package com.madshfk.diary.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.PaddingValues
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
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.SwitchDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Короткая вибрация нажатия с силой 0..1.
 *
 * Раньше длительность была 6..30 мс с амплитудой до 255, и на части моторов такой
 * импульс просто не ощущался (особенно при силе 50% = 15 мс / 127). Теперь:
 *  - длительность 16..42 мс и амплитуда 150..255 при поддержке амплитуды;
 *  - если мотор не поддерживает амплитуду — системная амплитуда по умолчанию
 *    (createOneShot с ненулевой амплитудой на таких устройствах мог игнорироваться);
 *  - обязательная проверка hasVibrator().
 */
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
        if (vibrator == null || !vibrator.hasVibrator()) return
        val duration = (16f + 26f * s).toLong().coerceIn(12L, 48L)
        val effect = if (vibrator.hasAmplitudeControl()) {
            val amplitude = (150f + 105f * s).toInt().coerceIn(1, 255)
            VibrationEffect.createOneShot(duration, amplitude)
        } else {
            VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        vibrator.vibrate(effect)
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
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
) {
    val tap = rememberTapHaptic()
    val appearance = LocalAppearance.current
    if (useGlasmioGlass(appearance)) {
        GlasmioButton(
            onClick = {
                tap()
                onClick()
            },
            modifier = modifier.then(
                Modifier.quickGlass(
                    androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    appearance.quickMode
                )
            ),
            size = GlasmioButtonSize.Small,
            emphasis = if (selected) GlassEmphasis.Prominent else GlassEmphasis.Regular
        ) {
            label()
        }
        return
    }
    Button(
        onClick = {
            tap()
            onClick()
        },
        modifier = modifier,
        cornerRadius = 16.dp,
        minWidth = 48.dp,
        minHeight = 34.dp,
        colors = ButtonDefaults.buttonColors(
            color = if (selected) MiuixTheme.colorScheme.primary
            else MiuixTheme.colorScheme.secondaryVariant,
            contentColor = if (selected) MiuixTheme.colorScheme.onPrimary
            else MiuixTheme.colorScheme.onSecondaryVariant
        ),
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
    ) {
        label()
    }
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
        valueRange = valueRange,
        hapticEffect = SliderDefaults.SliderHapticEffect.None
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
        return
    }
    Switch(
        checked = checked,
        onCheckedChange = { value ->
            if (enabled) tap()
            onCheckedChange(value)
        },
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.switchColors(
            checkedThumbColor = MiuixTheme.colorScheme.onPrimary,
            uncheckedThumbColor = MiuixTheme.colorScheme.onSurface,
            checkedTrackColor = MiuixTheme.colorScheme.primary,
            uncheckedTrackColor = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.32f),
            disabledCheckedThumbColor = MiuixTheme.colorScheme.disabledOnPrimary,
            disabledUncheckedThumbColor = MiuixTheme.colorScheme.disabledOnSecondary,
            disabledCheckedTrackColor = MiuixTheme.colorScheme.disabledPrimary,
            disabledUncheckedTrackColor = MiuixTheme.colorScheme.disabledSecondary
        )
    )
}
