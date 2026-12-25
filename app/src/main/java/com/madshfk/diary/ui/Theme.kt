package com.madshfk.diary.ui

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.theme.MiuixTheme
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
    PaletteInfo("mono", "Монохром", listOf(Color(0xFF3F4756), Color(0xFF64748B), Color(0xFF94A3B8)))
)

private val LightBlue = lightColorScheme(
    primary = Color(0xFF2F54A8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E2FF),
    onPrimaryContainer = Color(0xFF001A44),
    secondary = Color(0xFF565E71),
    secondaryContainer = Color(0xFFDAE2F9),
    onSecondaryContainer = Color(0xFF131B2C),
    tertiary = Color(0xFF2E6B3A),
    background = Color(0xFFFBF8FF),
    surface = Color(0xFFFBF8FF),
    surfaceVariant = Color(0xFFE1E2EC),
    onSurface = Color(0xFF1B1B1F),
    onSurfaceVariant = Color(0xFF44464F),
    outlineVariant = Color(0xFFC5C6D0)
)

private val DarkBlue = darkColorScheme(
    primary = Color(0xFFB0C6FF),
    onPrimary = Color(0xFF002E6A),
    primaryContainer = Color(0xFF15448F),
    onPrimaryContainer = Color(0xFFD8E2FF),
    secondary = Color(0xFFBEC6DC),
    secondaryContainer = Color(0xFF3E4759),
    onSecondaryContainer = Color(0xFFDAE2F9),
    tertiary = Color(0xFF9BD4A4),
    background = Color(0xFF111318),
    surface = Color(0xFF111318),
    surfaceVariant = Color(0xFF44464F),
    onSurface = Color(0xFFE3E2E6),
    onSurfaceVariant = Color(0xFFC5C6D0),
    outlineVariant = Color(0xFF44464F)
)

private val LightViolet = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF7D5260),
    background = Color(0xFFFDF7FF),
    surface = Color(0xFFFDF7FF),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurface = Color(0xFF1D1B20),
    onSurfaceVariant = Color(0xFF49454F),
    outlineVariant = Color(0xFFCAC4D0)
)

private val DarkViolet = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8),
    background = Color(0xFF141218),
    surface = Color(0xFF141218),
    surfaceVariant = Color(0xFF49454F),
    onSurface = Color(0xFFE6E0E9),
    onSurfaceVariant = Color(0xFFCAC4D0),
    outlineVariant = Color(0xFF49454F)
)

private val LightGreen = lightColorScheme(
    primary = Color(0xFF1B6B3A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB9F6CA),
    onPrimaryContainer = Color(0xFF00210D),
    secondary = Color(0xFF4F6354),
    secondaryContainer = Color(0xFFD2E8D4),
    onSecondaryContainer = Color(0xFF0C1F13),
    tertiary = Color(0xFF3B6470),
    background = Color(0xFFF6FBF5),
    surface = Color(0xFFF6FBF5),
    surfaceVariant = Color(0xFFDDE5DB),
    onSurface = Color(0xFF191D1A),
    onSurfaceVariant = Color(0xFF414942),
    outlineVariant = Color(0xFFC1C9C1)
)

private val DarkGreen = darkColorScheme(
    primary = Color(0xFF9CD6A8),
    onPrimary = Color(0xFF00391D),
    primaryContainer = Color(0xFF00522C),
    onPrimaryContainer = Color(0xFFB9F6CA),
    secondary = Color(0xFFB6CCB9),
    secondaryContainer = Color(0xFF384B3B),
    onSecondaryContainer = Color(0xFFD2E8D4),
    tertiary = Color(0xFFA2CDDB),
    background = Color(0xFF101511),
    surface = Color(0xFF101511),
    surfaceVariant = Color(0xFF414942),
    onSurface = Color(0xFFE0E4DE),
    onSurfaceVariant = Color(0xFFC1C9C1),
    outlineVariant = Color(0xFF414942)
)

