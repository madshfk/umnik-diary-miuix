package com.madshfk.diary.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.madshfk.diary.data.AppearanceSettings
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors as MiuixColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme
import java.io.File

data class PaletteInfo(
    val id: String,
    val title: String,
    val preview: List<Color>
)

val paletteOptions = listOf(
    PaletteInfo("dynamic", "Система", listOf(Color(0xFF2F54A8), Color(0xFF6750A4), Color(0xFF2E8B8B))),
    PaletteInfo("blue", "Синяя", listOf(Color(0xFF2F54A8), Color(0xFF2563EB), Color(0xFF0EA5E9))),
    PaletteInfo("violet", "Фиолетовая", listOf(Color(0xFF6750A4), Color(0xFF8B5CF6), Color(0xFFC084FC))),
    PaletteInfo("green", "Зелёная", listOf(Color(0xFF1B6B3A), Color(0xFF16A34A), Color(0xFF34D399))),
    PaletteInfo("orange", "Оранжевая", listOf(Color(0xFFB45309), Color(0xFFEA580C), Color(0xFFF59E0B))),
    PaletteInfo("rose", "Розовая", listOf(Color(0xFF9D2A55), Color(0xFFDB2777), Color(0xFFF472B6))),
    PaletteInfo("mono", "Монохром", listOf(Color(0xFF3F4756), Color(0xFF64748B), Color(0xFF94A3B8))),
    PaletteInfo("hyperos", "HyperOS", listOf(Color(0xFF000000), Color(0xFF3A3A3C), Color(0xFF3482FF)))
)

data class AccentInfo(
    val id: String,
    val title: String,
    val color: Color?
)

val accentOptions = listOf(
    AccentInfo("auto", "Авто", null),
    AccentInfo("blue", "Синий", Color(0xFF2F6BDE)),
    AccentInfo("violet", "Фиолетовый", Color(0xFF7C4DFF)),
    AccentInfo("green", "Зелёный", Color(0xFF1F9D55)),
    AccentInfo("orange", "Оранжевый", Color(0xFFE06B00)),
    AccentInfo("rose", "Розовый", Color(0xFFD03D7A)),
    AccentInfo("teal", "Бирюзовый", Color(0xFF008C95))
)

/** Собственная палитра акцентных цветов для точного выбора. */
val customAccentColors: List<Color> = listOf(
    Color(0xFFE53935), Color(0xFFD81B60), Color(0xFFF4511E), Color(0xFFFB8C00),
    Color(0xFFFDD835), Color(0xFFC0CA33), Color(0xFF7CB342), Color(0xFF43A047),
    Color(0xFF00897B), Color(0xFF00ACC1), Color(0xFF039BE5), Color(0xFF1E88E5),
    Color(0xFF3949AB), Color(0xFF5E35B1), Color(0xFF8E24AA), Color(0xFFD81B60),
    Color(0xFFFF5252), Color(0xFFFF4081), Color(0xFFFF6E40), Color(0xFFFFAB40),
    Color(0xFFFFD740), Color(0xFFEEFF41), Color(0xFF9CCC65), Color(0xFF66BB6A),
    Color(0xFF26A69A), Color(0xFF26C6DA), Color(0xFF29B6F6), Color(0xFF42A5F5),
    Color(0xFF5C6BC0), Color(0xFF7E57C2), Color(0xFFAB47BC), Color(0xFFEC407A),
    Color(0xFF795548), Color(0xFF607D8B), Color(0xFF2F6BDE), Color(0xFF1F9D55)
)

val LocalCardDensity = compositionLocalOf { "normal" }
val LocalAppearance = compositionLocalOf { AppearanceSettings() }
val LocalBottomInset = compositionLocalOf { 130.dp }
val LocalIsDarkTheme = compositionLocalOf { false }
val LocalOled = compositionLocalOf { false }
val LocalMiuixBackdrop = compositionLocalOf<Backdrop?> { null }
val LocalGazeTarget = compositionLocalOf<State<Offset?>?> { null }

