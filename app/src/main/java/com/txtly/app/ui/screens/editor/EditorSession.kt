package com.txtly.app.ui.screens.editor

/** In-memory editor state kept only for the current app process/session. */
object EditorSession {
    private val cursors = HashMap<String, Int>()

    fun cursor(uri: String): Int? = cursors[uri]

    fun saveCursor(uri: String, offset: Int) {
        if (uri.isNotBlank()) cursors[uri] = offset
    }
}