private val LightOrange = lightColorScheme(
    primary = Color(0xFFA64B00),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCC7),
    onPrimaryContainer = Color(0xFF351000),
    secondary = Color(0xFF75584A),
    secondaryContainer = Color(0xFFFFDBCA),
    onSecondaryContainer = Color(0xFF2B170D),
    tertiary = Color(0xFF636B2F),
    background = Color(0xFFFFF8F5),
    surface = Color(0xFFFFF8F5),
    surfaceVariant = Color(0xFFF4DFD3),
    onSurface = Color(0xFF221A16),
    onSurfaceVariant = Color(0xFF52443C),
    outlineVariant = Color(0xFFD7C3B8)
)

private val DarkOrange = darkColorScheme(
    primary = Color(0xFFFFB68A),
    onPrimary = Color(0xFF562200),
    primaryContainer = Color(0xFF7A3300),
    onPrimaryContainer = Color(0xFFFFDCC7),
    secondary = Color(0xFFE6BEAF),
    secondaryContainer = Color(0xFF5B4135),
    onSecondaryContainer = Color(0xFFFFDBCA),
    tertiary = Color(0xFFCCD58E),
    background = Color(0xFF1B120D),
    surface = Color(0xFF1B120D),
    surfaceVariant = Color(0xFF52443C),
    onSurface = Color(0xFFF0E0D8),
    onSurfaceVariant = Color(0xFFD7C3B8),
    outlineVariant = Color(0xFF52443C)
)

private val LightRose = lightColorScheme(
    primary = Color(0xFF9D2A55),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E3),
    onPrimaryContainer = Color(0xFF3F001C),
    secondary = Color(0xFF735761),
    secondaryContainer = Color(0xFFFFD9E3),
    onSecondaryContainer = Color(0xFF2B151E),
    tertiary = Color(0xFF7A5732),
    background = Color(0xFFFFF8F8),
    surface = Color(0xFFFFF8F8),
    surfaceVariant = Color(0xFFF2DDE2),
    onSurface = Color(0xFF211A1C),
    onSurfaceVariant = Color(0xFF514347),
    outlineVariant = Color(0xFFD5C2C6)
)

private val DarkRose = darkColorScheme(
    primary = Color(0xFFFFB1C8),
    onPrimary = Color(0xFF5E1133),
    primaryContainer = Color(0xFF7E294B),
    onPrimaryContainer = Color(0xFFFFD9E3),
    secondary = Color(0xFFE2BDC6),
    secondaryContainer = Color(0xFF5A4049),
    onSecondaryContainer = Color(0xFFFFD9E3),
    tertiary = Color(0xFFEBBE92),
    background = Color(0xFF1A1114),
    surface = Color(0xFF1A1114),
    surfaceVariant = Color(0xFF514347),
    onSurface = Color(0xFFF0DEE2),
    onSurfaceVariant = Color(0xFFD5C2C6),
    outlineVariant = Color(0xFF514347)
)

private val LightMono = lightColorScheme(
    primary = Color(0xFF3F4756),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E2F5),
    onPrimaryContainer = Color(0xFF0F1724),
    secondary = Color(0xFF565E6E),
    secondaryContainer = Color(0xFFDCE2EE),
    onSecondaryContainer = Color(0xFF151B26),
    tertiary = Color(0xFF4E6264),
    background = Color(0xFFF8F9FC),
    surface = Color(0xFFF8F9FC),
    surfaceVariant = Color(0xFFE0E3EB),
    onSurface = Color(0xFF191C20),
    onSurfaceVariant = Color(0xFF43474E),
    outlineVariant = Color(0xFFC3C6CF)
)

private val DarkMono = darkColorScheme(
    primary = Color(0xFFC5CCDA),
    onPrimary = Color(0xFF28303D),
    primaryContainer = Color(0xFF3F4756),
    onPrimaryContainer = Color(0xFFDCE2F0),
    secondary = Color(0xFFBEC6D4),
    secondaryContainer = Color(0xFF3E4754),
    onSecondaryContainer = Color(0xFFDCE2EE),
    tertiary = Color(0xFFB6CBCC),
    background = Color(0xFF111318),
    surface = Color(0xFF111318),
    surfaceVariant = Color(0xFF43474E),
    onSurface = Color(0xFFE2E2E9),
    onSurfaceVariant = Color(0xFFC3C6CF),
    outlineVariant = Color(0xFF43474E)
)

