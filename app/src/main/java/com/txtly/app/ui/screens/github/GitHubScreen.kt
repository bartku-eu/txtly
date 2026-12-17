package com.txtly.app.ui.screens.github

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import android.content.Context
import android.net.ConnectivityManager
import android.widget.Toast
import android.net.NetworkCapabilities
import com.txtly.app.R
import com.txtly.app.data.github.GhFile
import com.txtly.app.data.github.GitHubApi
import com.txtly.app.data.model.RecentFile
import com.txtly.app.data.model.RecentFileSource
import com.txtly.app.data.repository.FavoritesRepository
import com.txtly.app.data.repository.RecentFilesRepository
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.components.AppDropdownMenu
import com.txtly.app.ui.components.AppDropdownMenuItem
import com.txtly.app.ui.components.FileTypeIcon
import com.txtly.app.ui.components.FilterPill
import com.txtly.app.ui.screens.editor.MarkdownPreview
import com.txtly.app.ui.components.SearchInputField
import com.txtly.app.ui.components.SwipeableItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale

private fun githubUri(owner: String, repo: String, branch: String?, path: String): String =
    "github://$owner/$repo/${branch ?: ""}/${path.trim('/')}"

private fun githubEntry(
    owner: String,
    repo: String,
    branch: String?,
    path: String,
    name: String,
    isDirectory: Boolean
): RecentFile = RecentFile(
    uri = githubUri(owner, repo, branch, path),
    name = name,
    isDirectory = isDirectory,
    source = RecentFileSource.GITHUB,
    repoOwner = owner,
    repoName = repo,
    branch = branch,
    repoPath = path.trim('/')
)