fun isGlasmioDesign(appearance: AppearanceSettings): Boolean = appearance.designMode == "glasmio"

/** Glasmio остаётся Glasmio всегда; быстрый режим лишь отключает размытие настройками темы. */
fun useGlasmioGlass(appearance: AppearanceSettings): Boolean =
    appearance.designMode == "glasmio"

/**
 * Подбирает читаемый оттенок акцента: в тёмной теме осветляет слишком тёмный цвет,
 * в светлой — затемняет слишком светлый, сохраняя оттенок.
 */
fun readableAccent(color: Color, dark: Boolean): Color {
    val lum = color.luminance()
    return if (dark) {
        if (lum >= 0.42f) color
        else lerp(color, Color.White, ((0.42f - lum) / 0.55f).coerceIn(0f, 0.75f))
    } else {
        if (lum <= 0.36f) color
        else lerp(color, Color.Black, ((lum - 0.36f) / 0.64f).coerceIn(0f, 0.72f))
    }
}

fun cardDensityScale(id: String): Float = when (id) {
    "compact" -> 0.72f
    "spacious" -> 1.22f
    else -> 1f
}

@Composable
fun cardSpacing(base: Dp = 10.dp): Dp =
    base * cardDensityScale(LocalCardDensity.current) * LocalAppearance.current.cardSpacing

fun headerSizeScale(id: String): Float = when (id) {
    "small" -> 0.86f
    "large" -> 1.20f
    else -> 1f
}

@Composable
fun headerTextStyle(): TextStyle {
    val appearance = LocalAppearance.current
    val base = MaterialTheme.typography.headlineSmall
    val factor = headerSizeScale(appearance.headerSize)
    return base.copy(
        fontSize = if (base.fontSize.isSpecified) base.fontSize * factor else base.fontSize,
        lineHeight = if (base.lineHeight.isSpecified) base.lineHeight * factor else base.lineHeight
    )
}

private fun paletteSeed(paletteId: String, accentId: String, customAccent: Int): Color? {
    if (accentId == "custom") return Color(customAccent)
    val accent = accentOptions.firstOrNull { it.id == accentId }?.color
    if (accent != null) return accent
    return when (paletteId) {
        "blue" -> Color(0xFF2F54A8)
        "violet" -> Color(0xFF6750A4)
        "green" -> Color(0xFF1B6B3A)
        "orange" -> Color(0xFFB45309)
        "rose" -> Color(0xFF9D2A55)
        "mono" -> Color(0xFF3F4756)
        "hyperos" -> Color(0xFF3482FF)
        else -> null
    }
}

