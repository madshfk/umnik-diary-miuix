package com.madshfk.diary.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import com.madshfk.diary.data.AppInfo
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.SwitchDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val fontPresets = listOf(
    0.9f to "Мелкий",
    1.0f to "Обычный",
    1.15f to "Крупный",
    1.3f to "Очень крупный"
)

private val uiScalePresets = listOf(
    0.8f to "x0.8",
    0.9f to "x0.9",
    1.0f to "x1",
    1.15f to "x1.15",
    1.3f to "x1.3"
)

private val densityPresets = listOf(
    "compact" to "Компактная",
    "normal" to "Обычная",
    "spacious" to "Просторная"
)

private val themeModePresets = listOf(
    "system" to "Система",
    "light" to "Светлая",
    "dark" to "Тёмная",
    "oled" to "OLED чёрная"
)

private val headerSizePresets = listOf(
    "small" to "Меньше",
    "normal" to "Нормально",
    "large" to "Больше"
)

@Composable
private fun HapticSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    DiarySwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled
    )
}

@Composable
private fun diarySwitchColors() = SwitchDefaults.switchColors(
    checkedThumbColor = MiuixTheme.colorScheme.onPrimary,
    uncheckedThumbColor = MiuixTheme.colorScheme.onSurface,
    checkedTrackColor = MiuixTheme.colorScheme.primary,
    uncheckedTrackColor = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.32f),
    disabledCheckedThumbColor = MiuixTheme.colorScheme.disabledOnPrimary,
    disabledUncheckedThumbColor = MiuixTheme.colorScheme.disabledOnSecondary,
    disabledCheckedTrackColor = MiuixTheme.colorScheme.disabledPrimary,
    disabledUncheckedTrackColor = MiuixTheme.colorScheme.disabledSecondary
)

