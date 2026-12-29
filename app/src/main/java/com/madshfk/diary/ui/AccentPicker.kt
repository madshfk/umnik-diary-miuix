package com.madshfk.diary.ui

import top.yukonga.miuix.kmp.theme.MiuixTheme
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale

fun rgbToHsv(color: Color): Triple<Float, Float, Float> {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(color.toArgb(), hsv)
    return Triple(hsv[0].coerceIn(0f, 360f), hsv[1].coerceIn(0f, 1f), hsv[2].coerceIn(0f, 1f))
}

fun hsvToColor(hue: Float, sat: Float, value: Float): Color {
    val hsv = floatArrayOf(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f) * 100f, value.coerceIn(0f, 1f) * 100f)
    return Color(AndroidColor.HSVToColor(hsv))
}

fun colorToHex(color: Color): String =
    String.format(Locale.US, "#%06X", 0xFFFFFF and color.toArgb())

fun parseHexColor(raw: String): Color? {
    val cleaned = raw.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    if (cleaned.any { it !in "0123456789abcdefABCDEF" }) return null
    return try {
        Color(("FF" + cleaned).toLong(16))
    } catch (_: Exception) {
        null
    }
}

/**
 * Полноценный выбор любого акцентного цвета: поле насыщенности/яркости, радужная полоса оттенка,
 * ползунки яркости и насыщенности, ввод HEX и предпросмотр.
 */
@Composable
fun AccentPickerDialog(
    initialColor: Color,
    onDismiss: () -> Unit,
    onSelect: (Color) -> Unit
) {
    val initial = remember(initialColor) { rgbToHsv(initialColor) }
    var hue by remember { mutableFloatStateOf(initial.first) }
    var sat by remember { mutableFloatStateOf(initial.second) }
    var value by remember { mutableFloatStateOf(initial.third) }
    var hexText by remember { mutableStateOf(colorToHex(hsvToColor(initial.first, initial.second, initial.third))) }
    val current = hsvToColor(hue, sat, value)

    fun setFromHsv(h: Float, s: Float, v: Float) {
        hue = h.coerceIn(0f, 360f)
        sat = s.coerceIn(0f, 1f)
        value = v.coerceIn(0f, 1f)
        hexText = colorToHex(hsvToColor(hue, sat, value))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val quick = useGlasmioGlass(LocalAppearance.current) && LocalAppearance.current.quickMode
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .then(Modifier.quickGlass(RoundedCornerShape(26.dp), quick)),
            shape = RoundedCornerShape(26.dp),
            color = if (quick) MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f)
            else MiuixTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Text(
                    text = "Свой акцентный цвет",
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Выберите любой оттенок — схема приложения подстроится автоматически",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(12.dp))

                // Поле насыщенность × яркость для выбранного оттенка.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                setFromHsv(
                                    hue,
                                    (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                    (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                )
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                setFromHsv(
                                    hue,
                                    (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                    (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                )
                            }
                        }
                ) {
                    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                        val pure = hsvToColor(hue, 1f, 1f)
                        drawRect(Brush.horizontalGradient(listOf(Color.White, pure)))
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                        val px = sat * size.width
                        val py = (1f - value) * size.height
                        drawCircle(Color.White, radius = 11.dp.toPx(), center = Offset(px, py))
                        drawCircle(
                            Color.Black.copy(alpha = 0.45f),
                            radius = 11.dp.toPx(),
                            center = Offset(px, py),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            current.copy(alpha = 1f),
                            radius = 7.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                // Радужная полоса оттенка.
                val rainbow = listOf(
                    Color.Red, Color.Yellow, Color.Green, Color.Cyan,
                    Color.Blue, Color.Magenta, Color.Red
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                setFromHsv(
                                    (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * 360f,
                                    sat,
                                    value
                                )
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                setFromHsv(
                                    (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * 360f,
                                    sat,
                                    value
                                )
                            }
                        }
                ) {
                    Canvas(Modifier.fillMaxWidth().height(28.dp)) {
                        drawRect(Brush.horizontalGradient(rainbow))
                        val x = (hue / 360f).coerceIn(0f, 1f) * size.width
                        drawCircle(Color.White, radius = 11.dp.toPx(), center = Offset(x, size.height / 2f))
                        drawCircle(
                            Color.Black.copy(alpha = 0.35f),
                            radius = 11.dp.toPx(),
                            center = Offset(x, size.height / 2f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(current, radius = 7.dp.toPx(), center = Offset(x, size.height / 2f))
                    }
                }

                Spacer(Modifier.height(12.dp))
                PickerSliderRow(
                    title = "Яркость",
                    value = value,
                    onValueChange = { setFromHsv(hue, sat, it) }
                )
                PickerSliderRow(
                    title = "Насыщенность",
                    value = sat,
                    onValueChange = { setFromHsv(hue, it, value) }
                )

                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(current)
                            .border(2.dp, MiuixTheme.colorScheme.dividerLine, CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    TextField(
                        value = hexText,
                        onValueChange = { text ->
                            hexText = text
                            parseHexColor(text)?.let { c ->
                                val (h, s, v) = rgbToHsv(c)
                                hue = h
                                sat = s
                                value = v
                            }
                        },
                        modifier = Modifier.weight(1f),
                        cornerRadius = 14.dp,
                        label = "HEX",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        colors = if (parseHexColor(hexText) == null) {
                            TextFieldDefaults.textFieldColors(borderColor = MiuixTheme.colorScheme.error)
                        } else {
                            TextFieldDefaults.textFieldColors()
                        }
                    )
                }

                Spacer(Modifier.height(12.dp))
                // Предпросмотр читаемости и оттенков.
                val onColor = if (current.luminance() > 0.48f) Color.Black else Color.White
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(current)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Предпросмотр",
                            style = MiuixTheme.textStyles.footnote2,
                            color = onColor.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "Сегодня · Математика",
                            style = MiuixTheme.textStyles.subtitle,
                            fontWeight = FontWeight.SemiBold,
                            color = onColor
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(onColor.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "5",
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = FontWeight.Bold,
                            color = onColor
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColorTonePreview(
                        title = "Светлая",
                        bg = readableAccent(current, dark = false).copy(alpha = 0.16f),
                        fg = readableAccent(current, dark = false),
                        modifier = Modifier.weight(1f)
                    )
                    ColorTonePreview(
                        title = "Тёмная",
                        bg = readableAccent(current, dark = true).copy(alpha = 0.22f),
                        fg = readableAccent(current, dark = true),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Отмена")
                    }
                    DiaryButton(
                        onClick = {
                            onSelect(current)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Применить")
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerSliderRow(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.footnote1,
            modifier = Modifier.width(98.dp)
        )
        DiarySlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${(value * 100).toInt()}%",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(42.dp)
        )
    }
}

@Composable
private fun ColorTonePreview(
    title: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.footnote2,
            color = fg.copy(alpha = 0.8f)
        )
        Text(
            text = "Aa 5",
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}
