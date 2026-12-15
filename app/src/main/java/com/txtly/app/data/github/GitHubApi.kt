package com.txtly.app.data.github

import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.TxtlyApplication
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class GhFile(
    val name: String,
    val path: String,
    val type: String, // "file" or "dir"
    val downloadUrl: String?,
    val size: Long
)

data class GhResponse(
    val code: Int,
    val body: String,
    val remaining: String?,
    val limit: String?
)

object GitHubApi {
    private const val BASE = "https://api.github.com"

    fun request(path: String, token: String?): GhResponse {
        val url = URL(BASE + path)
        val conn = (url.openConnection() as HttpURLConnection)
        conn.requestMethod = "GET"
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        if (!token.isNullOrBlank()) conn.setRequestProperty("Authorization", "Bearer $token")
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
        val remaining = conn.getHeaderField("X-RateLimit-Remaining")
        val limit = conn.getHeaderField("X-RateLimit-Limit")
        conn.disconnect()
        return GhResponse(code, body, remaining, limit)
    }

    /** Searches files and folders recursively inside [prefix] of a repository branch. */
    fun searchTree(
        token: String?,
        owner: String,
        repo: String,
        branch: String,
        prefix: String,
        query: String,
        limit: Int = 150
    ): List<GhFile> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val encodedBranch = java.net.URLEncoder.encode(branch, "UTF-8").replace("+", "%20")
        val r = request("/repos/$owner/$repo/git/trees/$encodedBranch?recursive=1", token)
        if (r.code == 404) throw Exception("Not found")
        if (r.code == 403) throw Exception("Rate limit exceeded")
        if (r.code !in 200..299) throw Exception("HTTP ${r.code}")
        val arr = JSONObject(r.body).optJSONArray("tree") ?: return emptyList()
        val cleanPrefix = prefix.trim('/')
        val result = mutableListOf<GhFile>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val path = o.optString("path")
            val type = o.optString("type")
            if (type != "blob" && type != "tree") continue
            if (cleanPrefix.isNotEmpty() && !path.startsWith("$cleanPrefix/")) continue
            val relative = if (cleanPrefix.isEmpty()) path else path.substring(cleanPrefix.length + 1)
            if (relative.isBlank()) continue
            val name = relative.substringAfterLast('/')
            val isDir = type == "tree"
            if (!isDir && !name.endsWith(".md", ignoreCase = true)) continue
            if (name.contains(q, ignoreCase = true) || relative.contains(q, ignoreCase = true)) {
                result.add(
                    GhFile(
                        name = name,
                        path = path,
                        type = if (isDir) "dir" else "file",
                        downloadUrl = null,
                        size = o.optLong("size", 0)
                    )
                )
                if (result.size >= limit) break
            }
        }
        return result.sortedWith(compareBy<GhFile> { it.type != "dir" }.thenBy { it.name.lowercase() })
    }

    /** Stable cache location for a GitHub file so paths from different repos never collide. */
    fun cacheFile(context: android.content.Context, owner: String, repo: String, branch: String?, path: String, fallbackName: String): java.io.File {
        fun safe(segment: String): String {
            val cleaned = segment.replace(Regex("[^A-Za-z0-9._-]"), "_")
            return if (cleaned.isEmpty() || cleaned == "." || cleaned == "..") "_" else cleaned
        }
        val relative = path.ifBlank { fallbackName }
            .split('/')
            .filter { it.isNotBlank() }
            .joinToString("/") { safe(it) }
        return java.io.File(context.cacheDir, "github/${safe(owner)}/${safe(repo)}/${safe(branch ?: "default")}/$relative")
    }

    fun parseRepo(input: String): Triple<String, String, String?>? {
        var s = input.trim()
        if (s.isEmpty()) return null
        if (s.startsWith("http://") || s.startsWith("https://")) {
            s = s.substringAfter("://").substringAfter("/")
        } else {
            s = s.removePrefix("github.com/")
        }
        val parts = s.trim('/').split("/")
        if (parts.size < 2) return null
        val owner = parts[0]
        val repo = parts[1]
        var branch: String? = null
        var path: String? = null
        if (parts.size >= 4 && (parts[2] == "tree" || parts[2] == "blob")) {
            branch = parts[3]
            if (parts.size > 4) path = parts.drop(4).joinToString("/")
        } else if (parts.size >= 3) {
            path = parts.drop(2).joinToString("/")
        }
        return Triple(owner, repo, path) // branch not returned separately; encode in path? We'll handle branch via repo fetch
    }

    // We'll store branch in a simple holder by re-parsing? Instead, expose function to extract branch.
    fun extractBranch(input: String): String? {
        var s = input.trim()
        if (s.startsWith("http://") || s.startsWith("https://")) {
            s = s.substringAfter("://").substringAfter("/")
        } else {
            s = s.removePrefix("github.com/")
        }
        val parts = s.trim('/').split("/")
        return if (parts.size >= 4 && (parts[2] == "tree" || parts[2] == "blob")) parts[3] else null
    }
}
