package com.madshfk.diary.data

import android.content.Context
import com.madshfk.diary.AiMessage
import org.json.JSONArray
import org.json.JSONObject

data class AiChat(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val messages: List<AiMessage>
)

data class AiChatData(
    val activeId: String?,
    val chats: List<AiChat>
)

/**
 * Лёгкое хранилище чатов и долговременной памяти ИИ в отдельных SharedPreferences.
 * Никаких баз данных и вложений: только текст, с жёсткими лимитами на объём.
 */
class AiChatStore(context: Context) {
    private val prefs = context.getSharedPreferences("diary_ai_chat", Context.MODE_PRIVATE)

    fun load(): AiChatData {
        val rawChats = prefs.getString(KEY_CHATS, null)
        val chats = if (rawChats != null) {
            parseChats(rawChats)
        } else {
            val legacy = parseLegacyMessages()
            if (legacy.isNotEmpty()) {
                val id = "legacy"
                val chat = AiChat(
                    id = id,
                    title = titleFrom(legacy),
                    updatedAt = System.currentTimeMillis(),
                    messages = legacy
                )
                save(AiChatData(id, listOf(chat)))
                prefs.edit().remove(KEY_LEGACY_MESSAGES).apply()
                listOf(chat)
            } else {
                emptyList()
            }
        }
        val activeId = prefs.getString(KEY_ACTIVE, null)?.takeIf { id ->
            chats.any { it.id == id }
        } ?: chats.firstOrNull()?.id
        return AiChatData(activeId, chats)
    }

    fun save(data: AiChatData) {
        val chats = data.chats
            .filter { it.messages.isNotEmpty() }
            .sortedByDescending { it.updatedAt }
            .take(MAX_STORED_CHATS)
        val editor = prefs.edit()
        if (chats.isEmpty()) {
            editor.remove(KEY_CHATS)
            editor.remove(KEY_ACTIVE)
        } else {
            val arr = JSONArray()
            chats.forEach { chat ->
                val messages = JSONArray()
                chat.messages.takeLast(MAX_STORED_MESSAGES).forEach { m ->
                    messages.put(JSONObject().put("role", m.role).put("content", m.content.take(MAX_MESSAGE_CHARS)))
                }
                arr.put(
                    JSONObject()
                        .put("id", chat.id)
                        .put("title", chat.title.trim().ifBlank { "Новый чат" }.take(MAX_TITLE_CHARS))
                        .put("updatedAt", chat.updatedAt)
                        .put("messages", messages)
                )
            }
            editor.putString(KEY_CHATS, arr.toString())
            val active = data.activeId?.takeIf { id -> chats.any { it.id == id } }
            if (active != null) editor.putString(KEY_ACTIVE, active)
            else editor.remove(KEY_ACTIVE)
        }
        editor.remove(KEY_LEGACY_MESSAGES)
        editor.apply()
    }

    fun loadMemory(): List<String> {
        val raw = prefs.getString(KEY_MEMORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = ArrayList<String>()
            for (i in 0 until arr.length()) {
                val item = arr.optString(i, "").replace(Regex("\\s+"), " ").trim()
                if (item.isNotEmpty() && out.none { it.equals(item, ignoreCase = true) }) {
                    out.add(item.take(MAX_MEMORY_CHARS))
                }
            }
            out.takeLast(MAX_MEMORY_ITEMS)
        }.getOrDefault(emptyList())
    }

    fun saveMemory(memory: List<String>) {
        val cleaned = memory
            .map { it.replace(Regex("\\s+"), " ").trim().take(MAX_MEMORY_CHARS) }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .takeLast(MAX_MEMORY_ITEMS)
        if (cleaned.isEmpty()) {
            prefs.edit().remove(KEY_MEMORY).apply()
            return
        }
        val arr = JSONArray()
        cleaned.forEach { arr.put(it) }
        prefs.edit().putString(KEY_MEMORY, arr.toString()).apply()
    }

    private fun parseChats(raw: String): List<AiChat> = runCatching {
        val arr = JSONArray(raw)
        val out = ArrayList<AiChat>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim().ifBlank { continue }
            val messages = parseMessages(o.optJSONArray("messages"))
            if (messages.isEmpty()) continue
            val title = o.optString("title", "").trim().take(MAX_TITLE_CHARS)
                .ifBlank { titleFrom(messages) }
            out.add(
                AiChat(
                    id = id,
                    title = title,
                    updatedAt = o.optLong("updatedAt", 0L),
                    messages = messages
                )
            )
        }
        out.sortedByDescending { it.updatedAt }.take(MAX_STORED_CHATS)
    }.getOrDefault(emptyList())

    private fun parseLegacyMessages(): List<AiMessage> = runCatching {
        val raw = prefs.getString(KEY_LEGACY_MESSAGES, null) ?: return emptyList()
        parseMessages(JSONArray(raw))
    }.getOrDefault(emptyList())

    private fun parseMessages(arr: JSONArray?): List<AiMessage> {
        if (arr == null) return emptyList()
        val out = ArrayList<AiMessage>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val role = o.optString("role", "")
            val content = o.optString("content", "")
            if ((role == "user" || role == "assistant") && content.isNotBlank()) {
                out.add(AiMessage(role, content.take(MAX_MESSAGE_CHARS)))
            }
        }
        return out.takeLast(MAX_STORED_MESSAGES)
    }

    private fun titleFrom(messages: List<AiMessage>): String {
        val text = messages.firstOrNull { it.role == "user" }?.content?.trim().orEmpty()
        val line = text.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        return line.take(MAX_TITLE_CHARS).ifBlank { "Новый чат" }
    }

    companion object {
        private const val KEY_CHATS = "chats"
        private const val KEY_ACTIVE = "active_chat_id"
        private const val KEY_MEMORY = "memory"
        private const val KEY_LEGACY_MESSAGES = "messages"
        const val MAX_TITLE_CHARS = 48

        const val MAX_STORED_MESSAGES = 24
        const val MAX_STORED_CHATS = 20
        const val MAX_CONTEXT_MESSAGES = 12
        const val MAX_MESSAGE_CHARS = 4000
        const val MAX_MEMORY_ITEMS = 20
        const val MAX_MEMORY_CHARS = 300
    }
}
