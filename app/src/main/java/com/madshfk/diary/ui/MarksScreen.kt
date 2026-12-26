package com.madshfk.diary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import com.madshfk.diary.data.MarkDetail
import com.madshfk.diary.data.MarksPeriodSummary
import com.madshfk.diary.data.SubjectMarks
import com.madshfk.diary.data.effectiveWeights
import com.madshfk.diary.data.hasNonUnitWeights
import com.madshfk.diary.data.isRiskMark
import com.madshfk.diary.data.marksNeededFor
import com.madshfk.diary.data.periodKeyOf
import com.madshfk.diary.data.weightedAverage
import com.madshfk.diary.data.weightedSum
import java.util.Locale
import kotlin.math.abs

private data class MarkDetailTarget(
    val subject: SubjectMarks,
    val index: Int
)

@Composable
fun MarksHeaderOverlay(state: UiState, vm: DiaryViewModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Оценки",
                    style = headerTextStyle(),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                val fetchedAt = state.marksFetchedAt
                when {
                    state.marksLoading -> Text(
                        text = "обновление…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    fetchedAt != null -> Text(
                        text = cacheUpdatedText(fetchedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.marksOffline) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.tertiary,
                        textAlign = TextAlign.Center
                    )
                    state.marksFromCache -> Text(
                        text = "из кэша",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        textAlign = TextAlign.Center
                    )
                }
            }
            ExpressiveIconButton(
                onClick = vm::refresh,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Обновить")
            }
        }

        if (state.marksOffline) {
            OfflineBanner(
                message = state.marksOfflineMessage,
                fetchedAt = state.marksFetchedAt,
                onRetry = vm::loadMarks
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarksScreen(state: UiState, vm: DiaryViewModel, topInset: Dp = 0.dp) {
    var detailTarget by remember { mutableStateOf<MarkDetailTarget?>(null) }
    val totalRisks = remember(state.marks) {
        state.marks.sumOf { sm -> sm.marks.count { isRiskMark(it) } }
    }

    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(topInset))

        if (state.periods.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = state.periods,
                    key = { "${it.name}_${it.dateBegin}_${it.dateEnd}" }
                ) { period ->
                    val selected = state.selectedPeriod?.let {
                        it.name == period.name &&
                            it.dateBegin == period.dateBegin &&
                            it.dateEnd == period.dateEnd
                    } == true
                    DiaryFilterChip(
                        selected = selected,
                        onClick = { vm.selectPeriod(period) },
                        label = { Text(period.name, maxLines = 1) }
                    )
                }
            }
        }

        if (state.marksHistory.isNotEmpty()) {
            PeriodComparison(
                state = state,
                totalRisks = totalRisks,
                onSelectSummary = { summary ->
                    state.periods.firstOrNull { periodKeyOf(it) == summary.key }
                        ?.let { vm.selectPeriod(it) }
                }
            )
        }

        when {
            state.marksLoading && state.marks.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.marksError != null && state.marks.isEmpty() -> {
                ErrorBox(state.marksError, onRetry = vm::loadMarks)
            }
            state.marks.isEmpty() -> {
                Box(
                    Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.periods.isEmpty()) "Нет данных о периоде"
                        else "Оценок за период нет",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = LocalBottomInset.current
                    ),
                    verticalArrangement = Arrangement.spacedBy(cardSpacing())
                ) {
                    val err = state.marksError
                    if (err != null) {
                        item {
                            Text(
                                text = err,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    itemsIndexed(
                        items = state.marks,
                        key = { _, sm -> sm.subject }
                    ) { index, sm ->
                        AppearItem(index = index) {
                            SubjectMarksCard(
                                sm = sm,
                                onMarkClick = { markIndex ->
                                    detailTarget = MarkDetailTarget(sm, markIndex)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val target = detailTarget
    if (target != null) {
        MarkDetailSheet(
            target = target,
            onDismiss = { detailTarget = null }
        )
    }
}

@Composable
private fun PeriodComparison(
    state: UiState,
    totalRisks: Int,
    onSelectSummary: (MarksPeriodSummary) -> Unit
) {
    val selectedKey = periodKeyOf(state.selectedPeriod)
    val history = state.marksHistory
    val selectedIndex = history.indexOfFirst { it.key == selectedKey }
    val selected = history.getOrNull(selectedIndex)
    val previous = if (selectedIndex > 0) history.getOrNull(selectedIndex - 1) else null

    val historyListState = rememberLazyListState()
    LaunchedEffect(selectedIndex, history.size) {
        if (selectedIndex > 0) historyListState.animateScrollToItem(selectedIndex)
    }
    Column {
        LazyRow(
            state = historyListState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = history,
                key = { it.key }
            ) { summary ->
                val isSelected = summary.key == selectedKey
                val avg = summary.average?.let { formatAverage(it) } ?: "—"
                val riskSuffix = if (summary.riskCount > 0) " · !${summary.riskCount}" else ""
                DiaryFilterChip(
                    selected = isSelected,
                    onClick = { onSelectSummary(summary) },
                    label = { Text("${summary.periodName}: $avg$riskSuffix", maxLines = 1) }
                )
            }
        }
        val avg = selected?.average
        val prevAvg = previous?.average
        val deltaText = if (avg != null && prevAvg != null) {
            val delta = avg - prevAvg
            val sign = if (delta >= 0) "+" else "−"
            "к «${previous.periodName}»: $sign${String.format(Locale.US, "%.2f", abs(delta))}"
        } else {
            null
        }
        if (totalRisks > 0 || deltaText != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (totalRisks > 0) {
                    Text(
                        text = "Риски по оценкам: $totalRisks",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.weight(1f))
                if (deltaText != null) {
                    val positive = (avg ?: 0.0) >= (prevAvg ?: 0.0)
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (positive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubjectMarksCard(
    sm: SubjectMarks,
    onMarkClick: (Int) -> Unit
) {
    val riskCount = sm.marks.count { isRiskMark(it) }
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = sm.subject,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (riskCount > 0) {
                Text(
                    text = "Риск: $riskCount",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
            val avg = sm.average ?: weightedAverage(sm.marks, sm.weights)
            if (avg != null) {
                val (bg, fg) = averageColors(avg)
                Box(
                    Modifier
                        .background(bg, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = formatAverage(avg),
                        color = fg,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        if (sm.marks.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                sm.marks.forEachIndexed { index, mark ->
                    Box(
                        modifier = Modifier.bouncyClickable(pressedScale = 0.88f) {
                            onMarkClick(index)
                        }
                    ) {
                        MarkChip(
                            mark = mark,
                            modifier = if (isRiskMark(mark)) {
                                Modifier.background(
                                    MaterialTheme.colorScheme.errorContainer,
                                    RoundedCornerShape(10.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }
        }
        val extras = buildList {
            sm.passes?.takeIf { it > 0 }?.let { add("пропуски: $it") }
            sm.illes?.takeIf { it > 0 }?.let { add("по болезни: $it") }
            sm.noshow?.takeIf { it > 0 }?.let { add("неявки: $it") }
            if (sm.marks.isNotEmpty() && hasNonUnitWeights(effectiveWeights(sm.marks, sm.weights))) {
                add("расчёт с учётом весов")
            }
        }
        if (extras.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = extras.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarkDetailSheet(
    target: MarkDetailTarget,
    onDismiss: () -> Unit
) {
    val sm = target.subject
    val mark = sm.marks.getOrNull(target.index) ?: return
    val detail = sm.details.getOrNull(target.index) ?: MarkDetail(mark = mark)
    var added by remember(sm.subject, target.index) { mutableStateOf<List<String>>(emptyList()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val baseWeights = effectiveWeights(sm.marks, sm.weights)
    val usedWeights = hasNonUnitWeights(baseWeights)
    val allMarks = sm.marks + added
    val allWeights = baseWeights + added.map { 1.0 }
    val currentAverage = weightedAverage(allMarks, allWeights)
    val (baseSum, baseWeightSum) = weightedSum(sm.marks, baseWeights)
    val need5 = marksNeededFor(baseSum, baseWeightSum, 5.0, 4.5)
    val need4 = marksNeededFor(baseSum, baseWeightSum, 4.0, 3.5)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = sm.subject,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                MarkChip(mark)
            }

            val infoRows = buildList {
                detail.date?.takeIf { it.isNotBlank() }?.let { add("Дата" to it) }
                detail.type?.takeIf { it.isNotBlank() }?.let { add("Тип работы" to it) }
                detail.periodName?.takeIf { it.isNotBlank() }?.let { add("Период" to it) }
                detail.weight?.takeIf { it > 0.0 && abs(it - 1.0) > 0.001 }?.let {
                    add("Вес оценки" to formatWeight(it))
                }
                detail.comment?.takeIf { it.isNotBlank() }?.let { add("Комментарий" to it) }
            }
            Spacer(Modifier.height(12.dp))
            if (infoRows.isNotEmpty()) {
                ExpressiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    infoRows.forEachIndexed { index, (label, value) ->
                        if (index > 0) Spacer(Modifier.height(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                Text(
                    text = "Дополнительных сведений об этой оценке сервер не передал.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(14.dp))
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Калькулятор среднего",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Средний балл",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatAverage(currentAverage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = if (usedWeights) {
                        "Расчёт с учётом весов оценок с сайта"
                    } else {
                        "Вес оценок с сайта не передан — считаем равные веса"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Проверить с новой оценкой:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("5", "4", "3", "2").forEach { value ->
                        DiaryFilterChip(
                            selected = false,
                            onClick = { added = added + value },
                            label = { Text("+$value") },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
                if (added.isNotEmpty()) {
                    TextButton(
                        onClick = { added = emptyList() },
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)
                    ) {
                        Text("Сбросить добавленные (${added.joinToString(", ")})")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Для 5 (средний ≥ 4.5): ${neededText(need5, "5")}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Для 4 (средний ≥ 3.5): ${neededText(need4, "4")}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (usedWeights) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Новые оценки считаются с весом 1.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun neededText(need: Int?, mark: String): String = when {
    need == null -> "недостижимо"
    need == 0 -> "уже достаточно"
    need == 1 -> "нужна ещё 1 оценка «$mark»"
    need in 2..4 -> "нужно ещё $need оценки «$mark»"
    else -> "нужно ещё $need оценок «$mark»"
}

private fun formatWeight(weight: Double): String =
    if (abs(weight - weight.toInt()) < 0.001) weight.toInt().toString()
    else String.format(Locale.US, "%.1f", weight)

private fun averageColors(avg: Double): Pair<Color, Color> = when {
    avg >= 4.5 -> Color(0xFFCDEFD2) to Color(0xFF14532D)
    avg >= 3.5 -> Color(0xFFD7E6FF) to Color(0xFF123E8C)
    avg >= 2.5 -> Color(0xFFFFE7B8) to Color(0xFF7A4A00)
    else -> Color(0xFFFFD9D4) to Color(0xFF9B1C14)
}
