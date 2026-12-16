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

    private data class ParsedRepo(
        val owner: String,
        val repo: String,
        val branch: String?,
        val path: String?
    )

    private fun parseInternal(input: String): ParsedRepo? {
        var s = input.trim()
        if (s.isEmpty() || s.any { it.isWhitespace() }) return null
        var raw = false
        when {
            s.startsWith("git@github.com:") -> {
                s = s.removePrefix("git@github.com:").removeSuffix(".git")
                return parseBareRepo(s)
            }
            s.startsWith("ssh://git@github.com/") -> {
                s = s.removePrefix("ssh://git@github.com/").removeSuffix(".git")
                return parseBareRepo(s)
            }
            s.startsWith("http://") || s.startsWith("https://") -> {
                val rest = s.substringAfter("://")
                val host = rest.substringBefore("/").lowercase()
                val pathPart = rest.substringAfter("/", "")
                if (pathPart.isEmpty()) return null
                when (host) {
                    "github.com", "www.github.com" -> s = pathPart
                    "raw.githubusercontent.com" -> {
                        raw = true
                        s = pathPart
                    }
                    else -> return null
                }
            }
            s.startsWith("github.com/") -> s = s.removePrefix("github.com/")
            s.startsWith("www.github.com/") -> s = s.removePrefix("www.github.com/")
            s.startsWith("raw.githubusercontent.com/") -> {
                raw = true
                s = s.removePrefix("raw.githubusercontent.com/")
            }
        }
        s = s.substringBefore("?").substringBefore("#").trim('/')
        if (s.isEmpty()) return null
        val parts = s.split("/").filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val owner = parts[0]
        var repo = parts[1]
        if (!validName(owner) || !validName(repo)) return null
        if (repo.endsWith(".git")) repo = repo.removeSuffix(".git")
        if (repo.isEmpty()) return null

        if (raw) {
            if (parts.size < 3) return ParsedRepo(owner, repo, null, null)
            val branch = parts[2]
            val path = if (parts.size > 3) parts.drop(3).joinToString("/") else null
            return ParsedRepo(owner, repo, branch, path)
        }

        var branch: String? = null
        var path: String? = null
        if (parts.size >= 3 && (parts[2] == "tree" || parts[2] == "blob")) {
            if (parts.size >= 4) {
                branch = parts[3]
                if (parts.size > 4) path = parts.drop(4).joinToString("/")
            }
        } else if (parts.size >= 3) {
            path = parts.drop(2).joinToString("/")
        }
        return ParsedRepo(owner, repo, branch, path)
    }

    private fun parseBareRepo(s: String): ParsedRepo? {
        val parts = s.trim('/').substringBefore("?").substringBefore("#").split("/").filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val owner = parts[0]
        var repo = parts[1]
        if (!validName(owner) || !validName(repo)) return null
        if (repo.endsWith(".git")) repo = repo.removeSuffix(".git")
        if (repo.isEmpty()) return null
        val path = if (parts.size > 2) parts.drop(2).joinToString("/") else null
        return ParsedRepo(owner, repo, null, path)
    }

    private fun validName(value: String): Boolean =
        value.isNotEmpty() && value != "." && value != ".." && value.matches(Regex("[A-Za-z0-9_.-]+"))

    /** Returns the trimmed input only if it is a valid GitHub URL or owner/repo reference. */
    fun detectGithubLink(text: String): String? {
        val t = text.trim()
        if (t.isEmpty()) return null
        return if (parseInternal(t) != null) t else null
    }

    fun parseRepo(input: String): Triple<String, String, String?>? {
        val parsed = parseInternal(input) ?: return null
        return Triple(parsed.owner, parsed.repo, parsed.path)
    }

    fun extractBranch(input: String): String? = parseInternal(input)?.branch
}
