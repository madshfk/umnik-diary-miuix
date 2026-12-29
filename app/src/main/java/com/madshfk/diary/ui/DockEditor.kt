package com.madshfk.diary.ui

import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import com.madshfk.diary.data.parseDockItems
import kotlin.math.roundToInt

data class DockItemSpec(
    val id: String,
    val label: String,
    val icon: ImageVector
)

val dockItemSpecs = listOf(
    DockItemSpec("diary", "Дневник", Icons.Default.Home),
    DockItemSpec("marks", "Оценки", Icons.Default.Star),
    DockItemSpec("profile", "Профиль", Icons.Default.Person),
    DockItemSpec("settings", "Настройки", Icons.Default.Settings),
    DockItemSpec("search", "Поиск", Icons.Default.Search),
    DockItemSpec("notes", "Заметка дня", Icons.Default.Edit)
)

fun dockSpec(id: String): DockItemSpec = dockItemSpecs.firstOrNull { it.id == id } ?: dockItemSpecs[0]

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockEditorDialog(
    state: UiState,
    vm: DiaryViewModel,
    onDismiss: () -> Unit
) {
    val saved = remember(state.appearance.dockItems) { parseDockItems(state.appearance.dockItems) }
    var draft by remember(saved) { mutableStateOf(saved) }
    var dockBounds by remember { mutableStateOf(Rect.Zero) }
    var availableBounds by remember { mutableStateOf(Rect.Zero) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    var dragStart by remember { mutableStateOf(Offset.Zero) }
    val cellPositions = remember { mutableStateMapOf<String, Offset>() }
    var boxOrigin by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val halfCell = with(density) { 32.dp.toPx() }

    fun toggle(id: String) {
        if (id in draft) {
            if (draft.size > 1) draft = draft - id
        } else if (draft.size < 4) {
            draft = draft + id
        }
    }

    fun finishDrag(id: String, start: Offset) {
        val point = start + dragDelta + Offset(halfCell, halfCell)
        if (availableBounds.contains(point) && id in draft && draft.size > 1) {
            draft = draft - id
        } else if (dockBounds.contains(point) && id !in draft && draft.size < 4) {
            draft = draft + id
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .onGloballyPositioned { boxOrigin = it.positionInRoot() }
        ) {
            val quick = useGlasmioGlass(LocalAppearance.current) && LocalAppearance.current.quickMode
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(Modifier.quickGlass(RoundedCornerShape(26.dp), quick)),
                shape = RoundedCornerShape(26.dp),
                color = if (quick) MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f)
                else MiuixTheme.colorScheme.surfaceContainerHigh
            ) {
                Box {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Док-бар",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Нажмите или перетащите иконку. В доке помещается до 4 иконок.",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Предпросмотр",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        // Зона дока: сюда перетаскивают иконки.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(30.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .border(
                                    1.dp,
                                    MiuixTheme.colorScheme.outline.copy(alpha = 0.25f),
                                    RoundedCornerShape(30.dp)
                                )
                                .onGloballyPositioned { dockBounds = it.boundsInRoot() }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (i in 0 until 4) {
                                    val id = draft.getOrNull(i)
                                    if (id != null) {
                                        DockCell(
                                            spec = dockSpec(id),
                                            selected = id == draggingId,
                                            inDock = true,
                                            modifier = Modifier.onGloballyPositioned {
                                                cellPositions["dock:$id"] = it.positionInRoot()
                                            },
                                            onClick = { toggle(id) },
                                            onDragStart = {
                                                dragStart = cellPositions["dock:$id"] ?: Offset.Zero
                                                draggingId = id
                                                dragDelta = Offset.Zero
                                            },
                                            onDrag = { amount -> dragDelta += amount },
                                            onDragEnd = {
                                                finishDrag(id, dragStart)
                                                draggingId = null
                                                dragDelta = Offset.Zero
                                            },
                                            onDragCancel = {
                                                draggingId = null
                                                dragDelta = Offset.Zero
                                            }
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "+",
                                                style = MiuixTheme.textStyles.title4,
                                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.5f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Кнопка «Применить» плавно появляется между предпросмотром и панелью выбора.
                        AnimatedVisibility(
                            visible = draft != saved,
                            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) +
                                fadeIn(),
                            exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) +
                                fadeOut()
                        ) {
                            DiaryButton(
                                onClick = { vm.setDockItems(draft) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                            ) {
                                Text("Применить")
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Доступные иконки",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { availableBounds = it.boundsInRoot() },
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            dockItemSpecs.forEach { spec ->
                                val inDock = spec.id in draft
                                DockCell(
                                    spec = spec,
                                    selected = inDock,
                                    inDock = false,
                                    modifier = Modifier.onGloballyPositioned {
                                        cellPositions["avail:${spec.id}"] = it.positionInRoot()
                                    },
                                    onClick = { toggle(spec.id) },
                                    onDragStart = {
                                        dragStart = cellPositions["avail:${spec.id}"] ?: Offset.Zero
                                        draggingId = spec.id
                                        dragDelta = Offset.Zero
                                    },
                                    onDrag = { amount -> dragDelta += amount },
                                    onDragEnd = {
                                        finishDrag(spec.id, dragStart)
                                        draggingId = null
                                        dragDelta = Offset.Zero
                                    },
                                    onDragCancel = {
                                        draggingId = null
                                        dragDelta = Offset.Zero
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Поиск и заметка дня исчезают с прежнего места, когда перенесены в док.",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            DiaryTextButton(onClick = onDismiss) {
                                Text("Готово")
                            }
                        }
                    }

                    // Летящая иконка при перетаскивании.
                    val dragging = draggingId
                    if (dragging != null) {
                        val spec = dockSpec(dragging)
                        val rel = dragStart + dragDelta - boxOrigin
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(rel.x.roundToInt(), rel.y.roundToInt())
                                }
                                .shadow(8.dp, CircleShape)
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(MiuixTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockCell(
    spec: DockItemSpec,
    selected: Boolean,
    inDock: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 0.9f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "dockCellScale"
    )
    Column(
        modifier = modifier
            .width(62.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (selected) 0.55f else 1f
            }
            .clickable(onClick = onClick)
            .pointerInput(spec.id) {
                detectDragGestures(
                    onDragStart = { onDragStart() },
                    onDrag = { change, amount ->
                        change.consume()
                        onDrag(amount)
                    },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragCancel
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(
                    if (inDock || selected) MiuixTheme.colorScheme.primaryContainer
                    else MiuixTheme.colorScheme.surfaceContainer
                )
                .border(
                    width = 1.dp,
                    color = if (inDock) MiuixTheme.colorScheme.primary.copy(alpha = 0.55f)
                    else MiuixTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = spec.label,
                tint = if (inDock || selected) MiuixTheme.colorScheme.onPrimaryContainer
                else MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(25.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = spec.label,
            style = MiuixTheme.textStyles.footnote2,
            color = if (inDock) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceContainerVariant,
            fontWeight = if (inDock) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
