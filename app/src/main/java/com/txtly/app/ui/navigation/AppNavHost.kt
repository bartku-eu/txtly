package com.txtly.app.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.txtly.app.data.model.RecentFile
import com.txtly.app.data.repository.FileRepository
import com.txtly.app.data.repository.RecentFilesRepository
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.screens.browser.FileBrowserScreen
import com.txtly.app.ui.screens.editor.EditorScreen
import com.txtly.app.ui.screens.github.GitHubScreen
import com.txtly.app.ui.screens.settings.SettingsScreen
import com.txtly.app.ui.screens.home.HomeScreen
import com.txtly.app.util.OpenRequest
import com.txtly.app.util.ShortcutActions
import com.txtly.app.util.ShortcutRequest

@Composable
fun AppNavHost(
    pendingOpen: OpenRequest? = null,
    pendingShortcut: ShortcutRequest? = null,
    onPendingConsumed: () -> Unit = {},
    onShortcutConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val fileRepo = remember { FileRepository(context) }
    val recentRepo = remember { RecentFilesRepository(context) }
    val settingsRepo = remember { SettingsRepository(context) }
    val initial = remember { pendingOpen }
    val backStack = remember {
        mutableStateListOf<Screen>().apply {
            add(Screen.Home)
            initial?.let { add(Screen.Editor(it.uri, it.name, null, external = true, readOnly = it.readOnly)) }
        }
    }
    var handledRequest by remember { mutableStateOf(initial) }
    var handledShortcut by remember { mutableStateOf<ShortcutRequest?>(null) }
    val current = backStack.last()

    fun openItem(item: RecentFile) {
        when {
            item.isGithub -> backStack.add(
                Screen.GitHub(
                    owner = item.repoOwner,
                    repo = item.repoName,
                    branch = item.branch,
                    path = item.repoPath,
                    openFile = !item.isDirectory
                )
            )
            item.isDirectory -> backStack.add(Screen.Browser(item.uri, item.name))
            else -> backStack.add(Screen.Editor(item.uri, item.name, null))
        }
    }

    LaunchedEffect(pendingOpen) {
        val request = pendingOpen ?: return@LaunchedEffect
        if (request == handledRequest) return@LaunchedEffect
        handledRequest = request
        val top = backStack.lastOrNull()
        if (top is Screen.Editor && top.uri == request.uri) {
            onPendingConsumed()
            return@LaunchedEffect
        }
        backStack.add(Screen.Editor(request.uri, request.name, null, external = true, readOnly = request.readOnly))
        onPendingConsumed()
    }

    LaunchedEffect(Unit) {
        if (initial != null) onPendingConsumed()
    }

    val shortcutOpenFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            fileRepo.persistUriPermission(uri)
            val name = fileRepo.displayName(uri) ?: "file"
            val entry = RecentFile(uri.toString(), name, false)
            recentRepo.add(entry)
            backStack.add(Screen.Editor(uri.toString(), name, null))
        }
    }
    val shortcutOpenFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            fileRepo.persistUriPermission(uri)
            val name = fileRepo.displayName(uri) ?: "Folder"
            settingsRepo.lastFolderUri = uri.toString()
            val entry = RecentFile(uri.toString(), name, true)
            recentRepo.add(entry)
            backStack.add(Screen.Browser(uri.toString(), name))
        }
    }

    LaunchedEffect(pendingShortcut) {
        val request = pendingShortcut ?: return@LaunchedEffect
        if (request == handledShortcut) return@LaunchedEffect
        handledShortcut = request
        when (request.action) {
            ShortcutActions.NEW_FILE -> backStack.add(Screen.Editor("", "", newDocument = true))
            ShortcutActions.OPEN_FILE -> shortcutOpenFileLauncher.launch(arrayOf("*/*"))
            ShortcutActions.OPEN_FOLDER -> shortcutOpenFolderLauncher.launch(null)
        }
        onShortcutConsumed()
    }

    BackHandler(enabled = backStack.size > 1) {
        backStack.removeLastOrNull()
    }

    Crossfade(targetState = current, animationSpec = tween(160), label = "navigation") { s ->
    when (s) {
        is Screen.Home -> HomeScreen(
            onOpenItem = { openItem(it) },
            onOpenGitHub = { backStack.add(Screen.GitHub()) },
            onOpenSettings = { backStack.add(Screen.Settings) }
        )
        is Screen.Settings -> SettingsScreen(
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() }
        )
        is Screen.Browser -> FileBrowserScreen(
            treeUri = s.treeUri,
            displayName = s.displayName,
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
            onOpenFile = { uri, name -> backStack.add(Screen.Editor(uri, name, s.treeUri)) },
            onOpenFolder = { uri, name -> backStack.add(Screen.Browser(uri, name)) },
            onNewFile = { backStack.add(Screen.Editor("", "", newDocument = true)) }
        )
        is Screen.Editor -> EditorScreen(
            fileUri = s.uri,
            fileName = s.name,
            folderUri = s.folderUri,
            external = s.external,
            readOnly = s.readOnly,
            newDocument = s.newDocument,
            githubMeta = s.githubMeta,
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
            onOpenFile = { uri, name, folder ->
                if (backStack.lastOrNull() is Screen.Editor) backStack.removeLastOrNull()
                backStack.add(Screen.Editor(uri, name, folder ?: s.folderUri))
            }
        )
        is Screen.GitHub -> GitHubScreen(
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
            onOpenFile = { cacheUri, recent ->
                // Opening a file directly from recents/favorites should not leave the
                // intermediate GitHub loader screen in the back stack.
                if (s.openFile) backStack.removeLastOrNull()
                backStack.add(Screen.Editor(cacheUri, recent.name, null, githubMeta = recent))
            },
            initialOwner = s.owner,
            initialRepo = s.repo,
            initialBranch = s.branch,
            initialPath = s.path,
            openFileOnLoad = s.openFile
        )
    }
    }
}
