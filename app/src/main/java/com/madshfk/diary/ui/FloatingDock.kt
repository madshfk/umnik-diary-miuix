package com.madshfk.diary.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.Backdrop as GlasmioBackdrop
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioAdaptiveNavigationDefaults
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBarWithTrailingItem
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarBottomMargin
import io.github.neoruaa.glasmio.ui.CompactBottomControlSize
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBar
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Book
import top.yukonga.miuix.kmp.icon.symbol.Profile
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Starred
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private fun miuixDockIcon(id: String): ImageVector = when (id) {
    "diary" -> MiuixIcons.Symbol.Book.toImageVector()
    "marks" -> MiuixIcons.Symbol.Starred.toImageVector()
    "profile" -> MiuixIcons.Symbol.Profile.toImageVector()
    "settings" -> MiuixIcons.Symbol.Settings.toImageVector()
    "search" -> androidx.compose.material.icons.Icons.Default.Search
    else -> androidx.compose.material.icons.Icons.Default.Edit
}

private fun glasmioDockIcon(id: String, selected: Boolean): SfSymbol = when (id) {
    "diary" -> if (selected) SfSymbol.HouseFilled else SfSymbol.House
    "marks" -> if (selected) SfSymbol.StarFilled else SfSymbol.Star
    "profile" -> SfSymbol.PersonFilled
    "settings" -> SfSymbol.Gearshape
    "search" -> SfSymbol.Search
    "notes" -> if (selected) SfSymbol.SquareStackFilled else SfSymbol.SquareStack
    else -> SfSymbol.Ellipsis
}

private fun tabIdForIndex(index: Int): String = when (index) {
    1 -> "marks"
    2 -> "profile"
    3 -> "settings"
    else -> "diary"
}

private fun indexForTabId(id: String): Int = when (id) {
    "marks" -> 1
    "profile" -> 2
    "settings" -> 3
    else -> 0
}

/**
 * Обёртка над backdrop дока Glasmio, добавляющая дополнительное размытие фона
 * (RenderEffect на saveLayer) поверх нативного размытия материала.
 */
private class BlurredBackdrop(
    private val source: GlasmioBackdrop,
    private val blurRadiusDp: Float,
    private val layer: GraphicsLayer
) : GlasmioBackdrop {
    override val isCoordinatesDependent: Boolean
        get() = source.isCoordinatesDependent

    override fun observeSourceChanges(observer: () -> Unit): () -> Unit =
        source.observeSourceChanges(observer)

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        val radius = with(density) { blurRadiusDp.dp.toPx() }
        if (radius < 0.5f) {
            with(source) { drawBackdrop(density, coordinates, layerBlock) }
            return
        }
        // Небольшой запас вокруг области дока, чтобы размытие не «съедало» край.
        val pad = (radius * 3f).roundToInt().coerceAtLeast(0)
        val recordedWidth = (size.width.roundToInt() + pad * 2).coerceAtLeast(1)
        val recordedHeight = (size.height.roundToInt() + pad * 2).coerceAtLeast(1)
        layer.renderEffect = BlurEffect(radius, radius)
        layer.translationX = -pad.toFloat()
        layer.translationY = -pad.toFloat()
        layer.record(density, layoutDirection, IntSize(recordedWidth, recordedHeight)) {
            translate(pad.toFloat(), pad.toFloat()) {
                with(source) { drawBackdrop(density, coordinates, layerBlock) }
            }
        }
        drawLayer(layer)
    }
}

private val mainTabIds = setOf("diary", "marks", "profile", "settings")

