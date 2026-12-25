package com.madshfk.diary.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Surface as MiuixSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SmoothRoundedCornerShape
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Date
import java.util.Locale

fun shortWeekday(d: DayOfWeek): String = when (d) {
    DayOfWeek.MONDAY -> "Пн"
    DayOfWeek.TUESDAY -> "Вт"
    DayOfWeek.WEDNESDAY -> "Ср"
    DayOfWeek.THURSDAY -> "Чт"
    DayOfWeek.FRIDAY -> "Пт"
    DayOfWeek.SATURDAY -> "Сб"
    DayOfWeek.SUNDAY -> "Вс"
}

fun fullWeekday(d: DayOfWeek): String = when (d) {
    DayOfWeek.MONDAY -> "Понедельник"
    DayOfWeek.TUESDAY -> "Вторник"
    DayOfWeek.WEDNESDAY -> "Среда"
    DayOfWeek.THURSDAY -> "Четверг"
    DayOfWeek.FRIDAY -> "Пятница"
    DayOfWeek.SATURDAY -> "Суббота"
    DayOfWeek.SUNDAY -> "Воскресенье"
}

fun monthNameGenitive(month: Int): String = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
).getOrElse(month - 1) { "" }

fun weekRangeText(monday: LocalDate): String {
    val end = monday.plusDays(6)
    return if (monday.month == end.month) {
        "${monday.dayOfMonth} – ${end.dayOfMonth} ${monthNameGenitive(monday.monthValue)}"
    } else {
        "${monday.dayOfMonth} ${monthNameGenitive(monday.monthValue)} – " +
            "${end.dayOfMonth} ${monthNameGenitive(end.monthValue)}"
    }
}

fun dayFullText(date: LocalDate): String =
    "${fullWeekday(date.dayOfWeek)}, ${date.dayOfMonth} ${monthNameGenitive(date.monthValue)}"

fun formatAverage(avg: Double?): String =
    if (avg == null) "—" else String.format(Locale.US, "%.2f", avg)

fun markColors(mark: String): Pair<Color, Color> {
    val first = mark.trim().firstOrNull()
    return when {
        first == '5' -> Color(0xFFCDEFD2) to Color(0xFF14532D)
        first == '4' -> Color(0xFFD7E6FF) to Color(0xFF123E8C)
        first == '3' -> Color(0xFFFFE7B8) to Color(0xFF7A4A00)
        first == '2' || first == '1' -> Color(0xFFFFD9D4) to Color(0xFF9B1C14)
        first == 'н' || first == 'Н' -> Color(0xFFFFD9D4) to Color(0xFF9B1C14)
        else -> Color(0xFFE3E1EC) to Color(0xFF45464F)
    }
}

fun formatCacheAge(fetchedAt: Long?, now: Long = System.currentTimeMillis()): String {
    if (fetchedAt == null || fetchedAt <= 0L) return "нет данных"
    val diff = (now - fetchedAt).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    return when {
        minutes < 1L -> "только что"
        minutes < 60L -> "$minutes мин назад"
        minutes < 24L * 60L -> "${minutes / 60L} ч назад"
        minutes < 48L * 60L -> "вчера"
        else -> "${minutes / (24L * 60L)} дн назад"
    }
}

fun cacheUpdatedText(fetchedAt: Long?): String {
    if (fetchedAt == null || fetchedAt <= 0L) return "кэш"
    return "обновлено ${formatCacheAge(fetchedAt)}"
}

fun formatTimestamp(ts: Long?): String {
    if (ts == null || ts <= 0L) return "нет"
    return SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(ts))
}

@Composable
fun OfflineBanner(
    message: String?,
    fetchedAt: Long?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Офлайн-режим · показаны данные из кэша",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                val detail = buildList {
                    if (!message.isNullOrBlank()) {
                        add(message.replace(Regex("\\s+"), " ").trim().take(90))
                    }
                    if (fetchedAt != null && fetchedAt > 0L) {
                        add("обновлено ${formatCacheAge(fetchedAt)}")
                    }
                }.joinToString(" · ")
                if (detail.isNotEmpty()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(onClick = onRetry) {
                Text("Повторить")
            }
        }
    }
}

@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    onClick: () -> Unit
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bouncyClickScale"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = source,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun ExpressiveIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    IconButton(
        onClick = onClick,
        modifier = modifier.pressScale(source, 0.86f),
        interactionSource = source,
        content = content
    )
}

@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MiuixTheme.colorScheme.surface,
    shape: Shape = SmoothRoundedCornerShape(16.dp),
    contentPadding: PaddingValues = PaddingValues(14.dp),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val clickModifier = if (onClick != null) {
        Modifier.bouncyClickable(onClick = onClick)
    } else {
        Modifier
    }
    val scale = cardDensityScale(LocalCardDensity.current)
    val ld = LocalLayoutDirection.current
    val padding = if (scale == 1f) {
        contentPadding
    } else {
        PaddingValues(
            start = contentPadding.calculateStartPadding(ld) * scale,
            top = contentPadding.calculateTopPadding() * scale,
            end = contentPadding.calculateEndPadding(ld) * scale,
            bottom = contentPadding.calculateBottomPadding() * scale
        )
    }
    if (border == null) {
        MiuixCard(
            modifier = modifier.then(clickModifier),
            cornerRadius = 16.dp,
            color = color
        ) {
            Column(
                modifier = Modifier.padding(padding),
                content = content
            )
        }
    } else {
        MiuixSurface(
            modifier = modifier.then(clickModifier),
            shape = shape,
            color = color,
            border = border
        ) {
            Column(
                modifier = Modifier.padding(padding),
                content = content
            )
        }
    }
}

@Composable
fun AppearItem(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = 220,
                delayMillis = index.coerceAtMost(8) * 35
            )
        ) + slideInVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            initialOffsetY = { it / 3 }
        ) + scaleIn(
            initialScale = 0.94f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    ) {
        content()
    }
}

@Composable
fun MarkChip(mark: String, modifier: Modifier = Modifier) {
    val (bg, fg) = markColors(mark)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = mark,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            MiuixButton(
                text = "Повторить",
                onClick = onRetry,
                submit = true,
                modifier = Modifier.pressScale(source)
            )
        }
    }
}
