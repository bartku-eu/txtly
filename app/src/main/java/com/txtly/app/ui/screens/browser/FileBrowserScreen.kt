package com.txtly.app.ui.screens.browser

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Icon
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.txtly.app.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txtly.app.data.model.FileNode
import com.txtly.app.data.model.RecentFile
import com.txtly.app.data.repository.FavoritesRepository
import com.txtly.app.ui.components.AppDialog
import com.txtly.app.ui.components.AppDropdownMenu
import com.txtly.app.ui.components.AppDropdownMenuItem
import com.txtly.app.ui.components.FileTypeIcon
import com.txtly.app.ui.components.SearchInputField
import com.txtly.app.ui.components.SpeedDialAction
import com.txtly.app.ui.components.SwipeableItem
import com.txtly.app.data.repository.FileRepository
import com.txtly.app.data.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FileBrowserScreen(
    treeUri: String,
    displayName: String,
    onBack: () -> Unit,
    onOpenFile: (String, String) -> Unit,
    onOpenFolder: (String, String) -> Unit,
    onNewFile: () -> Unit = {}
) {
    val context = LocalContext.current
    val fileRepo = remember { FileRepository(context) }
    val settingsRepo = remember { SettingsRepository(context) }
    val favoritesRepo = remember { FavoritesRepository(context) }
    val scope = rememberCoroutineScope()
    var isFavorite by remember { mutableStateOf(favoritesRepo.isFavorite(treeUri)) }
    var favVersion by remember { mutableStateOf(0) }
    val favoriteUris = remember(favVersion) { favoritesRepo.getAll().map { it.uri }.toSet() }
    val tree = Uri.parse(treeUri)

    fun toggleFavorite(node: FileNode) {
        val wasFavorite = favoritesRepo.isFavorite(node.uri)
        if (wasFavorite) favoritesRepo.remove(node.uri)
        else favoritesRepo.add(RecentFile(node.uri, node.name, node.isDirectory))
        favVersion++
        Toast.makeText(
            context,
            context.getString(if (wasFavorite) R.string.removed_from_favorites else R.string.added_to_favorites),
            Toast.LENGTH_SHORT
        ).show()
    }

    val rootDoc = remember { fileRepo.rootDocumentUri(tree) }
    val backStack = remember { mutableStateListOf<Pair<Uri, String>>() }
    var currentUri by remember { mutableStateOf(rootDoc) }
    var currentName by remember { mutableStateOf(displayName) }
    var children by remember { mutableStateOf<List<FileNode>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var showFabMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<FileNode>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(settingsRepo.folderSort) }
    val searchFocus = remember { FocusRequester() }

    val sortedChildren = remember(children, sortMode) {
        when (sortMode) {
            "name_desc" -> children.sortedWith(compareBy<FileNode> { !it.isDirectory }.thenByDescending { it.name.lowercase() })
            "newest" -> children.sortedWith(compareBy<FileNode> { !it.isDirectory }.thenByDescending { it.lastModified })
            "oldest" -> children.sortedWith(compareBy<FileNode> { !it.isDirectory }.thenBy { it.lastModified })
            else -> children.sortedWith(compareBy<FileNode> { !it.isDirectory }.thenBy { it.name.lowercase() })
        }
    }

    fun load() {
        loading = true
        error = null
        scope.launch {
            try {
                children = fileRepo.listChildren(currentUri, tree)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message
                children = emptyList()
            }
            loading = false
        }
    }

    LaunchedEffect(currentUri, reloadKey) { load() }

    LaunchedEffect(showSearch, searchQuery, currentUri, reloadKey) {
        if (!showSearch || searchQuery.isBlank()) {
            searchResults = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(250)
        searchResults = try {
            fileRepo.searchRecursive(tree, currentUri, searchQuery)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        searching = false
    }

    // dialogs
    var showCreateFolder by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileNode?>(null) }
    var deleteTarget by remember { mutableStateOf<FileNode?>(null) }
    var moveTarget by remember { mutableStateOf<FileNode?>(null) }
    var nameInput by remember { mutableStateOf("") }

    val moveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val t = moveTarget
        if (uri != null && t != null) {
            scope.launch {
                fileRepo.persistUriPermission(uri)
                val targetParent = fileRepo.rootDocumentUri(uri)
                fileRepo.move(Uri.parse(t.uri), currentUri, targetParent)
                moveTarget = null
                reloadKey++
            }
        } else {
            moveTarget = null
        }
    }

    BackHandler(enabled = backStack.isNotEmpty()) {
        val (prevUri, prevName) = backStack.removeAt(backStack.lastIndex)
        currentUri = prevUri
        currentName = prevName
    }

    BackHandler(enabled = showSearch) {
        showSearch = false
        searchQuery = ""
        searchResults = emptyList()
    }

    BackHandler(enabled = showFabMenu) {
        showFabMenu = false
    }

    fun closeSearch() {
        showSearch = false
        searchQuery = ""
        searchResults = emptyList()
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().then(if (showFabMenu) Modifier.blur(8.dp) else Modifier)
        ) {
        Scaffold(
        topBar = {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
                TopAppBar(
                    title = { Text(currentName, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                    modifier = Modifier.statusBarsPadding(),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    navigationIcon = {
                        IconButton(onClick = {
                            if (showSearch) {
                                closeSearch()
                            } else if (backStack.isNotEmpty()) {
                                val (prevUri, prevName) = backStack.removeAt(backStack.lastIndex)
                                currentUri = prevUri
                                currentName = prevName
                            } else {
                                onBack()
                            }
                        }) { Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back), tint = MaterialTheme.colorScheme.onSurface, modifier = androidx.compose.ui.Modifier.size(28.dp)) }
                    },
                    actions = {
                        IconButton(onClick = {
                            if (showSearch) closeSearch() else showSearch = true
                        }) {
                            Icon(
                                painterResource(if (showSearch) R.drawable.ic_close else R.drawable.ic_search),
                                contentDescription = stringResource(R.string.find),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = {
                            if (isFavorite) favoritesRepo.remove(treeUri)
                            else favoritesRepo.add(RecentFile(treeUri, displayName, true))
                            isFavorite = !isFavorite
                        }) {
                            Icon(
                                painterResource(if (isFavorite) R.drawable.ic_star else R.drawable.ic_star_outline),
                                contentDescription = stringResource(if (isFavorite) R.string.remove_from_favorites else R.string.add_to_favorites),
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(
                                    painterResource(R.drawable.ic_sort),
                                    contentDescription = stringResource(R.string.sort_title),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            AppDropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                listOf(
                                    "name_asc" to R.string.sort_name_asc,
                                    "name_desc" to R.string.sort_name_desc,
                                    "newest" to R.string.sort_newest,
                                    "oldest" to R.string.sort_oldest
                                ).forEach { (key, label) ->
                                    AppDropdownMenuItem(
                                        label = stringResource(label),
                                        iconRes = if (sortMode == key) R.drawable.ic_check else R.drawable.ic_sort,
                                        onClick = {
                                            sortMode = key
                                            settingsRepo.folderSort = key
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
                AnimatedVisibility(
                    visible = showSearch,
                    enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(150)) + fadeIn(tween(150)),
                    exit = shrinkVertically(animationSpec = tween(120)) + fadeOut(tween(120))
                ) {
                    SearchInputField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = stringResource(R.string.search_files_hint),
                        focusRequester = searchFocus,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 10.dp)
                    )
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (showSearch && searchQuery.isNotBlank()) {
                if (searching) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else if (searchResults.isEmpty()) {
                    Text(stringResource(R.string.no_results), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(searchResults, key = { it.uri }) { node ->
                            SwipeableItem(
                                onSwipeRight = { toggleFavorite(node) },
                                modifier = Modifier.fillMaxWidth().animateItem()
                            ) {
                                SearchResultCard(
                                    node = node,
                                    isFavorite = favoriteUris.contains(node.uri),
                                    onClick = {
                                        if (node.isDirectory) {
                                            backStack.add(currentUri to currentName)
                                            currentUri = Uri.parse(node.uri)
                                            currentName = node.name
                                            closeSearch()
                                        } else {
                                            onOpenFile(node.uri, node.name)
                                        }
                                    },
                                    onLongClick = { toggleFavorite(node) }
                                )
                            }
                        }
                    }
                }
            } else if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (error != null) {
                Text("Error: $error", modifier = Modifier.padding(16.dp))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(sortedChildren, key = { it.uri }) { node ->
                        SwipeableItem(
                            onSwipeRight = { toggleFavorite(node) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FileRow(
                                node = node,
                                isFavorite = favoriteUris.contains(node.uri),
                                onClick = {
                                    if (node.isDirectory) {
                                        backStack.add(currentUri to currentName)
                                        currentUri = Uri.parse(node.uri)
                                        currentName = node.name
                                    } else {
                                        onOpenFile(node.uri, node.name)
                                    }
                                },
                                onLongClick = { toggleFavorite(node) },
                                onRename = { renameTarget = node; nameInput = node.name },
                                onDelete = { deleteTarget = node },
                                onMove = { moveTarget = node; moveLauncher.launch(null) }
                            )
                        }
                    }
                }
            }
        }
    }

        }

        AnimatedVisibility(visible = showFabMenu, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showFabMenu = false }
            )
        }

        Column(
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = showFabMenu,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
                exit = fadeOut()
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpeedDialAction(
                        label = stringResource(R.string.new_file),
                        iconRes = R.drawable.ic_file,
                        onClick = {
                            showFabMenu = false
                            onNewFile()
                        }
                    )
                    SpeedDialAction(
                        label = stringResource(R.string.new_folder),
                        iconRes = R.drawable.ic_folder,
                        onClick = {
                            showFabMenu = false
                            nameInput = ""
                            showCreateFolder = true
                        }
                    )
                }
            }
            FloatingActionButton(
                onClick = { showFabMenu = !showFabMenu },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(painterResource(if (showFabMenu) R.drawable.ic_close else R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(28.dp))
            }
        }
    }

    if (showCreateFolder) {
        NameDialog(stringResource(R.string.new_folder), nameInput, { nameInput = it }, {
            showCreateFolder = false
            scope.launch {
                fileRepo.createDirectory(currentUri, nameInput.ifBlank { "New Folder" })
                nameInput = ""
                reloadKey++
            }
        }, { showCreateFolder = false; nameInput = "" })
    }
    renameTarget?.let { t ->
        NameDialog(stringResource(R.string.rename), nameInput, { nameInput = it }, {
            scope.launch {
                fileRepo.rename(Uri.parse(t.uri), nameInput.ifBlank { t.name })
                renameTarget = null
                nameInput = ""
                reloadKey++
            }
        }, { renameTarget = null; nameInput = "" })
    }
    deleteTarget?.let { t ->
        AppDialog(
            onDismiss = { deleteTarget = null },
            title = stringResource(R.string.delete),
            message = stringResource(R.string.delete_confirm_message, t.name),
            iconRes = R.drawable.ic_delete,
            iconBackground = MaterialTheme.colorScheme.errorContainer,
            iconTint = MaterialTheme.colorScheme.error,
            actions = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) }
                Button(
                    onClick = {
                        scope.launch {
                            fileRepo.delete(Uri.parse(t.uri))
                            deleteTarget = null
                            reloadKey++
                        }
                    },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text(stringResource(R.string.delete)) }
            }
        )
    }

}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileRow(
    node: FileNode,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onMove: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileTypeIcon(
                name = node.name,
                isDirectory = node.isDirectory,
                modifier = Modifier.padding(end = 12.dp)
            )
            Text(
                node.name,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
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
                    modifier = Modifier.size(28.dp).clip(CircleShape).clickable { menuExpanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text("⋮", fontSize = 18.sp)
                }
                AppDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    AppDropdownMenuItem(
                        label = stringResource(R.string.rename),
                        iconRes = R.drawable.ic_edit,
                        onClick = { menuExpanded = false; onRename() }
                    )
                    AppDropdownMenuItem(
                        label = stringResource(R.string.move_to_folder),
                        iconRes = R.drawable.ic_folder,
                        onClick = { menuExpanded = false; onMove() }
                    )
                    AppDropdownMenuItem(
                        label = stringResource(R.string.delete),
                        iconRes = R.drawable.ic_delete,
                        destructive = true,
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchResultCard(
    node: FileNode,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileTypeIcon(
                name = node.name,
                isDirectory = node.isDirectory,
                modifier = Modifier.padding(end = 12.dp)
            )
            Text(
                node.name,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isFavorite) {
                Icon(
                    painterResource(R.drawable.ic_star),
                    contentDescription = stringResource(R.string.favorites),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = title,
        iconRes = R.drawable.ic_edit,
        content = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
            )
        },
        actions = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            Button(onClick = onConfirm, shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)) {
                Text(stringResource(R.string.ok))
            }
        }
    )
}

@Composable
private fun BrowserMenuRow(label: String, iconRes: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 15.sp)
        Icon(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
    }
}
