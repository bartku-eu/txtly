package com.txtly.app.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.txtly.app.ui.screens.browser.FileBrowserScreen
import com.txtly.app.ui.screens.editor.EditorScreen
import com.txtly.app.ui.screens.favorites.FavoritesScreen
import com.txtly.app.ui.screens.github.GitHubScreen
import com.txtly.app.ui.screens.settings.SettingsScreen
import com.txtly.app.ui.screens.home.HomeScreen
import com.txtly.app.util.OpenRequest

@Composable
fun AppNavHost(
    pendingOpen: OpenRequest? = null,
    onPendingConsumed: () -> Unit = {}
) {
    val initial = remember { pendingOpen }
    val backStack = remember {
        mutableStateListOf<Screen>().apply {
            add(Screen.Home)
            initial?.let { add(Screen.Editor(it.uri, it.name, null, external = true, readOnly = it.readOnly)) }
        }
    }
    var handledRequest by remember { mutableStateOf(initial) }
    val current = backStack.last()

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

    BackHandler(enabled = backStack.size > 1) {
        backStack.removeLastOrNull()
    }

    when (val s = current) {
        is Screen.Home -> HomeScreen(
            onOpenFile = { uri, name -> backStack.add(Screen.Editor(uri, name, null)) },
            onOpenFolder = { uri, name -> backStack.add(Screen.Browser(uri, name)) },
            onOpenGitHub = { backStack.add(Screen.GitHub) },
            onOpenFavorites = { backStack.add(Screen.Favorites) },
            onOpenSettings = { backStack.add(Screen.Settings) }
        )
        is Screen.Settings -> SettingsScreen(
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() }
        )
        is Screen.Favorites -> FavoritesScreen(
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
            onOpenFile = { uri, name -> backStack.add(Screen.Editor(uri, name, null)) },
            onOpenFolder = { uri, name -> backStack.add(Screen.Browser(uri, name)) }
        )
        is Screen.Browser -> FileBrowserScreen(
            treeUri = s.treeUri,
            displayName = s.displayName,
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
            onOpenFile = { uri, name -> backStack.add(Screen.Editor(uri, name, s.treeUri)) },
            onOpenFolder = { uri, name -> backStack.add(Screen.Browser(uri, name)) }
        )
        is Screen.Editor -> EditorScreen(
            fileUri = s.uri,
            fileName = s.name,
            folderUri = s.folderUri,
            external = s.external,
            readOnly = s.readOnly,
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
            onOpenFile = { uri, name, folder ->
                if (backStack.lastOrNull() is Screen.Editor) backStack.removeLastOrNull()
                backStack.add(Screen.Editor(uri, name, folder ?: s.folderUri))
            }
        )
        is Screen.GitHub -> GitHubScreen(
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
            onOpenFile = { uri, name -> backStack.add(Screen.Editor(uri, name, null)) }
        )
    }
}
