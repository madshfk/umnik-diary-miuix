package com.madshfk.diary.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

@Composable
fun MainScreen(state: UiState, vm: DiaryViewModel) {
    var expanded by remember { mutableStateOf<ExpandedLesson?>(null) }
    BackHandler(enabled = state.tab != 0 && expanded == null) { vm.selectTab(0) }
    LaunchedEffect(state.tab) { expanded = null }

    val hazeState = remember { HazeState() }
    val appearance = state.appearance
    val quickMode = appearance.quickMode
    var onlyUnfinished by rememberSaveable { mutableStateOf(false) }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val topInset = with(density) { headerHeightPx.toDp() }
    val bottomBlurPx = with(density) { 150.dp.roundToPx() }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Content scrolls beneath the headers and the dock, and is captured as the blur source.
        Box(
            Modifier
                .fillMaxSize()
                .then(if (quickMode) Modifier else Modifier.haze(hazeState))
        ) {
            WallpaperBackground(
                wallpaperId = appearance.wallpaper,
                customVersion = appearance.customWallpaperVersion,
                modifier = Modifier.fillMaxSize()
            )
            AnimatedContent(
                targetState = state.tab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(animationSpec = tween(300)) { it / 6 } +
                            fadeIn(animationSpec = tween(240))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(300)) { -it / 6 } +
                                fadeOut(animationSpec = tween(180)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(300)) { -it / 6 } +
                            fadeIn(animationSpec = tween(240))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(300)) { it / 6 } +
                                fadeOut(animationSpec = tween(180)))
                    }
                },
                label = "tabContent"
            ) { tab ->
                when (tab) {
                    0 -> DiaryScreen(
                        state = state,
                        vm = vm,
                        topInset = topInset,
                        onlyUnfinished = onlyUnfinished,
                        onToggleUnfinished = { onlyUnfinished = !onlyUnfinished },
                        onLessonClick = { lesson, anchor ->
                            expanded = ExpandedLesson(lesson, anchor)
                        }
                    )
                    1 -> MarksScreen(state, vm, topInset = topInset)
                    2 -> ProfileScreen(state, vm, topInset = topInset)
                    else -> SettingsScreen(state, vm, topInset = topInset)
                }
            }
        }

        // Gradient blur along screen edges (fades to sharp content toward the middle).
        if (appearance.blurBottom) {
            EdgeBlurStrip(
                hazeState = hazeState,
                isTop = false,
                heightPx = bottomBlurPx,
                blurStrength = appearance.blurStrength,
                quickMode = quickMode,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        if (appearance.blurTop) {
            EdgeBlurStrip(
                hazeState = hazeState,
                isTop = true,
                heightPx = headerHeightPx,
                blurStrength = appearance.blurStrength,
                quickMode = quickMode,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        // Crisp headers drawn above the top blur strip.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .then(
                    if (!appearance.blurTop) {
                        Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                    } else {
                        Modifier
                    }
                )
                .onSizeChanged { headerHeightPx = it.height }
        ) {
            when (state.tab) {
                0 -> DiaryHeaderOverlay(
                    state = state,
                    vm = vm,
                    onlyUnfinished = onlyUnfinished,
                    onToggleUnfinished = { onlyUnfinished = !onlyUnfinished }
                )
                1 -> MarksHeaderOverlay(state, vm)
                2 -> ProfileHeaderOverlay()
                else -> SettingsHeaderOverlay()
            }
        }

        FloatingDock(
            selectedIndex = state.tab,
            onSelect = vm::selectTab,
            hazeState = hazeState,
            blurStrength = appearance.blurStrength,
            quickMode = quickMode,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 10.dp)
        )

        val exp = expanded
        if (exp != null) {
            LessonExpandedOverlay(
                expanded = exp,
                onClose = { expanded = null }
            )
        }
    }
}
