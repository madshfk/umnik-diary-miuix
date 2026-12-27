package com.madshfk.diary.ui

import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.SearchDayResult
import com.madshfk.diary.UiState
import com.madshfk.diary.data.HomeworkStatus
import com.madshfk.diary.data.Lesson
import com.madshfk.diary.data.dayNoteKey
import com.madshfk.diary.data.effectiveLessonTime
import com.madshfk.diary.data.homeworkKey
import com.madshfk.diary.data.lessonNoteKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.time.LocalDate

private val searchRanges = listOf(
    "week" to "Неделя",
    "month" to "Месяц",
    "all" to "Вся история"
)

@Composable
fun SearchOverlayHost(
    open: Boolean,
    anchor: Rect,
    state: UiState,
    vm: DiaryViewModel
) {
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var composed by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (open) {
            composed = true
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else if (composed) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.92f,
                    stiffness = Spring.StiffnessMedium
                )
            )
            composed = false
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootSize = it.size }
    ) {
        if (composed) {
            val w = rootSize.width.takeIf { it > 0 }?.toFloat() ?: 1f
            val h = rootSize.height.takeIf { it > 0 }?.toFloat() ?: 1f
            val p = progress.value.coerceIn(0f, 1.05f)
            val a = if (anchor.width > 1f && anchor.height > 1f) {
                anchor
            } else {
                Rect(w * 0.72f, 0f, w * 0.86f, h * 0.07f)
            }
            val startSx = (a.width / w).coerceIn(0.04f, 1f)
            val startSy = (a.height / h).coerceIn(0.04f, 1f)
            val scaleX = startSx + (1f - startSx) * p
            val scaleY = startSy + (1f - startSy) * p
            val tx = (a.center.x - w / 2f) * (1f - p)
            val ty = (a.center.y - h / 2f) * (1f - p)
            val contentAlpha = ((p - 0.05f) / 0.95f).coerceIn(0f, 1f)
            val cornerDp = (24f * (1f - p.coerceIn(0f, 1f))).coerceAtLeast(0f).dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        this.scaleX = scaleX
                        this.scaleY = scaleY
                        translationX = tx
                        translationY = ty
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                        alpha = contentAlpha
                    }
                    .clip(RoundedCornerShape(cornerDp))
            ) {
                SearchOverlay(state = state, vm = vm)
            }
        }
    }
}

