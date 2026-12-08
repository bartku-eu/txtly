package com.txtly.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.txtly.app.data.model.RecentFile
import com.txtly.app.TxtlyApplication

class RecentFilesRepository(context: Context = TxtlyApplication.instance) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("recent_files", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val key = "recent_list"

    fun getAll(): List<RecentFile> {
        val json = prefs.getString(key, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<RecentFile>>() {}.type
            gson.fromJson<List<RecentFile>>(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun add(file: RecentFile) {
        val current = getAll().toMutableList()
        current.removeAll { it.uri == file.uri }
        current.add(0, file)
        val trimmed = current.take(30)
        prefs.edit().putString(key, gson.toJson(trimmed)).apply()
    }

    fun remove(uri: String) {
        val current = getAll().filterNot { it.uri == uri }
        prefs.edit().putString(key, gson.toJson(current)).apply()
    }

    fun clear() {
        prefs.edit().remove(key).apply()
    }
}
