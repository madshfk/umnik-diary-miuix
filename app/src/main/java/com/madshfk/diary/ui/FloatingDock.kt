package com.madshfk.diary.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

private val DockHeight = 54.dp
private val DockSlotWidth = 52.dp
private val DockGap = 4.dp
private val DockPadH = 10.dp

private val RingBaseWidth = 52.dp
private val RingBaseHeight = 36.dp
private val RingMaxTrail = 26.dp

private data class DockItem(val icon: ImageVector, val label: String)

private val dockItems = listOf(
    DockItem(Icons.Default.DateRange, "Дневник"),
    DockItem(Icons.Default.Star, "Оценки"),
    DockItem(Icons.Default.Person, "Профиль"),
    DockItem(Icons.Default.Settings, "Настройки")
)

@Composable
fun FloatingDock(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    hazeState: HazeState,
    blurStrength: Float,
    quickMode: Boolean,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val maxTrailPx = with(density) { RingMaxTrail.toPx() }

    var indicatorValue by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var pressed by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var hoveredIndex by remember { mutableStateOf(selectedIndex) }
    // Smoothed finger velocity in px/s (signed) and the trailing-edge stretch in px.
    var dragVelocity by remember { mutableFloatStateOf(0f) }
    var trailPx by remember { mutableFloatStateOf(0f) }

    val dockWidth = DockSlotWidth * dockItems.size +
        DockGap * (dockItems.size - 1) + DockPadH * 2

    // Spring-follow the active / pressed icon while the finger is not dragging.
    LaunchedEffect(pressed, isDragging, selectedIndex, hoveredIndex) {
        if (!isDragging) {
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

    // Velocity-driven trailing edge: the outline stretches in motion and relaxes when the finger stops.
    LaunchedEffect(pressed) {
        if (!pressed) {
            dragVelocity = 0f
            if (trailPx != 0f) {
                animate(
                    initialValue = trailPx,
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.58f,
                        stiffness = Spring.StiffnessMedium
                    )
                ) { value, _ -> trailPx = value }
            }
            return@LaunchedEffect
        }
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            // Friction: a finger that stopped moving settles the outline back to its static pose.
            dragVelocity *= exp(-dt * 6.5f)
            if (abs(dragVelocity) < 6f) dragVelocity = 0f
            val target = ((dragVelocity / 1500f).coerceIn(-1f, 1f)) * maxTrailPx
            val k = (1f - exp(-dt * 18f)).coerceIn(0f, 1f)
            trailPx += (target - trailPx) * k
        }
    }

    val squish by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.5f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ringSquish"
    )
    val dockScale by animateFloatAsState(
        targetValue = if (pressed) 1.012f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dockScale"
    )

    val shape = RoundedCornerShape(percent = 50)
    val surface = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary
    val borderColors = if (dark) {
        listOf(
            Color.White.copy(alpha = 0.38f),
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = 0.22f)
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.88f),
            Color.White.copy(alpha = 0.22f),
            Color.White.copy(alpha = 0.60f)
        )
    }

    val clampedBlur = blurStrength.coerceIn(0f, 1f)
    val glassModifier = if (quickMode) {
        Modifier
            .clip(shape)
            .background(surface.copy(alpha = 0.94f))
    } else {
        Modifier
            .clip(shape)
            .hazeChild(state = hazeState) {
                blurRadius = (2f + 34f * clampedBlur).dp
                backgroundColor = surface
                tints = listOf(
                    HazeTint(surface.copy(alpha = 0.46f + 0.18f * (1f - clampedBlur)))
                )
                fallbackTint = HazeTint(surface.copy(alpha = 0.94f))
                noiseFactor = 0.04f
            }
    }

    Box(
        modifier = modifier
            .width(dockWidth)
            .height(DockHeight)
            .graphicsLayer {
                scaleX = dockScale
                scaleY = dockScale
            }
            .shadow(
                elevation = 14.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.20f),
                spotColor = Color.Black.copy(alpha = 0.24f)
            )
            .then(glassModifier)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.07f else 0.22f),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(borderColors),
                shape = shape
            )
            .pointerInput(dockItems.size) {
                val pad = DockPadH.toPx()
                val slotW = DockSlotWidth.toPx()
                val gap = DockGap.toPx()
                val spacing = slotW + gap
                val lastIndex = dockItems.lastIndex

                fun indexForX(x: Float): Int =
                    ((x - pad - slotW / 2f) / spacing).roundToInt().coerceIn(0, lastIndex)

                fun positionForX(x: Float): Float =
                    ((x - pad - slotW / 2f) / spacing).coerceIn(0f, lastIndex.toFloat())

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    isDragging = false
                    dragVelocity = 0f
                    hoveredIndex = indexForX(down.position.x)
                    var dragging = false
                    var lastX = down.position.x
                    var lastTime = down.uptimeMillis

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                val target = indexForX(change.position.x)
                                hoveredIndex = target
                                if (dragging) isDragging = false
                                pressed = false
                                onSelect(target)
                                break
                            }

                            val totalDx = change.position.x - down.position.x
                            if (!dragging && abs(totalDx) > viewConfiguration.touchSlop) {
                                dragging = true
                                isDragging = true
                                indicatorValue = positionForX(change.position.x)
                                hoveredIndex = indexForX(change.position.x)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }

                            if (dragging) {
                                val now = change.uptimeMillis
                                val dt = (now - lastTime).coerceIn(1L, 50L) / 1000f
                                val instantVelocity = (change.position.x - lastX) / dt
                                dragVelocity = dragVelocity * 0.35f + instantVelocity * 0.65f
                                indicatorValue = positionForX(change.position.x)
                                val newHover = indexForX(change.position.x)
                                if (newHover != hoveredIndex) {
                                    hoveredIndex = newHover
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                change.consume()
                            }
                            lastX = change.position.x
                            lastTime = change.uptimeMillis
                        }
                    } finally {
                        if (dragging && isDragging) {
                            val target = hoveredIndex.coerceIn(0, lastIndex)
                            isDragging = false
                            pressed = false
                            onSelect(target)
                        } else if (pressed) {
                            pressed = false
                        }
                    }
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val pad = DockPadH.toPx()
            val slotW = DockSlotWidth.toPx()
            val gap = DockGap.toPx()
            val spacing = slotW + gap
            val centerX = pad + slotW / 2f + indicatorValue * spacing
            val centerY = size.height / 2f

            // Squish when pressed, plus a small symmetric stretch during tab spring motion.
            val baseW = RingBaseWidth.toPx() + 5.dp.toPx() * squish
            val baseH = RingBaseHeight.toPx() - 7.dp.toPx() * squish
            val springDelta = if (pressed) 0f else abs(selectedIndex - indicatorValue)
            val springStretch = (springDelta * 10.dp.toPx()).coerceAtMost(16.dp.toPx())

            // The trailing side lags behind the finger depending on velocity:
            // moving right extends the left edge, moving left extends the right edge.
            val trail = trailPx.coerceIn(-maxTrailPx, maxTrailPx)
            val left = centerX - baseW / 2f - springStretch / 2f -
                (if (trail > 0f) trail else 0f)
            val right = centerX + baseW / 2f + springStretch / 2f +
                (if (trail < 0f) -trail else 0f)
            val ringW = right - left
            val top = centerY - baseH / 2f
            val radius = CornerRadius(baseH / 2f, baseH / 2f)

            drawRoundRect(
                color = primary.copy(alpha = if (dark) 0.20f else 0.10f),
                topLeft = Offset(left, top),
                size = Size(ringW, baseH),
                cornerRadius = radius
            )
            drawRoundRect(
                color = primary.copy(alpha = 0.88f),
                topLeft = Offset(left, top),
                size = Size(ringW, baseH),
                cornerRadius = radius,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = DockPadH),
            horizontalArrangement = Arrangement.spacedBy(DockGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            dockItems.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                val isHovered = pressed && index == hoveredIndex
                val iconScale by animateFloatAsState(
                    targetValue = when {
                        isHovered -> 1.22f
                        isSelected -> 1.08f
                        else -> 1f
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "dockIconScale-$index"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected || isHovered) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dockIconTint-$index"
                )

                Box(
                    modifier = Modifier
                        .width(DockSlotWidth)
                        .fillMaxHeight()
                        .semantics {
                            contentDescription = item.label
                            role = Role.Tab
                            selected = isSelected
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier
                            .size(23.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                }
            }
        }
    }
}
