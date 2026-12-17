package com.txtly.app.data.repository

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.txtly.app.TxtlyApplication
import com.txtly.app.data.model.FileNode
import com.txtly.app.util.StorageAccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FileRepository(private val context: Context = TxtlyApplication.instance) {

    private val resolver: ContentResolver = context.contentResolver

    fun rootDocumentUri(treeUri: Uri): Uri {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
    }

    fun displayName(uri: Uri): String? {
        // Try standard display name first
        try {
            resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val n = c.getString(0)
                    if (!n.isNullOrBlank()) return n
                }
            }
        } catch (_: Exception) {}
        // Fallback for tree/document URIs: extract last path segment from document id
        return try {
            val docId = if (uri.toString().contains("tree")) DocumentsContract.getTreeDocumentId(uri) else DocumentsContract.getDocumentId(uri)
            val name = docId.substringAfterLast('/').substringAfterLast(':').substringAfterLast("%2F")
            if (name.isNotBlank() && name != docId) name else null
        } catch (_: Exception) { null }
    }

    suspend fun listChildren(parentDocUri: Uri, treeUri: Uri): List<FileNode> = withContext(Dispatchers.IO) {
        val result = mutableListOf<FileNode>()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri, DocumentsContract.getDocumentId(parentDocUri)
        )
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        resolver.query(childrenUri, projection, null, null, DocumentsContract.Document.COLUMN_DISPLAY_NAME)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
            val modIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            while (cursor.moveToNext()) {
                val docId = cursor.getString(idIdx)
                val name = cursor.getString(nameIdx) ?: ""
                val mime = cursor.getString(mimeIdx)
                val size = cursor.getLong(sizeIdx)
                val mod = cursor.getLong(modIdx)
                val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                result.add(FileNode(uri.toString(), name, isDir, mime, size, mod))
            }
        }
        result.sortedWith(compareBy<FileNode> { !it.isDirectory }.thenBy { it.name.lowercase() })
    }

    /** Recursively searches [startUri] and all subfolders of the SAF tree. */
    suspend fun searchRecursive(
        treeUri: Uri,
        startUri: Uri,
        query: String,
        maxResults: Int = 300
    ): List<FileNode> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val results = mutableListOf<FileNode>()
        val queue = ArrayDeque<Uri>()
        queue.add(startUri)
        var visited = 0
        while (queue.isNotEmpty() && results.size < maxResults && visited < 5000) {
            val dir = queue.removeFirst()
            val children = try {
                listChildren(dir, treeUri)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
            for (child in children) {
                visited++
                if (child.name.contains(q, ignoreCase = true)) {
                    results.add(child)
                    if (results.size >= maxResults) break
                }
                if (child.isDirectory) {
                    queue.add(Uri.parse(child.uri))
                }
            }
        }
        results.sortedWith(compareBy<FileNode> { !it.isDirectory }.thenBy { it.name.lowercase() })
    }

    suspend fun readText(uri: Uri, maxBytes: Long = 50L * 1024 * 1024): String = withContext(Dispatchers.IO) {
        try {
            resolver.openInputStream(uri)?.use { input -> readStream(input, maxBytes) }
                ?: throw java.io.FileNotFoundException(uri.toString())
        } catch (e: Exception) {
            val file = StorageAccess.resolveFile(context, uri)
            if (file != null && StorageAccess.hasAccess(context) && file.isFile) {
                file.inputStream().use { input -> readStream(input, maxBytes) }
            } else {
                throw e
            }
        }
    }

    private fun readStream(input: java.io.InputStream, maxBytes: Long): String {
        val sb = StringBuilder()
        val reader = input.bufferedReader(Charsets.UTF_8)
        val buffer = CharArray(8192)
        var total = 0L
        var read: Int
        while (reader.read(buffer).also { read = it } != -1) {
            if (total + read > maxBytes) {
                sb.append(buffer, 0, (maxBytes - total).toInt().coerceAtLeast(0))
                break
            }
            sb.append(buffer, 0, read)
            total += read
        }
        return sb.toString()
    }

    suspend fun writeText(uri: Uri, content: String) = withContext(Dispatchers.IO) {
        try {
            resolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("Cannot open output stream")
        } catch (e: Exception) {
            // A read-only content grant can still be overridden by "All files access".
            val file = StorageAccess.resolveFile(context, uri)
            if (file != null && StorageAccess.hasAccess(context)) {
                StorageAccess.writeText(file, content)
            } else {
                throw e
            }
        }
    }

    /** Real write capability of [uri], including the direct-path fallback. */
    suspend fun canWrite(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            resolver.openFileDescriptor(uri, "rw")?.use { return@withContext true }
        } catch (_: Exception) {
        }
        val file = StorageAccess.resolveFile(context, uri)
        file != null && StorageAccess.hasAccess(context) && file.exists() && file.canWrite()
    }

    suspend fun createFile(parentDocUri: Uri, name: String, mimeType: String = "text/plain"): Uri? =
        withContext(Dispatchers.IO) {
            try {
                DocumentsContract.createDocument(resolver, parentDocUri, mimeType, name)
            } catch (e: Exception) { null }
        }

    suspend fun createDirectory(parentDocUri: Uri, name: String): Uri? =
        withContext(Dispatchers.IO) {
            try {
                DocumentsContract.createDocument(resolver, parentDocUri, DocumentsContract.Document.MIME_TYPE_DIR, name)
            } catch (e: Exception) { null }
        }

    suspend fun rename(uri: Uri, newName: String): Uri? = withContext(Dispatchers.IO) {
        try { DocumentsContract.renameDocument(resolver, uri, newName) } catch (e: Exception) { null }
    }

    suspend fun delete(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try { DocumentsContract.deleteDocument(resolver, uri) } catch (e: Exception) { false }
    }

    suspend fun move(sourceUri: Uri, sourceParent: Uri, targetParent: Uri): Uri? = withContext(Dispatchers.IO) {
        try { DocumentsContract.moveDocument(resolver, sourceUri, sourceParent, targetParent) } catch (e: Exception) { null }
    }

    fun persistUriPermission(uri: Uri, read: Boolean = true, write: Boolean = true) {
        val flags = (if (read) android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION else 0) or
            (if (write) android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0)
        try { context.contentResolver.takePersistableUriPermission(uri, flags) } catch (_: Exception) {}
    }

    /** True when a persistable read grant for [uri] is already stored by this app. */
    fun isPersistedUri(uri: Uri): Boolean = try {
        context.contentResolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }
    } catch (_: Exception) {
        false
    }
}