// Miuix (HyperOS) edition palette: light gray canvas, flat white cards, Miuix blue accent.
private val LightMiuix = lightColorScheme(
    primary = Color(0xFF3482FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEBF3FF),
    onPrimaryContainer = Color(0xFF1B5FD6),
    secondary = Color(0xFF8C93B0),
    secondaryContainer = Color(0xFFF0F0F0),
    onSecondaryContainer = Color(0xFF303030),
    tertiary = Color(0xFF5D9BFF),
    background = Color(0xFFF7F7F7),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF0F0F0),
    onSurface = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFF8C93B0),
    outlineVariant = Color(0xFFE0E0E0),
    error = Color(0xFFE53935),
    errorContainer = Color(0xFFFFE4E2),
    onErrorContainer = Color(0xFF8C1D18)
)

private val DarkMiuix = darkColorScheme(
    primary = Color(0xFF277AF7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B3B54),
    onPrimaryContainer = Color(0xFF99C7F1),
    secondary = Color(0xFF787E96),
    secondaryContainer = Color(0xFF2C2C2C),
    onSecondaryContainer = Color(0xFFE8E8E8),
    tertiary = Color(0xFF338FE4),
    background = Color(0xFF101010),
    surface = Color(0xFF242424),
    surfaceVariant = Color(0xFF2D2D2D),
    onSurface = Color(0xFFE8E8E8),
    onSurfaceVariant = Color(0xFF9AA0B4),
    outlineVariant = Color(0xFF404040),
    error = Color(0xFFFF6B6B),
    errorContainer = Color(0xFF4A1F1F),
    onErrorContainer = Color(0xFFFFDAD6)
)

// Keeps the accent/containers of a palette but swaps all neutrals for Miuix ones.
private fun toMiuixNeutrals(base: ColorScheme, dark: Boolean): ColorScheme =
    base.copy(
        background = if (dark) Color(0xFF101010) else Color(0xFFF7F7F7),
        surface = if (dark) Color(0xFF242424) else Color(0xFFFFFFFF),
        surfaceVariant = if (dark) Color(0xFF2D2D2D) else Color(0xFFF0F0F0),
        onSurface = if (dark) Color(0xFFE8E8E8) else Color(0xFF1A1A1A),
        onSurfaceVariant = if (dark) Color(0xFF9AA0B4) else Color(0xFF8C93B0),
        outlineVariant = if (dark) Color(0xFF404040) else Color(0xFFE0E0E0),
        error = if (dark) Color(0xFFFF6B6B) else Color(0xFFE53935),
        errorContainer = if (dark) Color(0xFF4A1F1F) else Color(0xFFFFE4E2),
        onErrorContainer = if (dark) Color(0xFFFFDAD6) else Color(0xFF8C1D18)
    )

