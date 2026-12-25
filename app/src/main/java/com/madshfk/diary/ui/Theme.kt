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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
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
    PaletteInfo("mono", "Монохром", listOf(Color(0xFF3F4756), Color(0xFF64748B), Color(0xFF94A3B8)))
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

val LocalCardDensity = compositionLocalOf { "normal" }

fun cardDensityScale(id: String): Float = when (id) {
    "compact" -> 0.72f
    "spacious" -> 1.22f
    else -> 1f
}

@Composable
fun cardSpacing(base: Dp = 10.dp): Dp =
    base * cardDensityScale(LocalCardDensity.current)

private fun paletteSeed(paletteId: String, accentId: String): Color? {
    val accent = accentOptions.firstOrNull { it.id == accentId }?.color
    if (accent != null) return accent
    return when (paletteId) {
        "blue" -> Color(0xFF2F54A8)
        "violet" -> Color(0xFF6750A4)
        "green" -> Color(0xFF1B6B3A)
        "orange" -> Color(0xFFB45309)
        "rose" -> Color(0xFF9D2A55)
        "mono" -> Color(0xFF3F4756)
        else -> null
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
        secondary = scheme.secondary,
        onSecondary = scheme.onSecondary,
        secondaryContainer = scheme.secondaryContainer,
        onSecondaryContainer = scheme.onSecondaryContainer,
        tertiary = scheme.tertiaryContainer,
        onTertiary = scheme.onTertiaryContainer,
        tertiaryContainer = scheme.tertiaryContainer,
        onTertiaryContainer = scheme.onTertiaryContainer,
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
    paletteId: String = "dynamic",
    accentId: String = "auto",
    fontScale: Float = 1f,
    cardDensity: String = "normal",
    content: @Composable () -> Unit
) {
    val dark = isSystemInDarkTheme()
    val seed = paletteSeed(paletteId, accentId)
    val style = paletteStyle(paletteId, accentId)
    val controller = remember(seed, style, dark) {
        ThemeController(
            colorSchemeMode = ColorSchemeMode.MonetSystem,
            keyColor = seed,
            colorSpec = ThemeColorSpec.Spec2025,
            paletteStyle = style,
            isDark = dark
        )
    }
    val baseDensity = LocalDensity.current
    val scale = fontScale.coerceIn(0.75f, 1.5f)
    MiuixTheme(controller = controller) {
        val miuixColors = MiuixTheme.colorScheme
        val miuixTextStyles = MiuixTheme.textStyles
        val materialColors = remember(miuixColors, dark) {
            materialColorsFromMiuix(miuixColors, dark)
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
                    density = baseDensity.density,
                    fontScale = baseDensity.fontScale * scale
                ),
                LocalCardDensity provides cardDensity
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
    val bg = MaterialTheme.colorScheme.background
    val dark = isSystemInDarkTheme()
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