/** HyperOS 4 CN: чёрный фон, серые подложки и карточки, синий акцент. */
private fun hyperosColors(accent: Color, dark: Boolean): MiuixColors {
    val onAccent = if (accent.luminance() > 0.55f) Color.Black else Color.White
    return if (dark) {
        miuixDarkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryVariant = lerp(accent, Color.Black, 0.22f),
            onPrimaryVariant = Color(0xFFA8C8FF),
            primaryContainer = lerp(accent, Color.Black, 0.72f),
            onPrimaryContainer = Color(0xFFD6E6FF),
            disabledPrimary = Color(0xFF23364F),
            disabledOnPrimary = Color(0xFF6C7A8E),
            disabledPrimaryButton = Color(0xFF23364F),
            disabledOnPrimaryButton = Color(0xFF6C7A8E),
            disabledPrimarySlider = Color(0xFF3A4C68),
            secondary = Color(0xFF3A3A3C),
            onSecondary = Color.White,
            secondaryVariant = Color(0xFF48484A),
            onSecondaryVariant = Color(0xFFF2F2F7),
            disabledSecondary = Color(0xFF2C2C2E),
            disabledOnSecondary = Color(0xFF8E8E93),
            disabledSecondaryVariant = Color(0xFF2C2C2E),
            disabledOnSecondaryVariant = Color(0xFF636366),
            secondaryContainer = Color(0xFF2C2C2E),
            onSecondaryContainer = Color(0xFFEBEBF5),
            secondaryContainerVariant = Color(0xFF3A3A3C),
            onSecondaryContainerVariant = Color(0xFFAEAEB2),
            tertiaryContainer = Color(0xFF1C2C44),
            onTertiaryContainer = accent,
            tertiaryContainerVariant = Color(0xFF3A3A3C),
            background = Color.Black,
            onBackground = Color(0xFFF5F5F7),
            onBackgroundVariant = Color(0xFFAEAEB2),
            surface = Color.Black,
            onSurface = Color(0xFFF5F5F7),
            surfaceVariant = Color(0xFF1C1C1E),
            onSurfaceSecondary = Color(0xFFD1D1D6),
            onSurfaceVariantSummary = Color(0xFF8E8E93),
            onSurfaceVariantActions = Color(0xFF636366),
            disabledOnSurface = Color(0xFF48484A),
            surfaceContainer = Color(0xFF1C1C1E),
            onSurfaceContainer = Color(0xFFF5F5F7),
            onSurfaceContainerVariant = Color(0xFFAEAEB2),
            surfaceContainerHigh = Color(0xFF2C2C2E),
            onSurfaceContainerHigh = Color(0xFFF5F5F7),
            surfaceContainerHighest = Color(0xFF3A3A3C),
            onSurfaceContainerHighest = Color(0xFFF5F5F7),
            outline = Color(0xFF48484A),
            dividerLine = Color(0xFF2C2C2E),
            windowDimming = Color.Black.copy(alpha = 0.6f),
            sliderKeyPoint = accent.copy(alpha = 0.4f),
            sliderKeyPointForeground = accent,
            sliderBackground = Color.White.copy(alpha = 0.16f)
        )
    } else {
        miuixLightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryVariant = lerp(accent, Color.Black, 0.18f),
            onPrimaryVariant = Color(0xFF0A2E5C),
            primaryContainer = Color(0xFFD6E6FF),
            onPrimaryContainer = Color(0xFF0A2E5C),
            disabledPrimary = Color(0xFFA9C8F5),
            disabledOnPrimary = Color.White,
            disabledPrimaryButton = Color(0xFFA9C8F5),
            disabledOnPrimaryButton = Color.White,
            disabledPrimarySlider = Color(0xFFB8D0F5),
            secondary = Color(0xFFE5E5EA),
            onSecondary = Color(0xFF1C1C1E),
            secondaryVariant = Color(0xFFF2F2F7),
            onSecondaryVariant = Color(0xFF1C1C1E),
            disabledSecondary = Color(0xFFF2F2F7),
            disabledOnSecondary = Color(0xFFAEAEB2),
            disabledSecondaryVariant = Color(0xFFF2F2F7),
            disabledOnSecondaryVariant = Color(0xFFC7C7CC),
            secondaryContainer = Color(0xFFE5E5EA),
            onSecondaryContainer = Color(0xFF1C1C1E),
            secondaryContainerVariant = Color(0xFFF2F2F7),
            onSecondaryContainerVariant = Color(0xFF6C6C70),
            tertiaryContainer = Color(0xFFE5E5EA),
            onTertiaryContainer = accent,
            tertiaryContainerVariant = Color(0xFFF2F2F7),
            background = Color.White,
            onBackground = Color(0xFF1C1C1E),
            onBackgroundVariant = Color(0xFF6C6C70),
            surface = Color.White,
            onSurface = Color(0xFF1C1C1E),
            surfaceVariant = Color(0xFFF2F2F7),
            onSurfaceSecondary = Color(0xFF3A3A3C),
            onSurfaceVariantSummary = Color(0xFF8E8E93),
            onSurfaceVariantActions = Color(0xFFAEAEB2),
            disabledOnSurface = Color(0xFFC7C7CC),
            surfaceContainer = Color(0xFFF2F2F7),
            onSurfaceContainer = Color(0xFF1C1C1E),
            onSurfaceContainerVariant = Color(0xFF6C6C70),
            surfaceContainerHigh = Color(0xFFE5E5EA),
            onSurfaceContainerHigh = Color(0xFF1C1C1E),
            surfaceContainerHighest = Color(0xFFD1D1D6),
            onSurfaceContainerHighest = Color(0xFF1C1C1E),
            outline = Color(0xFFC7C7CC),
            dividerLine = Color(0xFFE5E5EA),
            windowDimming = Color.Black.copy(alpha = 0.4f),
            sliderKeyPoint = accent.copy(alpha = 0.35f),
            sliderKeyPointForeground = accent,
            sliderBackground = Color.Black.copy(alpha = 0.12f)
        )
    }
}

