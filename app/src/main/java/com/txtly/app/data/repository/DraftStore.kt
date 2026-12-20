package com.txtly.app.data.repository

import android.content.Context
import org.json.JSONObject

data class Draft(
    val key: String,
    val name: String,
    val text: String,
    val cursor: Int
)

/** Lightweight local recovery snapshots for unsaved editor content. */
class DraftStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("drafts", Context.MODE_PRIVATE)

    fun load(key: String): Draft? {
        val raw = prefs.getString(key, null) ?: return null
        return try {
            val o = JSONObject(raw)
            Draft(key, o.optString("name"), o.optString("text"), o.optInt("cursor", 0))
        } catch (_: Exception) {
            null
        }
    }

    fun save(key: String, name: String, text: String, cursor: Int) {
        val obj = JSONObject().apply {
            put("name", name)
            put("text", text)
            put("cursor", cursor)
        }
        prefs.edit().putString(key, obj.toString()).apply()
    }

    fun clear(key: String) {
        prefs.edit().remove(key).apply()
    }
}
