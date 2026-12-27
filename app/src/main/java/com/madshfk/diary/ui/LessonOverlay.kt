package com.madshfk.diary.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import com.madshfk.diary.data.Lesson
import com.madshfk.diary.data.effectiveLessonTime
import com.madshfk.diary.data.lessonNoteKey
import java.time.LocalDate
import kotlinx.coroutines.CancellationException

data class ExpandedLesson(
    val lesson: Lesson,
    val anchor: Rect,
    val date: LocalDate
)

@Composable
fun LessonExpandedOverlay(
    expanded: ExpandedLesson,
    state: UiState,
    vm: DiaryViewModel,
    onClose: () -> Unit
) {
    val lesson = expanded.lesson
    var progress by remember { mutableFloatStateOf(0f) }
    var closing by remember { mutableStateOf(false) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(Unit) {
        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.86f,
                stiffness = Spring.StiffnessMediumLow
            )
        ) { value, _ -> progress = value }
    }

    LaunchedEffect(closing) {
        if (closing) {
            animate(
                initialValue = progress,
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.92f,
                    stiffness = Spring.StiffnessMedium
                )
            ) { value, _ -> progress = value }
            onClose()
        }
    }

    var backProgress by remember { mutableFloatStateOf(0f) }
    val requestClose: () -> Unit = {
        if (!closing) closing = true
    }
    PredictiveBackHandler(enabled = !closing) { events ->
        try {
            events.collect { event ->
                backProgress = event.progress.coerceIn(0f, 1f)
            }
            backProgress = 0f
            requestClose()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val widthPx = if (rootSize.width > 0) rootSize.width.toFloat() else 1f
    val heightPx = if (rootSize.height > 0) rootSize.height.toFloat() else 1f
    val p = progress.coerceIn(0f, 1.08f)
    val startSx = (expanded.anchor.width / widthPx).coerceIn(0.04f, 1f)
    val startSy = (expanded.anchor.height / heightPx).coerceIn(0.04f, 1f)
    val targetScaleX = startSx + (1f - startSx) * p
    val targetScaleY = startSy + (1f - startSy) * p
    val startCx = expanded.anchor.center.x
    val startCy = expanded.anchor.center.y
    val tx = (startCx - widthPx / 2f) * (1f - p)
    val ty = (startCy - heightPx / 2f) * (1f - p)
    val contentAlpha = ((progress - 0.25f) / 0.75f).coerceIn(0f, 1f)
    val cornerDp = (28f * (1f - progress.coerceIn(0f, 1f))).coerceAtLeast(0f).dp
    val shape = RoundedCornerShape(cornerDp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootSize = it.size }
            .background(Color.Black.copy(alpha = 0.52f * progress.coerceIn(0f, 1f)))
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val backScale = 1f - 0.05f * backProgress
                    this.scaleX = targetScaleX * backScale
                    this.scaleY = targetScaleY * backScale
                    translationX = tx
                    translationY = ty + backProgress * 20.dp.toPx()
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
                .clip(shape),
            shape = shape,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .alpha(contentAlpha)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(
                            modifier = Modifier.size(56.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lesson.number?.toString()
                                    ?: lesson.subject.trim().firstOrNull()?.uppercaseChar()?.toString()
                                    ?: "•",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = lesson.subject,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val (timeBegin, timeEnd) = effectiveLessonTime(
                            lesson.number,
                            lesson.timeBegin,
                            lesson.timeEnd,
                            state.appearance.shortenedLessons
                        )
                        val time = buildString {
                            timeBegin?.take(5)?.let { append(it) }
                            timeEnd?.take(5)?.let {
                                if (isNotEmpty()) append(" – ")
                                append(it)
                            }
                        }
                        val meta = listOfNotNull(
                            lesson.number?.let { "Урок $it" },
                            time.takeIf { it.isNotBlank() },
                            lesson.teacher?.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = requestClose) {
                        Icon(Icons.Default.Close, contentDescription = "Свернуть")
                    }
                }

                if (lesson.marks.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        lesson.marks.forEach { MarkChip(it) }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = "Домашнее задание",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = lesson.homework ?: "Не задано",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                lesson.topic?.let { topic ->
                    Spacer(Modifier.height(14.dp))
                    SectionBlock(title = "Тема урока", text = topic)
                }

                lesson.prevHomework?.let { prev ->
                    Spacer(Modifier.height(14.dp))
                    val title = if (!lesson.prevHomeworkDate.isNullOrBlank()) {
                        "Задание на урок (${lesson.prevHomeworkDate})"
                    } else {
                        "Задание на этот урок"
                    }
                    SectionBlock(title = title, text = prev)
                }

                if (lesson.absences.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    SectionBlock(
                        title = "Пропуски",
                        text = lesson.absences.joinToString(", "),
                        error = true
                    )
                }

                val noteKey = lessonNoteKey(expanded.date, lesson.number, lesson.subject)
                val noteValue = state.notes[noteKey].orEmpty()
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = noteValue,
                    onValueChange = { vm.setNote(noteKey, it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Заметка к уроку") },
                    placeholder = { Text("Например: повторить теорему, взять линейку") },
                    shape = RoundedCornerShape(18.dp),
                    minLines = 2,
                    maxLines = 5
                )

                val periodMark = lesson.periodMark?.trim().orEmpty()
                if (periodMark.isNotEmpty() &&
                    !periodMark.equals("false", ignoreCase = true) &&
                    !periodMark.equals("true", ignoreCase = true)
                ) {
                    Spacer(Modifier.height(14.dp))
                    SectionBlock(title = "Итоговая оценка", text = periodMark)
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun SectionBlock(title: String, text: String, error: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
