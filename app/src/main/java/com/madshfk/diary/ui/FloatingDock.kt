package com.madshfk.diary.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Book
import top.yukonga.miuix.kmp.icon.symbol.Profile
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Starred
import top.yukonga.miuix.kmp.symbol.toImageVector

/**
 * Bottom dock built from Miuix 0.9.5's liquid-glass [GlassNavigationBar].
 * The bar samples and refracts the content behind it through [backdrop].
 * Swipe down to tuck it away; drag up anywhere over it (or from the bottom edge)
 * to bring it back with a bouncy spring.
 */
@Composable
fun FloatingDock(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    maxWidthDp: Int? = null
) {
    val items = remember(showLabels) {
        listOf(
            GlassNavigationItem(
                icon = MiuixIcons.Symbol.Book.toImageVector(),
                label = if (showLabels) "Дневник" else "",
                contentDescription = "Дневник"
            ),
            GlassNavigationItem(
                icon = MiuixIcons.Symbol.Starred.toImageVector(),
                label = if (showLabels) "Оценки" else "",
                contentDescription = "Оценки"
            ),
            GlassNavigationItem(
                icon = MiuixIcons.Symbol.Profile.toImageVector(),
                label = if (showLabels) "Профиль" else "",
                contentDescription = "Профиль"
            ),
            GlassNavigationItem(
                icon = MiuixIcons.Symbol.Settings.toImageVector(),
                label = if (showLabels) "Настройки" else "",
                contentDescription = "Настройки"
            )
        )
    }
    val density = LocalDensity.current
    val maxDragPx = with(density) { 190.dp.toPx() }
    val hideThresholdPx = with(density) { 52.dp.toPx() }
    val scope = rememberCoroutineScope()
    val tap = rememberTapHaptic()
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var settling by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = {
                        if (!settling) {
                            // dragOffset already holds the current resting position
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        if (!settling) {
                            change.consume()
                            dragOffset = (dragOffset + dragAmount).coerceIn(0f, maxDragPx)
                        }
                    },
                    onDragEnd = {
                        if (!settling) {
                            val target = if (dragOffset > hideThresholdPx) maxDragPx else 0f
                            settling = true
                            scope.launch {
                                val start = dragOffset
                                animate(
                                    initialValue = start,
                                    targetValue = target,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) { value, _ -> dragOffset = value }
                                settling = false
                            }
                        }
                    },
                    onDragCancel = {
                        if (!settling) {
                            settling = true
                            scope.launch {
                                val start = dragOffset
                                animate(
                                    initialValue = start,
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) { value, _ -> dragOffset = value }
                                settling = false
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { translationY = dragOffset }
                .then(
                    if (maxWidthDp != null) {
                        Modifier
                            .widthIn(max = maxWidthDp.dp)
                            .fillMaxWidth()
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
        ) {
            GlassNavigationBar(
                items = items,
                selectedIndex = selectedIndex,
                onSelect = { index ->
                    tap()
                    onSelect(index)
                },
                backdrop = backdrop,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                defaultWindowInsetsPadding = true
            )
        }
        // Small handle appears when the dock is tucked away, showing where to swipe up.
        val hiddenFraction = (dragOffset / maxDragPx).coerceIn(0f, 1f)
        if (hiddenFraction > 0.05f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(
                        Color.White.copy(alpha = 0.55f * hiddenFraction)
                    )
            )
        }
    }
}
