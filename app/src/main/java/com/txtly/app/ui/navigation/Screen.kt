package com.txtly.app.ui.navigation

import com.txtly.app.data.model.RecentFile

sealed class Screen {
    data object Home : Screen()
    data class Browser(val treeUri: String, val displayName: String = "Folder") : Screen()
    data class Editor(
        val uri: String,
        val name: String,
        val folderUri: String? = null,
        /** Opened from another application instead of the in-app SAF picker. */
        val external: Boolean = false,
        /** The incoming grant allows reading only. */
        val readOnly: Boolean = false,
        /** Canonical GitHub entry when the editor edits a cached GitHub file. */
        val githubMeta: RecentFile? = null,
        /** New unsaved document started from a launcher shortcut or the folder FAB. */
        val newDocument: Boolean = false
    ) : Screen()
    data class GitHub(
        val owner: String? = null,
        val repo: String? = null,
        val branch: String? = null,
        val path: String? = null,
        val openFile: Boolean = false
    ) : Screen()
    data object Settings : Screen()
}
