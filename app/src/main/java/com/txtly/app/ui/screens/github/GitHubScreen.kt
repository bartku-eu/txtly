package com.txtly.app.ui.screens.github

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.txtly.app.R
import com.txtly.app.data.github.GhFile
import com.txtly.app.data.github.GitHubApi
import com.txtly.app.data.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Base64

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitHubScreen(
    onBack: () -> Unit,
    onOpenFile: (String, String) -> Unit
) {
    val context = LocalContext.current
    val settingsRepo = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()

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
    var tokenInput by remember { mutableStateOf(settingsRepo.githubToken ?: "") }
    var recentRepos by remember { mutableStateOf(settingsRepo.githubRecentRepos) }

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
                            val cache = File(context.cacheDir, "github_$name")
                            cache.writeText(decoded)
                            return@withContext FetchOutcome(isFile = true, uri = cache.absolutePath.let { "file://$it" }, name = name, remaining = r.remaining, limit = r.limit)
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
                    outcome.uri?.let { u -> outcome.name?.let { n -> onOpenFile(u, n) } }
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
            files.isNotEmpty() || currentBranch != null -> {
                files = emptyList()
                currentPath = ""
                currentBranch = null
                currentOwner = ""
                currentRepo = ""
                error = null
            }
            else -> onBack()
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
        handleBack()
    }

    val rateText = rateRemaining?.let { remaining ->
        if (token.isNullOrBlank()) stringResource(R.string.github_requests_anonymous, remaining)
        else stringResource(R.string.github_requests_authenticated, remaining)
    } ?: "…"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.open_from_github), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant).statusBarsPadding(),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                navigationIcon = {
                    IconButton(onClick = { handleBack() }) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // status row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showSignIn = true }) {
                    Text(if (token.isNullOrBlank()) stringResource(R.string.sign_in) else stringResource(R.string.signed_in))
                }
                Text(rateText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(24.dp))

            // centered section (only when no files loaded)
            if (files.isEmpty() && !loading) {
                Icon(painterResource(R.drawable.ic_github), contentDescription = "GitHub", modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.open_from_github), style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.github_url_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(stringResource(R.string.github_url_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { openRepo(input) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.open)) }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { input = "github/docs"; openRepo(input) }) {
                    Text(stringResource(R.string.try_github_docs), style = MaterialTheme.typography.bodySmall)
                }
                if (recentRepos.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.github_recent), style = MaterialTheme.typography.titleMedium)
                    LazyColumn {
                        items(recentRepos, key = { it }) { entry ->
                            val parts = entry.split("|", limit = 2)
                            val name = parts[0]
                            val desc = parts.getOrElse(1) { "" }
                            Column(
                                modifier = Modifier.fillMaxWidth().clickable { input = name; openRepo(name) }.padding(vertical = 8.dp)
                            ) {
                                Text(name, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                                if (desc.isNotBlank()) Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Spacer(Modifier.height(16.dp))
                Text("$currentOwner/$currentRepo", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LazyColumn {
                    items(files, key = { it.path }) { f ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (f.type == "dir") {
                                    fetchContents(currentOwner, currentRepo, currentBranch, f.path)
                                } else {
                                    fetchContents(currentOwner, currentRepo, currentBranch, f.path)
                                }
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (f.type == "dir") "📁" else "📄", modifier = Modifier.padding(end = 8.dp))
                            Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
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

    if (showSignIn) {
        ModalBottomSheet(onDismissRequest = { showSignIn = false }) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.sign_in_title), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { showSignIn = false }) { Text("✕") }
                }
                Text(stringResource(R.string.token_desc))
                Text(stringResource(R.string.token_storage), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { /* open browser */ }) { Text(stringResource(R.string.create_token)) }
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text(stringResource(R.string.token_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (!token.isNullOrBlank()) {
                        TextButton(onClick = {
                            settingsRepo.githubToken = null
                            token = null
                            tokenInput = ""
                            showSignIn = false
                            refreshKey++
                        }) { Text(stringResource(R.string.sign_out)) }
                    }
                    TextButton(onClick = { showSignIn = false }) { Text(stringResource(R.string.cancel)) }
                    TextButton(onClick = {
                        val newToken = tokenInput.takeIf { it.isNotBlank() }
                        settingsRepo.githubToken = newToken
                        token = newToken
                        showSignIn = false
                        refreshKey++
                    }) { Text(stringResource(R.string.sign_in)) }
                }
            }
        }
    }
}
