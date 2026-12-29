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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.layout.BottomSheetDefaults
import top.yukonga.miuix.kmp.layout.DialogDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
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
    val quick = useGlasmioGlass(LocalAppearance.current) && LocalAppearance.current.quickMode
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .then(Modifier.quickGlass(RoundedCornerShape(16.dp), quick)),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(start = 12.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.errorContainer.copy(alpha = if (quick) 0.78f else 0.94f),
            contentColor = MiuixTheme.colorScheme.onErrorContainer
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Офлайн-режим · показаны данные из кэша",
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onErrorContainer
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
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(
                text = "Повторить",
                onClick = onRetry,
                colors = ButtonDefaults.textButtonColorsPrimary()
            )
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
    val tap = rememberTapHaptic()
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
            onClick = {
                tap()
                onClick()
            }
        )
}

/**
 * Лёгкая имитация стекла без blur/RenderEffect: полупрозрачный верхний блик,
 * нижнее затемнение и тонкая градиентная обводка по контуру фигуры.
 * Кисти и outline кэшируются в drawWithCache и пересчитываются только при смене размера.
 */
fun Modifier.quickGlass(shape: Shape, enabled: Boolean = true): Modifier {
    if (!enabled) return this
    return drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = Path().apply { addOutline(outline) }
        val sheen = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.08f),
            0.12f to Color.White.copy(alpha = 0.025f),
            0.28f to Color.Transparent,
            0.84f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.10f)
        )
        val edge = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.28f),
            0.14f to Color.White.copy(alpha = 0.08f),
            0.32f to Color.White.copy(alpha = 0.025f),
            1f to Color.Black.copy(alpha = 0.20f)
        )
        val stroke = Stroke(width = 1.dp.toPx())
        onDrawWithContent {
            drawContent()
            drawPath(path = path, brush = sheen)
            drawPath(path = path, brush = edge, style = stroke)
        }
    }
}

@Composable
fun quickDialogColor(): Color =
    if (useGlasmioGlass(LocalAppearance.current) && LocalAppearance.current.quickMode) {
        MiuixTheme.colorScheme.background.copy(alpha = 0.86f)
    } else {
        DialogDefaults.backgroundColor()
    }

@Composable
fun quickBottomSheetColor(): Color =
    if (useGlasmioGlass(LocalAppearance.current) && LocalAppearance.current.quickMode) {
        MiuixTheme.colorScheme.background.copy(alpha = 0.86f)
    } else {
        BottomSheetDefaults.backgroundColor()
    }

@Composable
fun ExpressiveIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tap = rememberTapHaptic()
    val appearance = LocalAppearance.current
    if (useGlasmioGlass(appearance)) {
        GlasmioIconButton(
            onClick = {
                tap()
                onClick()
            },
            modifier = modifier.then(Modifier.quickGlass(CircleShape, appearance.quickMode))
        ) {
            content()
        }
        return
    }
    // HyperOS 4 / Miuix: плоская иконка-кнопка без Material-подобной обводки.
    IconButton(
        onClick = {
            tap()
            onClick()
        },
        modifier = modifier,
        content = content
    )
}

@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = Color.Unspecified,
    cornerRadius: Dp? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    border: BorderStroke? = null,
    glassBlur: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val appearance = LocalAppearance.current
    val scale = cardDensityScale(LocalCardDensity.current)
    val radius = cornerRadius ?: appearance.cardCorner.dp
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
    val tap = rememberTapHaptic()
    if (useGlasmioGlass(appearance)) {
        // Glasmio-карточка: настоящий стеклянный материал библиотеки (GlassSurface)
        // с нативным размытием/рефракцией, а не полупрозрачная обводка.
        val glassShape = ContinuousRoundedRectangle(radius)
        GlassSurface(
            modifier = modifier.then(Modifier.quickGlass(glassShape, appearance.quickMode)),
            shape = glassShape,
            material = NavigationGlassMaterial.RegularMedium,
            navigationSurfaceColor = color.takeIf { it != Color.Unspecified },
            onClick = onClick?.let { action ->
                {
                    tap()
                    action()
                }
            },
            contentAlignment = Alignment.TopStart
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding),
                content = content
            )
        }
        return
    }
    val baseColor = when {
        color != Color.Unspecified -> color
        LocalOled.current -> Color(0xFF0A0A0A)
        else -> MiuixTheme.colorScheme.surfaceContainer
    }
    val cardColor = baseColor.copy(alpha = baseColor.alpha * appearance.cardOpacity.coerceIn(0.55f, 1f))
    val shape = ContinuousRoundedRectangle(radius)
    val backdrop = LocalMiuixBackdrop.current
    val useGlass = glassBlur && appearance.cardBlurEnabled && backdrop != null && !appearance.quickMode
    val glassModifier = if (useGlass && backdrop != null) {
        Modifier.glass(
            backdrop = backdrop,
            shape = GlassShape(radius),
            style = GlassDefaults.style(LocalIsDarkTheme.current),
            material = GlassMaterial(
                blurRadius = (8f + 18f * appearance.blurStrength.coerceIn(0f, 1f)).dp,
                first = GlassColorLayer(
                    color = cardColor.copy(
                        alpha = (0.46f * appearance.cardOpacity.coerceIn(0.55f, 1f))
                    ),
                    mode = GlassColorBlendMode.SrcOver
                )
            )
        )
    } else {
        Modifier
    }
    Card(
        modifier = modifier
            .then(glassModifier)
            .then(
                if (border != null) Modifier.border(border, shape) else Modifier
            ),
        cornerRadius = radius,
        insideMargin = padding,
        colors = CardDefaults.defaultColors(
            color = if (useGlass) Color.Transparent else cardColor
        ),
        pressFeedbackType = if (onClick != null) PressFeedbackType.Sink else PressFeedbackType.None,
        onClick = onClick?.let { action ->
            {
                tap()
                action()
            }
        },
        content = content
    )
}

