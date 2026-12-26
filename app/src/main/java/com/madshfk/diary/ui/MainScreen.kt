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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

@Composable
fun MainScreen(state: UiState, vm: DiaryViewModel) {
    var expanded by remember { mutableStateOf<ExpandedLesson?>(null) }
    BackHandler(enabled = state.tab != 0 && expanded == null && !state.searchOpen) { vm.selectTab(0) }
    LaunchedEffect(state.tab) { expanded = null }
    LaunchedEffect(state.searchOpen) { if (state.searchOpen) expanded = null }

    // Miuix LayerBackdrop: the content below is captured once and sampled by the glass dock
    // and by the edge blur strips.
    val backdrop = rememberLayerBackdrop()
    val appearance = state.appearance
    val quickMode = appearance.quickMode
    var onlyUnfinished by rememberSaveable { mutableStateOf(false) }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var rootHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val topInset = with(density) { headerHeightPx.toDp() }
    val screenHeightDp = with(density) { rootHeightPx.toDp() }
    // Высоты размытия задаются в процентах от высоты экрана (расширенные настройки).
    val bottomBlurDp = screenHeightDp * (appearance.blurBottomHeight / 100f)
    val topBlurDp = screenHeightDp * (appearance.blurTopHeight / 100f)
    val bottomBlurPx = with(density) { bottomBlurDp.roundToPx() }
    val topBlurPx = with(density) { topBlurDp.roundToPx() }
    // Контент прокручивается выше дока и нижней blur-полосы, чтобы ничего не перекрывалось.
    val bottomInset = if (isLandscape) {
        maxOf(bottomBlurDp, 62.dp) + 10.dp
    } else {
        maxOf(bottomBlurDp, 92.dp) + 20.dp
    }

    CompositionLocalProvider(
        LocalAppearance provides appearance,
        LocalBottomInset provides bottomInset
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .onSizeChanged { rootHeightPx = it.height }
        ) {
            // Scrollable content lives inside the backdrop layer that the glass dock refracts.
            Box(
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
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
                        if (!appearance.animations) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else if (targetState > initialState) {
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
                            onLessonClick = { date, lesson, anchor ->
                                expanded = ExpandedLesson(lesson, anchor, date)
                            }
                        )
                        1 -> MarksScreen(state, vm, topInset = topInset)
                        2 -> ProfileScreen(state, vm, topInset = topInset)
                        else -> SettingsScreen(state, vm, topInset = topInset)
                    }
                }
            }

            // Miuix progressive blur along screen edges (fades to sharp content toward the middle).
            if (appearance.blurBottom) {
                EdgeBlurStrip(
                    backdrop = backdrop,
                    isTop = false,
                    heightPx = bottomBlurPx,
                    blurStrength = appearance.blurStrength,
                    quickMode = quickMode,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            if (appearance.blurTop) {
                EdgeBlurStrip(
                    backdrop = backdrop,
                    isTop = true,
                    heightPx = topBlurPx,
                    blurStrength = appearance.blurStrength,
                    quickMode = quickMode,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }

            // Crisp headers drawn above the top blur strip with a dense scrim so
            // scrolling content never bleeds through the header text.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surface.copy(
                            alpha = appearance.headerScrim.coerceIn(0.2f, 1f)
                        )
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

            // Miuix liquid-glass navigation bar; handles its own bottom inset padding.
            FloatingDock(
                selectedIndex = state.tab,
                onSelect = vm::selectTab,
                backdrop = backdrop,
                modifier = Modifier.align(Alignment.BottomCenter),
                showLabels = appearance.dockLabels,
                maxWidthDp = if (isLandscape) 360 else null
            )

            val exp = expanded
            if (exp != null) {
                LessonExpandedOverlay(
                    expanded = exp,
                    state = state,
                    vm = vm,
                    onClose = { expanded = null }
                )
            }

            if (state.searchOpen) {
                SearchOverlay(state = state, vm = vm)
            }
        }
    }
}
