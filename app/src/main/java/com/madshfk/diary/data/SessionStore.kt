package com.madshfk.diary.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("diary_session", Context.MODE_PRIVATE)

    var cookie: String?
        get() = prefs.getString("cookie", null)
        set(value) {
            prefs.edit().putString("cookie", value).apply()
        }

    var selectedGuid: String?
        get() = prefs.getString("selected_guid", null)
        set(value) {
            prefs.edit().putString("selected_guid", value).apply()
        }

    fun saveParticipants(list: List<Participant>) {
        val arr = JSONArray()
        for (p in list) {
            arr.put(JSONObject().apply {
                put("guid", p.guid)
                put("name", p.name)
                put("grade", p.grade)
                put("school", p.school)
            })
        }
        prefs.edit().putString("participants", arr.toString()).apply()
    }

    fun loadParticipants(): List<Participant> {
        val raw = prefs.getString("participants", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                Participant(
                    guid = o.optString("guid"),
                    name = o.optString("name"),
                    grade = o.optString("grade"),
                    school = o.optString("school")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