@Composable
fun SettingsHeaderOverlay() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Настройки",
            style = headerTextStyle(),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(state: UiState, vm: DiaryViewModel, topInset: Dp = 0.dp) {
    val appearance = state.appearance
    val context = LocalContext.current
    val customWallpaper = rememberCustomWallpaperThumb(appearance.customWallpaperVersion)
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }
    var showAccentPicker by remember { mutableStateOf(false) }
    var showDockEditor by remember { mutableStateOf(false) }
    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) vm.setCustomWallpaper(uri)
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.setRemindersEnabled(true)
        } else {
            vm.setRemindersEnabled(false)
            Toast.makeText(
                context,
                "Разрешите уведомления в настройках Android",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val backupSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(vm.exportBackupText().toByteArray(Charsets.UTF_8))
                } != null
            }.getOrDefault(false)
            Toast.makeText(
                context,
                if (saved) "Копия сохранена" else "Не удалось сохранить копию",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    val backupOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            val ok = text != null && vm.importBackupText(text)
            Toast.makeText(
                context,
                if (ok) "Данные восстановлены" else "Не удалось прочитать копию",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topInset + 8.dp,
            bottom = LocalBottomInset.current + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                SectionTitle("Цветовая схема")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    paletteOptions.forEach { palette ->
                        PaletteSwatch(
                            info = palette,
                            selected = appearance.palette == palette.id,
                            onClick = { vm.setPalette(palette.id) }
                        )
                    }
                }
            }
        }

        item {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Дизайн интерфейса",
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Miuix — стиль HyperOS. Glasmio — жидкое стекло в духе iOS 27 с настоящим размытием и стеклянными карточками (Android 12+). Выбор сохраняется после перезапуска.",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DiaryFilterChip(
                        selected = appearance.designMode != "glasmio",
                        onClick = { vm.setDesignMode("miuix") },
                        label = { Text("Miuix") }
                    )
                    DiaryFilterChip(
                        selected = appearance.designMode == "glasmio",
                        onClick = { vm.setDesignMode("glasmio") },
                        label = { Text("Glasmio") }
                    )
                }
            }
        }

        item {
            Column {
                SectionTitle("Обои")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    wallpaperOptions.forEach { wp ->
                        WallpaperPreview(
                            info = wp,
                            selected = appearance.wallpaper == wp.id,
                            onClick = { vm.setWallpaper(wp.id) }
                        )
                    }
                    CustomWallpaperPreview(
                        thumb = customWallpaper,
                        selected = appearance.wallpaper == "custom",
                        onClick = { photoLauncher.launch("image/*") }
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { photoLauncher.launch("image/*") },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        if (customWallpaper != null) "Заменить своё фото"
                        else "Выбрать своё фото"
                    )
                }
            }
        }

        item {
            Column {
                SectionTitle("Акцентный цвет")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accentOptions.forEach { accent ->
                        AccentSwatch(
                            info = accent,
                            selected = appearance.accent == accent.id,
                            onClick = { vm.setAccent(accent.id) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Своя палитра — выберите любой акцент",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.padding(start = 2.dp)
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    customAccentColors.forEach { color ->
                        val argb = color.toArgb()
                        CustomAccentDot(
                            color = color,
                            selected = appearance.accent == "custom" && appearance.customAccent == argb,
                            onClick = { vm.setCustomAccent(argb) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showAccentPicker = true },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    val preview = Color(appearance.customAccent)
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(preview)
                            .border(1.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Выбрать любой цвет…")
                }
                Spacer(Modifier.height(12.dp))
                AccentLivePreview()
            }
        }

        item {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Размер шрифта",
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${(appearance.fontScale * 100).roundToInt()}% от обычного",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    fontPresets.forEach { (value, title) ->
                        DiaryFilterChip(
                            selected = abs(appearance.fontScale - value) < 0.01f,
                            onClick = { vm.setFontScale(value) },
                            label = { Text(title) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Пример текста дневника: Математика, урок 3",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        item {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Размер всего интерфейса",
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Масштабирует все элементы приложения, а не только шрифт",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiScalePresets.forEach { (value, title) ->
                        DiaryFilterChip(
                            selected = abs(appearance.uiScale - value) < 0.01f,
                            onClick = { vm.setUiScale(value) },
                            label = { Text(title) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Сейчас: x${String.format(Locale.US, "%.2f", appearance.uiScale).trimEnd('0').trimEnd('.')}",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.primary
                )
            }
        }

        item {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Плотность карточек",
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Меняет отступы внутри карточек, включая список оценок",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    densityPresets.forEach { (value, title) ->
                        DiaryFilterChip(
                            selected = appearance.cardDensity == value,
                            onClick = { vm.setCardDensity(value) },
                            label = { Text(title) }
                        )
                    }
                }
            }
        }

        item {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Напоминания о ДЗ",
                            style = MiuixTheme.textStyles.subtitle,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "В 19:00 накануне, если на завтра есть невыполненное ДЗ или контрольная",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    HapticSwitch(
                        checked = appearance.remindersEnabled,
                        onCheckedChange = { checked ->
                            if (!checked) {
                                vm.setRemindersEnabled(false)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                vm.setRemindersEnabled(true)
                            }
                        }
                    )
                }
            }
        }

        item {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Сила размытия",
                            style = MiuixTheme.textStyles.subtitle,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (appearance.quickMode) "Отключено в быстром режиме (Miuix)"
                            else "Размытие фона дока и краёв экрана в Miuix",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                    Text(
                        text = "${(appearance.blurStrength * 100).roundToInt()}%",
                        style = MiuixTheme.textStyles.button,
                        color = MiuixTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                DiarySlider(
                    value = appearance.blurStrength,
                    onValueChange = vm::setBlurStrength,
                    enabled = !appearance.quickMode,
                    valueRange = 0f..1f,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Размытие сверху",
                            style = MiuixTheme.textStyles.subtitle,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Градиентная дымка под заголовком",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    HapticSwitch(
                        checked = appearance.blurTop,
                        onCheckedChange = vm::setBlurTop,
                        enabled = !appearance.quickMode
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Размытие снизу",
                            style = MiuixTheme.textStyles.subtitle,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Градиентная дымка над доком",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    HapticSwitch(
                        checked = appearance.blurBottom,
                        onCheckedChange = vm::setBlurBottom,
                        enabled = !appearance.quickMode
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Размытие карточек уроков",
                            style = MiuixTheme.textStyles.subtitle,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (appearance.quickMode) "Отключено в быстром режиме"
                            else "Стеклянное размытие карточек в Miuix",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    HapticSwitch(
                        checked = appearance.cardBlurEnabled,
                        onCheckedChange = vm::setCardBlurEnabled,
                        enabled = !appearance.quickMode
                    )
                }
            }
        }

        item {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Быстрый режим",
                            style = MiuixTheme.textStyles.subtitle,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Отключает размытие и стеклянные эффекты во всём приложении, включая док-бар. Стиль Glasmio и анимации сохраняются — максимальная лёгкость для слабых устройств",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    HapticSwitch(
                        checked = appearance.quickMode,
                        onCheckedChange = vm::setQuickMode
                    )
                }
            }
        }

        item {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Компактный режим",
                            style = MiuixTheme.textStyles.subtitle,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Фокус на текущем: сверху крупная карточка текущего или следующего урока с таймером, остальные уроки — тонкими строками",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    HapticSwitch(
                        checked = appearance.compactMode,
                        onCheckedChange = vm::setCompactMode
                    )
                }
            }
        }

        item {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Док-бар",
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "До 4 иконок: разделы, поиск и заметка дня. Поиск и заметка исчезают с прежнего места, когда перенесены в док.",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showDockEditor = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Настроить док")
                }
                if (appearance.designMode == "glasmio") {
                    Spacer(Modifier.height(6.dp))
                    SettingSliderRow(
                        title = "Прозрачность дока",
                        subtitle = if (appearance.quickMode) "Отключено в быстром режиме"
                        else "100% — максимально прозрачное стекло, 0% — плотная дымка",
                        valueText = "${(appearance.glasmioDockTransparency * 100).roundToInt()}%",
                        value = appearance.glasmioDockTransparency,
                        range = 0f..1f,
                        enabled = !appearance.quickMode,
                        onChange = vm::setGlasmioDockTransparency
                    )
                    SettingSliderRow(
                        title = "Размытие дока",
                        subtitle = if (appearance.quickMode) "Отключено в быстром режиме"
                        else "Дополнительное размытие фона под доком Glasmio",
                        valueText = "${(appearance.glasmioDockBlur * 100).roundToInt()}%",
                        value = appearance.glasmioDockBlur,
                        range = 0f..1f,
                        enabled = !appearance.quickMode,
                        onChange = vm::setGlasmioDockBlur
                    )
                }
            }
        }

        item {
            AiSettingsCard(state = state, vm = vm)
        }

        item {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Обновления",
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Текущая версия ${AppInfo.VERSION}. Приложение само проверяет новые версии на GitHub и предлагает скачать APK.",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { vm.checkForUpdate(false) },
                    enabled = !state.updateChecking,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (state.updateChecking) "Проверка обновлений…" else "Проверить обновления")
                }
                state.updateError?.let { err ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Ошибка проверки: $err",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.error
                    )
                }
                state.updateInfo?.let { info ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Доступна версия ${info.version}",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Резервная копия",
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Настройки, статусы ДЗ и заметки в один файл. Вход в аккаунт не копируется",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { backupSaveLauncher.launch("weer-diary-backup.json") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Сохранить копию в файл")
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        backupOpenLauncher.launch(
                            arrayOf("application/json", "text/plain", "*/*")
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Восстановить из файла")
                }
            }
        }

        item {
            Column {
                ExpressiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { advancedExpanded = !advancedExpanded },
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Расширенные настройки",
                                style = MiuixTheme.textStyles.subtitle,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Тема, заголовок, высота размытия, форма карточек, док и анимации",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = if (advancedExpanded) "Свернуть" else "Развернуть",
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.graphicsLayer {
                                rotationZ = if (advancedExpanded) 180f else 0f
                            }
                        )
                    }
                }
                AnimatedVisibility(
                    visible = advancedExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AdvancedThemeCard(
                            themeMode = appearance.themeMode,
                            onThemeMode = vm::setThemeMode
                        )
                        AdvancedStudyCard(
                            appearance = appearance,
                            vm = vm
                        )
                        AdvancedHeaderCard(
                            state = state,
                            vm = vm
                        )
                        AdvancedBlurCard(
                            appearance = appearance,
                            vm = vm
                        )
                        AdvancedCardsCard(
                            appearance = appearance,
                            vm = vm
                        )
                        AdvancedDockCard(
                            appearance = appearance,
                            vm = vm
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "weer diary · версия ${AppInfo.VERSION}",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }
    }

    if (showAccentPicker) {
        val initial = if (appearance.accent == "custom") {
            Color(appearance.customAccent)
        } else {
            Color(0xFF2F6BDE)
        }
        AccentPickerDialog(
            initialColor = initial,
            onDismiss = { showAccentPicker = false },
            onSelect = { color -> vm.setCustomAccent(color.toArgb()) }
        )
    }
    if (showDockEditor) {
        DockEditorDialog(
            state = state,
            vm = vm,
            onDismiss = { showDockEditor = false }
        )
    }
}