private fun paletteStyle(paletteId: String, accentId: String): ThemePaletteStyle =
    if (paletteId == "mono" && accentId == "auto") {
        ThemePaletteStyle.Monochrome
    } else {
        ThemePaletteStyle.TonalSpot
    }

/**
 * Bridges the Miuix 0.9.5 (HyperOS 4 / CMF) color scheme into Material3 so the screens that
 * still use Material components share the exact same palette as Miuix components.
 */
private fun materialColorsFromMiuix(scheme: top.yukonga.miuix.kmp.theme.Colors, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = scheme.primary,
        onPrimary = scheme.onPrimary,
        primaryContainer = scheme.primaryContainer,
        onPrimaryContainer = scheme.onPrimaryContainer,
        secondary = scheme.primary,
        onSecondary = scheme.onPrimary,
        secondaryContainer = scheme.primaryContainer,
        onSecondaryContainer = scheme.onPrimaryContainer,
        tertiary = scheme.primary,
        onTertiary = scheme.onPrimary,
        tertiaryContainer = scheme.primaryContainer,
        onTertiaryContainer = scheme.onPrimaryContainer,
        background = scheme.surface,
        onBackground = scheme.onSurface,
        surface = scheme.surfaceContainer,
        onSurface = scheme.onSurfaceContainer,
        surfaceVariant = scheme.surfaceContainerHigh,
        onSurfaceVariant = scheme.onSurfaceContainerVariant,
        surfaceContainer = scheme.surfaceContainer,
        surfaceContainerHigh = scheme.surfaceContainerHigh,
        surfaceContainerHighest = scheme.surfaceContainerHighest,
        surfaceContainerLow = scheme.surfaceContainer,
        surfaceContainerLowest = scheme.surface,
        surfaceBright = scheme.surfaceContainerHigh,
        surfaceDim = scheme.surface,
        outline = scheme.outline,
        outlineVariant = scheme.dividerLine,
        error = scheme.error,
        onError = scheme.onError,
        errorContainer = scheme.errorContainer,
        onErrorContainer = scheme.onErrorContainer
    )
}

private fun materialTypographyFromMiuix(ts: top.yukonga.miuix.kmp.theme.TextStyles): Typography {
    return Typography(
        displayLarge = ts.headline1,
        displayMedium = ts.headline1,
        displaySmall = ts.headline2,
        headlineLarge = ts.headline2,
        headlineMedium = ts.title1,
        headlineSmall = ts.title1,
        titleLarge = ts.title2,
        titleMedium = ts.title3,
        titleSmall = ts.title4,
        bodyLarge = ts.body1,
        bodyMedium = ts.body2,
        bodySmall = ts.footnote1,
        labelLarge = ts.button,
        labelMedium = ts.footnote1,
        labelSmall = ts.footnote2
    )
}