@Composable
fun SearchOverlay(
    state: UiState,
    vm: DiaryViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var backProgress by remember { mutableFloatStateOf(0f) }
    var backEdgeLeft by remember { mutableStateOf(true) }
    PredictiveBackHandler(enabled = true) { events ->
        try {
            events.collect { event ->
                backProgress = event.progress.coerceIn(0f, 1f)
                backEdgeLeft = event.swipeEdge == BackEventCompat.EDGE_LEFT
            }
            backProgress = 0f
            vm.closeSearch()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }
    LaunchedEffect(state.searchQuery, state.searchRange) {
        delay(320)
        vm.runSearch()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = backProgress.coerceIn(0f, 1f)
                if (p > 0.001f) {
                    val scale = 1f - 0.045f * p
                    scaleX = scale
                    scaleY = scale
                    translationX = (if (backEdgeLeft) 1f else -1f) * p * 36.dp.toPx()
                    alpha = 1f - 0.35f * p
                }
            }
            .background(MiuixTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveIconButton(onClick = vm::closeSearch) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Поиск по дневнику",
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Предмет, ДЗ, заметки или дата",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        TextField(
            value = state.searchQuery,
            onValueChange = vm::setSearchQuery,
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            label = "Например: геометрия или 17 января",
            useLabelAsPlaceholder = true,
            singleLine = true,
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    ExpressiveIconButton(
                        onClick = { vm.setSearchQuery("") },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Очистить",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            searchRanges.forEach { (id, title) ->
                DiaryFilterChip(
                    selected = state.searchRange == id,
                    onClick = { vm.setSearchRange(id) },
                    label = { Text(title, maxLines = 1) }
                )
            }
        }

        val q = state.searchQuery.trim()
        val isDateQuery = rememberIsDateQuery(q)
        if (state.searchLoading) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Поиск… ${state.searchDone} из ${state.searchTotal.coerceAtLeast(1)} нед.",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        } else if (isDateQuery && q.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Распознана дата — показываю весь день целиком",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.primary
            )
        }

        Spacer(Modifier.height(8.dp))

        when {
            q.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Что можно найти",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "«геометрия» — все ДЗ и уроки по предмету за выбранный период\n" +
                                "«17 января» или «17.01» — весь день целиком\n" +
                                "Также ищет по тексту ДЗ, темам, учителям и заметкам",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                }
            }
            state.searchError != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.searchError,
                        color = MiuixTheme.colorScheme.error,
                        style = MiuixTheme.textStyles.body2
                    )
                }
            }
            !state.searchLoading && state.searchResults.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Ничего не найдено",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(cardSpacing()),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(
                        items = state.searchResults,
                        key = { it.date.toString() }
                    ) { result ->
                        SearchDayCard(
                            result = result,
                            state = state,
                            onOpenDay = {
                                vm.closeSearch()
                                vm.selectTab(0)
                                vm.selectDate(result.date)
                            },
                            onShare = {
                                val lessons = result.lessons
                                val text = buildString {
                                    appendLine(ExportShare.dayText(
                                        date = result.date,
                                        lessons = lessons,
                                        guid = state.selectedGuid,
                                        statuses = state.homeworkStatuses,
                                        notes = state.notes,
                                        shortened = state.appearance.shortenedLessons
                                    ))
                                    val dayNote = state.notes[dayNoteKey(result.date)]
                                    if (!dayNote.isNullOrBlank() && result.dayNote == null) {
                                        appendLine()
                                        appendLine("Заметка дня: $dayNote")
                                    }
                                }.trim()
                                ExportShare.share(context, text)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberIsDateQuery(q: String): Boolean {
    return isDateLikeQuery(q)
}

private fun isDateLikeQuery(raw: String): Boolean {
    val q = raw.trim().lowercase()
        .replace(",", " ")
        .replace(Regex("\\s+"), " ")
    if (Regex("""^\d{1,2}[./-]\d{1,2}([./-]\d{2,4})?$""").matches(q)) return true
    return Regex("""^\d{1,2}\s+[а-яё]+(\s+\d{4})?$""").matches(q)
}

@Composable
private fun SearchDayCard(
    result: SearchDayResult,
    state: UiState,
    onOpenDay: () -> Unit,
    onShare: () -> Unit
) {
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpenDay,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = dayFullText(result.date),
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.Bold
                )
                if (result.matchedDate) {
                    Text(
                        text = "Весь день · ${result.lessons.size} уроков",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.primary
                    )
                }
            }
            DiaryTextButton(
                onClick = onShare,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Text("Поделиться", style = MiuixTheme.textStyles.footnote2)
            }
        }
        if (result.lessons.isEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (result.dayNote != null) "Уроков нет" else "Нет данных об уроках",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        }
        result.lessons.forEach { lesson ->
            Spacer(Modifier.height(8.dp))
            SearchLessonRow(
                date = result.date,
                lesson = lesson,
                state = state
            )
        }
        if (!result.dayNote.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MiuixTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Заметка дня: ${result.dayNote}",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchLessonRow(
    date: LocalDate,
    lesson: Lesson,
    state: UiState
) {
    val shortened = state.appearance.shortenedLessons
    val (begin, end) = effectiveLessonTime(lesson.number, lesson.timeBegin, lesson.timeEnd, shortened)
    val time = listOfNotNull(begin, end).joinToString("–")
    val status = state.homeworkStatuses[homeworkKey(state.selectedGuid, date, lesson)]
    val note = state.notes[lessonNoteKey(date, lesson.number, lesson.subject)]

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            lesson.number?.let { number ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MiuixTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = number.toString(),
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = lesson.subject,
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold
                )
                if (time.isNotBlank()) {
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = time,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
            }
        }
        lesson.homework?.takeIf { it.isNotBlank() }?.let { hw ->
            Spacer(Modifier.height(8.dp))
            val statusMark = when (status) {
                HomeworkStatus.DONE -> " · выполнено ✓"
                HomeworkStatus.DOING -> " · в работе"
                else -> ""
            }
            Text(
                text = "Домашнее задание",
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.primary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = hw + statusMark,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface
            )
        }
        note?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Заметка",
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.primary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = it,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.primary
            )
        }
    }
}