@Composable
private fun QuickFloatingDock(
    items: List<String>,
    selectedId: String,
    compact: Boolean,
    showLabels: Boolean,
    maxWidthDp: Int?,
    modifier: Modifier,
    onPick: (String) -> Unit
) {
    val tap = rememberTapHaptic()
    val selectedKey = if (selectedId in items) selectedId else items.first()
    val sideMargin = if (compact) 12.dp else 20.dp
    val bottomMargin = if (compact) 8.dp else 14.dp
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (maxWidthDp != null) {
                        Modifier.widthIn(max = maxWidthDp.dp).fillMaxWidth()
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
                .padding(horizontal = sideMargin)
                .padding(bottom = bottomMargin)
                .navigationBarsPadding()
                .clip(RoundedCornerShape(if (compact) 22.dp else 29.dp))
                .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f))
                .padding(horizontal = 6.dp, vertical = if (compact) 4.dp else 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { id ->
                val selected = id == selectedKey
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.04f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "quickDockSelect_$id"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(if (compact) 18.dp else 23.dp))
                        .background(
                            if (selected) MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
                            else Color.Transparent
                        )
                        .clickable {
                            tap()
                            onPick(id)
                        }
                        .padding(vertical = if (compact) 5.dp else 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SfIcon(
                        symbol = glasmioDockIcon(id, selected),
                        contentDescription = dockSpec(id).label,
                        size = if (compact) 20.dp else 22.dp
                    )
                    if (showLabels && !compact) {
                        Text(
                            text = dockSpec(id).label,
                            style = MiuixTheme.textStyles.footnote2,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Нижний док. В режиме Miuix — жидкое стекло Miuix 0.9.5 ([GlassNavigationBar]),
 * в режиме Glasmio — нативная панель Glasmio ([GlasmioNavigationBar] /
 * [GlasmioNavigationBarWithTrailingItem]) с её собственным жидким индикатором
 * и стеклянным trailing-действием. Высота в портрете 58dp, боковые отступы 20dp;
 * в ландшафте горизонтальный стиль 44dp с отступами 36dp, как в демо Glasmio.
 * Состав иконок настраивается (до 4), в том числе «Поиск» и «Заметка дня».
 */
@Composable
fun FloatingDock(
    selectedIndex: Int,
    items: List<String>,
    onSelect: (Int) -> Unit,
    onAction: (String) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    maxWidthDp: Int? = null,
    compact: Boolean = false,
    glasmio: Boolean = false
) {
    val safeItems = if (items.isEmpty()) listOf("diary", "marks", "profile", "settings") else items.take(4)
    val tap = rememberTapHaptic()
    val selectedId = tabIdForIndex(selectedIndex)

    fun handle(id: String) {
        if (id in mainTabIds) onSelect(indexForTabId(id)) else onAction(id)
    }

    if (glasmio) {
        val appAppearance = LocalAppearance.current
        if (appAppearance.quickMode) {
            QuickFloatingDock(
                items = safeItems,
                selectedId = selectedId,
                compact = compact,
                showLabels = showLabels,
                maxWidthDp = maxWidthDp,
                modifier = modifier,
                onPick = { id -> handle(id) }
            )
            return
        }
        val baseGlassAppearance = LocalGlassAppearance.current
        val baseBackdrop = LocalGlassBackdrop.current
        val dockGlassAppearance = remember(baseGlassAppearance, appAppearance.glasmioDockTransparency) {
            baseGlassAppearance.copy(
                glassDiffusion = (1f - appAppearance.glasmioDockTransparency).coerceIn(0f, 1f)
            )
        }
        val dockBlurStrength = appAppearance.glasmioDockBlur.coerceIn(0f, 1f)
        val blurLayer = rememberGraphicsLayer()
        val dockBackdrop = remember(baseBackdrop, dockBlurStrength, blurLayer) {
            if (dockBlurStrength > 0.001f) {
                BlurredBackdrop(baseBackdrop, dockBlurStrength * 16f, blurLayer)
            } else {
                baseBackdrop
            }
        }
        CompositionLocalProvider(
            LocalGlassAppearance provides dockGlassAppearance,
            LocalGlassBackdrop provides dockBackdrop
        ) {
        val topTabs = safeItems.filter { it in mainTabIds }
        val tabs: List<String> = if (topTabs.isEmpty()) listOf("diary", "marks", "profile", "settings") else topTabs
        val actions: List<String> = safeItems.filter { it !in mainTabIds }
        val selectedTabKey = if (selectedId in tabs) selectedId else tabs.first()
        val compactProgress: State<Float> = remember { mutableFloatStateOf(0f) }
        val style = if (compact) GlasmioNavigationBarStyle.Horizontal else GlasmioNavigationBarStyle.Portrait
        val sideMargin = if (compact) {
            GlasmioAdaptiveNavigationDefaults.HorizontalLayoutSideMargin
        } else {
            GlasmioAdaptiveNavigationDefaults.PortraitLayoutSideMargin
        }
        val bottomMargin = glasmioNavigationBarBottomMargin()
        val tabItems: List<GlasmioTabItem<String>> = tabs.map { id ->
            val spec = dockSpec(id)
            GlasmioTabItem(
                key = id,
                label = spec.label,
                symbol = glasmioDockIcon(id, id == selectedTabKey)
            )
        }
        val extraActions = actions.drop(1)
        val extraWidth = if (extraActions.isEmpty()) 0.dp else (52.dp * extraActions.size)

        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (actions.isEmpty()) {
                GlasmioNavigationBar<String>(
                    items = tabItems,
                    selectedKey = selectedTabKey,
                    onSelected = { key: String ->
                        tap()
                        handle(key)
                    },
                    onReselect = { _: String -> tap() },
                    onExpand = {},
                    compactProgress = compactProgress,
                    compactSize = CompactBottomControlSize,
                    style = style,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sideMargin)
                        .padding(bottom = bottomMargin)
                        .navigationBarsPadding()
                )
            } else {
                val trailingKey = actions.first()
                val trailingItem = GlasmioTabItem<String>(
                    key = trailingKey,
                    label = dockSpec(trailingKey).label,
                    symbol = glasmioDockIcon(trailingKey, selected = false)
                )
                GlasmioNavigationBarWithTrailingItem<String>(
                    items = tabItems,
                    trailingItem = trailingItem,
                    selectedKey = selectedTabKey,
                    onSelected = { key: String ->
                        tap()
                        handle(key)
                    },
                    onReselect = { _: String -> tap() },
                    onExpand = {},
                    compactProgress = compactProgress,
                    style = style,
                    detachTrailingItem = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = sideMargin,
                            end = sideMargin + extraWidth
                        )
                        .padding(bottom = bottomMargin)
                        .navigationBarsPadding()
                )
            }
            if (extraActions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = sideMargin)
                        .padding(bottom = bottomMargin)
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    extraActions.forEach { id ->
                        GlasmioIconButton(
                            onClick = {
                                tap()
                                onAction(id)
                            },
                            size = 44.dp
                        ) {
                            SfIcon(
                                symbol = glasmioDockIcon(id, selected = false),
                                contentDescription = dockSpec(id).label,
                                size = 22.dp
                            )
                        }
                    }
                }
            }
        }
        }
        return
    }

    val navItems = remember(safeItems, showLabels, compact) {
        safeItems.map { id ->
            val spec = dockSpec(id)
            GlassNavigationItem(
                icon = miuixDockIcon(id),
                label = if (showLabels && !compact) spec.label else "",
                contentDescription = spec.label
            )
        }
    }
    val selectedNavIndex = safeItems.indexOf(selectedId).coerceAtLeast(0)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassNavigationBar(
            items = navItems,
            selectedIndex = selectedNavIndex,
            onSelect = { index ->
                val id = safeItems.getOrNull(index) ?: return@GlassNavigationBar
                tap()
                handle(id)
            },
            backdrop = backdrop,
            modifier = Modifier
                .then(
                    if (maxWidthDp != null) {
                        Modifier
                            .widthIn(max = maxWidthDp.dp)
                            .fillMaxWidth()
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
                .padding(horizontal = if (compact) 12.dp else 20.dp),
            defaultWindowInsetsPadding = true
        )
    }
}
