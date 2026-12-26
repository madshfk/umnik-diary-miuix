package com.madshfk.diary.data

import android.content.Context
import org.json.JSONObject

/** Резервная копия локальных настроек и данных дневника (без cookie/сессии). */
object BackupCodec {
    private val PREF_NAMES = listOf("diary_settings", "diary_local")

    fun export(context: Context): String {
        val root = JSONObject()
        root.put("format", 1)
        root.put("app", "weer diary")
        root.put("savedAt", System.currentTimeMillis())
        val prefsObj = JSONObject()
        for (name in PREF_NAMES) {
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val prefObj = JSONObject()
            for ((k, v) in prefs.all) {
                if (v == null) continue
                val item = JSONObject()
                when (v) {
                    is Boolean -> {
                        item.put("type", "boolean")
                        item.put("value", v)
                    }
                    is Int -> {
                        item.put("type", "int")
                        item.put("value", v)
                    }
                    is Long -> {
                        item.put("type", "long")
                        item.put("value", v)
                    }
                    is Float -> {
                        item.put("type", "float")
                        item.put("value", v.toDouble())
                    }
                    is String -> {
                        item.put("type", "string")
                        item.put("value", v)
                    }
                    else -> continue
                }
                prefObj.put(k, item)
            }
            prefsObj.put(name, prefObj)
        }
        root.put("prefs", prefsObj)
        return root.toString(2)
    }

    fun import(context: Context, text: String): Boolean {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return false
        val prefsObj = root.optJSONObject("prefs") ?: return false
        var importedAny = false
        for (name in PREF_NAMES) {
            val prefObj = prefsObj.optJSONObject(name) ?: continue
            importedAny = true
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            editor.clear()
            val keys = prefObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val item = prefObj.optJSONObject(k) ?: continue
                when (item.optString("type")) {
                    "boolean" -> editor.putBoolean(k, item.optBoolean("value"))
                    "int" -> editor.putInt(k, item.optInt("value"))
                    "long" -> editor.putLong(k, item.optLong("value"))
                    "float" -> editor.putFloat(k, item.optDouble("value").toFloat())
                    "string" -> editor.putString(k, item.optString("value"))
                }
            }
            editor.apply()
        }
        return importedAny
    }
}