private fun buildMiuixColors(colors: ColorScheme, dark: Boolean) = if (dark) {
    miuixDarkColorScheme(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        primaryVariant = colors.primary,
        onPrimaryVariant = colors.primaryContainer,
        primaryContainer = colors.primary,
        onPrimaryContainer = colors.onPrimary,
        disabledPrimary = lerp(colors.primary, colors.background, 0.68f),
        disabledOnPrimary = Color(0xFF677993),
        disabledPrimaryButton = lerp(colors.primary, colors.background, 0.78f),
        disabledPrimarySlider = lerp(colors.primary, colors.background, 0.6f),
        tertiaryContainer = colors.primaryContainer,
        onTertiaryContainer = colors.primary,
        tertiaryContainerVariant = colors.primaryContainer,
        background = colors.background,
        onBackground = colors.onSurface,
        onBackgroundVariant = colors.onSurfaceVariant,
        surface = colors.surface,
        onSurface = colors.onSurface,
        surfaceVariant = colors.surfaceVariant,
        onSurfaceSecondary = colors.onSurfaceVariant,
        onSurfaceVariantSummary = colors.onSurfaceVariant,
        onSurfaceVariantActions = colors.onSurfaceVariant,
        disabledOnSurface = colors.onSurfaceVariant.copy(alpha = 0.5f),
        outline = colors.outlineVariant,
        dividerLine = colors.outlineVariant,
        surfaceContainer = colors.background,
        onSurfaceContainer = colors.onSurface,
        surfaceContainerHigh = colors.surfaceVariant,
        surfaceContainerHighest = colors.surfaceVariant,
        onSurfaceContainerHighest = colors.onSurface
    )
} else {
    miuixLightColorScheme(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        primaryVariant = colors.primary,
        onPrimaryVariant = colors.primaryContainer,
        primaryContainer = colors.primary,
        onPrimaryContainer = colors.onPrimary,
        disabledPrimary = lerp(colors.primary, colors.background, 0.68f),
        disabledOnPrimary = Color(0xFFEDF4FF),
        disabledPrimaryButton = lerp(colors.primary, colors.background, 0.82f),
        disabledPrimarySlider = lerp(colors.primary, Color.White, 0.62f),
        tertiaryContainer = colors.primaryContainer,
        onTertiaryContainer = colors.primary,
        tertiaryContainerVariant = colors.primaryContainer,
        background = colors.background,
        onBackground = colors.onSurface,
        onBackgroundVariant = colors.onSurfaceVariant,
        surface = colors.surface,
        onSurface = colors.onSurface,
        surfaceVariant = colors.surfaceVariant,
        onSurfaceSecondary = colors.onSurfaceVariant,
        onSurfaceVariantSummary = colors.onSurfaceVariant,
        onSurfaceVariantActions = colors.onSurfaceVariant,
        disabledOnSurface = colors.onSurfaceVariant.copy(alpha = 0.5f),
        outline = colors.outlineVariant,
        dividerLine = colors.outlineVariant,
        surfaceContainer = Color(0xFFF9F9F9),
        onSurfaceContainer = colors.onSurface,
        surfaceContainerHigh = Color(0xFFEDEDED),
        surfaceContainerHighest = Color(0xFFE8E8E8),
        onSurfaceContainerHighest = colors.onSurface
    )
}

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

private fun applyAccent(base: ColorScheme, dark: Boolean, accentId: String): ColorScheme {
    if (accentId == "auto") return base
    val accent = accentOptions.firstOrNull { it.id == accentId }?.color ?: return base
    return if (!dark) {
        base.copy(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = lerp(accent, Color.White, 0.80f),
            onPrimaryContainer = lerp(accent, Color.Black, 0.62f)
        )
    } else {
        base.copy(
            primary = lerp(accent, Color.White, 0.38f),
            onPrimary = lerp(accent, Color.Black, 0.58f),
            primaryContainer = lerp(accent, Color.Black, 0.45f),
            onPrimaryContainer = lerp(accent, Color.White, 0.84f)
        )
    }
}

@Composable
fun DiaryTheme(
    paletteId: String = "dynamic",
    accentId: String = "auto",
    fontScale: Float = 1f,
    cardDensity: String = "normal",
    content: @Composable () -> Unit
) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val baseColors = when (paletteId) {
        "blue" -> toMiuixNeutrals(if (dark) DarkBlue else LightBlue, dark)
        "violet" -> toMiuixNeutrals(if (dark) DarkViolet else LightViolet, dark)
        "green" -> toMiuixNeutrals(if (dark) DarkGreen else LightGreen, dark)
        "orange" -> toMiuixNeutrals(if (dark) DarkOrange else LightOrange, dark)
        "rose" -> toMiuixNeutrals(if (dark) DarkRose else LightRose, dark)
        "mono" -> toMiuixNeutrals(if (dark) DarkMono else LightMono, dark)
        else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            toMiuixNeutrals(
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
                dark
            )
        } else {
            if (dark) DarkMiuix else LightMiuix
        }
    }
    val colors = applyAccent(baseColors, dark, accentId)
    val miuixColors = buildMiuixColors(colors, dark)
    val baseDensity = LocalDensity.current
    val scale = fontScale.coerceIn(0.75f, 1.5f)
    MiuixTheme(colors = miuixColors) {
        MaterialTheme(colorScheme = colors) {
            // Without this, Text outside a Surface falls back to black even in dark theme.
            CompositionLocalProvider(
                LocalContentColor provides colors.onBackground,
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