private data class PendingFileSave(
    val owner: String,
    val repo: String,
    val branch: String?,
    val file: GhFile
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun GitHubScreen(
    onBack: () -> Unit,
    onOpenFile: (String, RecentFile) -> Unit,
    initialOwner: String? = null,
    initialRepo: String? = null,
    initialBranch: String? = null,
    initialPath: String? = null,
    openFileOnLoad: Boolean = false
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val clipboardManager = LocalClipboardManager.current
    val settingsRepo = remember { SettingsRepository(context) }
    val recentRepo = remember { RecentFilesRepository(context) }
    val favoritesRepo = remember { FavoritesRepository(context) }
    val scope = rememberCoroutineScope()
    var favVersion by remember { mutableStateOf(0) }
    val openedWithInitialTarget = remember { !initialOwner.isNullOrBlank() && !initialRepo.isNullOrBlank() }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<GhFile>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    val searchFocus = remember { FocusRequester() }
    var clipboardText by remember { mutableStateOf<String?>(null) }

    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var rateRemaining by remember { mutableStateOf<Int?>(null) }
    var token by remember { mutableStateOf(settingsRepo.githubToken) }
    var refreshKey by remember { mutableStateOf(0) }
    var files by remember { mutableStateOf<List<GhFile>>(emptyList()) }
    var currentPath by remember { mutableStateOf("") }
    var currentBranch by remember { mutableStateOf<String?>(null) }
    var currentOwner by remember { mutableStateOf("") }
    var currentRepo by remember { mutableStateOf("") }
    var showSignIn by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }
    var recentRepos by remember { mutableStateOf(settingsRepo.githubRecentRepos) }
    var offlineNotice by remember { mutableStateOf(false) }
    var emptyRepo by remember { mutableStateOf(false) }
    var branches by remember { mutableStateOf<List<String>>(emptyList()) }
    var branchesLoading by remember { mutableStateOf(false) }
    var branchesError by remember { mutableStateOf<String?>(null) }
    var showBranchSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf("name_asc") }
    var markdownOnly by remember { mutableStateOf(false) }
    var searchWholeRepo by remember { mutableStateOf(false) }
    var rootTab by remember { mutableStateOf("recent") }
    var showRepoSearch by remember { mutableStateOf(false) }
    var showOpenSheet by remember { mutableStateOf(false) }
    var openSheetError by remember { mutableStateOf<String?>(null) }
    var repoSearchQuery by remember { mutableStateOf("") }
    var onlyMineRepos by remember { mutableStateOf(false) }
    val repoSearchFocus = remember { FocusRequester() }
    var repoSearchResults by remember { mutableStateOf<List<com.txtly.app.data.github.GhRepo>>(emptyList()) }
    var repoSearchLoading by remember { mutableStateOf(false) }
    var repoSearchError by remember { mutableStateOf<String?>(null) }
    var downloadingRepo by remember { mutableStateOf<String?>(null) }
    var pendingZipFile by remember { mutableStateOf<File?>(null) }
    var pendingFileSave by remember { mutableStateOf<PendingFileSave?>(null) }
    var showReadme by remember { mutableStateOf(false) }
    var readmeText by remember { mutableStateOf<String?>(null) }
    var readmeLoading by remember { mutableStateOf(false) }
    var readmeError by remember { mutableStateOf<String?>(null) }
    var rateReset by remember { mutableStateOf<Long?>(null) }
    var userLogin by remember { mutableStateOf<String?>(null) }
    var tokenScopes by remember { mutableStateOf<String?>(null) }
    var tokenValidating by remember { mutableStateOf(false) }
    var tokenValidationError by remember { mutableStateOf<String?>(null) }
    var myRepos by remember { mutableStateOf<List<com.txtly.app.data.github.GhRepo>>(emptyList()) }
    var myReposLoading by remember { mutableStateOf(false) }
    var myReposError by remember { mutableStateOf<String?>(null) }

    val zipSaveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val file = pendingZipFile
        pendingZipFile = null
        if (uri != null && file != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            file.inputStream().use { it.copyTo(out) }
                        } ?: throw Exception("Cannot open output")
                    }
                    Toast.makeText(context, context.getString(R.string.zip_saved), Toast.LENGTH_SHORT).show()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    Toast.makeText(context, context.getString(R.string.zip_failed), Toast.LENGTH_SHORT).show()
                } finally {
                    file.delete()
                }
            }
        } else {
            file?.delete()
        }
    }

    val fileSaveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val pending = pendingFileSave
        pendingFileSave = null
        if (uri != null && pending != null) {
            scope.launch {
                try {
                    val content = withContext(Dispatchers.IO) {
                        val cache = GitHubApi.cacheFile(
                            context, pending.owner, pending.repo, pending.branch,
                            pending.file.path, pending.file.name
                        )
                        if (cache.isFile) cache.readText()
                        else GitHubApi.fetchFileContent(
                            settingsRepo.githubToken, pending.owner, pending.repo,
                            pending.branch, pending.file.path
                        )
                    }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        } ?: throw Exception("Cannot open output")
                    }
                    Toast.makeText(context, context.getString(R.string.file_saved), Toast.LENGTH_SHORT).show()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    Toast.makeText(context, context.getString(R.string.copy_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun toggleFavoriteEntry(entry: RecentFile) {
        val wasFavorite = favoritesRepo.isFavorite(entry.uri)
        if (wasFavorite) favoritesRepo.remove(entry.uri) else favoritesRepo.add(entry)
        favVersion++
        Toast.makeText(
            context,
            context.getString(if (wasFavorite) R.string.removed_from_favorites else R.string.added_to_favorites),
            Toast.LENGTH_SHORT
        ).show()
    }

    fun toggleFavoriteRepo(owner: String, repo: String) {
        val existing = favoritesRepo.getAll().firstOrNull {
            it.isGithub && it.isDirectory && it.repoPath.isNullOrBlank() &&
                it.repoOwner == owner && it.repoName == repo
        }
        if (existing != null) {
            toggleFavoriteEntry(existing)
        } else {
            toggleFavoriteEntry(githubEntry(owner, repo, null, "", repo, true))
        }
    }

    fun removeRecentRepo(owner: String, repo: String) {
        val updated = settingsRepo.githubRecentRepos.filter { it != "$owner/$repo" && !it.startsWith("$owner/$repo|") }
        settingsRepo.githubRecentRepos = updated
        recentRepos = updated
    }

    fun webUrl(owner: String, repo: String, branch: String?, path: String, isDirectory: Boolean): String {
        val clean = path.trim('/')
        return if (clean.isEmpty()) "https://github.com/$owner/$repo"
        else "https://github.com/$owner/$repo/${if (isDirectory) "tree" else "blob"}/${branch ?: "HEAD"}/$clean"
    }

    fun rawUrl(owner: String, repo: String, branch: String?, path: String): String =
        "https://raw.githubusercontent.com/$owner/$repo/${branch ?: "HEAD"}/${path.trim('/')}"

    fun copyText(text: String) {
        clipboardManager.setText(AnnotatedString(text))
        Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
    }

    fun openBrowser(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
        }
    }

    fun shareText(url: String) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, url)
            }
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
        } catch (_: Exception) {
        }
    }

    fun copyFileContent(owner: String, repo: String, branch: String?, file: GhFile) {
        scope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    val cache = GitHubApi.cacheFile(context, owner, repo, branch, file.path, file.name)
                    if (cache.isFile) cache.readText()
                    else GitHubApi.fetchFileContent(settingsRepo.githubToken, owner, repo, branch, file.path)
                }
                copyText(content)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Toast.makeText(context, context.getString(R.string.copy_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun downloadZipRepo(owner: String, repo: String) {
        if (downloadingRepo != null) return
        downloadingRepo = "$owner/$repo"
        Toast.makeText(context, context.getString(R.string.zip_downloading), Toast.LENGTH_SHORT).show()
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val safeName = "${owner}_${repo}".replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val target = File(context.cacheDir, "github_zips/$safeName.zip")
                    GitHubApi.downloadZip(settingsRepo.githubToken, owner, repo, null, target)
                    target
                }
                downloadingRepo = null
                pendingZipFile = file
                zipSaveLauncher.launch("$repo.zip")
            } catch (e: CancellationException) {
                downloadingRepo = null
                throw e
            } catch (_: Exception) {
                downloadingRepo = null
                Toast.makeText(context, context.getString(R.string.zip_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun loadBranches() {
        if (currentOwner.isBlank() || currentRepo.isBlank()) return
        branchesLoading = true
        branchesError = null
        scope.launch {
            try {
                branches = withContext(Dispatchers.IO) {
                    GitHubApi.listBranches(settingsRepo.githubToken, currentOwner, currentRepo)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                branchesError = e.message ?: "Error"
                branches = emptyList()
            }
            branchesLoading = false
        }
    }

    fun openReadme() {
        showReadme = true
        readmeLoading = true
        readmeError = null
        readmeText = null
        val owner = currentOwner
        val repo = currentRepo
        val br = currentBranch
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    GitHubApi.fetchReadme(settingsRepo.githubToken, owner, repo, br)
                }
                readmeText = text
                if (text == null) readmeError = context.getString(R.string.no_results)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                readmeError = e.message ?: context.getString(R.string.copy_failed)
            }
            readmeLoading = false
        }
    }

    fun updateFolderPrefs(newSort: String = sortMode, newMdOnly: Boolean = markdownOnly) {
        sortMode = newSort
        markdownOnly = newMdOnly
        if (currentOwner.isNotBlank() && currentRepo.isNotBlank() && currentBranch != null) {
            val key = "${currentOwner}/${currentRepo}@${currentBranch}:${currentPath.trim('/')}"
            settingsRepo.setGithubFolderPrefs(key, newSort, newMdOnly)
        }
    }

    fun updateRate(remaining: String?) {
        remaining?.toIntOrNull()?.let { rateRemaining = it }
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    data class FetchOutcome(
        val isFile: Boolean,
        val uri: String? = null,
        val name: String? = null,
        val branch: String? = null,
        val files: List<GhFile>? = null,
        val path: String? = null,
        val remaining: String? = null,
        val limit: String? = null,
        val description: String? = null,
        val empty: Boolean = false
    )

    fun tryOfflineListing(owner: String, repo: String, branch: String?, path: String): Boolean {
        val br = branch ?: currentBranch ?: return false
        val cached = GitHubApi.readListingCache(
            GitHubApi.listingCacheFile(context, owner, repo, br, path)
        ) ?: return false
        currentOwner = owner
        currentRepo = repo
        currentBranch = br
        currentPath = path.trim('/')
        files = cached
        offlineNotice = true
        error = null
        loading = false
        return true
    }

    fun tryOfflineFile(owner: String, repo: String, branch: String?, path: String): Boolean {
        if (path.isBlank()) return false
        val br = branch ?: currentBranch ?: return false
        val cache = GitHubApi.cacheFile(context, owner, repo, br, path, path.substringAfterLast('/'))
        if (!cache.isFile) return false
        val name = path.substringAfterLast('/')
        val entry = githubEntry(owner, repo, br, path, name, false)
        onOpenFile("file://${cache.absolutePath}", entry)
        offlineNotice = true
        loading = false
        return true
    }

    fun fetchContents(owner: String, repo: String, branch: String?, path: String) {
        loading = true
        error = null
        if (!isNetworkAvailable()) {
            if (tryOfflineListing(owner, repo, branch, path)) return
            if (tryOfflineFile(owner, repo, branch, path)) return
            error = context.getString(R.string.error_network)
            loading = false
            return
        }
        scope.launch {
            try {
                val outcome = withContext(Dispatchers.IO) {
                    var desc: String? = null
                    val br = branch ?: run {
                        val r = GitHubApi.request("/repos/$owner/$repo", settingsRepo.githubToken)
                        if (r.code == 404) throw Exception("Repository not found")
                        if (r.code == 403) throw Exception("Rate limit exceeded")
                        if (r.code !in 200..299) throw Exception("HTTP ${r.code}")
                        val obj = JSONObject(r.body)
                        desc = obj.optString("description").takeIf { it != "null" && it.isNotBlank() }
                        obj.optString("default_branch", "main")
                    }
                    val apiPath = if (path.isBlank()) "/repos/$owner/$repo/contents?ref=$br"
                    else "/repos/$owner/$repo/contents/$path?ref=$br"
                    val r = GitHubApi.request(apiPath, settingsRepo.githubToken)
                    if (r.code == 404) {
                        if (r.body.contains("empty", ignoreCase = true)) {
                            return@withContext FetchOutcome(
                                isFile = false,
                                branch = br,
                                files = emptyList(),
                                path = path,
                                remaining = r.remaining,
                                limit = r.limit,
                                description = desc,
                                empty = true
                            )
                        }
                        throw Exception("Not found")
                    }
                    if (r.code == 403) throw Exception("Rate limit exceeded")
                    if (r.code !in 200..299) throw Exception("HTTP ${r.code}")

                    val body = r.body.trim()
                    if (body.startsWith("{")) {
                        val obj = JSONObject(body)
                        if (obj.optString("type") == "file") {
                            val content = obj.optString("content").replace("\n", "")
                            val decoded = String(Base64.getDecoder().decode(content), Charsets.UTF_8)
                            val name = obj.optString("name")
                            val filePath = obj.optString("path").ifBlank { path }
                            val cache = GitHubApi.cacheFile(context, owner, repo, br, filePath, name)
                            cache.parentFile?.mkdirs()
                            cache.writeText(decoded)
                            return@withContext FetchOutcome(
                                isFile = true,
                                uri = cache.absolutePath.let { "file://$it" },
                                name = name,
                                branch = br,
                                path = filePath,
                                remaining = r.remaining,
                                limit = r.limit
                            )
                        }
                    }
                    val arr = JSONArray(body)
                    val list = mutableListOf<GhFile>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        list.add(GhFile(
                            name = o.optString("name"),
                            path = o.optString("path"),
                            type = o.optString("type"),
                            downloadUrl = o.optString("download_url").takeIf { it != "null" },
                            size = o.optLong("size", 0)
                        ))
                    }
                    val filtered = list.filter { it.type == "dir" || GitHubApi.isSupportedTextFile(it.name) }
                        .sortedWith(compareBy<GhFile> { it.type != "dir" }.thenBy { it.name.lowercase() })
                    GitHubApi.writeListingCache(
                        GitHubApi.listingCacheFile(context, owner, repo, br, path),
                        filtered
                    )
                    FetchOutcome(isFile = false, branch = br, files = filtered, path = path, remaining = r.remaining, limit = r.limit, description = desc)
                }

                updateRate(outcome.remaining)
                offlineNotice = false
                emptyRepo = outcome.empty
                if (outcome.isFile) {
                    val u = outcome.uri
                    val n = outcome.name
                    if (u != null && n != null) {
                        val entry = githubEntry(
                            owner = owner,
                            repo = repo,
                            branch = outcome.branch ?: branch,
                            path = outcome.path ?: path,
                            name = n,
                            isDirectory = false
                        )
                        onOpenFile(u, entry)
                    }
                    loading = false
                    return@launch
                } else {
                    currentBranch = outcome.branch
                    files = outcome.files ?: emptyList()
                    currentPath = outcome.path ?: ""
                    settingsRepo.githubLastRepo = "$owner/$repo"
                    val entry = if (outcome.description != null) "$owner/$repo|${outcome.description}" else "$owner/$repo"
                    val updated = (listOf(entry) + settingsRepo.githubRecentRepos.filter { !it.startsWith("$owner/$repo|") && it != "$owner/$repo" }).take(10)
                    settingsRepo.githubRecentRepos = updated
                    recentRepos = updated
                    val folderPath = (outcome.path ?: "").trim('/')
                    val folderName = if (folderPath.isBlank()) repo else folderPath.substringAfterLast('/')
                    recentRepo.add(
                        githubEntry(
                            owner = owner,
                            repo = repo,
                            branch = outcome.branch,
                            path = folderPath,
                            name = folderName,
                            isDirectory = true
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message ?: e.toString()
                error = when {
                    !isNetworkAvailable() -> context.getString(R.string.error_network)
                    msg.contains("401") || msg.contains("invalid token", ignoreCase = true) -> context.getString(R.string.error_invalid_token)
                    msg.contains("404") || msg.contains("not found", ignoreCase = true) || msg.contains("Repository not found") -> {
                        if (settingsRepo.githubToken.isNullOrBlank()) context.getString(R.string.error_private_no_token)
                        else context.getString(R.string.error_private_no_access)
                    }
                    msg.contains("403") || msg.contains("rate", ignoreCase = true) -> context.getString(R.string.error_rate_limit)
                    msg.contains("timeout", ignoreCase = true) -> "Request timed out"
                    msg.contains("JSONException") || msg.contains("parse", ignoreCase = true) -> "Invalid response from GitHub"
                    else -> msg
                }
                android.util.Log.e("TxtlyGitHub", "fetchContents failed", e)
                if (tryOfflineListing(owner, repo, branch, path)) {
                    error = null
                } else if (path.isNotBlank() && tryOfflineFile(owner, repo, branch, path)) {
                    error = null
                } else {
                    files = emptyList()
                }
            }
            loading = false
        }
    }

    fun openRepo(inputStr: String) {
        focusManager.clearFocus()
        val parsed = GitHubApi.parseRepo(inputStr)
        if (parsed == null) { error = "Invalid repository address"; return }
        val (owner, repo, path) = parsed
        val branch = GitHubApi.extractBranch(inputStr)
        showSearch = false
        searchQuery = ""
        searchResults = emptyList()
        input = ""
        emptyRepo = false
        currentOwner = owner
        currentRepo = repo
        fetchContents(owner, repo, branch, path ?: "")
    }

    fun submitOpenRepo() {
        val text = input.trim()
        val parsed = GitHubApi.parseRepo(text)
        if (parsed == null) {
            openSheetError = context.getString(R.string.error_invalid_repo)
            return
        }
        openSheetError = null
        showOpenSheet = false
        focusManager.clearFocus()
        openRepo(text)
    }

    fun handleBack() {
        when {
            loading -> Unit
            currentPath.isNotBlank() -> {
                val parent = currentPath.substringBeforeLast('/', "")
                fetchContents(currentOwner, currentRepo, currentBranch, parent)
            }
            openedWithInitialTarget -> onBack()
            files.isNotEmpty() || currentBranch != null || currentOwner.isNotBlank() || currentRepo.isNotBlank() -> {
                files = emptyList()
                currentPath = ""
                currentBranch = null
                currentOwner = ""
                currentRepo = ""
                input = ""
                emptyRepo = false
                error = null
                showSearch = false
                searchQuery = ""
                searchResults = emptyList()
                searchError = null
            }
            else -> onBack()
        }
    }

    fun readClipboard(): String =
        runCatching { clipboardManager.getText()?.text?.trim() }.getOrNull().orEmpty()

    LaunchedEffect(currentOwner, currentRepo) {
        if (currentOwner.isBlank() || currentRepo.isBlank()) {
            clipboardText = readClipboard()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, currentOwner, currentRepo) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && (currentOwner.isBlank() || currentRepo.isBlank())) {
                clipboardText = readClipboard()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(showOpenSheet) {
        if (showOpenSheet) {
            openSheetError = null
            clipboardText = readClipboard()
        }
    }

    LaunchedEffect(initialOwner, initialRepo) {
        if (!initialOwner.isNullOrBlank() && !initialRepo.isNullOrBlank()) {
            input = "$initialOwner/$initialRepo"
            currentOwner = initialOwner
            currentRepo = initialRepo
            val targetPath = initialPath.orEmpty()
            fetchContents(initialOwner, initialRepo, initialBranch, targetPath)
        }
    }

    LaunchedEffect(refreshKey, token) {
        if (!isNetworkAvailable()) return@LaunchedEffect
        try {
            val res = withContext(Dispatchers.IO) { GitHubApi.request("/rate_limit", token) }
            if (res.code in 200..299) {
                val core = JSONObject(res.body).optJSONObject("resources")?.optJSONObject("core")
                rateRemaining = core?.optInt("remaining", -1)?.takeIf { it >= 0 }
                rateReset = core?.optLong("reset", -1)?.takeIf { it > 0 }
                if (error == context.getString(R.string.error_invalid_token)) error = null
            } else if (res.code == 401) {
                error = context.getString(R.string.error_invalid_token)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(showSignIn, token) {
        if (showSignIn && !token.isNullOrBlank()) {
            val check = withContext(Dispatchers.IO) {
                try {
                    GitHubApi.validateToken(token.orEmpty())
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
            userLogin = check?.login
            tokenScopes = check?.scopes
        } else if (token.isNullOrBlank()) {
            userLogin = null
            tokenScopes = null
        }
    }

    LaunchedEffect(token, currentOwner, currentRepo, refreshKey) {
        if (!token.isNullOrBlank() && currentOwner.isBlank() && currentRepo.isBlank()) {
            myReposLoading = true
            myReposError = null
            try {
                myRepos = withContext(Dispatchers.IO) {
                    GitHubApi.listMyRepos(token)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                myReposError = e.message ?: context.getString(R.string.copy_failed)
                myRepos = emptyList()
            }
            myReposLoading = false
        } else if (token.isNullOrBlank()) {
            myRepos = emptyList()
            myReposLoading = false
            myReposError = null
        }
    }

    val folderKey = if (currentOwner.isNotBlank() && currentRepo.isNotBlank() && currentBranch != null) {
        "${currentOwner}/${currentRepo}@${currentBranch}:${currentPath.trim('/')}"
    } else ""
    LaunchedEffect(folderKey) {
        if (folderKey.isNotBlank()) {
            sortMode = settingsRepo.getGithubFolderSort(folderKey)
            markdownOnly = settingsRepo.isGithubFolderMarkdownOnly(folderKey)
        }
    }

    val rootQuery = if (showRepoSearch && currentOwner.isBlank() && currentRepo.isBlank()) repoSearchQuery.trim() else ""
    val repoSearchActive = showRepoSearch && currentOwner.isBlank() && currentRepo.isBlank() && rootQuery.length >= 2
    LaunchedEffect(rootQuery, currentOwner, currentRepo, onlyMineRepos, showRepoSearch, token) {
        if (!showRepoSearch || currentOwner.isNotBlank() || currentRepo.isNotBlank() || rootQuery.length < 2) {
            repoSearchResults = emptyList()
            repoSearchLoading = false
            repoSearchError = null
            return@LaunchedEffect
        }
        repoSearchLoading = true
        repoSearchError = null
        delay(400)
        try {
            var login = userLogin
            if (onlyMineRepos && login.isNullOrBlank() && !token.isNullOrBlank()) {
                login = withContext(Dispatchers.IO) {
                    try {
                        GitHubApi.fetchUserLogin(token)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                }
                if (!login.isNullOrBlank()) userLogin = login
            }
            val apiQuery = if (onlyMineRepos && !login.isNullOrBlank()) "$rootQuery user:$login" else rootQuery
            repoSearchResults = withContext(Dispatchers.IO) {
                GitHubApi.searchRepositories(settingsRepo.githubToken, apiQuery)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            repoSearchError = e.message ?: "Error"
            repoSearchResults = emptyList()
        }
        repoSearchLoading = false
    }

    BackHandler {
        if (showSearch) {
            showSearch = false
            searchQuery = ""
            searchResults = emptyList()
            searchError = null
        } else if (currentOwner.isBlank() && currentRepo.isBlank() && showRepoSearch) {
            focusManager.clearFocus()
            showRepoSearch = false
            repoSearchQuery = ""
            repoSearchResults = emptyList()
            repoSearchError = null
        } else {
            handleBack()
        }
    }

    fun closeSearch() {
        showSearch = false
        searchQuery = ""
        searchResults = emptyList()
        searchError = null
    }

    fun openSearchResult(f: GhFile) {
        closeSearch()
        fetchContents(currentOwner, currentRepo, currentBranch, f.path)
    }

    LaunchedEffect(showSearch, searchQuery, currentOwner, currentRepo, currentBranch, currentPath, searchWholeRepo) {
        val br = currentBranch
        if (!showSearch || searchQuery.isBlank() || currentOwner.isBlank() || currentRepo.isBlank() || br == null) {
            if (!showSearch || searchQuery.isBlank()) {
                searchResults = emptyList()
                searching = false
                searchError = null
            }
            return@LaunchedEffect
        }
        searching = true
        searchError = null
        delay(300)
        try {
            searchResults = withContext(Dispatchers.IO) {
                GitHubApi.searchTree(
                    token = settingsRepo.githubToken,
                    owner = currentOwner,
                    repo = currentRepo,
                    branch = br,
                    prefix = if (searchWholeRepo) "" else currentPath,
                    query = searchQuery
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            searchError = e.message ?: "Error"
            searchResults = emptyList()
        }
        searching = false
    }

    val rateText = rateRemaining?.let { remaining ->
        if (token.isNullOrBlank()) stringResource(R.string.github_requests_anonymous, remaining)
        else stringResource(R.string.github_requests_authenticated, remaining)
    } ?: "…"
    val rateResetText = rateReset?.let {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it * 1000L))
    }

    val currentFolderEntry = if (currentOwner.isNotBlank() && currentRepo.isNotBlank() && currentBranch != null) {
        val folderPath = currentPath.trim('/')
        val folderName = if (folderPath.isBlank()) currentRepo else folderPath.substringAfterLast('/')
        githubEntry(
            currentOwner, currentRepo,
            if (folderPath.isBlank()) null else currentBranch,
            folderPath, folderName, true
        )
    } else null
    val currentFolderFavorite = remember(favVersion, currentFolderEntry?.uri) {
        currentFolderEntry != null && favoritesRepo.isFavorite(currentFolderEntry.uri)
    }

    val displayedFiles = remember(files, sortMode, markdownOnly) {
        val base = if (markdownOnly) files.filter { it.type == "dir" || it.name.endsWith(".md", ignoreCase = true) } else files
        base.sortedWith(
            when (sortMode) {
                "name_desc" -> compareBy<GhFile> { it.type != "dir" }.thenByDescending { it.name.lowercase() }
                "type" -> compareBy<GhFile> { it.type != "dir" }.thenBy { it.name.substringAfterLast('.', "").lowercase() }.thenBy { it.name.lowercase() }
                "size" -> compareBy<GhFile> { it.type != "dir" }.thenByDescending { it.size }.thenBy { it.name.lowercase() }
                else -> compareBy<GhFile> { it.type != "dir" }.thenBy { it.name.lowercase() }
            }
        )
    }

    val favoriteRepos = remember(favVersion) {
        favoritesRepo.getAll().filter { it.isGithub && it.isDirectory && it.repoPath.isNullOrBlank() }
    }
    val recentFilesByRepo = remember(recentRepos, favVersion, currentOwner, currentRepo) {
        recentRepo.getAll()
            .filter { it.isGithub && !it.isDirectory && !it.repoOwner.isNullOrBlank() && !it.repoName.isNullOrBlank() }
            .groupBy { "${it.repoOwner}/${it.repoName}" }
            .mapValues { it.value.first().name }
    }
    val normalizedRootQuery = if (repoSearchActive) rootQuery.lowercase() else ""
    val filteredRecentRepos = remember(recentRepos, normalizedRootQuery) {
        if (normalizedRootQuery.isBlank()) recentRepos
        else recentRepos.filter { entry ->
            val parts = entry.split("|", limit = 2)
            parts[0].contains(normalizedRootQuery, ignoreCase = true) ||
                parts.getOrElse(1) { "" }.contains(normalizedRootQuery, ignoreCase = true)
        }
    }
    val filteredFavoriteRepos = remember(favoriteRepos, normalizedRootQuery) {
        if (normalizedRootQuery.isBlank()) favoriteRepos
        else favoriteRepos.filter { "${it.repoOwner}/${it.repoName}".contains(normalizedRootQuery, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
                TopAppBar(
                    title = {
                        Text(
                            if (currentOwner.isBlank() || currentRepo.isBlank()) stringResource(R.string.github)
                            else stringResource(R.string.open_from_github),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.statusBarsPadding(),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    navigationIcon = {
                        IconButton(onClick = {
                            focusManager.clearFocus()
                            if (showSearch) {
                                closeSearch()
                            } else if (currentOwner.isBlank() && currentRepo.isBlank() && showRepoSearch) {
                                showRepoSearch = false
                                repoSearchQuery = ""
                                repoSearchResults = emptyList()
                                repoSearchError = null
                            } else {
                                handleBack()
                            }
                        }) {
                            Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
                        if (currentOwner.isBlank() || currentRepo.isBlank()) {
                            IconButton(onClick = {
                                focusManager.clearFocus()
                                if (showRepoSearch) {
                                    showRepoSearch = false
                                    repoSearchQuery = ""
                                } else {
                                    showRepoSearch = true
                                }
                            }) {
                                Icon(
                                    painterResource(if (showRepoSearch) R.drawable.ic_close else R.drawable.ic_repo_search),
                                    contentDescription = stringResource(if (showRepoSearch) R.string.close else R.string.search_repos_title),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = {
                                focusManager.clearFocus()
                                tokenInput = ""
                                showToken = false
                                tokenValidationError = null
                                showSignIn = true
                            }) {
                                Icon(
                                    painterResource(R.drawable.ic_account),
                                    contentDescription = stringResource(R.string.github_account),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        
                
                if (currentOwner.isNotBlank() && currentRepo.isNotBlank()) {
                            IconButton(onClick = {
                                if (showSearch) closeSearch() else showSearch = true
                            }) {
                                Icon(
                                    painterResource(if (showSearch) R.drawable.ic_close else R.drawable.ic_search),
                                    contentDescription = stringResource(R.string.find),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if (currentFolderEntry != null) {
                            IconButton(onClick = { toggleFavoriteEntry(currentFolderEntry) }) {
                                Icon(
                                    painterResource(if (currentFolderFavorite) R.drawable.ic_star else R.drawable.ic_star_outline),
                                    contentDescription = stringResource(
                                        if (currentFolderFavorite) R.string.remove_from_favorites else R.string.add_to_favorites
                                    ),
                                    tint = if (currentFolderFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                )
AnimatedVisibility(
                    visible = (currentOwner.isBlank() || currentRepo.isBlank()) && showRepoSearch,
                    enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(150)) + fadeIn(tween(150)),
                    exit = shrinkVertically(animationSpec = tween(120)) + fadeOut(tween(120))
                ) {
                    SearchInputField(
                        query = repoSearchQuery,
                        onQueryChange = { repoSearchQuery = it },
                        placeholder = stringResource(
                            if (onlyMineRepos) R.string.search_repos_mine_hint else R.string.search_repos_hint
                        ),
                        leadingIconRes = if (onlyMineRepos) R.drawable.ic_account else R.drawable.ic_public,
                        leadingIconTint = if (!onlyMineRepos) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        onLeadingIconClick = {
                            onlyMineRepos = !onlyMineRepos
                            Toast.makeText(
                                context,
                                context.getString(
                                    if (onlyMineRepos) R.string.search_scope_mine else R.string.search_scope_all
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        focusRequester = repoSearchFocus,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 10.dp)
                    )
                }
AnimatedVisibility(
                    visible = showSearch && currentOwner.isNotBlank() && currentRepo.isNotBlank(),
                    enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(150)) + fadeIn(tween(150)),
                    exit = shrinkVertically(animationSpec = tween(120)) + fadeOut(tween(120))
                ) {
                    val wholeRepoSearch = searchWholeRepo
                    SearchInputField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = stringResource(
                            if (wholeRepoSearch) R.string.search_files_whole_repo_hint
                            else R.string.search_files_folder_hint
                        ),
                        leadingIconRes = if (wholeRepoSearch) R.drawable.ic_github else R.drawable.ic_folder_outline,
                        leadingIconTint = if (wholeRepoSearch) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        leadingIconContentDescription = stringResource(
                            if (wholeRepoSearch) R.string.search_scope_whole_repo else R.string.search_scope_folder
                        ),
                        onLeadingIconClick = {
                            searchWholeRepo = !searchWholeRepo
                            Toast.makeText(
                                context,
                                context.getString(
                                    if (searchWholeRepo) R.string.search_scope_whole_repo else R.string.search_scope_folder
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        focusRequester = searchFocus,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 10.dp)
                    )
                }
                if (currentOwner.isNotBlank() && currentRepo.isNotBlank()) {
                    val pathSegments = currentPath.trim('/').split('/').filter { it.isNotBlank() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val segments = listOf("$currentOwner/$currentRepo") + pathSegments
                        segments.forEachIndexed { idx, seg ->
                            if (idx > 0) {
                                Icon(
                                    painterResource(R.drawable.ic_chevron_right),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            val targetPath = if (idx == 0) "" else pathSegments.take(idx).joinToString("/")
                            val isLast = idx == segments.lastIndex
                            Text(
                                seg,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isLast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { fetchContents(currentOwner, currentRepo, currentBranch, targetPath) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            onClick = {
                                showBranchSheet = true
                                loadBranches()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_branch),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(currentBranch ?: "…", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                Icon(
                                    painterResource(R.drawable.ic_chevron_down),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (loading) {
                            val rotation by rememberInfiniteTransition(label = "refreshSpin").animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
                                label = "refreshRotation"
                            )
                            IconButton(
                                onClick = { fetchContents(currentOwner, currentRepo, currentBranch, currentPath) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_refresh),
                                    contentDescription = stringResource(R.string.refresh),
                                    modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotation },
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { fetchContents(currentOwner, currentRepo, currentBranch, currentPath) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_refresh),
                                    contentDescription = stringResource(R.string.refresh),
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { showSortSheet = true },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_sort),
                                contentDescription = stringResource(R.string.sort_title),
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = currentOwner.isBlank() && currentRepo.isBlank() && !repoSearchActive,
                enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.9f),
                exit = fadeOut(tween(100)) + scaleOut(tween(100))
            ) {
                ExtendedFloatingActionButton(
                    onClick = { showOpenSheet = true },
                    icon = {
                        Icon(
                            painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    text = { Text(stringResource(R.string.open_repo)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(
                start = 16.dp,
                end = 16.dp,
                top = if (files.isNotEmpty()) 6.dp else 16.dp,
                bottom = 16.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = offlineNotice && currentOwner.isNotBlank(),
                enter = expandVertically(animationSpec = tween(150)) + fadeIn(tween(150)),
                exit = shrinkVertically(animationSpec = tween(120)) + fadeOut(tween(120))
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_cloud_off),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            stringResource(R.string.offline_cache_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            fetchContents(currentOwner, currentRepo, currentBranch, currentPath)
                        }) { Text(stringResource(R.string.refresh)) }
                    }
                }
            }

            if (showSearch && searchQuery.isNotBlank()) {
                if (searching) {
                    Spacer(Modifier.height(16.dp))
                    CircularProgressIndicator()
                } else if (searchError != null) {
                    Spacer(Modifier.height(16.dp))
                    Text(searchError ?: "", color = MaterialTheme.colorScheme.error)
                } else if (searchResults.isEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.no_results), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text("$currentOwner/$currentRepo", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(searchResults, key = { it.path }) { f ->
                            val entry = githubEntry(
                                owner = currentOwner,
                                repo = currentRepo,
                                branch = currentBranch,
                                path = f.path,
                                name = f.name,
                                isDirectory = f.type == "dir"
                            )
                            val isFav = remember(favVersion, entry.uri) { favoritesRepo.isFavorite(entry.uri) }
                            SwipeableItem(
                                onSwipeRight = { toggleFavoriteEntry(entry) },
                                modifier = Modifier.fillMaxWidth().animateItem()
                            ) {
                            Card(
                                modifier = Modifier.fillMaxWidth().combinedClickable(
                                    onClick = { openSearchResult(f) },
                                    onLongClick = { toggleFavoriteEntry(entry) }
                                ),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FileTypeIcon(
                                        name = f.name,
                                        isDirectory = f.type == "dir",
                                        modifier = Modifier.padding(end = 12.dp)
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val basePrefix = if (searchWholeRepo) "" else currentPath.trim('/')
                                        val relativePath = if (basePrefix.isBlank()) f.path else f.path.removePrefix("$basePrefix/")
                                        if (relativePath.contains('/')) {
                                            Text(
                                                relativePath,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    AnimatedVisibility(
                                        visible = isFav,
                                        enter = scaleIn(tween(140), initialScale = 0.7f) + fadeIn(tween(120)),
                                        exit = scaleOut(tween(100)) + fadeOut(tween(100))
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.ic_star),
                                            contentDescription = stringResource(R.string.remove_from_favorites),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    val searchUrl = webUrl(currentOwner, currentRepo, currentBranch, f.path, f.type == "dir")
                                    GithubFileActionMenu(
                                        isDirectory = f.type == "dir",
                                        onCopyLink = { copyText(searchUrl) },
                                        onCopyRawLink = { copyText(rawUrl(currentOwner, currentRepo, currentBranch, f.path)) },
                                        onCopyContent = { copyFileContent(currentOwner, currentRepo, currentBranch, f) },
                                        onOpenBrowser = { openBrowser(searchUrl) },
                                        onShare = { shareText(searchUrl) },
                                        onSaveToDevice = {
                                            pendingFileSave = PendingFileSave(currentOwner, currentRepo, currentBranch, f)
                                            fileSaveLauncher.launch(f.name)
                                        }
                                    )
                                }
                            }
                            }
                        }
                    }
                }
            } else {
            // root screen: compact address bar, clipboard hint, recent/favorite repos and repo search
            if ((currentOwner.isBlank() || currentRepo.isBlank()) && repoSearchActive) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        stringResource(R.string.search_repos_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (repoSearchLoading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else if (repoSearchError != null) {
                        Text(
                            repoSearchError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (repoSearchResults.isNotEmpty()) {
                        repoSearchResults.forEach { repo ->
                            val name = "${repo.owner}/${repo.name}"
                            val isFav = favoriteRepos.any { "${it.repoOwner}/${it.repoName}" == name }
                            GithubRepoCard(
                                name = name,
                                desc = repo.description,
                                isFavorite = isFav,
                                isPrivate = repo.isPrivate,
                                lastFileName = recentFilesByRepo[name],
                                stars = repo.stars,
                                onClick = { openRepo(name) },
                                onToggleFavorite = { toggleFavoriteRepo(repo.owner, repo.name) },
                                onRemoveRecent = null,
                                onDownloadZip = { downloadZipRepo(repo.owner, repo.name) }
                            )
                        }
                    } else {
                        Text(
                            stringResource(R.string.no_results),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else if ((currentOwner.isBlank() || currentRepo.isBlank()) && !loading) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (downloadingRepo != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                stringResource(R.string.zip_downloading),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    val sectionTitle = when (rootTab) {
                        "favorites" -> stringResource(R.string.github_fav_repos_title)
                        "mine" -> stringResource(R.string.github_my_repos_title)
                        else -> stringResource(R.string.github_recent_repos_title)
                    }
                    Text(
                        sectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill(
                            label = stringResource(R.string.github_recent),
                            selected = rootTab == "recent",
                            leadingIcon = R.drawable.ic_history,
                            onClick = { focusManager.clearFocus(); rootTab = "recent" }
                        )
                        FilterPill(
                            label = stringResource(R.string.favorites),
                            selected = rootTab == "favorites",
                            leadingIcon = R.drawable.ic_star,
                            onClick = { focusManager.clearFocus(); rootTab = "favorites" }
                        )
                        if (!token.isNullOrBlank()) {
                            FilterPill(
                                label = stringResource(R.string.my_repos),
                                selected = rootTab == "mine",
                                leadingIcon = R.drawable.ic_account,
                                onClick = { focusManager.clearFocus(); rootTab = "mine" }
                            )
                        }
                    }
                    when (rootTab) {
                        "recent" -> {
                            if (filteredRecentRepos.isEmpty()) {
                                Text(
                                    stringResource(R.string.no_results),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                filteredRecentRepos.forEach { entry ->
                                    val parts = entry.split("|", limit = 2)
                                    val name = parts[0]
                                    val desc = parts.getOrElse(1) { "" }
                                    val owner = name.substringBefore('/')
                                    val repo = name.substringAfter('/', "")
                                    val isFav = favoriteRepos.any { "${it.repoOwner}/${it.repoName}" == name }
                                    val isPrivate = myRepos.any { it.owner == owner && it.name == repo && it.isPrivate }
                                    GithubRepoCard(
                                        name = name,
                                        desc = desc.ifBlank { null },
                                        isFavorite = isFav,
                                        isPrivate = isPrivate,
                                        lastFileName = recentFilesByRepo[name],
                                        onClick = { openRepo(name) },
                                        onToggleFavorite = { toggleFavoriteRepo(owner, repo) },
                                        onRemoveRecent = { removeRecentRepo(owner, repo) },
                                        onDownloadZip = { downloadZipRepo(owner, repo) }
                                    )
                                }
                            }
                        }
                        "favorites" -> {
                            if (filteredFavoriteRepos.isEmpty()) {
                                Text(
                                    stringResource(R.string.no_favorites),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                filteredFavoriteRepos.forEach { rf ->
                                    val owner = rf.repoOwner.orEmpty()
                                    val repo = rf.repoName.orEmpty()
                                    val name = "$owner/$repo"
                                    val desc = recentRepos.firstOrNull { it == name || it.startsWith("$name|") }?.split("|", limit = 2)?.getOrNull(1)
                                    val isPrivate = myRepos.any { it.owner == owner && it.name == repo && it.isPrivate }
                                    GithubRepoCard(
                                        name = name,
                                        desc = desc?.takeIf { it.isNotBlank() },
                                        isFavorite = true,
                                        isPrivate = isPrivate,
                                        lastFileName = recentFilesByRepo[name],
                                        onClick = { openRepo(name) },
                                        onToggleFavorite = { toggleFavoriteEntry(rf) },
                                        onRemoveRecent = null,
                                        onDownloadZip = { downloadZipRepo(owner, repo) }
                                    )
                                }
                            }
                        }
                        else -> {
                            when {
                                myReposLoading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                myReposError != null -> Text(
                                    myReposError ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                myRepos.isEmpty() -> Text(
                                    stringResource(R.string.no_results),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                else -> {
                                    val query = normalizedRootQuery
                                    val filtered = if (query.isBlank()) myRepos
                                    else myRepos.filter {
                                        "${it.owner}/${it.name}".contains(query, ignoreCase = true) ||
                                            it.description.orEmpty().contains(query, ignoreCase = true)
                                    }
                                    if (filtered.isEmpty()) {
                                        Text(
                                            stringResource(R.string.no_results),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        filtered.forEach { repoItem ->
                                            val name = "${repoItem.owner}/${repoItem.name}"
                                            val isFav = favoriteRepos.any { "${it.repoOwner}/${it.repoName}" == name }
                                            GithubRepoCard(
                                                name = name,
                                                desc = repoItem.description,
                                                isFavorite = isFav,
                                                isPrivate = repoItem.isPrivate,
                                                lastFileName = recentFilesByRepo[name],
                                                onClick = { openRepo(name) },
                                                onToggleFavorite = { toggleFavoriteRepo(repoItem.owner, repoItem.name) },
                                                onRemoveRecent = null,
                                                onDownloadZip = { downloadZipRepo(repoItem.owner, repoItem.name) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(96.dp))
                }
            }

            if (loading) {
                Spacer(Modifier.height(16.dp))
                CircularProgressIndicator()
            }
            error?.let {
                Spacer(Modifier.height(16.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            if (emptyRepo && !loading && error == null) {
                Spacer(Modifier.height(24.dp))
                Text(
                    stringResource(R.string.github_empty_repo),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (files.isNotEmpty()) {
                Text("$currentOwner/$currentRepo", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                if (currentPath.isBlank() && currentBranch != null) {
                    Surface(
                        onClick = { openReadme() },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_file),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                stringResource(R.string.readme_preview),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                if (displayedFiles.isEmpty()) {
                    Text(
                        stringResource(R.string.no_results),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(displayedFiles, key = { it.path }) { f ->
                            val entry = githubEntry(
                                owner = currentOwner,
                                repo = currentRepo,
                                branch = currentBranch,
                                path = f.path,
                                name = f.name,
                                isDirectory = f.type == "dir"
                            )
                            val isFav = remember(favVersion, entry.uri) { favoritesRepo.isFavorite(entry.uri) }
                            val url = webUrl(currentOwner, currentRepo, currentBranch, f.path, f.type == "dir")
                            SwipeableItem(
                                onSwipeRight = { toggleFavoriteEntry(entry) },
                                modifier = Modifier.fillMaxWidth().animateItem()
                            ) {
                                Card(
                                    modifier = Modifier.fillMaxWidth().combinedClickable(
                                        onClick = { fetchContents(currentOwner, currentRepo, currentBranch, f.path) },
                                        onLongClick = { toggleFavoriteEntry(entry) }
                                    ),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FileTypeIcon(
                                            name = f.name,
                                            isDirectory = f.type == "dir",
                                            modifier = Modifier.padding(end = 12.dp)
                                        )
                                        Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        AnimatedVisibility(
                                        visible = isFav,
                                        enter = scaleIn(tween(140), initialScale = 0.7f) + fadeIn(tween(120)),
                                        exit = scaleOut(tween(100)) + fadeOut(tween(100))
                                    ) {
                                            Icon(
                                                painterResource(R.drawable.ic_star),
                                                contentDescription = stringResource(R.string.remove_from_favorites),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        GithubFileActionMenu(
                                            isDirectory = f.type == "dir",
                                            onCopyLink = { copyText(url) },
                                            onCopyRawLink = { copyText(rawUrl(currentOwner, currentRepo, currentBranch, f.path)) },
                                            onCopyContent = { copyFileContent(currentOwner, currentRepo, currentBranch, f) },
                                            onOpenBrowser = { openBrowser(url) },
                                            onShare = { shareText(url) },
                                            onSaveToDevice = {
                                                pendingFileSave = PendingFileSave(currentOwner, currentRepo, currentBranch, f)
                                                fileSaveLauncher.launch(f.name)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (currentPath.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = {
                        val parent = currentPath.substringBeforeLast('/', "")
                        fetchContents(currentOwner, currentRepo, currentBranch, parent)
                    }) { Text(stringResource(R.string.up)) }
                }
            }
            }
        }
    }

    if (showBranchSheet) {
        var branchFilter by remember { mutableStateOf("") }
        val filteredBranches = branches.filter { it.contains(branchFilter, ignoreCase = true) }
        ModalBottomSheet(
            onDismissRequest = { showBranchSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.branch_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { showBranchSheet = false }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.close),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = branchFilter,
                    onValueChange = { branchFilter = it },
                    placeholder = { Text(stringResource(R.string.branch_search_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                when {
                    branchesLoading -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    branchesError != null -> Text(branchesError ?: "", color = MaterialTheme.colorScheme.error)
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(filteredBranches, key = { it }) { branch ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            showBranchSheet = false
                                            if (branch != currentBranch) {
                                                fetchContents(currentOwner, currentRepo, branch, "")
                                            }
                                        },
                                        onLongClick = {}
                                    )
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_branch),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(branch, modifier = Modifier.weight(1f))
                                if (branch == currentBranch) {
                                    Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.sort_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { showSortSheet = false }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.close),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                listOf(
                    "name_asc" to R.string.sort_name_asc,
                    "name_desc" to R.string.sort_name_desc,
                    "type" to R.string.sort_type,
                    "size" to R.string.sort_size
                ).forEach { (mode, labelRes) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { updateFolderPrefs(newSort = mode) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = sortMode == mode, onClick = null)
                        Text(
                            stringResource(labelRes),
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.filter_markdown_only),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = markdownOnly,
                        onCheckedChange = { updateFolderPrefs(newMdOnly = it) }
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showSortSheet = false }) { Text(stringResource(R.string.close)) }
                }
            }
        }
    }

    if (showReadme) {
        ModalBottomSheet(
            onDismissRequest = { showReadme = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "README.md",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { showReadme = false }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.close),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                when {
                    readmeLoading -> Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    readmeError != null -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        Text(readmeError ?: "", color = MaterialTheme.colorScheme.error)
                    }
                    readmeText != null -> Box(Modifier.fillMaxWidth().height(480.dp)) {
                        MarkdownPreview(
                            text = readmeText ?: "",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    if (showOpenSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showOpenSheet = false
                input = ""
                openSheetError = null
                focusManager.clearFocus()
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().imePadding().padding(horizontal = 24.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.open_repo_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = {
                            showOpenSheet = false
                            input = ""
                            openSheetError = null
                            focusManager.clearFocus()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.close),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it; openSheetError = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text(stringResource(R.string.github_url_hint)) },
                    leadingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_github),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (input.isNotEmpty()) {
                            IconButton(onClick = { input = "" }) {
                                Icon(
                                    painterResource(R.drawable.ic_close),
                                    contentDescription = stringResource(R.string.clear_search),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            IconButton(onClick = {
                                val clip = readClipboard()
                                val detected = GitHubApi.detectGithubLink(clip)
                                if (detected != null) {
                                    input = detected
                                    clipboardText = detected
                                } else {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.clipboard_no_github_link),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }) {
                                Icon(
                                    painterResource(R.drawable.ic_paste),
                                    contentDescription = stringResource(R.string.paste_from_clipboard),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )
                val suggestion = GitHubApi.detectGithubLink(clipboardText.orEmpty())
                if (suggestion != null && suggestion != input) {
                    val suggestionLabel = GitHubApi.parseRepo(suggestion)?.let { "${it.first}/${it.second}" } ?: suggestion
                    Surface(
                        onClick = {
                            input = suggestion
                            clipboardText = suggestion
                            openSheetError = null
                            submitOpenRepo()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_paste),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                stringResource(R.string.clipboard_suggestion, suggestionLabel),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                openSheetError?.let { errorMessage ->
                    Text(
                        errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Button(
                    onClick = { submitOpenRepo() },
                    enabled = input.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) { Text(stringResource(R.string.open)) }
            }
        }
    }

    if (showSignIn) {
        val loggedIn = !token.isNullOrBlank()
        ModalBottomSheet(
            onDismissRequest = { showSignIn = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (loggedIn) stringResource(R.string.github_account)
                        else stringResource(R.string.sign_in_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { showSignIn = false }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.close),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (loggedIn) stringResource(R.string.signed_in) else stringResource(R.string.sign_in),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(rateText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (loggedIn) {
                    if (!userLogin.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    userLogin.orEmpty().take(2).uppercase(),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Text(userLogin.orEmpty(), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    if (rateResetText != null) {
                        Text(
                            stringResource(R.string.rate_reset, rateResetText),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val scopes = tokenScopes
                    if (!scopes.isNullOrBlank() && !scopes.contains("repo") && !token.orEmpty().startsWith("github_pat_")) {
                        Text(
                            stringResource(R.string.token_missing_repo_scope),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        stringResource(R.string.token_saved_on_device),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            settingsRepo.saveGithubToken(null)
                            token = null
                            tokenInput = ""
                            tokenScopes = null
                            userLogin = null
                            tokenValidationError = null
                            refreshKey++
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(stringResource(R.string.sign_out)) }
                } else {
                    Text(stringResource(R.string.token_desc))
                    Text(stringResource(R.string.token_scope_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.token_storage), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { openBrowser("https://github.com/settings/tokens") }) {
                        Text(stringResource(R.string.create_token))
                    }
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = {
                            tokenInput = it
                            tokenValidationError = null
                        },
                        label = { Text(stringResource(R.string.token_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    painterResource(if (showToken) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                                    contentDescription = stringResource(
                                        if (showToken) R.string.hide_token else R.string.show_token
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                    tokenValidationError?.let { message ->
                        Text(
                            message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showSignIn = false }) { Text(stringResource(R.string.cancel)) }
                        if (tokenValidating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                        Button(
                            onClick = {
                                val newToken = tokenInput.trim()
                                if (newToken.isNotEmpty() && !tokenValidating) {
                                    tokenValidating = true
                                    tokenValidationError = null
                                    scope.launch {
                                        val check = withContext(Dispatchers.IO) {
                                            try {
                                                GitHubApi.validateToken(newToken)
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (_: Exception) {
                                                null
                                            }
                                        }
                                        if (check == null || !check.valid) {
                                            tokenValidationError = context.getString(R.string.error_invalid_token)
                                            tokenValidating = false
                                        } else {
                                            val saved = settingsRepo.saveGithubToken(newToken)
                                            if (!saved || settingsRepo.githubToken != newToken) {
                                                tokenValidationError = context.getString(R.string.token_save_failed)
                                                tokenValidating = false
                                            } else {
                                                token = newToken
                                                userLogin = check.login
                                                tokenScopes = check.scopes
                                                tokenInput = ""
                                                showToken = false
                                                tokenValidating = false
                                                showSignIn = false
                                                refreshKey++
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = tokenInput.isNotBlank() && !tokenValidating,
                            shape = RoundedCornerShape(12.dp)
                        ) { Text(stringResource(R.string.sign_in)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GithubRepoCard(
    name: String,
    desc: String?,
    isFavorite: Boolean,
    lastFileName: String?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemoveRecent: (() -> Unit)?,
    onDownloadZip: () -> Unit,
    stars: Int? = null,
    isPrivate: Boolean = false
) {
    var menuExpanded by remember { mutableStateOf(false) }
    SwipeableItem(
        onSwipeRight = onToggleFavorite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().combinedClickable(
                onClick = onClick,
                onLongClick = onToggleFavorite
            ),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(R.drawable.ic_github),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 12.dp).size(24.dp)
                )
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            name,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isPrivate) {
                            Icon(
                                painterResource(R.drawable.ic_lock),
                                contentDescription = stringResource(R.string.private_repo),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    if (!desc.isNullOrBlank()) {
                        Text(
                            desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (stars != null) {
                        Text(
                            "★ $stars",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!lastFileName.isNullOrBlank()) {
                        Text(
                            stringResource(R.string.last_opened_file, lastFileName),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isFavorite) {
                    Icon(
                        painterResource(R.drawable.ic_star),
                        contentDescription = stringResource(R.string.favorites),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { menuExpanded = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⋮", fontSize = 18.sp)
                    }
                    AppDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        AppDropdownMenuItem(
                            label = stringResource(if (isFavorite) R.string.remove_from_favorites else R.string.add_to_favorites),
                            iconRes = R.drawable.ic_star,
                            onClick = { menuExpanded = false; onToggleFavorite() }
                        )
                        AppDropdownMenuItem(
                            label = stringResource(R.string.download_zip),
                            iconRes = R.drawable.ic_download,
                            onClick = { menuExpanded = false; onDownloadZip() }
                        )
                        if (onRemoveRecent != null) {
                            AppDropdownMenuItem(
                                label = stringResource(R.string.remove_from_recent_only),
                                iconRes = R.drawable.ic_delete,
                                destructive = true,
                                onClick = { menuExpanded = false; onRemoveRecent() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GithubFileActionMenu(
    isDirectory: Boolean,
    onCopyLink: () -> Unit,
    onCopyRawLink: () -> Unit,
    onCopyContent: () -> Unit,
    onOpenBrowser: () -> Unit,
    onShare: () -> Unit,
    onSaveToDevice: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = true },
            contentAlignment = Alignment.Center
        ) {
            Text("⋮", fontSize = 18.sp)
        }
        AppDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            AppDropdownMenuItem(
                label = stringResource(R.string.copy_link),
                iconRes = R.drawable.ic_link,
                onClick = { expanded = false; onCopyLink() }
            )
            if (!isDirectory) {
                AppDropdownMenuItem(
                    label = stringResource(R.string.copy_raw_link),
                    iconRes = R.drawable.ic_file,
                    onClick = { expanded = false; onCopyRawLink() }
                )
                AppDropdownMenuItem(
                    label = stringResource(R.string.copy_content),
                    iconRes = R.drawable.ic_copy,
                    onClick = { expanded = false; onCopyContent() }
                )
            }
            AppDropdownMenuItem(
                label = stringResource(R.string.open_in_browser),
                iconRes = R.drawable.ic_open_browser,
                onClick = { expanded = false; onOpenBrowser() }
            )
            AppDropdownMenuItem(
                label = stringResource(R.string.share),
                iconRes = R.drawable.ic_share,
                onClick = { expanded = false; onShare() }
            )
            if (!isDirectory) {
                HorizontalDivider()
                AppDropdownMenuItem(
                    label = stringResource(R.string.save_to_device),
                    iconRes = R.drawable.ic_save,
                    onClick = { expanded = false; onSaveToDevice() }
                )
            }
        }
    }
}
