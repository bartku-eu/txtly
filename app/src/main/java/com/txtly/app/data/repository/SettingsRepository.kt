package com.txtly.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.txtly.app.TxtlyApplication
import com.txtly.app.data.security.SecureTokenStore

class SettingsRepository(context: Context = TxtlyApplication.instance) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var darkTheme: Boolean?
        get() = if (prefs.contains("dark_theme")) prefs.getBoolean("dark_theme", false) else null
        set(value) {
            if (value == null) prefs.edit().remove("dark_theme").apply()
            else prefs.edit().putBoolean("dark_theme", value).apply()
        }

    var lastFolderUri: String?
        get() = prefs.getString("last_folder_uri", null)
        set(value) {
            if (value == null) prefs.edit().remove("last_folder_uri").apply()
            else prefs.edit().putString("last_folder_uri", value).apply()
        }

    var language: String
        get() = prefs.getString("language", "en") ?: "en"
        set(value) { prefs.edit().putString("language", value).apply() }

    var themeMode: String
        get() = prefs.getString("theme_mode", "system") ?: "system"
        set(value) { prefs.edit().putString("theme_mode", value).apply() }

    var githubToken: String?
        get() = SecureTokenStore.getToken(appContext)
        set(value) { SecureTokenStore.saveToken(appContext, value) }

    fun saveGithubToken(value: String?): Boolean = SecureTokenStore.saveTokenChecked(appContext, value)

    var githubLastRepo: String?
        get() = prefs.getString("github_last_repo", null)
        set(value) {
            if (value == null) prefs.edit().remove("github_last_repo").apply()
            else prefs.edit().putString("github_last_repo", value).apply()
        }
    var fontSize: Int
        get() = prefs.getInt("font_size", 16)
        set(value) { prefs.edit().putInt("font_size", value).apply() }

    var fixDiagrams: Boolean
        get() = prefs.getBoolean("fix_diagrams", true)
        set(value) { prefs.edit().putBoolean("fix_diagrams", value).apply() }

    var renderMath: Boolean
        get() = prefs.getBoolean("render_math", true)
        set(value) { prefs.edit().putBoolean("render_math", value).apply() }

    var folderSort: String
        get() = prefs.getString("folder_sort", "name_asc") ?: "name_asc"
        set(value) { prefs.edit().putString("folder_sort", value).apply() }

    var editorToolbarMode: String
        get() = prefs.getString("editor_toolbar_mode", "scroll") ?: "scroll"
        set(value) { prefs.edit().putString("editor_toolbar_mode", value).apply() }

    var allFilesPromptShown: Boolean
        get() = prefs.getBoolean("all_files_prompt_shown", false)
        set(value) { prefs.edit().putBoolean("all_files_prompt_shown", value).apply() }
    var githubRecentRepos: List<String>
        get() = prefs.getStringSet("github_recent_repos", emptySet())?.toList() ?: emptyList()
        set(value) { prefs.edit().putStringSet("github_recent_repos", value.toSet()).apply() }

    private val gson = Gson()

    private fun githubFolderPrefsMap(): MutableMap<String, String> {
        val json = prefs.getString("github_folder_prefs", null) ?: return mutableMapOf()
        return try {
            val type = object : TypeToken<MutableMap<String, String>>() {}.type
            gson.fromJson<MutableMap<String, String>>(json, type) ?: mutableMapOf()
        } catch (_: Exception) {
            mutableMapOf()
        }
    }

    private fun saveGithubFolderPrefsMap(map: Map<String, String>) {
        prefs.edit().putString("github_folder_prefs", gson.toJson(map)).apply()
    }

    fun getGithubFolderSort(folderKey: String): String =
        githubFolderPrefsMap()[folderKey]?.substringBefore("|")?.takeIf { it.isNotBlank() } ?: "name_asc"

    fun isGithubFolderMarkdownOnly(folderKey: String): Boolean =
        githubFolderPrefsMap()[folderKey]?.substringAfter("|", "false") == "true"

    fun setGithubFolderPrefs(folderKey: String, sort: String, markdownOnly: Boolean) {
        val map = githubFolderPrefsMap()
        map[folderKey] = "$sort|$markdownOnly"
        saveGithubFolderPrefsMap(map)
    }
}