private val MiuixShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DiaryTheme(
    appearance: AppearanceSettings = AppearanceSettings(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val oled = appearance.themeMode == "oled"
    val dark = when (appearance.themeMode) {
        "light" -> false
        "dark", "oled" -> true
        else -> systemDark
    }
    val seed = paletteSeed(appearance.palette, appearance.accent, appearance.customAccent)
    val style = paletteStyle(appearance.palette, appearance.accent)
    val baseDensity = LocalDensity.current
    val scale = appearance.fontScale.coerceIn(0.75f, 1.5f)
    val uiScale = appearance.uiScale.coerceIn(0.75f, 1.4f)
    val hyperos = appearance.palette == "hyperos"
    val controller = remember(seed, style, dark, hyperos) {
        if (hyperos) {
            ThemeController(
                colorSchemeMode = ColorSchemeMode.System,
                lightColors = hyperosColors(seed ?: Color(0xFF3482FF), false),
                darkColors = hyperosColors(seed ?: Color(0xFF3482FF), true),
                isDark = dark
            )
        } else {
            ThemeController(
                colorSchemeMode = ColorSchemeMode.MonetSystem,
                keyColor = seed,
                colorSpec = ThemeColorSpec.Spec2025,
                paletteStyle = style,
                isDark = dark
            )
        }
    }
    if (appearance.designMode == "glasmio") {
        val glasmioAccent = readableAccent(seed ?: Color(0xFF2F6BDE), dark)
        val glasmioScheme = remember(glasmioAccent, dark) {
            val base = glasmioColorScheme(dark, glasmioAccent)
            val onAccent = if (glasmioAccent.luminance() > 0.5f) Color.Black else Color.White
            base.copy(primary = glasmioAccent, onPrimary = onAccent, secondary = glasmioAccent, tertiary = glasmioAccent)
        }
        GlasmioTheme(
            isDark = dark,
            colorScheme = glasmioScheme,
            appearance = GlassAppearance(
                liquidGlassEnabled = !appearance.quickMode,
                reduceTransparency = appearance.quickMode,
                glassDiffusion = 0.5f
            )
        ) {
            // Miuix-компоненты внутри Glasmio тоже получают согласованную тему,
            // а MaterialTheme остаётся глэсмио-схемой.
            MiuixTheme(controller = controller) {
                val colors = MaterialTheme.colorScheme
                CompositionLocalProvider(
                    LocalContentColor provides colors.onBackground,
                    LocalDensity provides Density(
                        density = baseDensity.density * uiScale,
                        fontScale = baseDensity.fontScale * scale
                    ),
                    LocalCardDensity provides appearance.cardDensity,
                    LocalAppearance provides appearance,
                    LocalIsDarkTheme provides dark,
                    LocalOled provides (oled && !hyperos)
                ) {
                    content()
                }
            }
        }
        return
    }
    MiuixTheme(controller = controller) {
        val miuixColors = MiuixTheme.colorScheme
        val miuixTextStyles = MiuixTheme.textStyles
        val materialColors = remember(miuixColors, dark, oled, hyperos) {
            val base = materialColorsFromMiuix(miuixColors, dark)
            if (oled && !hyperos) {
                base.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    onBackground = Color(0xFFE6E6E6),
                    onSurface = Color(0xFFE6E6E6),
                    onSurfaceVariant = Color(0xFFB3B3B3),
                    surfaceVariant = Color(0xFF141414),
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF070707),
                    surfaceContainer = Color(0xFF0A0A0A),
                    surfaceContainerHigh = Color(0xFF121212),
                    surfaceContainerHighest = Color(0xFF1A1A1A),
                    surfaceBright = Color(0xFF1C1C1C),
                    surfaceDim = Color.Black,
                    outline = Color(0xFF3A3A3A),
                    outlineVariant = Color(0xFF242424)
                )
            } else base
        }
        val materialTypography = remember(miuixTextStyles) {
            materialTypographyFromMiuix(miuixTextStyles)
        }
        MaterialTheme(
            colorScheme = materialColors,
            typography = materialTypography,
            shapes = MiuixShapes
        ) {
            // Without this, Text outside a Surface falls back to black even in dark theme.
            CompositionLocalProvider(
                LocalContentColor provides materialColors.onBackground,
                LocalDensity provides Density(
                    density = baseDensity.density * uiScale,
                    fontScale = baseDensity.fontScale * scale
                ),
                LocalCardDensity provides appearance.cardDensity,
                LocalAppearance provides appearance,
                LocalIsDarkTheme provides dark,
                LocalOled provides (oled && !hyperos)
            ) {
                content()
            }
        }
    }
}

