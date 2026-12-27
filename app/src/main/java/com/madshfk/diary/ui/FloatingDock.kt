package com.madshfk.diary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.glass.GlassSurface
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Book
import top.yukonga.miuix.kmp.icon.symbol.Profile
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Starred
import top.yukonga.miuix.kmp.symbol.toImageVector

private fun dockIcon(id: String): ImageVector = when (id) {
    "diary" -> MiuixIcons.Symbol.Book.toImageVector()
    "marks" -> MiuixIcons.Symbol.Starred.toImageVector()
    "profile" -> MiuixIcons.Symbol.Profile.toImageVector()
    "settings" -> MiuixIcons.Symbol.Settings.toImageVector()
    "search" -> Icons.Default.Search
    else -> Icons.Default.Edit
}

private fun dockIconMaterial(id: String): ImageVector = when (id) {
    "diary" -> Icons.Default.Home
    "marks" -> Icons.Default.Star
    "profile" -> Icons.Default.Person
    "settings" -> Icons.Default.Settings
    "search" -> Icons.Default.Search
    else -> Icons.Default.Edit
}

private fun tabIdForIndex(index: Int): String = when (index) {
    1 -> "marks"
    2 -> "profile"
    3 -> "settings"
    else -> "diary"
}

/**
 * Нижний док. В режиме Miuix — жидкое стекло Miuix 0.9.5 ([GlassNavigationBar]),
 * в режиме Glasmio — стеклянный пилл на [GlassSurface].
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
        when (id) {
            "diary" -> onSelect(0)
            "marks" -> onSelect(1)
            "profile" -> onSelect(2)
            "settings" -> onSelect(3)
            else -> onAction(id)
        }
    }

    if (glasmio) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            GlassSurface(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp)
                    .then(
                        if (maxWidthDp != null) {
                            Modifier
                                .widthIn(max = maxWidthDp.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        }
                    ),
                shape = ContinuousRoundedRectangle(if (compact) 24.dp else 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    safeItems.forEach { id ->
                        val spec = dockSpec(id)
                        val active = id == selectedId
                        val interaction = remember(id) { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null
                                ) {
                                    tap()
                                    handle(id)
                                }
                                .semantics {
                                    role = Role.Tab
                                    selected = active
                                    contentDescription = spec.label
                                }
                                .padding(vertical = if (compact) 6.dp else 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 34.dp else 38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                        else Color.Transparent
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = dockIconMaterial(id),
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                                )
                            }
                            if (!compact && showLabels) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = spec.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                icon = dockIcon(id),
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
