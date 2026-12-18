package com.txtly.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns

/** A file that another application asked Txtly to open. */
data class OpenRequest(
    val uri: String,
    val name: String,
    val readOnly: Boolean,
    /** Distinguishes repeated opens of the same file. */
    val id: Long = System.nanoTime()
)

/** A launcher shortcut request. */
data class ShortcutRequest(
    val action: String,
    /** Distinguishes repeated shortcut launches. */
    val id: Long = System.nanoTime()
)

object ShortcutActions {
    const val NEW_FILE = "com.txtly.app.action.NEW_FILE"
    const val OPEN_FILE = "com.txtly.app.action.OPEN_FILE"
    const val OPEN_FOLDER = "com.txtly.app.action.OPEN_FOLDER"
}

object IntentOpener {

    /** Extracts a launcher shortcut request, if present. */
    fun shortcutFrom(intent: Intent?): ShortcutRequest? {
        val action = intent?.action ?: return null
        return when (action) {
            ShortcutActions.NEW_FILE,
            ShortcutActions.OPEN_FILE,
            ShortcutActions.OPEN_FOLDER -> ShortcutRequest(action)
            else -> null
        }
    }

    /** Extracts an open request from an [Intent.ACTION_VIEW] intent, if present. */
    fun requestFrom(context: Context, intent: Intent?): OpenRequest? {
        if (intent == null) return null
        if (intent.action != Intent.ACTION_VIEW && intent.action != Intent.ACTION_EDIT) return null
        val uri = intent.data ?: return null
        val flags = intent.flags

        if (flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION != 0) {
            val persistable = flags and (
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            try {
                context.contentResolver.takePersistableUriPermission(uri, persistable)
            } catch (_: Exception) {
                // Grant is not persistable for this provider - the temporary grant still works.
            }
        }

        val name = displayName(context, uri)
        val readOnly = flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION == 0
        return OpenRequest(uri.toString(), name, readOnly)
    }

    private fun displayName(context: Context, uri: Uri): String {
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)
                    if (!name.isNullOrBlank()) return name
                }
            }
        } catch (_: Exception) {
        }
        val segment = uri.lastPathSegment
        return if (!segment.isNullOrBlank()) Uri.decode(segment) else uri.toString()
    }
}