@Composable
private fun AiSettingsCard(
    state: UiState,
    vm: DiaryViewModel
) {
    val appearance = state.appearance
    val context = LocalContext.current
    var key by remember(appearance.aiApiKey) { mutableStateOf(appearance.aiApiKey) }
    var baseUrl by remember(appearance.aiBaseUrl) { mutableStateOf(appearance.aiBaseUrl) }
    var model by remember(appearance.aiModel) { mutableStateOf(appearance.aiModel) }
    var showGuide by remember { mutableStateOf(false) }
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "ИИ-помощник",
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Плавающая кнопка на экране. Её можно перетаскивать пальцем, позиция запоминается.",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            HapticSwitch(
                checked = appearance.aiEnabled,
                onCheckedChange = vm::setAiEnabled
            )
        }
        if (!appearance.aiEnabled) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Помощник полностью выключен: кнопка и чат не показываются, API-ключ сохранён.",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        } else {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Работает только через ваш API-ключ (OpenAI-совместимый /chat/completions). Ключ не встроен в приложение и хранится только на этом устройстве.",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = key,
                onValueChange = { key = it },
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                label = "API-ключ",
                useLabelAsPlaceholder = true,
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
            Spacer(Modifier.height(8.dp))
            TextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                label = "Адрес API",
                useLabelAsPlaceholder = true,
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            TextField(
                value = model,
                onValueChange = { model = it },
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                label = "Название модели",
                useLabelAsPlaceholder = true,
                singleLine = true
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showGuide = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Инструкция")
                }
                DiaryButton(
                    onClick = {
                        vm.setAiSettings(key, baseUrl, model)
                        Toast.makeText(context, "Настройки ИИ сохранены", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Сохранить")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = vm::requestClearAiHistory,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Очистить историю чатов")
            }
            if (state.aiMemory.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Память ИИ: ${state.aiMemory.size} фактов",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = vm::requestClearAiMemory,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Очистить память ИИ")
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (appearance.aiApiKey.isBlank()) {
                    "Ключ не указан — помощник не будет отвечать"
                } else {
                    "Подключено: ${appearance.aiModel}"
                },
                style = MiuixTheme.textStyles.footnote2,
                color = if (appearance.aiApiKey.isBlank()) MiuixTheme.colorScheme.error
                else MiuixTheme.colorScheme.primary
            )
            Text(
                text = "История чатов и память ИИ хранятся на этом устройстве; в запрос уходят последние 12 сообщений текущего чата и сохранённые факты.",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        }
    }
    AiInstructionDialog(
        show = showGuide,
        currentUrl = baseUrl,
        onDismiss = { showGuide = false },
        onApply = { url, mdl ->
            baseUrl = url
            model = mdl
        }
    )
}

