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
