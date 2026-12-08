package com.txtly.app.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.txtly.app.TxtlyApplication
import com.txtly.app.data.model.RecentFile

class FavoritesRepository(context: Context = TxtlyApplication.instance) {
    private val prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val key = "fav_list"

    fun getAll(): List<RecentFile> {
        val json = prefs.getString(key, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<RecentFile>>() {}.type
            gson.fromJson<List<RecentFile>>(json, type) ?: emptyList()
        } catch (e: Exception) { emptyList() }
    }

    fun add(file: RecentFile) {
        val current = getAll().toMutableList()
        if (current.none { it.uri == file.uri }) current.add(0, file)
        prefs.edit().putString(key, gson.toJson(current)).apply()
    }

    fun remove(uri: String) {
        val current = getAll().filterNot { it.uri == uri }
        prefs.edit().putString(key, gson.toJson(current)).apply()
    }

    fun isFavorite(uri: String) = getAll().any { it.uri == uri }
}