@Composable
private fun AdvancedStudyCard(
    appearance: com.madshfk.diary.data.AppearanceSettings,
    vm: DiaryViewModel
) {
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = "Учёба и отклик",
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Сокращённое расписание и вибрация нажатий",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Сокращённые уроки",
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Всё расписание по звонкам: 1-й 9:00–9:30, 2-й 9:40–10:10, 3-й 10:25–10:55, 4-й 11:10–11:40, 5-й 11:50–12:20, 6-й 12:30–13:00, 7-й 13:10–13:40, 8-й 13:50–14:20",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            HapticSwitch(
                checked = appearance.shortenedLessons,
                onCheckedChange = vm::setShortenedLessons
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Вибрация нажатий",
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Кнопки, чипы, карточки, док и слайдеры",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            HapticSwitch(
                checked = appearance.hapticsEnabled,
                onCheckedChange = vm::setHapticsEnabled
            )
        }
        if (appearance.hapticsEnabled) {
            SettingSliderRow(
                title = "Сила вибрации",
                subtitle = "0 — почти незаметно, 100 — ощутимо (зависит от телефона)",
                valueText = "${(appearance.hapticStrength * 100).roundToInt()}",
                value = appearance.hapticStrength,
                range = 0f..1f,
                onChange = vm::setHapticStrength
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedThemeCard(
    themeMode: String,
    onThemeMode: (String) -> Unit
) {
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = "Тема оформления",
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Принудительно светлая или тёмная, либо как в системе",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            themeModePresets.forEach { (value, title) ->
                DiaryFilterChip(
                    selected = themeMode == value,
                    onClick = { onThemeMode(value) },
                    label = { Text(title) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedHeaderCard(
    state: UiState,
    vm: DiaryViewModel
) {
    val appearance = state.appearance
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = "Заголовок экрана",
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Размер и плотность подложки под заголовком",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            headerSizePresets.forEach { (value, title) ->
                DiaryFilterChip(
                    selected = appearance.headerSize == value,
                    onClick = { vm.setHeaderSize(value) },
                    label = { Text(title) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        SettingSliderRow(
            title = "Плотность подложки заголовка",
            subtitle = "Непрозрачность фона под заголовком (0% — полностью прозрачная)",
            valueText = "${(appearance.headerScrim * 100).roundToInt()}%",
            value = appearance.headerScrim,
            range = 0f..1f,
            onChange = vm::setHeaderScrim
        )
    }
}

@Composable
private fun AdvancedBlurCard(
    appearance: com.madshfk.diary.data.AppearanceSettings,
    vm: DiaryViewModel
) {
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = "Высота размытия",
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "В процентах от высоты экрана",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        Spacer(Modifier.height(6.dp))
        SettingSliderRow(
            title = "Сверху",
            subtitle = "Полоса размытия под шапкой",
            valueText = "${appearance.blurTopHeight.roundToInt()}%",
            value = appearance.blurTopHeight,
            range = 0f..40f,
            onChange = vm::setBlurTopHeight
        )
        SettingSliderRow(
            title = "Снизу",
            subtitle = "Полоса размытия над доком",
            valueText = "${appearance.blurBottomHeight.roundToInt()}%",
            value = appearance.blurBottomHeight,
            range = 4f..40f,
            onChange = vm::setBlurBottomHeight
        )
    }
}

@Composable
private fun AdvancedCardsCard(
    appearance: com.madshfk.diary.data.AppearanceSettings,
    vm: DiaryViewModel
) {
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = "Карточки",
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Форма, отступы и прозрачность",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        Spacer(Modifier.height(6.dp))
        SettingSliderRow(
            title = "Скругление",
            subtitle = "Радиус углов карточек",
            valueText = "${appearance.cardCorner.roundToInt()} dp",
            value = appearance.cardCorner,
            range = 8f..36f,
            onChange = vm::setCardCorner
        )
        SettingSliderRow(
            title = "Отступ между карточками",
            subtitle = "Множитель расстояния в списках",
            valueText = String.format(Locale.US, "%.1f×", appearance.cardSpacing),
            value = appearance.cardSpacing,
            range = 0.6f..1.8f,
            onChange = vm::setCardSpacing
        )
        SettingSliderRow(
            title = "Прозрачность карточек",
            subtitle = "Можно сделать карточки полупрозрачными",
            valueText = "${(appearance.cardOpacity * 100).roundToInt()}%",
            value = appearance.cardOpacity,
            range = 0.55f..1f,
            onChange = vm::setCardOpacity
        )
    }
}

@Composable
private fun AdvancedDockCard(
    appearance: com.madshfk.diary.data.AppearanceSettings,
    vm: DiaryViewModel
) {
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = "Док и анимации",
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Подписи в доке",
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Показывать названия разделов под иконками",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            HapticSwitch(
                checked = appearance.dockLabels,
                onCheckedChange = vm::setDockLabels
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Анимации",
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Переходы вкладок и появление карточек",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            HapticSwitch(
                checked = appearance.animations,
                onCheckedChange = vm::setAnimations
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = vm::resetAdvancedAppearance,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Сбросить расширенные настройки")
        }
    }
}

@Composable
private fun SettingSliderRow(
    title: String,
    subtitle: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
    onChange: (Float) -> Unit
) {
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        }
        Text(
            text = valueText,
            style = MiuixTheme.textStyles.button,
            color = MiuixTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
    DiarySlider(
        value = value,
        onValueChange = onChange,
        valueRange = range,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
    )
}

@Composable
private fun AccentLivePreview() {
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Живой предпросмотр",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Text(
                    text = "Пример карточки с выбранным акцентом",
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.SemiBold
                )
            }
            MarkChip("5")
        }
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MiuixTheme.colorScheme.primary
            ) {
                Text(
                    text = "Сегодня",
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MiuixTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "Акцент",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
            Text(
                text = "Abc 5 4 3",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CustomAccentDot(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .bouncyClickable(pressedScale = 0.88f, onClick = onClick)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MiuixTheme.colorScheme.onSurface
                else MiuixTheme.colorScheme.dividerLine,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AccentSwatch(
    info: AccentInfo,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = if (info.color != null) {
        listOf(info.color, info.color)
    } else {
        listOf(
            MiuixTheme.colorScheme.primary,
            MiuixTheme.colorScheme.secondary,
            MiuixTheme.colorScheme.tertiaryContainer
        )
    }
    Column(
        modifier = Modifier
            .width(68.dp)
            .bouncyClickable(pressedScale = 0.9f, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Brush.sweepGradient(colors))
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.dividerLine,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = info.title,
            style = MiuixTheme.textStyles.footnote2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.subtitle,
        fontWeight = FontWeight.SemiBold,
        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
        modifier = Modifier.padding(start = 2.dp)
    )
}

@Composable
private fun PaletteSwatch(
    info: PaletteInfo,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(72.dp)
            .bouncyClickable(pressedScale = 0.9f, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(if (info.id == "hyperos") Color.Black else Color.Transparent)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.dividerLine,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (info.id == "hyperos") {
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.20f
                    drawRoundRect(
                        color = Color(0xFF3A3A3C),
                        topLeft = Offset(c.x - r * 1.15f, c.y - r * 1.15f),
                        size = Size(r * 2.3f, r * 2.3f),
                        cornerRadius = CornerRadius(r * 0.72f, r * 0.72f)
                    )
                    val ring = r * 2.05f
                    val stroke = Stroke(width = size.minDimension * 0.075f, cap = StrokeCap.Round)
                    for (i in 0 until 4) {
                        drawArc(
                            color = Color(0xFF3482FF),
                            startAngle = -82f + i * 90f,
                            sweepAngle = 66f,
                            useCenter = false,
                            topLeft = Offset(c.x - ring, c.y - ring),
                            size = Size(ring * 2f, ring * 2f),
                            style = stroke
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.sweepGradient(info.preview))
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = info.title,
            style = MiuixTheme.textStyles.footnote2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CustomWallpaperPreview(
    thumb: ImageBitmap?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(84.dp)
            .bouncyClickable(pressedScale = 0.93f, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.dividerLine,
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (thumb != null) {
                Image(
                    bitmap = thumb,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = "Фото",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Своё фото",
            style = MiuixTheme.textStyles.footnote2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WallpaperPreview(
    info: WallpaperInfo,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(84.dp)
            .bouncyClickable(pressedScale = 0.93f, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .then(
                    if (info.colors.isEmpty()) {
                        Modifier.background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
                    } else {
                        Modifier.background(
                            Brush.linearGradient(info.colors)
                        )
                    }
                )
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.dividerLine,
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = info.title,
            style = MiuixTheme.textStyles.footnote2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
