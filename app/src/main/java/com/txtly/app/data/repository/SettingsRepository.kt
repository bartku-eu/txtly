package com.txtly.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.txtly.app.TxtlyApplication

class SettingsRepository(context: Context = TxtlyApplication.instance) {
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
        get() = prefs.getString("github_token", null)
        set(value) {
            if (value == null) prefs.edit().remove("github_token").apply()
            else prefs.edit().putString("github_token", value).apply()
        }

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

    var allFilesPromptShown: Boolean
        get() = prefs.getBoolean("all_files_prompt_shown", false)
        set(value) { prefs.edit().putBoolean("all_files_prompt_shown", value).apply() }
    var githubRecentRepos: List<String>
        get() = prefs.getStringSet("github_recent_repos", emptySet())?.toList() ?: emptyList()
        set(value) { prefs.edit().putStringSet("github_recent_repos", value.toSet()).apply() }
}
