package com.txtly.app.ui.screens.home

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txtly.app.R
import com.txtly.app.data.model.RecentFile
import com.txtly.app.data.repository.FavoritesRepository
import com.txtly.app.data.repository.FileRepository
import com.txtly.app.data.repository.RecentFilesRepository
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.components.FileTypeIcon
import com.txtly.app.ui.screens.settings.SettingsDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onOpenItem: (RecentFile) -> Unit,
    onOpenGitHub: () -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val recentRepo = remember { RecentFilesRepository(context) }
    val favRepo = remember { FavoritesRepository(context) }
    val settingsRepo = remember { SettingsRepository(context) }
    val fileRepo = remember { FileRepository(context) }

    var recents by remember { mutableStateOf(recentRepo.getAll()) }
    var showSettings by remember { mutableStateOf(false) }
    var showFabMenu by remember { mutableStateOf(false) }
    var showFavorites by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<RecentFile?>(null) }
    var favRefresh by remember { mutableStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(HomeFilter.All) }
    var resolvedFolderNames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    fun exitSearch() {
        searchQuery = ""
        searchFocused = false
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun toggleFavorite(rf: RecentFile) {
        val wasFavorite = favRepo.isFavorite(rf.uri)
        if (wasFavorite) favRepo.remove(rf.uri) else favRepo.add(rf)
        favRefresh++
        Toast.makeText(
            context,
            context.getString(if (wasFavorite) R.string.removed_from_favorites else R.string.added_to_favorites),
            Toast.LENGTH_SHORT
        ).show()
    }

    BackHandler(enabled = searchQuery.isNotEmpty() || searchFocused) {
        exitSearch()
    }

    BackHandler(enabled = showFabMenu) {
        showFabMenu = false
    }

    val openFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            fileRepo.persistUriPermission(uri)
            val name = fileRepo.displayName(uri) ?: "file"
            val entry = RecentFile(uri.toString(), name, false)
            recentRepo.add(entry)
            recents = recentRepo.getAll()
            onOpenItem(entry)
        }
    }

    val openFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            fileRepo.persistUriPermission(uri)
            val name = fileRepo.displayName(uri) ?: "Folder"
            settingsRepo.lastFolderUri = uri.toString()
            val entry = RecentFile(uri.toString(), name, true)
            recentRepo.add(entry)
            recents = recentRepo.getAll()
            onOpenItem(entry)
        }
    }

    LaunchedEffect(Unit) { recents = recentRepo.getAll() }

    val favorites = remember(favRefresh) { favRepo.getAll() }
    val favoriteUris = remember(favorites) { favorites.map { it.uri }.toSet() }
    val sourceList = if (selectedFilter == HomeFilter.Favorites) favorites else recents
    val trimmedQuery = searchQuery.trim()
    val filtered = remember(sourceList, selectedFilter, trimmedQuery, resolvedFolderNames) {
        sourceList.filter { rf ->
            val ext = rf.name.substringAfterLast('.', "").lowercase()
            val matchesType = when (selectedFilter) {
                HomeFilter.All, HomeFilter.Favorites -> true
                HomeFilter.GitHub -> rf.isGithub
                HomeFilter.Markdown -> !rf.isDirectory && (ext == "md" || ext == "markdown")
                HomeFilter.Scripts -> !rf.isDirectory && ext in homeScriptExtensions
                HomeFilter.Folders -> rf.isDirectory
            }
            if (!matchesType) return@filter false
            if (trimmedQuery.isEmpty()) return@filter true
            val resolvedName = if (rf.isDirectory && (rf.name.isBlank() || rf.name == "Folder")) {
                resolvedFolderNames[rf.uri] ?: rf.name
            } else rf.name
            resolvedName.contains(trimmedQuery, ignoreCase = true)
        }
    }

    // Resolve legacy "Folder" entries once in the background instead of querying
    // ContentResolver from item composables during scrolling.
    LaunchedEffect(recents, favorites) {
        val missing = (recents + favorites)
            .filter { it.isDirectory && (it.name.isBlank() || it.name == "Folder") }
            .map { it.uri }
            .distinct()
            .filterNot { resolvedFolderNames.containsKey(it) }
        if (missing.isNotEmpty()) {
            val resolved = withContext(Dispatchers.IO) {
                missing.associateWith { uri ->
                    fileRepo.displayName(Uri.parse(uri)) ?: "Folder"
                }
            }
            resolvedFolderNames = resolvedFolderNames + resolved
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().then(if (showFabMenu) Modifier.blur(8.dp) else Modifier)
        ) {
        Scaffold(
        topBar = {
            androidx.compose.foundation.layout.Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                TopAppBar(
                    title = { Text(stringResource(R.string.home_title), maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface) },
                    modifier = Modifier.statusBarsPadding(),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, titleContentColor = MaterialTheme.colorScheme.onSurface),
                    actions = {
                        IconButton(onClick = onOpenFavorites) {
                            Icon(painterResource(R.drawable.ic_star), contentDescription = "Favorites")
                        }
                        IconButton(onClick = onOpenGitHub) {
                            Icon(painterResource(R.drawable.ic_github), contentDescription = "GitHub", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.settings))
                        }
                    }
                )
                HomeSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onFocusChanged = { searchFocused = it },
                    modifier = Modifier.padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 10.dp)
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(R.string.recent_files), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeFilterChip(
                    label = stringResource(R.string.filter_all),
                    selected = selectedFilter == HomeFilter.All,
                    onClick = { selectedFilter = HomeFilter.All }
                )
                HomeFilterChip(
                    label = stringResource(R.string.favorites),
                    selected = selectedFilter == HomeFilter.Favorites,
                    leadingIcon = R.drawable.ic_star,
                    onClick = { selectedFilter = HomeFilter.Favorites }
                )
                HomeFilterChip(
                    label = stringResource(R.string.filter_github),
                    selected = selectedFilter == HomeFilter.GitHub,
                    leadingIcon = R.drawable.ic_github,
                    onClick = { selectedFilter = HomeFilter.GitHub }
                )
                HomeFilterChip(
                    label = stringResource(R.string.filter_markdown),
                    selected = selectedFilter == HomeFilter.Markdown,
                    onClick = { selectedFilter = HomeFilter.Markdown }
                )
                HomeFilterChip(
                    label = stringResource(R.string.filter_scripts),
                    selected = selectedFilter == HomeFilter.Scripts,
                    onClick = { selectedFilter = HomeFilter.Scripts }
                )
                HomeFilterChip(
                    label = stringResource(R.string.filter_folders),
                    selected = selectedFilter == HomeFilter.Folders,
                    onClick = { selectedFilter = HomeFilter.Folders }
                )
            }

            if (filtered.isEmpty()) {
                val emptyText = when {
                    sourceList.isEmpty() && trimmedQuery.isEmpty() && selectedFilter == HomeFilter.Favorites ->
                        stringResource(R.string.no_favorites)
                    sourceList.isEmpty() && trimmedQuery.isEmpty() && selectedFilter == HomeFilter.All ->
                        stringResource(R.string.no_recent)
                    else -> stringResource(R.string.no_results)
                }
                Text(emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.uri }) { rf ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                when (value) {
                                    SwipeToDismissBoxValue.StartToEnd -> {
                                        toggleFavorite(rf)
                                        false
                                    }
                                    SwipeToDismissBoxValue.EndToStart -> {
                                        pendingDelete = rf
                                        false
                                    }
                                    else -> false
                                }
                            }
                        )
                        SwipeToDismissBox(
                            modifier = Modifier.clipToBounds(),
                            state = dismissState,
                            backgroundContent = {
                                val dir = dismissState.dismissDirection
                                if (dir != SwipeToDismissBoxValue.Settled) {
                                    val progress = dismissState.progress
                                    val color = when (dir) {
                                        SwipeToDismissBoxValue.StartToEnd -> Color(0xFF2E7D32)
                                        SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error
                                        else -> Color.Transparent
                                    }
                                    Box(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                        contentAlignment = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
                                    ) {
                                        if (progress > 0.15f) {
                                            Text(
                                                if (dir == SwipeToDismissBoxValue.StartToEnd) "★" else "✕",
                                                fontSize = if (dir == SwipeToDismissBoxValue.StartToEnd) 28.sp else 22.sp,
                                                color = if (dir == SwipeToDismissBoxValue.StartToEnd) Color(0xFFFFD600).copy(alpha = progress.coerceIn(0f, 1f)) else Color.White.copy(alpha = progress.coerceIn(0f, 1f))
                                            )
                                        }
                                    }
                                }
                            },
                            content = {
                                Card(
                                    modifier = Modifier.fillMaxWidth().combinedClickable(
                                        onClick = { onOpenItem(rf) },
                                        onLongClick = { toggleFavorite(rf) }
                                    ),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FileTypeIcon(
                                            name = rf.name,
                                            isDirectory = rf.isDirectory,
                                            modifier = Modifier.padding(end = 12.dp)
                                        )
                                        val displayName = if (rf.isDirectory && (rf.name.isBlank() || rf.name == "Folder")) (resolvedFolderNames[rf.uri] ?: rf.name) else rf.name
                                        Text(
                                            displayName,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (rf.isGithub) {
                                            Icon(
                                                painterResource(R.drawable.ic_github),
                                                contentDescription = "GitHub",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(end = 4.dp).size(16.dp)
                                            )
                                        }
                                        if (favoriteUris.contains(rf.uri)) {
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
                        )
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
                    HomeSpeedDialAction(
                        label = stringResource(R.string.open_file),
                        iconRes = R.drawable.ic_file,
                        onClick = {
                            showFabMenu = false
                            openFileLauncher.launch(arrayOf("*/*"))
                        }
                    )
                    HomeSpeedDialAction(
                        label = stringResource(R.string.open_folder),
                        iconRes = R.drawable.ic_folder,
                        onClick = {
                            showFabMenu = false
                            openFolderLauncher.launch(null)
                        }
                    )
                }
            }
            ExtendedFloatingActionButton(
                onClick = { showFabMenu = !showFabMenu },
                icon = { Icon(painterResource(if (showFabMenu) R.drawable.ic_close else R.drawable.ic_folder), contentDescription = null, modifier = Modifier.size(28.dp)) },
                text = { Text(stringResource(R.string.open)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    }

    if (showSettings) {
        SettingsDialog(onDismiss = { showSettings = false }, settingsRepo = settingsRepo)
    }

    if (showFavorites) {
        AlertDialog(
            onDismissRequest = { showFavorites = false },
            title = { Text(stringResource(R.string.favorites)) },
            text = {
                val favs = favRepo.getAll()
                if (favs.isEmpty()) {
                    Text(stringResource(R.string.no_favorites))
                } else {
                    LazyColumn {
                        items(favs, key = { it.uri }) { f ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    showFavorites = false
                                    onOpenItem(f)
                                }.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FileTypeIcon(name = f.name, isDirectory = f.isDirectory, modifier = Modifier.padding(end = 8.dp))
                                Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                IconButton(onClick = { favRepo.remove(f.uri) }) { Text("✕") }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFavorites = false }) { Text(stringResource(R.string.close)) } }
        )
    }

    pendingDelete?.let { rf ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.remove_title, rf.name)) },
            text = {
                Column {
                    TextButton(onClick = {
                        recentRepo.remove(rf.uri)
                        recents = recentRepo.getAll()
                        pendingDelete = null
                    }) { Text(stringResource(R.string.remove_from_recent_only)) }
                    if (favRepo.isFavorite(rf.uri)) {
                        TextButton(onClick = {
                            recentRepo.remove(rf.uri)
                            favRepo.remove(rf.uri)
                            recents = recentRepo.getAll()
                            pendingDelete = null
                        }) { Text(stringResource(R.string.remove_from_recent_and_favorites)) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.close)) } }
        )
    }
}

@Composable
private fun HomeSpeedDialAction(
    label: String,
    iconRes: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge.copy(
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.75f),
                    offset = Offset(0f, 1f),
                    blurRadius = 4f
                )
            ),
            modifier = Modifier.padding(end = 10.dp)
        )
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private val homeScriptExtensions = setOf(
    "sh", "bash", "zsh", "ksh", "fish", "bat", "cmd", "ps1", "py", "js", "ts"
)

private enum class HomeFilter { All, Favorites, GitHub, Markdown, Scripts, Folders }

@Composable
private fun HomeFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: Int? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(painterResource(leadingIcon), contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(label, fontSize = 13.sp, maxLines = 1)
        }
    }
}

@Composable
private fun HomeSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
    Box(
        modifier = modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { onFocusChanged(it.isFocused) },
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    stringResource(R.string.search_files_hint),
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            inner()
                        }
                    }
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