data class WallpaperInfo(
    val id: String,
    val title: String,
    val colors: List<Color>
)

val wallpaperOptions = listOf(
    WallpaperInfo("default", "Без обоев", emptyList()),
    WallpaperInfo("aurora", "Аврора", listOf(Color(0xFF1E3A8A), Color(0xFF0E7490), Color(0xFF6D28D9))),
    WallpaperInfo("sunset", "Закат", listOf(Color(0xFFB45309), Color(0xFFBE185D), Color(0xFF6D28D9))),
    WallpaperInfo("ocean", "Океан", listOf(Color(0xFF0C4A6E), Color(0xFF0369A1), Color(0xFF0D9488))),
    WallpaperInfo("forest", "Лес", listOf(Color(0xFF14532D), Color(0xFF166534), Color(0xFF0F766E))),
    WallpaperInfo("lavender", "Лаванда", listOf(Color(0xFF7C3AED), Color(0xFFDB2777), Color(0xFF4F46E5))),
    WallpaperInfo("graphite", "Графит", listOf(Color(0xFF1F2937), Color(0xFF374151), Color(0xFF111827)))
)

private fun customWallpaperPath(context: android.content.Context): File =
    File(File(context.filesDir, "wallpapers"), "custom_wallpaper.jpg")

@Composable
fun rememberCustomWallpaper(version: Long): ImageBitmap? {
    val context = LocalContext.current
    val file = remember(context, version) { customWallpaperPath(context) }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = version) {
        value = withContext(Dispatchers.IO) {
            if (file.exists()) {
                runCatching {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                }.getOrNull()
            } else {
                null
            }
        }
    }
    return bitmap
}

@Composable
fun rememberCustomWallpaperThumb(version: Long): ImageBitmap? {
    val context = LocalContext.current
    val file = remember(context, version) { customWallpaperPath(context) }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = version) {
        value = withContext(Dispatchers.IO) {
            if (!file.exists()) return@withContext null
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 260 || bounds.outHeight / sample > 260) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    return bitmap
}

@Composable
fun WallpaperBackground(
    wallpaperId: String,
    customVersion: Long = 0L,
    modifier: Modifier = Modifier
) {
    if (LocalOled.current) {
        Box(modifier.then(Modifier.background(Color.Black)))
        return
    }
    val bg = MaterialTheme.colorScheme.background
    val dark = LocalIsDarkTheme.current
    if (wallpaperId == "custom") {
        val custom = rememberCustomWallpaper(customVersion)
        if (custom != null) {
            val scrim = if (dark) Color.Black.copy(alpha = 0.48f)
            else bg.copy(alpha = 0.58f)
            Box(modifier) {
                Image(
                    bitmap = custom,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(scrim))
            }
            return
        }
        Box(modifier.then(Modifier.background(bg)))
        return
    }
    if (wallpaperId == "default") {
        Box(modifier.then(Modifier.background(bg)))
        return
    }
    val info = wallpaperOptions.firstOrNull { it.id == wallpaperId } ?: wallpaperOptions[0]
    val wallpaperLuminance = if (info.colors.isEmpty()) 0f
        else info.colors.map { it.luminance() }.average().toFloat()
    val wallpaperDark = wallpaperLuminance < 0.38f
    // In light theme the scrim must be light enough for dark text to stay readable
    // on dark wallpapers; in dark theme it darkens bright wallpapers for light text.
    val scrim = if (dark) {
        Color.Black.copy(alpha = 0.52f)
    } else {
        bg.copy(alpha = if (wallpaperDark) 0.72f else 0.62f)
    }
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = info.colors,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.85f, size.height * 0.12f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.width * 0.40f,
                center = Offset(size.width * 0.08f, size.height * 0.72f)
            )
            drawRect(color = scrim)
        }
    }
}
