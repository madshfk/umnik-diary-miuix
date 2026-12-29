package com.madshfk.diary.ui

import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.BackEventCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import com.madshfk.diary.data.parseDockItems
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalControlLensHostBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop as glasmioLayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop as rememberGlasmioLayerBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

@Composable
fun MainScreen(state: UiState, vm: DiaryViewModel) {
    var expanded by remember { mutableStateOf<ExpandedLesson?>(null) }
    LaunchedEffect(state.tab) { expanded = null }
    LaunchedEffect(state.searchOpen) { if (state.searchOpen) expanded = null }

    val appearance = state.appearance
    val glasmio = isGlasmioDesign(appearance)
    val quickMode = appearance.quickMode
    // Miuix LayerBackdrop: the content below is captured once and sampled by the glass dock
    // and by the edge blur strips. A separate backdrop records only the wallpaper/background
    // so glass lesson cards never sample themselves.
    val cardBackdrop = rememberLayerBackdrop()
    val dockBackdrop = rememberLayerBackdrop()
    // Glasmio: отдельный backdrop только для обоев, чтобы стеклянные карточки
    // не сэмплировали сами себя (а док сэмплировал обои + контент вкладки).
    val glasmioCardBackdrop = rememberGlasmioLayerBackdrop()
    var onlyUnfinished by rememberSaveable { mutableStateOf(false) }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var diaryTitleHeightPx by remember { mutableIntStateOf(0) }
    var diaryPanelHeightPx by remember { mutableIntStateOf(0) }
    var diaryPanelOffsetPx by remember { mutableFloatStateOf(0f) }
    var diaryPanelInitialized by remember { mutableStateOf(false) }
    var diaryPanelSettling by remember { mutableStateOf(false) }
    var diaryHintReady by remember { mutableStateOf(false) }
    val gazeTarget = remember { mutableStateOf<Offset?>(null) }
    val gazeTracker = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pressed = event.changes.firstOrNull { it.pressed }
                if (pressed != null) {
                    gazeTarget.value = pressed.position
                } else if (gazeTarget.value != null) {
                    gazeTarget.value = null
                }
            }
        }
    }
    LaunchedEffect(state.diaryLoading, state.diaryFetchedAt, state.diaryOffline, state.diary) {
        if (!state.diaryLoading && state.diary != null &&
            state.diaryFetchedAt != null && !state.diaryOffline
        ) {
            diaryHintReady = true
        }
    }
    var rootHeightPx by remember { mutableIntStateOf(0) }
    var searchAnchor by remember { mutableStateOf(Rect.Zero) }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val statusBarPx = WindowInsets.statusBars.getTop(density).coerceAtLeast(0)
    val hideThresholdPx = with(density) { 48.dp.toPx() }
    val scope = rememberCoroutineScope()

    // 1.3.0: AOSP-style predictive back animation (returning to the diary tab).
    var backProgress by remember { mutableFloatStateOf(0f) }
    var backEdgeLeft by remember { mutableStateOf(true) }
    val canPredictiveBack = state.tab != 0 && expanded == null && !state.searchOpen
    LaunchedEffect(state.tab) {
        if (state.tab == 0 && diaryPanelInitialized && diaryPanelHeightPx > 0) {
            diaryPanelOffsetPx = diaryPanelHeightPx.toFloat()
            diaryPanelSettling = false
        }
    }
    PredictiveBackHandler(enabled = canPredictiveBack) { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress.coerceIn(0f, 1f)
                backEdgeLeft = event.swipeEdge == BackEventCompat.EDGE_LEFT
            }
            vm.selectTab(0)
        } catch (_: CancellationException) {
            // Жест отменён — просто возвращаем масштаб.
        } finally {
            try {
                animate(
                    initialValue = backProgress,
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { value, _ -> backProgress = value }
            } catch (_: CancellationException) {
                backProgress = 0f
            }
        }
    }
    val backTransform = Modifier.graphicsLayer {
        val p = backProgress.coerceIn(0f, 1f)
        if (p > 0.001f) {
            val scale = 1f - 0.07f * p
            scaleX = scale
            scaleY = scale
            translationX = (if (backEdgeLeft) 1f else -1f) * p * 28.dp.toPx()
            shape = RoundedCornerShape(26.dp * p)
            clip = true
        }
    }

    fun settleDiaryPanel(target: Float) {
        if (diaryPanelSettling) return
        val maxOffset = diaryPanelHeightPx.coerceAtLeast(0).toFloat()
        val clamped = target.coerceIn(0f, maxOffset)
        diaryPanelSettling = true
        scope.launch {
            animate(
                initialValue = diaryPanelOffsetPx,
                targetValue = clamped,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { value, _ -> diaryPanelOffsetPx = value }
            diaryPanelSettling = false
        }
    }

    fun dragDiaryPanel(delta: Float) {
        if (diaryPanelSettling) return
        val maxOffset = diaryPanelHeightPx.coerceAtLeast(0).toFloat()
        diaryPanelOffsetPx = (diaryPanelOffsetPx - delta).coerceIn(0f, maxOffset)
    }

    fun finishDiaryPanelDrag() {
        if (diaryPanelSettling) return
        val maxOffset = diaryPanelHeightPx.coerceAtLeast(0).toFloat()
        settleDiaryPanel(if (diaryPanelOffsetPx > hideThresholdPx) maxOffset else 0f)
    }

    val panelHiddenFraction = if (diaryPanelHeightPx > 0) {
        (diaryPanelOffsetPx / diaryPanelHeightPx).coerceIn(0f, 1f)
    } else {
        0f
    }
    val topInsetPx = if (state.tab == 0) {
        (diaryTitleHeightPx + diaryPanelHeightPx - diaryPanelOffsetPx)
            .coerceAtLeast(diaryTitleHeightPx.toFloat())
    } else {
        headerHeightPx.toFloat()
    }
    val topInset = with(density) { topInsetPx.toDp() }
    val screenHeightDp = with(density) { rootHeightPx.toDp() }
    // Высоты размытия задаются в процентах от высоты экрана (расширенные настройки).
    val bottomBlurDp = screenHeightDp * (appearance.blurBottomHeight / 100f)
    val topBlurDp = screenHeightDp * (appearance.blurTopHeight / 100f)
    val bottomBlurPx = with(density) { bottomBlurDp.roundToPx() }
    val topBlurPx = with(density) { topBlurDp.roundToPx() }
    // Контент прокручивается выше дока и нижней blur-полосы, чтобы ничего не перекрывалось.
    val bottomInset = if (isLandscape) {
        maxOf(bottomBlurDp, 62.dp) + 14.dp
    } else {
        maxOf(bottomBlurDp, 92.dp) + 22.dp
    }
    val openSearch: (Rect) -> Unit = { anchor ->
        searchAnchor = anchor
        vm.openSearch()
    }
    val headerScrim = MiuixTheme.colorScheme.surface.copy(
        alpha = appearance.headerScrim.coerceIn(0f, 1f)
    )
    val dockItems = parseDockItems(appearance.dockItems)

    // Общий контент вкладок (без шапки и дока).
    val tabContent: @Composable () -> Unit = {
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
                    },
                    onOpenSearch = openSearch
                )
                1 -> MarksScreen(state, vm, topInset = topInset)
                2 -> ProfileScreen(state, vm, topInset = topInset)
                else -> SettingsScreen(state, vm, topInset = topInset)
            }
        }
    }

    // Шапки, док, ИИ-помощник, оверлеи и диалог обновления.
    val chrome: @Composable BoxScope.(Backdrop?) -> Unit = { dockBackdropArg ->
        // Crisp headers drawn above the top blur strip with a dense scrim so
        // scrolling content never bleeds through the header text.
        if (state.tab == 0) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerScrim)
                        .onSizeChanged { diaryTitleHeightPx = it.height }
                        .verticalDragAnywhere(
                            onDrag = { delta -> dragDiaryPanel(delta) },
                            onDragEnd = { finishDiaryPanelDrag() },
                            onDragCancel = { finishDiaryPanelDrag() }
                        )
                ) {
                    DiaryTitleHeader(
                        state = state,
                        vm = vm,
                        onOpenSearch = openSearch
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clipToBounds()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { translationY = -diaryPanelOffsetPx }
                            .background(headerScrim)
                            .onSizeChanged { measured ->
                                val height = measured.height
                                val wasHidden = !diaryPanelInitialized || diaryPanelHeightPx == 0 ||
                                    diaryPanelOffsetPx >= diaryPanelHeightPx - 1f
                                diaryPanelHeightPx = height
                                when {
                                    !diaryPanelInitialized -> {
                                        diaryPanelOffsetPx = height.toFloat()
                                        diaryPanelInitialized = true
                                    }
                                    wasHidden -> diaryPanelOffsetPx = height.toFloat()
                                    else -> diaryPanelOffsetPx =
                                        diaryPanelOffsetPx.coerceIn(0f, height.toFloat())
                                }
                            }
                            .verticalDragAnywhere(
                                onDrag = { delta -> dragDiaryPanel(delta) },
                                onDragEnd = { finishDiaryPanelDrag() },
                                onDragCancel = { finishDiaryPanelDrag() }
                            )
                    ) {
                        DiaryPanelHeader(
                            state = state,
                            vm = vm,
                            onlyUnfinished = onlyUnfinished,
                            onToggleUnfinished = { onlyUnfinished = !onlyUnfinished },
                            onOpenSearch = openSearch
                        )
                    }
                }
            }
        } else {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(headerScrim)
                    .onSizeChanged { headerHeightPx = it.height }
            ) {
                when (state.tab) {
                    1 -> MarksHeaderOverlay(state, vm)
                    2 -> ProfileHeaderOverlay()
                    else -> SettingsHeaderOverlay()
                }
            }
        }

        if (state.tab == 0 && diaryHintReady && diaryPanelHeightPx > 0 &&
            panelHiddenFraction > 0.05f
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = with(density) { diaryTitleHeightPx.toDp() } + 2.dp)
                    .size(width = 44.dp, height = 22.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .clickable { settleDiaryPanel(0f) }
                    .semantics {
                        role = Role.Button
                        contentDescription = "Развернуть панель"
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 28.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.55f))
                )
            }
        }

        // Нижний док: Miuix GlassNavigationBar или Glasmio GlassSurface.
        FloatingDock(
            selectedIndex = state.tab,
            items = dockItems,
            onSelect = vm::selectTab,
            onAction = { id ->
                when (id) {
                    "search" -> openSearch(Rect.Zero)
                    "notes" -> vm.openTodayNote()
                }
            },
            backdrop = dockBackdropArg,
            modifier = Modifier.align(Alignment.BottomCenter),
            showLabels = appearance.dockLabels,
            maxWidthDp = if (isLandscape) 360 else null,
            compact = isLandscape,
            glasmio = glasmio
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

        SearchOverlayHost(
            open = state.searchOpen,
            anchor = searchAnchor,
            state = state,
            vm = vm
        )

        // В Glasmio-режиме ИИ-хост живёт внутри GlasmioBackdropHost (нужен его стеклянный контекст).
        if (glasmio && expanded == null && !state.searchOpen) {
            AiAssistantHost(state = state, vm = vm)
        }

        UpdateDialog(state = state, vm = vm)
    }

    CompositionLocalProvider(
        LocalAppearance provides appearance,
        LocalBottomInset provides bottomInset,
        LocalGazeTarget provides gazeTarget
    ) {
        val useGlasmioHost = glasmio && !quickMode
        if (useGlasmioHost) {
            GlasmioBackdropHost(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.background)
                    .onSizeChanged { rootHeightPx = it.height }
                    .then(gazeTracker),
                sampledContent = { _ ->
                    Box(Modifier.fillMaxSize()) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .glasmioLayerBackdrop(glasmioCardBackdrop)
                        ) {
                            WallpaperBackground(
                                wallpaperId = appearance.wallpaper,
                                customVersion = appearance.customWallpaperVersion,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(Modifier.fillMaxSize().then(backTransform)) {
                            CompositionLocalProvider(
                                LocalGlassBackdrop provides glasmioCardBackdrop,
                                LocalBlurBackdrop provides glasmioCardBackdrop,
                                LocalControlLensHostBackdrop provides glasmioCardBackdrop
                            ) {
                                tabContent()
                            }
                        }
                    }
                },
                overlayContent = { _ ->
                    Box(Modifier.fillMaxSize().then(backTransform)) {
                        chrome(null)
                    }
                }
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.background)
                    .onSizeChanged { rootHeightPx = it.height }
                    .then(gazeTracker)
            ) {
                if (glasmio) {
                    // Быстрый режим Glasmio: без backdrop-хоста и размытия, но все
                    // Glasmio-компоненты и анимации остаются на месте.
                    val quickBackdrop = remember { emptyBackdrop() }
                    WallpaperBackground(
                        wallpaperId = appearance.wallpaper,
                        customVersion = appearance.customWallpaperVersion,
                        modifier = Modifier.fillMaxSize()
                    )
                    CompositionLocalProvider(
                        LocalGlassBackdrop provides quickBackdrop,
                        LocalBlurBackdrop provides quickBackdrop,
                        LocalControlLensHostBackdrop provides quickBackdrop
                    ) {
                        Box(Modifier.fillMaxSize().then(backTransform)) {
                            tabContent()
                            chrome(null)
                        }
                    }
                } else {
                    // Miuix: обои входят в слой dockBackdrop, иначе размытие краёв и стекло
                    // дока сэмплируют прозрачную сцену без обоев (серый смаз).
                    // cardBackdrop внутри записывает только обои — для стеклянных карточек уроков.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .layerBackdrop(dockBackdrop)
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .layerBackdrop(cardBackdrop)
                        ) {
                            WallpaperBackground(
                                wallpaperId = appearance.wallpaper,
                                customVersion = appearance.customWallpaperVersion,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(Modifier.fillMaxSize().then(backTransform)) {
                            CompositionLocalProvider(LocalMiuixBackdrop provides cardBackdrop) {
                                tabContent()
                            }
                        }
                    }

                    // Miuix progressive blur along screen edges (fades to sharp content toward the middle).
                    if (appearance.blurBottom) {
                        EdgeBlurStrip(
                            backdrop = dockBackdrop,
                            isTop = false,
                            heightPx = bottomBlurPx,
                            blurStrength = appearance.blurStrength,
                            quickMode = quickMode,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                    if (appearance.blurTop) {
                        EdgeBlurStrip(
                            backdrop = dockBackdrop,
                            isTop = true,
                            heightPx = topBlurPx,
                            blurStrength = appearance.blurStrength,
                            quickMode = quickMode,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }

                    chrome(dockBackdrop)

                    // ИИ-помощник вынесен за пределы layerBackdrop: так его стеклянный фон
                    // размывает содержимое приложения под собой, а не сам себя.
                    if (!glasmio && expanded == null && !state.searchOpen) {
                        AiAssistantHost(state = state, vm = vm, backdrop = dockBackdrop)
                    }
                }
            }
        }
    }
}
