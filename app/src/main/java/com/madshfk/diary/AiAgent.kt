package com.madshfk.diary

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** Уровень «мышления» ИИ: low / medium / high. */
fun normalizeThinkingLevel(raw: String?): String = when (raw?.trim()?.lowercase(Locale.ROOT) ?: "") {
    "low", "min", "minimal", "fast", "низкий" -> "low"
    "high", "max", "maximum", "deep", "высокий" -> "high"
    else -> "medium"
}

fun thinkingLevelTitle(level: String): String = when (normalizeThinkingLevel(level)) {
    "low" -> "Низкий"
    "high" -> "Высокий"
    else -> "Средний"
}

/** Одно действие, которое ИИ попросил выполнить в приложении. */
data class AiActionCall(
    val name: String,
    val args: JSONObject
) {
    fun str(key: String): String? = args.optString(key, "").trim().takeIf { it.isNotEmpty() }

    fun strList(key: String): List<String> {
        val arr = args.optJSONArray(key) ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "").trim()
            if (s.isNotEmpty()) out.add(s)
        }
        return out
    }

    fun boolOrNull(key: String = "enabled"): Boolean? {
        if (!args.has(key)) return null
        return when (val v = args.opt(key)) {
            is Boolean -> v
            is Number -> v.toInt() != 0
            is String -> when (v.trim().lowercase(Locale.ROOT)) {
                "true", "1", "yes", "on", "да", "вкл" -> true
                "false", "0", "no", "off", "нет", "выкл" -> false
                else -> null
            }
            else -> null
        }
    }

    fun floatOrNull(key: String = "value"): Float? {
        if (!args.has(key)) return null
        val d = args.optDouble(key, Double.NaN)
        return if (d.isNaN()) null else d.toFloat()
    }
}

/**
 * Протокол управления приложением без нативных function-calling API: модель добавляет в конец
 * ответа блок ```actions [ ... ] ```, который вырезается из текста и исполняется приложением.
 * Работает одинаково с OpenAI, Gemini (OpenAI-совместимый эндпоинт), OpenRouter и DeepSeek.
 */
object AiAgent {
    private val actionsBlock = Regex("```actions\\s*(\\[.*\\])\\s*```", RegexOption.DOT_MATCHES_ALL)
    private val actionsXmlBlock = Regex("<actions>\\s*(\\[.*\\])\\s*</actions>", RegexOption.DOT_MATCHES_ALL)

    /** Необратимые действия: выполняются только после подтверждения в диалоге. */
    val confirmationActions = setOf("clear_ai_history", "clear_ai_memory", "logout", "reset_appearance")

    fun extractActions(raw: String): Pair<String, List<AiActionCall>> {
        val match = actionsBlock.find(raw) ?: actionsXmlBlock.find(raw)
            ?: return raw.trim() to emptyList()
        val visible = raw.removeRange(match.range).toString().trim()
        val calls = ArrayList<AiActionCall>()
        runCatching {
            val arr = JSONArray(match.groupValues[1])
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name", "").trim()
                if (name.isEmpty()) continue
                calls.add(AiActionCall(name, o.optJSONObject("args") ?: JSONObject()))
            }
        }
        return visible to calls
    }

    /** Заголовок и текст подтверждения для необратимого действия. */
    fun confirmInfo(call: AiActionCall): Pair<String, String>? = when (call.name) {
        "clear_ai_history" -> "Очистить историю чатов?" to
            "Все чаты и переписка с ИИ-помощником будут удалены без возможности восстановления."
        "clear_ai_memory" -> "Очистить память ИИ?" to
            "Сохранённые ИИ факты о вас и предпочтениях будут удалены без возможности восстановления."
        "logout" -> "Выйти из дневника?" to
            "Аккаунт будет отключён на этом устройстве. Для доступа к дневнику потребуется войти снова."
        "reset_appearance" -> "Сбросить расширенные настройки?" to
            "Тема, размер шапки, размытие, сетка карточек, масштаб интерфейса, вибрация и стеклянные карточки вернутся к значениям по умолчанию. Обои, палитра и док не изменятся."
        else -> null
    }

    val toolDocs: String = """
Доступные действия. Формат блока: [{"name":"имя","args":{...}}, ...].
- open_tab {"tab":"diary"|"marks"|"profile"|"settings"} — открыть экран (вкладку).
- go_today {} — перейти к сегодняшнему дню в дневнике.
- select_date {"date":"YYYY-MM-DD"} — открыть дату в дневнике.
- set_theme_mode {"mode":"system"|"light"|"dark"|"oled"}
- set_palette {"palette":"dynamic"|"blue"|"violet"|"green"|"orange"|"rose"|"mono"}
- set_accent {"accent":"auto"|"blue"|"violet"|"green"|"orange"|"rose"|"teal"}
- set_wallpaper {"wallpaper":"default"|"aurora"|"sunset"|"ocean"|"forest"|"lavender"|"graphite"}
- set_design_mode {"mode":"miuix"|"glasmio"}
- set_header_size {"value":0.2..1.4} — размер заголовка (или size: small|normal|large)
- set_card_density {"density":"compact"|"normal"|"spacious"}
- set_ui_scale {"value":0.75..1.4}
- set_font_scale {"value":0.8..1.4}
- set_blur_strength {"value":0..1}
- set_header_scrim {"value":0..1}
- set_card_corner {"value":8..36}
- set_compact_mode {"enabled":true|false} — компактный дневник
- set_quick_mode {"enabled":true|false} — быстрый режим без тяжёлого размытия
- set_animations {"enabled":true|false}
- set_haptics {"enabled":true|false}
- set_dock_labels {"enabled":true|false}
- set_shortened_lessons {"enabled":true|false}
- set_reminders {"enabled":true|false}
- set_card_blur {"enabled":true|false} — стеклянное размытие карточек (Miuix)
- set_dock_items {"items":["diary","marks","profile","settings","search","notes"]} — до 4 иконок
- set_ai_enabled {"enabled":true|false}
- set_ai_thinking {"level":"low"|"medium"|"high"}
- reset_appearance {} — сброс расширенного оформления (ТРЕБУЕТ ПОДТВЕРЖДЕНИЯ)
- remember_memory {"text":"краткий факт о пользователе или предпочтении"} — сохранить в долговременную память
- clear_ai_history {} — очистить всю историю чатов (ТРЕБУЕТ ПОДТВЕРЖДЕНИЯ)
- clear_ai_memory {} — очистить память ИИ (ТРЕБУЕТ ПОДТВЕРЖДЕНИЯ)
- logout {} — выйти из аккаунта (ТРЕБУЕТ ПОДТВЕРЖДЕНИЯ)
Нельзя через действия: менять API-ключ, адрес/модель API, пароль/сессию дневника, выбирать своё фото для обоев. Не придумывай других имён действий.
    """.trimIndent()
}
