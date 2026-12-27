package com.madshfk.diary.data

import android.content.Context
import com.madshfk.diary.AiMessage
import org.json.JSONArray
import org.json.JSONObject

/**
 * Лёгкое хранилище последних сообщений ИИ-чата: один JSON-массив в отдельных SharedPreferences.
 * Никаких баз данных и вложений: храним только последние [MAX_STORED_MESSAGES] сообщений
 * и обрезаем слишком длинные тексты, чтобы не занимать память и диск.
 */
class AiChatStore(context: Context) {
    private val prefs = context.getSharedPreferences("diary_ai_chat", Context.MODE_PRIVATE)

    fun load(): List<AiMessage> {
        val raw = prefs.getString("messages", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = ArrayList<AiMessage>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val role = o.optString("role", "")
                val content = o.optString("content", "")
                if ((role == "user" || role == "assistant") && content.isNotBlank()) {
                    out.add(AiMessage(role, content.take(MAX_MESSAGE_CHARS)))
                }
            }
            out.takeLast(MAX_STORED_MESSAGES)
        }.getOrDefault(emptyList())
    }

    fun save(messages: List<AiMessage>) {
        val trimmed = messages.takeLast(MAX_STORED_MESSAGES).map {
            AiMessage(it.role, it.content.take(MAX_MESSAGE_CHARS))
        }
        if (trimmed.isEmpty()) {
            prefs.edit().remove("messages").apply()
            return
        }
        val arr = JSONArray()
        trimmed.forEach { m ->
            arr.put(JSONObject().put("role", m.role).put("content", m.content))
        }
        prefs.edit().putString("messages", arr.toString()).apply()
    }

    companion object {
        const val MAX_STORED_MESSAGES = 24
        const val MAX_CONTEXT_MESSAGES = 12
        const val MAX_MESSAGE_CHARS = 4000
    }
}
