package com.madshfk.diary.data

import android.content.Context

/** Идентификаторы иконок, которые можно добавлять в док (максимум 4). */
val dockItemIds = listOf("diary", "marks", "profile", "settings", "search", "notes")
const val DEFAULT_DOCK_ITEMS = "diary,marks,profile,settings"

fun parseDockItems(raw: String?): List<String> {
    val result = LinkedHashSet<String>()
    raw.orEmpty().split(',').map { it.trim() }.forEach { id ->
        if (id in dockItemIds && result.size < 4) result.add(id)
    }
    return if (result.isEmpty()) DEFAULT_DOCK_ITEMS.split(',') else result.toList()
}

private fun sanitizeAiThinking(value: String?): String = when (value) {
    "low" -> "low"
    "high" -> "high"
    else -> "medium"
}

data class AppearanceSettings(
    val palette: String = "dynamic",
    val wallpaper: String = "default",
    val blurStrength: Float = 0.65f,
    val quickMode: Boolean = false,
    val compactMode: Boolean = false,
    val accent: String = "auto",
    val customAccent: Int = 0xFF2F6BDE.toInt(),
    val fontScale: Float = 1f,
    val cardDensity: String = "normal",
    val remindersEnabled: Boolean = false,
    val blurTop: Boolean = true,
    val blurBottom: Boolean = true,
    val customWallpaperVersion: Long = 0L,
    // Расширенные настройки (для специалистов)
    val themeMode: String = "system",
    val headerScale: Float = 1f,
    val headerScrim: Float = 0.82f,
    val blurTopHeight: Float = 16f,
    val blurBottomHeight: Float = 10f,
    val cardCorner: Float = 22f,
    val cardSpacing: Float = 1f,
    val cardOpacity: Float = 1f,
    val dockLabels: Boolean = true,
    val animations: Boolean = true,
    // 1.2.0
    val uiScale: Float = 1f,
    val shortenedLessons: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val hapticStrength: Float = 0.5f,
    // 1.3.0
    val designMode: String = "miuix", // "miuix" | "glasmio"
    val dockItems: String = DEFAULT_DOCK_ITEMS,
    val cardBlurEnabled: Boolean = false,
    // 1.3.1: док Glasmio — прозрачность и дополнительное размытие фона под доком
    val glasmioDockTransparency: Float = 0.5f,
    val glasmioDockBlur: Float = 0.25f,
    val aiEnabled: Boolean = true,
    val aiApiKey: String = "",
    val aiBaseUrl: String = "https://api.openai.com/v1",
    val aiModel: String = "gpt-4o-mini",
    val aiThinking: String = "medium", // "low" | "medium" | "high"
    // Нормированная позиция кнопки ИИ (0..1); -1 = не задана, встаёт над доком.
    val aiFabX: Float = -1f,
    val aiFabY: Float = -1f,
    val aiSquint: Boolean = false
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
        customAccent = prefs.getInt("custom_accent", 0xFF2F6BDE.toInt()),
        fontScale = prefs.getFloat("font_scale", 1f).coerceIn(0.8f, 1.4f),
        cardDensity = prefs.getString("card_density", "normal") ?: "normal",
        remindersEnabled = prefs.getBoolean("reminders_enabled", false),
        blurTop = prefs.getBoolean("blur_top", true),
        blurBottom = prefs.getBoolean("blur_bottom", true),
        customWallpaperVersion = prefs.getLong("custom_wallpaper_version", 0L),
        themeMode = prefs.getString("theme_mode", "system") ?: "system",
        headerScale = if (prefs.contains("header_scale")) {
            prefs.getFloat("header_scale", 1f).coerceIn(0.2f, 1.4f)
        } else {
            when (prefs.getString("header_size", "normal")) {
                "small" -> 0.86f
                "large" -> 1.20f
                else -> 1f
            }
        },
        headerScrim = prefs.getFloat("header_scrim", 0.82f).coerceIn(0f, 1f),
        blurTopHeight = prefs.getFloat("blur_top_height", 16f).coerceIn(0f, 40f),
        blurBottomHeight = prefs.getFloat("blur_bottom_height", 10f).coerceIn(4f, 40f),
        cardCorner = prefs.getFloat("card_corner", 22f).coerceIn(8f, 36f),
        cardSpacing = prefs.getFloat("card_spacing", 1f).coerceIn(0.6f, 1.8f),
        cardOpacity = prefs.getFloat("card_opacity", 1f).coerceIn(0.55f, 1f),
        dockLabels = prefs.getBoolean("dock_labels", true),
        animations = prefs.getBoolean("animations", true),
        uiScale = prefs.getFloat("ui_scale", 1f).coerceIn(0.75f, 1.4f),
        shortenedLessons = prefs.getBoolean("shortened_lessons", false),
        hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
        hapticStrength = prefs.getFloat("haptic_strength", 0.5f).coerceIn(0f, 1f),
        designMode = prefs.getString("design_mode", "miuix") ?: "miuix",
        dockItems = parseDockItems(prefs.getString("dock_items", DEFAULT_DOCK_ITEMS)).joinToString(","),
        cardBlurEnabled = prefs.getBoolean("card_blur_enabled", false),
        glasmioDockTransparency = prefs.getFloat("glasmio_dock_transparency", 0.5f).coerceIn(0f, 1f),
        glasmioDockBlur = prefs.getFloat("glasmio_dock_blur", 0.25f).coerceIn(0f, 1f),
        aiEnabled = prefs.getBoolean("ai_enabled", true),
        aiApiKey = prefs.getString("ai_api_key", "") ?: "",
        aiBaseUrl = prefs.getString("ai_base_url", "https://api.openai.com/v1")
            ?.takeIf { it.isNotBlank() } ?: "https://api.openai.com/v1",
        aiModel = prefs.getString("ai_model", "gpt-4o-mini")
            ?.takeIf { it.isNotBlank() } ?: "gpt-4o-mini",
        aiThinking = sanitizeAiThinking(prefs.getString("ai_thinking", "medium")),
        aiFabX = prefs.getFloat("ai_fab_x", -1f),
        aiFabY = prefs.getFloat("ai_fab_y", -1f),
        aiSquint = prefs.getBoolean("ai_squint", false)
    )

    fun save(settings: AppearanceSettings) {
        prefs.edit()
            .putString("palette", settings.palette)
            .putString("wallpaper", settings.wallpaper)
            .putFloat("blur_strength", settings.blurStrength.coerceIn(0f, 1f))
            .putBoolean("quick_mode", settings.quickMode)
            .putBoolean("compact_mode", settings.compactMode)
            .putString("accent", settings.accent)
            .putInt("custom_accent", settings.customAccent)
            .putFloat("font_scale", settings.fontScale.coerceIn(0.8f, 1.4f))
            .putString("card_density", settings.cardDensity)
            .putBoolean("reminders_enabled", settings.remindersEnabled)
            .putBoolean("blur_top", settings.blurTop)
            .putBoolean("blur_bottom", settings.blurBottom)
            .putLong("custom_wallpaper_version", settings.customWallpaperVersion)
            .putString("theme_mode", settings.themeMode)
            .putFloat("header_scale", settings.headerScale.coerceIn(0.2f, 1.4f))
            .putFloat("header_scrim", settings.headerScrim.coerceIn(0f, 1f))
            .putFloat("blur_top_height", settings.blurTopHeight.coerceIn(0f, 40f))
            .putFloat("blur_bottom_height", settings.blurBottomHeight.coerceIn(4f, 40f))
            .putFloat("card_corner", settings.cardCorner.coerceIn(8f, 36f))
            .putFloat("card_spacing", settings.cardSpacing.coerceIn(0.6f, 1.8f))
            .putFloat("card_opacity", settings.cardOpacity.coerceIn(0.55f, 1f))
            .putBoolean("dock_labels", settings.dockLabels)
            .putBoolean("animations", settings.animations)
            .putFloat("ui_scale", settings.uiScale.coerceIn(0.75f, 1.4f))
            .putBoolean("shortened_lessons", settings.shortenedLessons)
            .putBoolean("haptics_enabled", settings.hapticsEnabled)
            .putFloat("haptic_strength", settings.hapticStrength.coerceIn(0f, 1f))
            .putString("design_mode", if (settings.designMode == "glasmio") "glasmio" else "miuix")
            .putString("dock_items", parseDockItems(settings.dockItems).joinToString(","))
            .putBoolean("card_blur_enabled", settings.cardBlurEnabled)
            .putFloat("glasmio_dock_transparency", settings.glasmioDockTransparency.coerceIn(0f, 1f))
            .putFloat("glasmio_dock_blur", settings.glasmioDockBlur.coerceIn(0f, 1f))
            .putBoolean("ai_enabled", settings.aiEnabled)
            .putString("ai_api_key", settings.aiApiKey)
            .putString("ai_base_url", settings.aiBaseUrl)
            .putString("ai_model", settings.aiModel)
            .putString("ai_thinking", sanitizeAiThinking(settings.aiThinking))
            .putFloat("ai_fab_x", settings.aiFabX)
            .putFloat("ai_fab_y", settings.aiFabY)
            .putBoolean("ai_squint", settings.aiSquint)
            .apply()
    }
}
