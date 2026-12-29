package com.madshfk.diary.ui

import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.state.ToggleableState
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import top.yukonga.miuix.kmp.basic.Surface
import com.kyant.capsule.ContinuousRoundedRectangle
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import com.madshfk.diary.data.HomeworkStatus
import com.madshfk.diary.data.Lesson
import com.madshfk.diary.data.LocalLesson
import com.madshfk.diary.data.dayNoteKey
import com.madshfk.diary.data.effectiveLessonTime
import com.madshfk.diary.data.homeworkKey
import com.madshfk.diary.data.mondayOf
import com.madshfk.diary.data.parseDockItems
import com.madshfk.diary.data.parseLessonTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Book
import top.yukonga.miuix.kmp.symbol.toImageVector

@Composable
fun DiaryTitleHeader(
    state: UiState,
    vm: DiaryViewModel,
    onOpenSearch: (Rect) -> Unit
) {
    val configuration = LocalConfiguration.current
    val landscape = configuration.screenWidthDp > configuration.screenHeightDp
    val offline = state.diaryOffline || state.diary?.offline == true
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        WeekHeader(state, vm, dense = landscape, onOpenSearch = onOpenSearch)
        if (offline) {
            OfflineBanner(
                message = state.diaryOfflineMessage ?: state.diary?.offlineMessage,
                fetchedAt = state.diaryFetchedAt ?: state.diary?.fetchedAt,
                onRetry = vm::refresh
            )
        }
    }
}

@Composable
fun DiaryPanelHeader(
    state: UiState,
    vm: DiaryViewModel,
    onlyUnfinished: Boolean,
    onToggleUnfinished: () -> Unit,
    onOpenSearch: (Rect) -> Unit
) {
    val compact = state.appearance.compactMode
    val configuration = LocalConfiguration.current
    val landscape = configuration.screenWidthDp > configuration.screenHeightDp
    var showOverdue by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()
    val overdue = remember(state.storedLessons, state.homeworkStatuses, state.selectedGuid, today) {
        val guid = state.selectedGuid
        state.storedLessons.filter { item ->
            val hw = item.homework
            hw != null && hw.isNotBlank() && item.date.isBefore(today) &&
                (state.homeworkStatuses[homeworkKey(guid, item.date, item.number, item.subject)]
                    ?: HomeworkStatus.TODO) != HomeworkStatus.DONE
        }.sortedWith(compareBy({ it.date }, { it.number ?: Int.MAX_VALUE }))
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        when {
            landscape -> {
                SwipeableDateStrip(state, vm, dense = true)
                DiaryControls(
                    onlyUnfinished = onlyUnfinished,
                    onToggleUnfinished = onToggleUnfinished,
                    overdueCount = overdue.size,
                    onShowOverdue = { showOverdue = true }
                )
            }
            else -> {
                SwipeableDateStrip(state, vm)
                Spacer(Modifier.height(4.dp))
                ParticipantRow(state, vm, compact = false, onOpenSearch = onOpenSearch)
                DiaryControls(
                    onlyUnfinished = onlyUnfinished,
                    onToggleUnfinished = onToggleUnfinished,
                    overdueCount = overdue.size,
                    onShowOverdue = { showOverdue = true }
                )
            }
        }
    }

    if (showOverdue) {
        OverdueSheet(
            overdue = overdue,
            state = state,
            vm = vm,
            onClose = { showOverdue = false },
            onOpenDate = { date ->
                showOverdue = false
                vm.selectDate(date)
            }
        )
    }
}

@Composable
fun DiaryScreen(
    state: UiState,
    vm: DiaryViewModel,
    topInset: Dp = 0.dp,
    onlyUnfinished: Boolean = false,
    onToggleUnfinished: () -> Unit = {},
    onLessonClick: (LocalDate, Lesson, Rect) -> Unit = { _, _, _ -> },
    onOpenSearch: (Rect) -> Unit = { vm.openSearch() }
) {
    val compact = state.appearance.compactMode
    var showOverdue by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()
    val overdue = remember(state.storedLessons, state.homeworkStatuses, state.selectedGuid, today) {
        val guid = state.selectedGuid
        state.storedLessons.filter { item ->
            val hw = item.homework
            hw != null && hw.isNotBlank() && item.date.isBefore(today) &&
                (state.homeworkStatuses[homeworkKey(guid, item.date, item.number, item.subject)]
                    ?: HomeworkStatus.TODO) != HomeworkStatus.DONE
        }.sortedWith(compareBy({ it.date }, { it.number ?: Int.MAX_VALUE }))
    }
    Box(Modifier.fillMaxSize()) {
        PullToRefresh(
            isRefreshing = state.diaryLoading,
            onRefresh = vm::refresh,
            modifier = Modifier.fillMaxSize()
        ) {
            SwipeableSchedule(
                state = state,
                vm = vm,
                onLessonClick = onLessonClick,
                onlyUnfinished = onlyUnfinished,
                topInset = topInset,
                compactFocus = compact
            )
        }
    }

    if (showOverdue) {
        OverdueSheet(
            overdue = overdue,
            state = state,
            vm = vm,
            onClose = { showOverdue = false },
            onOpenDate = { date ->
                showOverdue = false
                vm.selectDate(date)
            }
        )
    }
}

@Composable
private fun DiaryControls(
    onlyUnfinished: Boolean,
    onToggleUnfinished: () -> Unit,
    overdueCount: Int,
    onShowOverdue: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DiaryFilterChip(
            selected = onlyUnfinished,
            onClick = onToggleUnfinished,
            label = { Text("Только невыполненные", maxLines = 1) }
        )
        DiaryFilterChip(
            selected = false,
            onClick = onShowOverdue,
            label = {
                Text(
                    if (overdueCount > 0) "Просрочено: $overdueCount" else "Просрочено",
                    maxLines = 1
                )
            }
        )
    }
}

