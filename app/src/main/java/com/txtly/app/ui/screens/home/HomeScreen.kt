package com.txtly.app.ui.screens.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txtly.app.R
import com.txtly.app.data.model.RecentFile
import com.txtly.app.data.repository.FavoritesRepository
import com.txtly.app.data.repository.FileRepository
import com.txtly.app.data.repository.RecentFilesRepository
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.screens.settings.SettingsDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenFile: (String, String) -> Unit,
    onOpenFolder: (String, String) -> Unit,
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

    val openFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            fileRepo.persistUriPermission(uri)
            val name = fileRepo.displayName(uri) ?: "file"
            recentRepo.add(RecentFile(uri.toString(), name, false))
            recents = recentRepo.getAll()
            onOpenFile(uri.toString(), name)
        }
    }

    val openFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            fileRepo.persistUriPermission(uri)
            val name = fileRepo.displayName(uri) ?: "Folder"
            settingsRepo.lastFolderUri = uri.toString()
            recentRepo.add(RecentFile(uri.toString(), name, true))
            recents = recentRepo.getAll()
            onOpenFolder(uri.toString(), name)
        }
    }

    LaunchedEffect(Unit) { recents = recentRepo.getAll() }

    Scaffold(
        topBar = {
            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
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
            }
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showFabMenu) {
                    androidx.compose.material3.Surface(
                        modifier = Modifier.width(200.dp),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        shadowElevation = 8.dp
                    ) {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            HomeMenuRow(stringResource(R.string.open_file), R.drawable.ic_file) {
                                openFileLauncher.launch(arrayOf("*/*"))
                                showFabMenu = false
                            }
                            HomeMenuRow(stringResource(R.string.open_folder), R.drawable.ic_folder) {
                                openFolderLauncher.launch(null)
                                showFabMenu = false
                            }
                        }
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
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(R.string.recent_files), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            if (recents.isEmpty()) {
                Text(stringResource(R.string.no_recent), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(recents, key = { it.uri }) { rf ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                when (value) {
                                    SwipeToDismissBoxValue.StartToEnd -> {
                                        if (favRepo.isFavorite(rf.uri)) favRepo.remove(rf.uri) else favRepo.add(rf)
                                        favRefresh++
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
                                    modifier = Modifier.fillMaxWidth().clipToBounds().clickable {
                                        if (rf.isDirectory) onOpenFolder(rf.uri, rf.name) else onOpenFile(rf.uri, rf.name)
                                    },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painterResource(if (rf.isDirectory) R.drawable.ic_folder else R.drawable.ic_file),
                                            contentDescription = null,
                                            tint = com.txtly.app.util.FileIcon.tintFor(rf.name, rf.isDirectory),
                                            modifier = Modifier.padding(end = 12.dp)
                                        )
                                        val displayName = if (rf.isDirectory && (rf.name.isBlank() || rf.name == "Folder")) (fileRepo.displayName(Uri.parse(rf.uri)) ?: rf.name) else rf.name
                                        Text(
                                            displayName,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (favRefresh >= 0 && favRepo.isFavorite(rf.uri)) {
                                            Text("★", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 8.dp))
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
                                    if (f.isDirectory) onOpenFolder(f.uri, f.name) else onOpenFile(f.uri, f.name)
                                }.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(painterResource(if (f.isDirectory) R.drawable.ic_folder else R.drawable.ic_file), contentDescription = null, modifier = Modifier.padding(end = 8.dp))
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
private fun HomeMenuRow(label: String, iconRes: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 15.sp)
        Icon(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
    }
}
