package com.txtly.app.ui.navigation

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
        val readOnly: Boolean = false
    ) : Screen()
    data object GitHub : Screen()
    data object Favorites : Screen()
    data object Settings : Screen()
}
