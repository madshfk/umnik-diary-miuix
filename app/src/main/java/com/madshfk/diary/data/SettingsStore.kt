package com.madshfk.diary.data

import android.content.Context

data class AppearanceSettings(
    val palette: String = "dynamic",
    val wallpaper: String = "default",
    val blurStrength: Float = 0.65f,
    val quickMode: Boolean = false,
    val compactMode: Boolean = false,
    val accent: String = "auto",
    val fontScale: Float = 1f,
    val cardDensity: String = "normal",
    val remindersEnabled: Boolean = false,
    val blurTop: Boolean = true,
    val blurBottom: Boolean = true,
    val customWallpaperVersion: Long = 0L
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("diary_settings", Context.MODE_PRIVATE)

    fun load(): AppearanceSettings = AppearanceSettings(
        palette = prefs.getString("palette", "dynamic") ?: "dynamic",
        wallpaper = prefs.getString("wallpaper", "default") ?: "default",
        blurStrength = prefs.getFloat("blur_strength", 0.65f).coerceIn(0f, 1f),
        quickMode = prefs.getBoolean("quick_mode", false),
        compactMode = prefs.getBoolean("compact_mode", false),
        accent = prefs.getString("accent", "auto") ?: "auto",
        fontScale = prefs.getFloat("font_scale", 1f).coerceIn(0.8f, 1.4f),
        cardDensity = prefs.getString("card_density", "normal") ?: "normal",
        remindersEnabled = prefs.getBoolean("reminders_enabled", false),
        blurTop = prefs.getBoolean("blur_top", true),
        blurBottom = prefs.getBoolean("blur_bottom", true),
        customWallpaperVersion = prefs.getLong("custom_wallpaper_version", 0L)
    )

    fun save(settings: AppearanceSettings) {
        prefs.edit()
            .putString("palette", settings.palette)
            .putString("wallpaper", settings.wallpaper)
            .putFloat("blur_strength", settings.blurStrength.coerceIn(0f, 1f))
            .putBoolean("quick_mode", settings.quickMode)
            .putBoolean("compact_mode", settings.compactMode)
            .putString("accent", settings.accent)
            .putFloat("font_scale", settings.fontScale.coerceIn(0.8f, 1.4f))
            .putString("card_density", settings.cardDensity)
            .putBoolean("reminders_enabled", settings.remindersEnabled)
            .putBoolean("blur_top", settings.blurTop)
            .putBoolean("blur_bottom", settings.blurBottom)
            .putLong("custom_wallpaper_version", settings.customWallpaperVersion)
            .apply()
    }
}
