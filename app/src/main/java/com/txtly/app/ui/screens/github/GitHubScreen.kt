package com.txtly.app.ui.screens.github

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.txtly.app.ui.components.FileTypeIcon
import com.txtly.app.ui.components.SearchInputField
import com.txtly.app.ui.components.SwipeableItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Base64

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

    var input by remember { mutableStateOf(settingsRepo.githubLastRepo ?: "") }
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
        val description: String? = null
    )

    fun fetchContents(owner: String, repo: String, branch: String?, path: String) {
        loading = true
        error = null
        if (!isNetworkAvailable()) {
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
                    if (r.code == 404) throw Exception("Not found")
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
                    val filtered = list.filter { it.type == "dir" || it.name.endsWith(".md", ignoreCase = true) }
                        .sortedWith(compareBy<GhFile> { it.type != "dir" }.thenBy { it.name.lowercase() })
                    FetchOutcome(isFile = false, branch = br, files = filtered, path = path, remaining = r.remaining, limit = r.limit, description = desc)
                }

                updateRate(outcome.remaining)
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
            } catch (e: Exception) {
                val msg = e.message ?: e.toString()
                error = when {
                    !isNetworkAvailable() -> "No network connection"
                    msg.contains("404") || msg.contains("not found", ignoreCase = true) || msg.contains("Repository not found") -> "Repository not found (404). Check the URL or sign in for private repos."
                    msg.contains("403") || msg.contains("rate", ignoreCase = true) -> "Rate limit exceeded or access denied (403)"
                    msg.contains("timeout", ignoreCase = true) -> "Request timed out"
                    msg.contains("JSONException") || msg.contains("parse", ignoreCase = true) -> "Invalid response from GitHub"
                    else -> msg
                }
                android.util.Log.e("TxtlyGitHub", "fetchContents failed", e)
                files = emptyList()
            }
            loading = false
        }
    }

    fun openRepo(inputStr: String) {
        val parsed = GitHubApi.parseRepo(inputStr)
        if (parsed == null) { error = "Invalid repository address"; return }
        val (owner, repo, path) = parsed
        val branch = GitHubApi.extractBranch(inputStr)
        showSearch = false
        searchQuery = ""
        searchResults = emptyList()
        currentOwner = owner
        currentRepo = repo
        fetchContents(owner, repo, branch, path ?: "")
    }

    fun handleBack() {
        when {
            loading -> Unit
            currentPath.isNotBlank() -> {
                val parent = currentPath.substringBeforeLast('/', "")
                fetchContents(currentOwner, currentRepo, currentBranch, parent)
            }
            openedWithInitialTarget -> onBack()
            files.isNotEmpty() || currentBranch != null -> {
                files = emptyList()
                currentPath = ""
                currentBranch = null
                currentOwner = ""
                currentRepo = ""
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
                if (error == context.getString(R.string.error_invalid_token)) error = null
            } else if (res.code == 401) {
                error = context.getString(R.string.error_invalid_token)
            }
        } catch (_: Exception) {
        }
    }

    BackHandler {
        if (showSearch) {
            showSearch = false
            searchQuery = ""
            searchResults = emptyList()
            searchError = null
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

    LaunchedEffect(showSearch, searchQuery, currentOwner, currentRepo, currentBranch, currentPath) {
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
                    prefix = currentPath,
                    query = searchQuery
                )
            }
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

    val currentFolderEntry = if (currentOwner.isNotBlank() && currentRepo.isNotBlank() && currentBranch != null) {
        val folderPath = currentPath.trim('/')
        val folderName = if (folderPath.isBlank()) currentRepo else folderPath.substringAfterLast('/')
        githubEntry(currentOwner, currentRepo, currentBranch, folderPath, folderName, true)
    } else null
    val currentFolderFavorite = remember(favVersion, currentFolderEntry?.uri) {
        currentFolderEntry != null && favoritesRepo.isFavorite(currentFolderEntry.uri)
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
                            if (showSearch) closeSearch() else handleBack()
                        }) {
                            Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
                        if (currentOwner.isBlank() || currentRepo.isBlank()) {
                            IconButton(onClick = {
                                tokenInput = ""
                                showToken = false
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
                if (showSearch && currentOwner.isNotBlank() && currentRepo.isNotBlank()) {
                    SearchInputField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = stringResource(R.string.search_files_hint),
                        focusRequester = searchFocus,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 10.dp)
                    )
                }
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
                                modifier = Modifier.fillMaxWidth()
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
                                        val relativePath = if (currentPath.isBlank()) f.path else f.path.removePrefix("${currentPath.trim('/')}/")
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
                                    if (isFav) {
                                        Icon(
                                            painterResource(R.drawable.ic_star),
                                            contentDescription = stringResource(R.string.remove_from_favorites),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            }
                        }
                    }
                }
            } else {
            // root screen: compact address bar, clipboard hint and recent repos
            if ((currentOwner.isBlank() || currentRepo.isBlank()) && !loading) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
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
                    )
                    val suggestion = GitHubApi.detectGithubLink(clipboardText.orEmpty())
                    if (suggestion != null && suggestion != input) {
                        val suggestionLabel = GitHubApi.parseRepo(suggestion)?.let { "${it.first}/${it.second}" } ?: suggestion
                        Surface(
                            onClick = {
                                input = suggestion
                                openRepo(suggestion)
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
                    Button(
                        onClick = { openRepo(input) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(stringResource(R.string.open)) }
                    TextButton(
                        onClick = { input = "github/docs"; openRepo(input) },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(stringResource(R.string.try_github_docs), style = MaterialTheme.typography.bodySmall)
                    }
                    if (recentRepos.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.github_recent),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.fillMaxWidth()
                        )
                        recentRepos.forEach { entry ->
                            val parts = entry.split("|", limit = 2)
                            val name = parts[0]
                            val desc = parts.getOrElse(1) { "" }
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    input = name
                                    openRepo(name)
                                },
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
                                        Text(
                                            name,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (desc.isNotBlank()) {
                                            Text(
                                                desc,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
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

            if (files.isNotEmpty()) {
                Text("$currentOwner/$currentRepo", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(files, key = { it.path }) { f ->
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
                                modifier = Modifier.fillMaxWidth()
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
                                if (isFav) {
                                    Icon(
                                        painterResource(R.drawable.ic_star),
                                        contentDescription = stringResource(R.string.remove_from_favorites),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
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
                    Text(
                        stringResource(R.string.token_saved_on_device),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            settingsRepo.githubToken = null
                            token = null
                            tokenInput = ""
                            refreshKey++
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(stringResource(R.string.sign_out)) }
                } else {
                    Text(stringResource(R.string.token_desc))
                    Text(stringResource(R.string.token_storage), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { /* open browser */ }) { Text(stringResource(R.string.create_token)) }
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showSignIn = false }) { Text(stringResource(R.string.cancel)) }
                        Button(
                            onClick = {
                                val newToken = tokenInput.trim()
                                if (newToken.isNotEmpty()) {
                                    settingsRepo.githubToken = newToken
                                    token = newToken
                                    tokenInput = ""
                                    showToken = false
                                    showSignIn = false
                                    refreshKey++
                                }
                            },
                            enabled = tokenInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text(stringResource(R.string.sign_in)) }
                    }
                }
            }
        }
    }
}
