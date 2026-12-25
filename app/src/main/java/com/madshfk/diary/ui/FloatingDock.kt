package com.madshfk.diary.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
 */
@Composable
fun FloatingDock(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true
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
    GlassNavigationBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        backdrop = backdrop,
        modifier = modifier.padding(horizontal = 20.dp),
        defaultWindowInsetsPadding = true
    )
}