@Composable
fun AppearItem(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!LocalAppearance.current.animations) {
        Box(modifier) { content() }
        return
    }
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
    val quick = useGlasmioGlass(LocalAppearance.current) && LocalAppearance.current.quickMode
    Surface(
        modifier = modifier.then(Modifier.quickGlass(ContinuousRoundedRectangle(10.dp), quick)),
        shape = ContinuousRoundedRectangle(10.dp),
        color = if (quick) bg.copy(alpha = 0.75f) else bg
    ) {
        Text(
            text = mark,
            color = fg,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = message,
                color = MiuixTheme.colorScheme.error,
                style = MiuixTheme.textStyles.body2,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColorsPrimary()
            ) {
                Text(
                    text = "Повторить",
                    color = MiuixTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

/** Miuix-кнопка с тональной заливкой (аналог FilledTonalButton), HyperOS 4 CN. */
@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(16.dp),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val tap = rememberTapHaptic()
    val quick = useGlasmioGlass(LocalAppearance.current) && LocalAppearance.current.quickMode
    Button(
        onClick = {
            tap()
            onClick()
        },
        modifier = modifier.then(Modifier.quickGlass(shape, quick)),
        enabled = enabled,
        cornerRadius = 16.dp,
        minHeight = 44.dp,
        colors = ButtonDefaults.buttonColors(
            color = if (quick) MiuixTheme.colorScheme.secondaryVariant.copy(alpha = 0.72f)
            else MiuixTheme.colorScheme.secondaryVariant,
            contentColor = MiuixTheme.colorScheme.onSecondaryVariant,
            disabledColor = MiuixTheme.colorScheme.disabledSecondaryVariant,
            disabledContentColor = MiuixTheme.colorScheme.disabledOnSecondaryVariant
        ),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
        interactionSource = interactionSource,
        content = content
    )
}

/** Miuix-кнопка с тонкой обводкой (аналог OutlinedButton), HyperOS 4 CN. */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(16.dp),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val tap = rememberTapHaptic()
    val quick = useGlasmioGlass(LocalAppearance.current) && LocalAppearance.current.quickMode
    Button(
        onClick = {
            tap()
            onClick()
        },
        modifier = modifier
            .then(Modifier.quickGlass(shape, quick))
            .border(
                width = 1.dp,
                color = MiuixTheme.colorScheme.outline.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp)
            ),
        enabled = enabled,
        cornerRadius = 16.dp,
        minHeight = 44.dp,
        colors = ButtonDefaults.buttonColors(
            color = if (quick) MiuixTheme.colorScheme.secondaryVariant.copy(alpha = 0.48f)
            else MiuixTheme.colorScheme.secondaryVariant,
            contentColor = MiuixTheme.colorScheme.onSecondaryVariant,
            disabledColor = MiuixTheme.colorScheme.disabledSecondaryVariant,
            disabledContentColor = MiuixTheme.colorScheme.disabledOnSecondaryVariant
        ),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
        interactionSource = interactionSource,
        content = content
    )
}

/** Текстовая кнопка Miuix с content-лямбдой. */
@Composable
fun DiaryTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(12.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    content: @Composable RowScope.() -> Unit
) {
    val tap = rememberTapHaptic()
    val quick = useGlasmioGlass(LocalAppearance.current) && LocalAppearance.current.quickMode
    Button(
        onClick = {
            tap()
            onClick()
        },
        modifier = modifier.then(Modifier.quickGlass(shape, quick)),
        enabled = enabled,
        cornerRadius = 12.dp,
        minWidth = 40.dp,
        minHeight = 32.dp,
        colors = ButtonDefaults.buttonColors(
            color = if (quick) MiuixTheme.colorScheme.secondaryVariant.copy(alpha = 0.28f) else Color.Transparent,
            disabledColor = Color.Transparent,
            contentColor = MiuixTheme.colorScheme.primary,
            disabledContentColor = MiuixTheme.colorScheme.disabledSecondaryVariant
        ),
        insideMargin = contentPadding,
        content = content
    )
}

/** Основная кнопка Miuix с акцентной заливкой и content-лямбдой, HyperOS 4 CN. */
@Composable
fun DiaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(16.dp),
    interactionSource: MutableInteractionSource? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
    content: @Composable RowScope.() -> Unit
) {
    val tap = rememberTapHaptic()
    val quick = useGlasmioGlass(LocalAppearance.current) && LocalAppearance.current.quickMode
    Button(
        onClick = {
            tap()
            onClick()
        },
        modifier = modifier.then(Modifier.quickGlass(shape, quick)),
        enabled = enabled,
        cornerRadius = 16.dp,
        minHeight = 44.dp,
        colors = if (quick) ButtonDefaults.buttonColors(
            color = MiuixTheme.colorScheme.primary.copy(alpha = 0.80f)
        ) else ButtonDefaults.buttonColorsPrimary(),
        insideMargin = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}