@Composable
private fun OverdueSheet(
    overdue: List<LocalLesson>,
    state: UiState,
    vm: DiaryViewModel,
    onClose: () -> Unit,
    onOpenDate: (LocalDate) -> Unit
) {
    WindowBottomSheet(
        show = true,
        onDismissRequest = onClose,
        backgroundColor = quickBottomSheetColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Просроченное ДЗ",
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (overdue.isEmpty()) "Просроченных заданий нет"
                else "Не выполнено заданий: ${overdue.size}",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
            Spacer(Modifier.height(10.dp))
            if (overdue.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(
                        items = overdue,
                        key = { "${it.date}_${it.number}_${it.subject}" }
                    ) { item ->
                        val status = state.homeworkStatuses[
                            homeworkKey(state.selectedGuid, item.date, item.number, item.subject)
                        ] ?: HomeworkStatus.TODO
                        ExpressiveCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onOpenDate(item.date) },
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    state = ToggleableState(status == HomeworkStatus.DONE),
                                    onClick = {
                                        vm.setHomeworkDone(
                                            item.date,
                                            item.number,
                                            item.subject,
                                            status != HomeworkStatus.DONE
                                        )
                                    }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${shortDateText(item.date)} · ${item.subject}",
                                        style = MiuixTheme.textStyles.subtitle,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    item.homework?.let { hw ->
                                        Text(
                                            text = hw,
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (status == HomeworkStatus.DOING) {
                                        Text(
                                            text = "в работе",
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.primary
                                        )
                                    }
                                }
                                DiaryTextButton(
                                    onClick = {
                                        vm.toggleHomeworkDoing(item.date, item.number, item.subject)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = if (status == HomeworkStatus.DOING) "✓" else "В работе",
                                        style = MiuixTheme.textStyles.footnote2
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun shortDateText(date: LocalDate): String =
    "${date.dayOfMonth} ${monthNameGenitive(date.monthValue)}"

@Composable
private fun WeekHeader(
    state: UiState,
    vm: DiaryViewModel,
    dense: Boolean = false,
    onOpenSearch: (Rect) -> Unit = { vm.openSearch() }
) {
    val context = LocalContext.current
    val todayMonday = remember { mondayOf(LocalDate.now()) }
    var searchBounds by remember { mutableStateOf(Rect.Zero) }
    val searchInDock = "search" in parseDockItems(state.appearance.dockItems)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 4.dp,
                end = 4.dp,
                top = if (dense) 2.dp else 6.dp,
                bottom = 2.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExpressiveIconButton(
            onClick = vm::prevWeek,
            modifier = if (dense) Modifier.size(36.dp) else Modifier
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Предыдущая неделя")
        }
        if (dense) {
            if (!searchInDock) {
                Spacer(Modifier.width(4.dp))
                ExpressiveIconButton(
                    onClick = { onOpenSearch(searchBounds) },
                    modifier = Modifier
                        .size(36.dp)
                        .onGloballyPositioned { searchBounds = it.boundsInRoot() }
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Поиск",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        AnimatedContent(
            targetState = state.weekStart,
            transitionSpec = {
                val forward = targetState.isAfter(initialState)
                (slideInHorizontally(animationSpec = tween(280)) { if (forward) it / 2 else -it / 2 } +
                    fadeIn(animationSpec = tween(220))) togetherWith
                    (slideOutHorizontally(animationSpec = tween(280)) { if (forward) -it / 2 else it / 2 } +
                        fadeOut(animationSpec = tween(160)))
            },
            modifier = Modifier.weight(1f),
            label = "weekHeader"
        ) { week ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = weekRangeText(week),
                    style = if (dense) MiuixTheme.textStyles.subtitle else MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                val today = LocalDate.now()
                if (week == todayMonday && state.selectedDate == today) {
                    Text(
                        text = "Сегодня",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    DiaryTextButton(
                        onClick = vm::goToday,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(if (dense) 20.dp else 24.dp)
                    ) {
                        Text("Сегодня", style = MiuixTheme.textStyles.footnote2)
                    }
                }
            }
        }
        if (dense) {
            ExpressiveIconButton(
                onClick = {
                    val text = ExportShare.weekText(
                        weekStart = state.weekStart,
                        days = state.diary?.days.orEmpty(),
                        guid = state.selectedGuid,
                        statuses = state.homeworkStatuses,
                        notes = state.notes,
                        shortened = state.appearance.shortenedLessons
                    )
                    ExportShare.share(context, text)
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.Share,
                    contentDescription = "Поделиться неделей",
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            ExpressiveIconButton(
                onClick = vm::refresh,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Обновить",
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        ExpressiveIconButton(
            onClick = vm::nextWeek,
            modifier = if (dense) Modifier.size(36.dp) else Modifier
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Следующая неделя"
            )
        }
    }
}

@Composable
private fun SwipeableDateStrip(state: UiState, vm: DiaryViewModel, dense: Boolean = false) {
    val haptic = LocalHapticFeedback.current
    val selectedIndex = ChronoUnit.DAYS
        .between(state.weekStart, state.selectedDate)
        .toInt().coerceIn(0, 6)
    var indicatorValue by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var pressed by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var hoveredIndex by remember { mutableStateOf(selectedIndex) }
    val primary = MiuixTheme.colorScheme.primary
    val activeIndex = if (pressed) hoveredIndex else selectedIndex

    // The pill follows the selected day and springs to the pressed day,
    // then tracks the finger directly while scrubbing (like the dock outline).
    LaunchedEffect(pressed, dragging, selectedIndex, hoveredIndex) {
        if (!dragging) {
            val target = (if (pressed) hoveredIndex else selectedIndex).toFloat()
            animate(
                initialValue = indicatorValue,
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { value, _ -> indicatorValue = value }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (dense) 42.dp else 56.dp)
            .padding(horizontal = 8.dp)
            .pointerInput(state.weekStart) {
                val count = 7
                val slot = size.width.toFloat() / count
                fun positionForX(x: Float): Float =
                    (x / slot - 0.5f).coerceIn(0f, (count - 1).toFloat())
                fun indexForX(x: Float): Int =
                    (x / slot).toInt().coerceIn(0, count - 1)
                val weekStart = state.weekStart

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    dragging = false
                    hoveredIndex = indexForX(down.position.x)
                    var didDrag = false
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                val targetIndex = indexForX(change.position.x)
                                hoveredIndex = targetIndex
                                pressed = false
                                dragging = false
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.selectDate(weekStart.plusDays(targetIndex.toLong()))
                                break
                            }
                            val totalDx = change.position.x - down.position.x
                            if (!didDrag && abs(totalDx) > viewConfiguration.touchSlop) {
                                didDrag = true
                                dragging = true
                                hoveredIndex = indexForX(change.position.x)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (didDrag) {
                                indicatorValue = positionForX(change.position.x)
                                val newHover = indexForX(change.position.x)
                                if (newHover != hoveredIndex) {
                                    hoveredIndex = newHover
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                change.consume()
                            }
                        }
                    } finally {
                        pressed = false
                        dragging = false
                    }
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val slot = size.width / 7f
            val pillW = (slot - 6.dp.toPx()).coerceAtLeast(8.dp.toPx())
            val pillH = (if (dense) 36.dp.toPx() else 46.dp.toPx()).coerceAtMost(size.height)
            val centerX = slot * (indicatorValue + 0.5f)
            val left = centerX - pillW / 2f
            val top = (size.height - pillH) / 2f
            drawRoundRect(
                color = primary,
                topLeft = Offset(left, top),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
            )
        }
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until 7) {
                val date = state.weekStart.plusDays(i.toLong())
                DayChip(
                    date = date,
                    active = i == activeIndex,
                    isToday = date == LocalDate.now(),
                    dense = dense,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun DayChip(
    date: LocalDate,
    active: Boolean,
    isToday: Boolean,
    modifier: Modifier = Modifier,
    dense: Boolean = false
) {
    val fg by animateColorAsState(
        targetValue = if (active) MiuixTheme.colorScheme.onPrimary
        else MiuixTheme.colorScheme.onSurface,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dayFg"
    )
    val weekdayColor by animateColorAsState(
        targetValue = when {
            active -> MiuixTheme.colorScheme.onPrimary
            date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY ->
                MiuixTheme.colorScheme.error
            else -> MiuixTheme.colorScheme.onSurfaceContainerVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dayWeekdayFg"
    )
    val shape = ContinuousRoundedRectangle(16.dp)
    Column(
        modifier = modifier
            .padding(horizontal = 2.dp, vertical = if (dense) 1.dp else 5.dp)
            .then(
                if (isToday && !active) {
                    Modifier.border(1.5.dp, MiuixTheme.colorScheme.primary, shape)
                } else {
                    Modifier
                }
            )
            .semantics {
                contentDescription = dayFullText(date)
                role = Role.Tab
                selected = active
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = shortWeekday(date.dayOfWeek),
            style = MiuixTheme.textStyles.footnote2,
            color = weekdayColor
        )
        Text(
            text = date.dayOfMonth.toString(),
            style = if (dense) MiuixTheme.textStyles.subtitle else MiuixTheme.textStyles.title4,
            fontWeight = if (active || isToday) FontWeight.Bold else FontWeight.Normal,
            color = fg
        )
    }
}

@Composable
private fun CompactDateColumn(state: UiState, vm: DiaryViewModel) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(70.dp)
            .verticalScroll(rememberScrollState())
            .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = LocalBottomInset.current),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (i in 0 until 7) {
            val date = state.weekStart.plusDays(i.toLong())
            CompactDayChip(
                date = date,
                selected = date == state.selectedDate,
                isToday = date == LocalDate.now(),
                onClick = { vm.selectDate(date) }
            )
        }
    }
}

@Composable
private fun CompactDayChip(
    date: LocalDate,
    selected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MiuixTheme.colorScheme.primary else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "compactDayBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MiuixTheme.colorScheme.onPrimary
        else MiuixTheme.colorScheme.onSurface,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "compactDayFg"
    )
    val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.88f, onClick = onClick),
        shape = ContinuousRoundedRectangle(20.dp),
        color = bg,
        border = if (isToday && !selected) {
            BorderStroke(1.5.dp, MiuixTheme.colorScheme.primary)
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = shortWeekday(date.dayOfWeek),
                style = MiuixTheme.textStyles.footnote2,
                color = when {
                    selected -> fg
                    weekend -> MiuixTheme.colorScheme.error
                    else -> MiuixTheme.colorScheme.onSurfaceContainerVariant
                }
            )
            Text(
                text = date.dayOfMonth.toString(),
                style = MiuixTheme.textStyles.title4,
                fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Normal,
                color = fg
            )
        }
    }
}

@Composable
private fun ParticipantRow(
    state: UiState,
    vm: DiaryViewModel,
    compact: Boolean,
    onOpenSearch: (Rect) -> Unit = { vm.openSearch() }
) {
    val context = LocalContext.current
    var searchBounds by remember { mutableStateOf(Rect.Zero) }
    val searchInDock = "search" in parseDockItems(state.appearance.dockItems)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (compact) 6.dp else 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val p = state.currentParticipant
        val subtitle = listOfNotNull(
            p?.name?.takeIf { it.isNotBlank() },
            p?.grade?.takeIf { it.isNotBlank() }?.let { "$it класс" }
        ).joinToString(" · ")
        val fetchedAt = state.diaryFetchedAt ?: state.diary?.fetchedAt
        Column(Modifier.weight(1f)) {
            Text(
                text = subtitle.ifEmpty { "Дневник" },
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            when {
                state.diaryLoading -> Text(
                    text = "обновление…",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                fetchedAt != null -> Text(
                    text = cacheUpdatedText(fetchedAt),
                    style = MiuixTheme.textStyles.footnote2,
                    color = if (state.diaryOffline) MiuixTheme.colorScheme.error
                    else MiuixTheme.colorScheme.primary
                )
                state.diary?.fromCache == true -> Text(
                    text = "из кэша",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.primary
                )
            }
        }
        if (!searchInDock) {
            ExpressiveIconButton(
                onClick = { onOpenSearch(searchBounds) },
                modifier = Modifier
                    .size(36.dp)
                    .onGloballyPositioned { searchBounds = it.boundsInRoot() }
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Поиск",
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        ExpressiveIconButton(
            onClick = {
                val date = state.selectedDate
                val lessons = state.diary?.days?.get(date).orEmpty()
                val text = ExportShare.dayText(
                    date = date,
                    lessons = lessons,
                    guid = state.selectedGuid,
                    statuses = state.homeworkStatuses,
                    notes = state.notes,
                    shortened = state.appearance.shortenedLessons
                )
                ExportShare.share(context, text)
            },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                Icons.Default.Share,
                contentDescription = "Поделиться днём",
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
        ExpressiveIconButton(onClick = vm::refresh, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Default.Refresh,
                contentDescription = "Обновить",
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SwipeableSchedule(
    state: UiState,
    vm: DiaryViewModel,
    onLessonClick: (LocalDate, Lesson, Rect) -> Unit,
    onlyUnfinished: Boolean,
    topInset: Dp = 0.dp,
    compactFocus: Boolean = false
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val switchThreshold = with(density) { 54.dp.toPx() }
    val flingThreshold = with(density) { 680.dp.toPx() }
    val offset = remember { Animatable(0f) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var widthPx by remember { mutableFloatStateOf(1f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(vm) {
                var lastX = 0f
                var lastTime = 0L
                var velocity = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragging = true
                        dragX = 0f
                        lastX = 0f
                        lastTime = 0L
                        velocity = 0f
                    },
                    onHorizontalDrag = { change, amount ->
                        val max = widthPx * 0.92f
                        dragX = (dragX + amount).coerceIn(-max, max)
                        val now = change.uptimeMillis
                        if (lastTime != 0L) {
                            val dt = (now - lastTime).coerceIn(1L, 80L) / 1000f
                            val instant = (change.position.x - lastX) / dt
                            velocity = velocity * 0.35f + instant * 0.65f
                        }
                        lastX = change.position.x
                        lastTime = now
                        change.consume()
                    },
                    onDragEnd = {
                        val dx = dragX
                        val v = velocity
                        val w = widthPx
                        val goNext = dx < -switchThreshold ||
                            (dx < -switchThreshold * 0.35f && v < -flingThreshold)
                        val goPrev = dx > switchThreshold ||
                            (dx > switchThreshold * 0.35f && v > flingThreshold)
                        scope.launch {
                            offset.snapTo(dx)
                            dragging = false
                            dragX = 0f
                            val settleSpring = spring<Float>(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                            val pageSpring = spring<Float>(
                                dampingRatio = 0.88f,
                                stiffness = Spring.StiffnessMedium
                            )
                            when {
                                goNext -> {
                                    offset.animateTo(-w, pageSpring)
                                    vm.nextDay()
                                    offset.snapTo(0f)
                                }
                                goPrev -> {
                                    offset.animateTo(w, pageSpring)
                                    vm.prevDay()
                                    offset.snapTo(0f)
                                }
                                else -> offset.animateTo(0f, settleSpring)
                            }
                        }
                    },
                    onDragCancel = {
                        val dx = dragX
                        scope.launch {
                            offset.snapTo(dx)
                            dragging = false
                            dragX = 0f
                            offset.animateTo(
                                0f,
                                spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }
                )
            }
    ) {
        val baseDate = state.selectedDate
        val tx = if (dragging) dragX else offset.value
        val w = widthPx
        // Three live pages: previous, current and next day follow the finger,
        // so neighbouring days slide in while dragging.
        DayPageLayer(offsetX = tx - w) {
            DaySchedulePage(state, vm, baseDate.minusDays(1), onLessonClick, onlyUnfinished, topInset, compactFocus)
        }
        DayPageLayer(offsetX = tx) {
            DaySchedulePage(state, vm, baseDate, onLessonClick, onlyUnfinished, topInset, compactFocus)
        }
        DayPageLayer(offsetX = tx + w) {
            DaySchedulePage(state, vm, baseDate.plusDays(1), onLessonClick, onlyUnfinished, topInset, compactFocus)
        }
    }
}

@Composable
private fun DayPageLayer(
    offsetX: Float,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = offsetX
            }
    ) {
        content()
    }
}

@Composable
private fun DaySchedulePage(
    state: UiState,
    vm: DiaryViewModel,
    date: LocalDate,
    onLessonClick: (LocalDate, Lesson, Rect) -> Unit,
    onlyUnfinished: Boolean,
    topInset: Dp = 0.dp,
    compactFocus: Boolean = false
) {
    val isSelected = date == state.selectedDate
    val listState = remember(date) { LazyListState() }
    val today = LocalDate.now()
    val isToday = date == today
    val shortened = state.appearance.shortenedLessons
    val notesInDock = "notes" in parseDockItems(state.appearance.dockItems)
    var now by remember { mutableStateOf(LocalTime.now()) }
    var noteOpen by remember(date) { mutableStateOf(false) }
    var noteComposed by remember(date) { mutableStateOf(false) }
    val noteProgress = remember(date) { Animatable(0f) }
    var noteButtonBounds by remember { mutableStateOf(Rect.Zero) }
    var noteAnchor by remember { mutableStateOf(Rect.Zero) }
    var pageOrigin by remember { mutableStateOf(Offset.Zero) }
    var noteCardWidth by remember { mutableIntStateOf(0) }
    var noteCardHeight by remember { mutableIntStateOf(0) }
    var lastNoteRequest by remember { mutableIntStateOf(state.noteRequestId) }
    val pageDensity = LocalDensity.current
    LaunchedEffect(state.noteRequestId) {
        if (state.noteRequestId > lastNoteRequest) {
            lastNoteRequest = state.noteRequestId
            if (isSelected) {
                val headerBottom = with(pageDensity) { (topInset + 8.dp).toPx() }
                noteAnchor = state.noteRequestAnchor
                    ?: Rect(0f, headerBottom, 0f, headerBottom)
                noteOpen = true
                noteComposed = true
                runCatching { listState.scrollToItem(0) }
            }
        }
    }
    LaunchedEffect(noteOpen, noteCardHeight) {
        if (noteOpen && noteCardHeight > 0) {
            noteProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else if (!noteOpen && noteComposed) {
            noteProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.92f,
                    stiffness = Spring.StiffnessMedium
                )
            )
            noteComposed = false
            noteCardWidth = 0
            noteCardHeight = 0
        }
    }
    LaunchedEffect(isToday, date) {
        if (isToday) {
            while (true) {
                now = LocalTime.now()
                delay(1_000)
            }
        }
    }
    val closeNote = {
        if (noteOpen) noteOpen = false
    }
    when {
        isSelected && state.diaryLoading && state.diary == null -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        isSelected && state.diaryError != null && state.diary == null -> {
            ErrorBox(state.diaryError, onRetry = vm::refresh)
        }
        else -> {
            val sameWeek = state.diary != null && mondayOf(date) == state.weekStart
            val allLessons = if (sameWeek) state.diary?.days?.get(date).orEmpty() else null
            val dayLessons = allLessons?.let { list ->
                if (onlyUnfinished) {
                    list.filter { lesson ->
                        lesson.homework != null &&
                            (state.homeworkStatuses[homeworkKey(state.selectedGuid, date, lesson)]
                                ?: HomeworkStatus.TODO) != HomeworkStatus.DONE
                    }
                } else {
                    list
                }
            }
            val currentIndex = if (isToday && dayLessons != null) {
                dayLessons.indexOfFirst { isLessonNow(it, now, shortened) }
            } else {
                -1
            }
            val compactFocusInfo = if (compactFocus && !dayLessons.isNullOrEmpty()) {
                computeCompactFocus(dayLessons, isToday, now, shortened)
            } else null
            Box(
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { pageOrigin = it.positionInRoot() }
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = topInset + 8.dp,
                        bottom = LocalBottomInset.current
                    ),
                    verticalArrangement = Arrangement.spacedBy(cardSpacing())
                ) {
                    val err = state.diaryError
                    if (isSelected && err != null) {
                        item {
                            Text(
                                text = err,
                                color = MiuixTheme.colorScheme.error,
                                style = MiuixTheme.textStyles.footnote1
                            )
                        }
                    }
                    if (!compactFocus && isToday && !allLessons.isNullOrEmpty() && dayLessons != null) {
                        item(key = "now_banner") {
                            DayNowBanner(
                                lessons = allLessons,
                                shortened = shortened,
                                now = now
                            )
                        }
                    }
                    if (sameWeek && !notesInDock) {
                        item(key = "day_note_$date") {
                            val noteValue = state.notes[dayNoteKey(date)].orEmpty()
                            DayNoteButton(
                                expanded = noteOpen,
                                hasNote = noteValue.isNotBlank(),
                                modifier = Modifier.onGloballyPositioned {
                                    noteButtonBounds = it.boundsInRoot()
                                },
                                onClick = {
                                    if (noteOpen) {
                                        noteOpen = false
                                    } else {
                                        noteAnchor = Rect(
                                            left = noteButtonBounds.left - pageOrigin.x,
                                            top = noteButtonBounds.top - pageOrigin.y,
                                            right = noteButtonBounds.right - pageOrigin.x,
                                            bottom = noteButtonBounds.bottom - pageOrigin.y
                                        )
                                        noteOpen = true
                                        noteComposed = true
                                    }
                                }
                            )
                        }
                    }
                    if (dayLessons == null) {
                        item {
                            LoadingDayCard(date)
                        }
                    } else if (dayLessons.isEmpty()) {
                        item {
                            if (onlyUnfinished && !allLessons.isNullOrEmpty()) {
                                FilterEmptyCard()
                            } else {
                                EmptyDayCard(state, date)
                            }
                        }
                    } else if (compactFocus && compactFocusInfo != null) {
                        val info = compactFocusInfo
                        val focusLesson = dayLessons[info.index]
                        item(key = "compact_focus_${date}_${info.index}") {
                            AppearItem(index = 0) {
                                CompactFocusCard(
                                    lesson = focusLesson,
                                    date = date,
                                    state = state,
                                    vm = vm,
                                    mode = info.mode,
                                    now = now,
                                    onClick = { anchor -> onLessonClick(date, focusLesson, anchor) }
                                )
                            }
                        }
                        val rest = dayLessons.mapIndexedNotNull { idx, item ->
                            if (idx == info.index) null else idx to item
                        }
                        items(
                            items = rest,
                            key = { (index, lesson) ->
                                "${date}_${index}_${lesson.number}_${lesson.subject}"
                            }
                        ) { (index, lesson) ->
                            AppearItem(index = index) {
                                CompactLessonRow(
                                    lesson = lesson,
                                    date = date,
                                    state = state,
                                    isCurrent = isToday && index == currentIndex,
                                    onClick = { anchor -> onLessonClick(date, lesson, anchor) }
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = dayLessons,
                            key = { index, lesson ->
                                "${date}_${index}_${lesson.number}_${lesson.subject}"
                            }
                        ) { index, lesson ->
                            AppearItem(index = index) {
                                LessonCard(
                                    lesson = lesson,
                                    date = date,
                                    state = state,
                                    vm = vm,
                                    isCurrent = isToday && index == currentIndex,
                                    onClick = { anchor -> onLessonClick(date, lesson, anchor) }
                                )
                            }
                        }
                    }
                }

                if (noteComposed && sameWeek) {
                    val gapPx = with(pageDensity) { 6.dp.toPx() }
                    val targetLeftPx = with(pageDensity) { 16.dp.toPx() }
                    val targetTopPx = noteAnchor.bottom + gapPx
                    val targetTopDp = with(pageDensity) { targetTopPx.toDp() }
                    val cardW = noteCardWidth.toFloat().coerceAtLeast(1f)
                    val cardH = noteCardHeight.toFloat().coerceAtLeast(1f)
                    val p = noteProgress.value.coerceIn(0f, 1.05f)
                    val hasAnchor = noteAnchor.width > 1f && noteAnchor.height > 1f
                    val startSx = if (hasAnchor) {
                        (noteAnchor.width / cardW).coerceIn(0.04f, 1f)
                    } else 0.1f
                    val startSy = if (hasAnchor) {
                        (noteAnchor.height / cardH).coerceIn(0.04f, 1f)
                    } else 0.1f
                    val scaleX = startSx + (1f - startSx) * p
                    val scaleY = startSy + (1f - startSy) * p
                    val tx = if (hasAnchor) (noteAnchor.left - targetLeftPx) * (1f - p) else 0f
                    val ty = if (hasAnchor) (noteAnchor.top - targetTopPx) * (1f - p) else 0f
                    val contentAlpha = ((p - 0.05f) / 0.95f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = targetTopDp)
                            .graphicsLayer {
                                this.scaleX = scaleX
                                this.scaleY = scaleY
                                translationX = tx
                                translationY = ty
                                transformOrigin = TransformOrigin(0f, 0f)
                                alpha = contentAlpha
                            }
                            .onSizeChanged {
                                noteCardWidth = it.width
                                noteCardHeight = it.height
                            }
                    ) {
                        DayNoteCard(
                            date = date,
                            state = state,
                            vm = vm,
                            onCollapse = closeNote
                        )
                    }
                }
            }
        }
    }
}

private fun isLessonNow(lesson: Lesson, now: LocalTime, shortened: Boolean): Boolean {
    val (beginRaw, endRaw) = effectiveLessonTime(
        lesson.number,
        lesson.timeBegin,
        lesson.timeEnd,
        shortened
    )
    val begin = parseLessonTime(beginRaw) ?: return false
    val end = parseLessonTime(endRaw) ?: begin.plusMinutes(45)
    return !now.isBefore(begin) && now.isBefore(end)
}

private fun minutesSeconds(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val minutes = safe / 60L
    val seconds = safe % 60L
    return "%02d:%02d".format(minutes, seconds)
}

@Composable
private fun DayNowBanner(
    lessons: List<Lesson>,
    shortened: Boolean,
    now: LocalTime
) {
    fun window(lesson: Lesson): Pair<LocalTime, LocalTime>? {
        val (b, e) = effectiveLessonTime(lesson.number, lesson.timeBegin, lesson.timeEnd, shortened)
        val begin = parseLessonTime(b) ?: return null
        val end = parseLessonTime(e) ?: begin.plusMinutes(45)
        return begin to end
    }

    val current = lessons.firstOrNull { lesson ->
        val w = window(lesson)
        w != null && !now.isBefore(w.first) && now.isBefore(w.second)
    }
    val upcoming = if (current == null) {
        lessons.mapNotNull { lesson -> window(lesson)?.let { lesson to it } }
            .filter { (_, w) -> w.first.isAfter(now) }
            .minByOrNull { (_, w) -> w.first }
    } else null

    if (current == null && upcoming == null) return

    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        color = MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
        contentPadding = PaddingValues(12.dp)
    ) {
        if (current != null) {
            val end = window(current)?.second ?: now
            val secs = Duration.between(now, end).seconds
            Text(
                text = "Сейчас идёт: ${current.number?.let { "$it. " }.orEmpty()}${current.subject}",
                style = MiuixTheme.textStyles.subtitle,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "До конца урока осталось ${minutesSeconds(secs)}",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onPrimaryContainer
            )
        } else if (upcoming != null) {
            val (lesson, w) = upcoming
            val secs = Duration.between(now, w.first).seconds
            val startText = "%02d:%02d".format(w.first.hour, w.first.minute)
            Text(
                text = "Перемена · до ${lesson.subject} ($startText)",
                style = MiuixTheme.textStyles.subtitle,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "Осталось ${minutesSeconds(secs)}",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

private data class CompactFocusInfo(val index: Int, val mode: String)

private fun computeCompactFocus(
    lessons: List<Lesson>,
    isToday: Boolean,
    now: LocalTime,
    shortened: Boolean
): CompactFocusInfo? {
    if (lessons.isEmpty()) return null
    if (!isToday) return CompactFocusInfo(0, "other")
    fun window(lesson: Lesson): Pair<LocalTime, LocalTime>? {
        val (b, e) = effectiveLessonTime(lesson.number, lesson.timeBegin, lesson.timeEnd, shortened)
        val begin = parseLessonTime(b) ?: return null
        val end = parseLessonTime(e) ?: begin.plusMinutes(45)
        return begin to end
    }
    val currentIndex = lessons.indexOfFirst { lesson ->
        val w = window(lesson)
        w != null && !now.isBefore(w.first) && now.isBefore(w.second)
    }
    if (currentIndex >= 0) return CompactFocusInfo(currentIndex, "now")
    val nextIndex = lessons.indices
        .mapNotNull { i -> window(lessons[i])?.let { i to it } }
        .filter { (_, w) -> w.first.isAfter(now) }
        .minByOrNull { (_, w) -> w.first }
        ?.first
    if (nextIndex != null) return CompactFocusInfo(nextIndex, "next")
    return CompactFocusInfo(0, "other")
}

/** Компактный режим «Фокус на текущем»: крупная карточка сейчас/следующего урока с таймером. */
@Composable
private fun CompactFocusCard(
    lesson: Lesson,
    date: LocalDate,
    state: UiState,
    vm: DiaryViewModel,
    mode: String,
    now: LocalTime,
    onClick: (Rect) -> Unit
) {
    var badgeBounds by remember { mutableStateOf(Rect.Zero) }
    val shortened = state.appearance.shortenedLessons
    val (timeBegin, timeEnd) = effectiveLessonTime(
        lesson.number,
        lesson.timeBegin,
        lesson.timeEnd,
        shortened
    )
    val begin = parseLessonTime(timeBegin ?: "")
    val end = parseLessonTime(timeEnd ?: "") ?: begin?.plusMinutes(45)
    val hwKey = homeworkKey(state.selectedGuid, date, lesson)
    val hwStatus = state.homeworkStatuses[hwKey] ?: HomeworkStatus.TODO
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onClick(badgeBounds) },
        color = MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
        contentPadding = PaddingValues(16.dp),
        glassBlur = true
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when (mode) {
                    "now" -> "СЕЙЧАС ИДЁТ"
                    "next" -> "СЛЕДУЮЩИЙ УРОК"
                    else -> "УРОК ДНЯ"
                },
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            if (begin != null && end != null) {
                Text(
                    text = "${timeBegin?.take(5)}–${timeEnd?.take(5)}",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.onGloballyPositioned { badgeBounds = it.boundsInRoot() },
                shape = ContinuousRoundedRectangle(16.dp),
                color = MiuixTheme.colorScheme.primary
            ) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = lesson.number?.toString()
                            ?: lesson.subject.trim().firstOrNull()?.uppercaseChar()?.toString()
                            ?: "•",
                        style = MiuixTheme.textStyles.title3,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onPrimary
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = lesson.subject,
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = listOfNotNull(
                    lesson.teacher?.takeIf { it.isNotBlank() },
                    lesson.topic?.takeIf { it.isNotBlank() }?.let { "Тема: $it" }
                ).joinToString(" · ")
                if (sub.isNotEmpty()) {
                    Text(
                        text = sub,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (mode == "now" && begin != null && end != null) {
            val total = Duration.between(begin, end).seconds.coerceAtLeast(1L)
            val remaining = Duration.between(now, end).seconds.coerceAtLeast(0L)
            val progress = (1f - remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "До конца урока",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = minutesSeconds(remaining),
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ContinuousRoundedRectangle(4.dp)),
                colors = ProgressIndicatorDefaults.progressIndicatorColors(
                    foregroundColor = MiuixTheme.colorScheme.primary,
                    backgroundColor = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                ),
                height = 8.dp
            )
        } else if (mode == "next" && begin != null) {
            val remaining = Duration.between(now, begin).seconds.coerceAtLeast(0L)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "До начала урока",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = minutesSeconds(remaining),
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        lesson.homework?.takeIf { it.isNotBlank() }?.let { hw ->
            Spacer(Modifier.height(10.dp))
            Text(
                text = "ДЗ: $hw",
                style = MiuixTheme.textStyles.body2,
                color = if (hwStatus == HomeworkStatus.DONE) {
                    MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
                } else {
                    MiuixTheme.colorScheme.onPrimaryContainer
                },
                textDecoration = if (hwStatus == HomeworkStatus.DONE) TextDecoration.LineThrough else null,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactLessonRow(
    lesson: Lesson,
    date: LocalDate,
    state: UiState,
    isCurrent: Boolean,
    onClick: (Rect) -> Unit
) {
    var badgeBounds by remember { mutableStateOf(Rect.Zero) }
    val hwKey = homeworkKey(state.selectedGuid, date, lesson)
    val hwStatus = state.homeworkStatuses[hwKey] ?: HomeworkStatus.TODO
    val isDone = hwStatus == HomeworkStatus.DONE
    val (timeBegin, _) = effectiveLessonTime(
        lesson.number,
        lesson.timeBegin,
        lesson.timeEnd,
        state.appearance.shortenedLessons
    )
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onClick(badgeBounds) },
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        glassBlur = true
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier
                    .onGloballyPositioned { badgeBounds = it.boundsInRoot() }
                    .size(30.dp),
                shape = ContinuousRoundedRectangle(10.dp),
                color = if (isCurrent) MiuixTheme.colorScheme.primary
                else MiuixTheme.colorScheme.primaryContainer
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = lesson.number?.toString() ?: "•",
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrent) MiuixTheme.colorScheme.onPrimary
                        else MiuixTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = lesson.subject,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val hw = lesson.homework?.takeIf { it.isNotBlank() }
                if (hw != null) {
                    Text(
                        text = "ДЗ: $hw",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (isDone) TextDecoration.LineThrough else null
                    )
                }
            }
            timeBegin?.take(5)?.let { t ->
                Spacer(Modifier.width(8.dp))
                Text(
                    text = t,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
            if (lesson.marks.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                MarkChip(lesson.marks.first())
            }
        }
    }
}

@Composable
private fun DayNoteButton(
    expanded: Boolean,
    hasNote: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = expanded || hasNote
    val bg by animateColorAsState(
        targetValue = if (active) MiuixTheme.colorScheme.primaryContainer
        else MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dayNoteButtonBg"
    )
    val fg by animateColorAsState(
        targetValue = if (active) MiuixTheme.colorScheme.onPrimaryContainer
        else MiuixTheme.colorScheme.onSurfaceContainerVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dayNoteButtonFg"
    )
    val book = remember { MiuixIcons.Symbol.Book.toImageVector() }
    Surface(
        modifier = Modifier
            .bouncyClickable(pressedScale = 0.9f, onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = if (expanded) "Свернуть заметку дня" else "Заметка дня"
            }
            .then(modifier)
            .size(40.dp),
        shape = ContinuousRoundedRectangle(13.dp),
        color = bg,
        border = BorderStroke(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.28f))
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = book,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun DayNoteCard(
    date: LocalDate,
    state: UiState,
    vm: DiaryViewModel,
    onCollapse: () -> Unit = {}
) {
    val key = dayNoteKey(date)
    val value = state.notes[key].orEmpty()
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Заметка дня",
                style = MiuixTheme.textStyles.subtitle,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Surface(
                modifier = Modifier
                    .bouncyClickable(pressedScale = 0.88f, onClick = onCollapse)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Свернуть заметку дня"
                    },
                shape = ContinuousRoundedRectangle(10.dp),
                color = Color.Transparent
            ) {
                Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        TextField(
            value = value,
            onValueChange = { vm.setNote(key, it) },
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 12.dp,
            label = "Например: что взять в школу или напоминание",
            useLabelAsPlaceholder = true,
            minLines = 1,
            maxLines = 4
        )
    }
}

@Composable
private fun FilterEmptyCard() {
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        color = MiuixTheme.colorScheme.surface.copy(alpha = 0.72f),
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Невыполненных заданий нет",
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Все домашние задания на этот день отмечены выполненными",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LoadingDayCard(date: LocalDate) {
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        color = MiuixTheme.colorScheme.surface.copy(alpha = 0.72f),
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Загрузка…",
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = dayFullText(date),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        }
    }
}

@Composable
private fun EmptyDayCard(state: UiState, selectedDate: LocalDate) {
    val weekend = selectedDate.dayOfWeek == DayOfWeek.SATURDAY ||
        selectedDate.dayOfWeek == DayOfWeek.SUNDAY
    val weekCount = state.diary?.days?.values?.sumOf { it.size } ?: 0
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
        color = MiuixTheme.colorScheme.surface.copy(alpha = 0.72f),
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (weekend) "Выходной" else "Уроков нет",
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = dayFullText(selectedDate),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
            if (!weekend && weekCount > 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "В другие дни этой недели загружено уроков: $weekCount",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    textAlign = TextAlign.Center
                )
            } else if (!weekend && state.diary != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Сервер не вернул уроков на эту неделю",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun LessonCard(
    lesson: Lesson,
    date: LocalDate,
    state: UiState,
    vm: DiaryViewModel,
    isCurrent: Boolean,
    onClick: (Rect) -> Unit
) {
    var badgeBounds by remember { mutableStateOf(Rect.Zero) }
    val hwKey = homeworkKey(state.selectedGuid, date, lesson)
    val hwStatus = state.homeworkStatuses[hwKey] ?: HomeworkStatus.TODO
    val isDone = hwStatus == HomeworkStatus.DONE
    val isDoing = hwStatus == HomeworkStatus.DOING
    val (timeBegin, timeEnd) = effectiveLessonTime(
        lesson.number,
        lesson.timeBegin,
        lesson.timeEnd,
        state.appearance.shortenedLessons
    )
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onClick(badgeBounds) },
        contentPadding = PaddingValues(12.dp),
        border = if (isCurrent) {
            BorderStroke(2.dp, MiuixTheme.colorScheme.primary)
        } else {
            null
        },
        glassBlur = true
    ) {
        Row(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.width(54.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.onGloballyPositioned { badgeBounds = it.boundsInRoot() },
                    shape = ContinuousRoundedRectangle(14.dp),
                    color = if (isCurrent) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.primaryContainer
                ) {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = lesson.number?.toString()
                                ?: lesson.subject.trim().firstOrNull()?.uppercaseChar()?.toString()
                                ?: "•",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) MiuixTheme.colorScheme.onPrimary
                            else MiuixTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                timeBegin?.take(5)?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = it,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
                timeEnd?.take(5)?.let {
                    Text(
                        text = it,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = lesson.subject,
                        style = MiuixTheme.textStyles.subtitle,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (isCurrent) {
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            shape = ContinuousRoundedRectangle(8.dp),
                            color = MiuixTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Сейчас",
                                style = MiuixTheme.textStyles.footnote2,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    if (lesson.marks.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            lesson.marks.take(4).forEach { MarkChip(it) }
                        }
                    }
                }
                val teacher = lesson.teacher
                if (!teacher.isNullOrBlank()) {
                    Text(
                        text = teacher,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
                lesson.topic?.let {
                    Spacer(Modifier.height(4.dp))
                    Text("Тема: $it", style = MiuixTheme.textStyles.footnote1)
                }
                lesson.homework?.let { hw ->
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = MiuixTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f),
                        shape = ContinuousRoundedRectangle(14.dp)
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Домашнее задание",
                                    style = MiuixTheme.textStyles.footnote2,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                when {
                                    isDone -> Text(
                                        text = "выполнено",
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.primary
                                    )
                                    isDoing -> Text(
                                        text = "в работе",
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = hw,
                                style = MiuixTheme.textStyles.footnote1,
                                color = if (isDone) MiuixTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.62f)
                                else MiuixTheme.colorScheme.onSecondaryContainer,
                                textDecoration = if (isDone) TextDecoration.LineThrough else null
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    state = ToggleableState(isDone),
                                    onClick = {
                                        vm.setHomeworkDone(date, lesson, !isDone)
                                    }
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = "Сделано",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.bouncyClickable(pressedScale = 0.94f) {
                                        vm.setHomeworkDone(date, lesson, !isDone)
                                    }
                                )
                                Spacer(Modifier.weight(1f))
                                DiaryTextButton(
                                    onClick = { vm.toggleHomeworkDoing(date, lesson) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text(
                                        text = if (isDoing) "В работе ✓" else "В работе",
                                        style = MiuixTheme.textStyles.footnote2
                                    )
                                }
                            }
                        }
                    }
                }
                lesson.prevHomework?.let { prev ->
                    Spacer(Modifier.height(4.dp))
                    val prefix = if (!lesson.prevHomeworkDate.isNullOrBlank()) {
                        "На урок (${lesson.prevHomeworkDate}):"
                    } else {
                        "На этот урок:"
                    }
                    Text(
                        text = "$prefix $prev",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
                if (lesson.absences.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Пропуск: ${lesson.absences.joinToString(", ")}",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
