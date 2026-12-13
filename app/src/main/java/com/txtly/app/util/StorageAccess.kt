package com.txtly.app.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.Settings
import java.io.File

/**
 * Best-effort access to files that were opened through a read-only content URI.
 *
 * On Android 11+ the user can grant "All files access". On Android 8/9 the legacy
 * write permission is enough. Android 10 has scoped storage without an opt-out for
 * apps targeting 30+, so paths cannot be written there.
 */
object StorageAccess {

    fun hasAccess(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> Environment.isExternalStorageManager()
        Build.VERSION.SDK_INT <= Build.VERSION_CODES.P ->
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        else -> false
    }

    /** True when the system offers a way to grant the permission (11+, and 8/9). */
    fun canRequestAccess(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R || Build.VERSION.SDK_INT <= Build.VERSION_CODES.P

    /** Opens the system screen for "All files access". Returns false when it cannot be opened. */
    fun openAllFilesSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val appIntent = Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        return try {
            context.startActivity(appIntent)
            true
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    /** Maps a content/file URI to a real file path when the provider allows it. */
    fun resolveFile(context: Context, uri: Uri): File? = try {
        when {
            uri.scheme == "file" -> uri.path?.let { File(it) }
            uri.authority == "com.android.externalstorage.documents" -> resolveExternalStorage(uri)
            uri.authority == "com.android.providers.media.documents" -> resolveMedia(context, uri)
            else -> null
        }
    } catch (_: Exception) {
        null
    }

    fun writeText(file: File, text: String) {
        file.parentFile?.mkdirs()
        file.writeText(text, Charsets.UTF_8)
    }

    private fun resolveExternalStorage(uri: Uri): File? {
        val docId = DocumentsContract.getDocumentId(uri)
        val parts = docId.split(":", limit = 2)
        if (parts.size != 2 || parts[1].isBlank()) return null
        val root = if (parts[0].equals("primary", ignoreCase = true)) {
            Environment.getExternalStorageDirectory()
        } else {
            File("/storage/${parts[0]}")
        }
        return File(root, parts[1])
    }

    private fun resolveMedia(context: Context, uri: Uri): File? {
        val docId = DocumentsContract.getDocumentId(uri)
        val parts = docId.split(":", limit = 2)
        if (parts.size != 2) return null
        val collection = when (parts[0]) {
            "msf" -> MediaStore.Files.getContentUri("external")
            "image" -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            "video" -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            "audio" -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            else -> null
        } ?: return null
        val id = parts[1].toLongOrNull() ?: return null

        val projection = arrayOf(MediaStore.MediaColumns.DATA)
        context.contentResolver.query(
            collection,
            projection,
            "${MediaStore.MediaColumns._ID}=?",
            arrayOf(id.toString()),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val path = cursor.getString(0)
                if (!path.isNullOrBlank()) return File(path)
            }
        }
        return null
    }
}
