package com.txtly.app.ui.screens.editor

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import java.io.File
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.txtly.app.R
import com.txtly.app.data.model.FileNode
import com.txtly.app.data.repository.DraftStore
import com.txtly.app.data.repository.FavoritesRepository
import com.txtly.app.data.repository.FileRepository
import com.txtly.app.data.repository.RecentFilesRepository
import com.txtly.app.data.model.RecentFile
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.theme.AppearanceManager
import com.txtly.app.ui.theme.CodeTextStyle
import com.txtly.app.ui.theme.ThemeManager
import com.txtly.app.util.ExportUtils
import com.txtly.app.ui.components.AppDialog
import com.txtly.app.ui.components.FileTypeIcon
import com.txtly.app.ui.components.SpeedDialAction
import com.txtly.app.util.StorageAccess
import java.nio.charset.Charset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    fileUri: String,
    fileName: String,
    folderUri: String? = null,
    external: Boolean = false,
    readOnly: Boolean = false,
    newDocument: Boolean = false,
    githubMeta: RecentFile? = null,
    onBack: () -> Unit,
    onOpenFile: (String, String, String?) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val fileRepo = remember { FileRepository(context) }
    val recentRepo = remember { RecentFilesRepository(context) }
    val favoritesRepo = remember { FavoritesRepository(context) }
    val settingsRepo = remember { SettingsRepository(context) }
    val draftStore = remember { DraftStore(context) }
    val scope = rememberCoroutineScope()
    val defaultNewDocName = stringResource(R.string.new_file_default_name)
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var currentUri by remember { mutableStateOf(fileUri) }
    var currentName by remember { mutableStateOf(if (newDocument) defaultNewDocName else fileName) }
    var writable by remember { mutableStateOf(!readOnly) }
    var hasAccess by remember { mutableStateOf(StorageAccess.hasAccess(context)) }
    var exitAfterSaveAs by remember { mutableStateOf(false) }
    var saveAsFromUntitled by remember { mutableStateOf(false) }
    var showReadOnlyDialog by remember { mutableStateOf(false) }
    var readOnlyThenExit by remember { mutableStateOf(false) }
    var githubSource by remember { mutableStateOf(githubMeta) }
    var showGithubCopyDialog by remember { mutableStateOf(false) }
    var githubCopyThenExit by remember { mutableStateOf(false) }
    val extension = currentName.substringAfterLast('.', "").lowercase()
    val folderName = folderUri?.let { runCatching { fileRepo.displayName(Uri.parse(it)) }.getOrNull() } ?: "Folder"
    var textFieldValue by remember { mutableStateOf(TextFieldValue("")) }
    var loading by remember { mutableStateOf(!newDocument) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showFind by remember { mutableStateOf(false) }
    var replaceMode by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var currentMatch by remember { mutableStateOf(0) }
    var previewMatchCount by remember { mutableStateOf(0) }
    var drawerOpen by remember { mutableStateOf(false) }
    var previewMode by remember { mutableStateOf(!newDocument && extension == "md") }
    var titleOverflow by remember { mutableStateOf(false) }
    var showFullName by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showFabMenu by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingExportFile by remember { mutableStateOf<File?>(null) }
    var showColorDialog by remember { mutableStateOf(false) }
    var showColorRow by remember { mutableStateOf(false) }
    var showSizeRow by remember { mutableStateOf(false) }
    var pendingOpenFile by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showSizeDialog by remember { mutableStateOf(false) }
    var showQuickAppearance by remember { mutableStateOf(false) }
    var originalText by remember { mutableStateOf(if (newDocument) "" else null) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var showExtensionSheet by remember { mutableStateOf(false) }
    var showCustomExtensionDialog by remember { mutableStateOf(false) }
    var customExtensionInput by remember { mutableStateOf("") }
    var isRenaming by remember { mutableStateOf(false) }
    var renameFieldValue by remember { mutableStateOf(TextFieldValue("")) }
    var currentCharset by remember { mutableStateOf<Charset>(Charsets.UTF_8) }
    var currentBom by remember { mutableStateOf<ByteArray?>(null) }
    var loadedDiskText by remember { mutableStateOf("") }
    var pendingDraft by remember { mutableStateOf<com.txtly.app.data.repository.Draft?>(null) }
    var showRestoreDraftDialog by remember { mutableStateOf(false) }
    val draftKey = if (newDocument && fileUri.isBlank()) "__new__" else currentUri
    val initialUntitled = remember { newDocument && fileUri.isBlank() }
    val isUntitled = newDocument && currentUri.isBlank()
    val isMarkdownFile = extension == "md" || extension == "markdown"
    val isPlainTextFile = extension.isEmpty() || extension == "txt" || extension == "log"
    var toolbarTwoRows by remember { mutableStateOf(settingsRepo.editorToolbarMode == "two_rows") }
    val editorFocusRequester = remember { FocusRequester() }
    val renameFocusRequester = remember { FocusRequester() }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    LaunchedEffect(drawerOpen) { if (drawerOpen) drawerState.open() else drawerState.close() }
    LaunchedEffect(drawerState.currentValue) { drawerOpen = drawerState.isOpen }

    val uri = Uri.parse(currentUri)

    fun refreshWritable() {
        if (currentUri.isBlank()) return
        scope.launch { writable = fileRepo.canWrite(uri) }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAccess = StorageAccess.hasAccess(context)
        if (granted) refreshWritable()
    }

    fun requestFileAccess() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                if (!StorageAccess.openAllFilesSettings(context)) {
                    Toast.makeText(context, context.getString(R.string.access_not_possible), Toast.LENGTH_SHORT).show()
                }
            }
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.P -> {
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
            else -> Toast.makeText(context, context.getString(R.string.access_not_possible), Toast.LENGTH_SHORT).show()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, currentUri) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAccess = StorageAccess.hasAccess(context)
                if (currentUri.isNotBlank()) refreshWritable()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val matches = remember(showFind, findQuery, textFieldValue.text) {
        if (!showFind || findQuery.isEmpty()) emptyList()
        else {
            val list = mutableListOf<IntRange>()
            var idx = 0
            while (true) {
                val i = textFieldValue.text.indexOf(findQuery, idx, ignoreCase = true)
                if (i < 0) break
                list.add(i until i + findQuery.length)
                idx = i + findQuery.length.coerceAtLeast(1)
            }
            list
        }
    }

    val activeMatchCount = if (previewMode) previewMatchCount else matches.size

    LaunchedEffect(activeMatchCount) {
        if (currentMatch >= activeMatchCount) currentMatch = 0
    }

    fun selectMatch(index: Int) {
        val m = matches.getOrNull(index) ?: return
        if (!previewMode) {
            textFieldValue = textFieldValue.copy(
                selection = TextRange(m.first, (m.last + 1).coerceAtMost(textFieldValue.text.length))
            )
        }
    }

    fun goToMatch(delta: Int) {
        val count = activeMatchCount
        if (count <= 0) return
        currentMatch = ((currentMatch + delta) % count + count) % count
        if (!previewMode) selectMatch(currentMatch)
    }

    fun replaceOne() {
        if (findQuery.isEmpty() || matches.isEmpty()) return
        val i = currentMatch.coerceIn(0, matches.lastIndex)
        val r = matches[i]
        textFieldValue = TextFieldValue(textFieldValue.text.replaceRange(r, replaceQuery))
        currentMatch = 0
    }

    fun replaceAll() {
        if (findQuery.isEmpty()) return
        textFieldValue = TextFieldValue(textFieldValue.text.replace(findQuery, replaceQuery, ignoreCase = true))
        currentMatch = 0
    }

    var loadToken by remember { mutableStateOf(0) }
    LaunchedEffect(loadToken) {
        if (initialUntitled) {
            loading = false
            originalText = ""
            val draft = draftStore.load("__new__")
            if (draft != null && draft.text.isNotEmpty()) {
                pendingDraft = draft
                showRestoreDraftDialog = true
            }
            return@LaunchedEffect
        }
        loading = true
        try {
            val textFile = fileRepo.readTextFile(uri)
            currentCharset = textFile.charset
            currentBom = textFile.bom
            loadedDiskText = textFile.text
            val sessionCursor = if (initialUntitled) null else EditorSession.cursor(currentUri)
            val restoredSelection = TextRange((sessionCursor ?: 0).coerceIn(0, textFile.text.length))
            textFieldValue = TextFieldValue(textFile.text, restoredSelection)
            originalText = textFile.text
            val meta = githubMeta
            if (meta != null) {
                recentRepo.add(meta.copy(name = currentName))
                Toast.makeText(context, context.getString(R.string.github_copy_notice), Toast.LENGTH_LONG).show()
            } else if (!external || fileRepo.isPersistedUri(uri)) {
                recentRepo.add(RecentFile(currentUri, currentName, false))
            }
            val draft = draftStore.load(currentUri)
            if (draft != null && draft.text.isNotEmpty() && draft.text != textFile.text) {
                pendingDraft = draft
                showRestoreDraftDialog = true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = if (e is SecurityException) context.getString(R.string.error_no_access) else e.message
            recentRepo.remove(githubMeta?.uri ?: currentUri)
        }
        loading = false
        refreshWritable()
    }

    LaunchedEffect(initialUntitled) {
        if (initialUntitled) {
            kotlinx.coroutines.delay(180)
            runCatching { editorFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    LaunchedEffect(isRenaming) {
        if (isRenaming) {
            kotlinx.coroutines.delay(60)
            runCatching { renameFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    LaunchedEffect(writable, hasAccess, external) {
        if (external && !writable && !hasAccess && StorageAccess.canRequestAccess() && !settingsRepo.allFilesPromptShown) {
            settingsRepo.allFilesPromptShown = true
            readOnlyThenExit = false
            showReadOnlyDialog = true
        }
    }

    var sidebarUri by remember { mutableStateOf(folderUri?.let { Uri.parse(it) }?.let { fileRepo.rootDocumentUri(it) }) }
    var sidebarTree by remember { mutableStateOf(folderUri?.let { Uri.parse(it) }) }
    var sidebarChildren by remember { mutableStateOf<List<FileNode>>(emptyList()) }
    LaunchedEffect(sidebarUri) {
        val t = sidebarTree
        val u = sidebarUri
        if (t != null && u != null) {
            try {
                sidebarChildren = fileRepo.listChildren(u, t)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sidebarChildren = emptyList()
            }
        }
    }
    LaunchedEffect(pendingOpenFile) {
        val p = pendingOpenFile
        if (p != null) {
            kotlinx.coroutines.delay(250)
            onOpenFile(p.first, p.second, folderUri)
            pendingOpenFile = null
        }
    }

    fun exportSuggestedName(ext: String): String {
        val base = currentName.substringBeforeLast('.', currentName).ifBlank { "document" }
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        return "$base.$ext"
    }

    fun copyExportToUri(uri: android.net.Uri) {
        val file = pendingExportFile
        pendingExportFile = null
        if (file == null) return
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { it.copyTo(out) }
                    } ?: throw Exception("Cannot open output")
                }
                Toast.makeText(context, context.getString(R.string.export_saved), Toast.LENGTH_SHORT).show()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Toast.makeText(context, context.getString(R.string.export_save_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> if (uri != null) copyExportToUri(uri) else pendingExportFile = null }

    val htmlExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { uri -> if (uri != null) copyExportToUri(uri) else pendingExportFile = null }

    fun exportPdf(share: Boolean = false) {
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) { ExportUtils.writePdf(context, textFieldValue.text, currentName) }
                if (share) {
                    ExportUtils.share(context, file, "application/pdf")
                } else {
                    pendingExportFile = file
                    pdfExportLauncher.launch(exportSuggestedName("pdf"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message
            }
        }
    }
    fun exportHtml(share: Boolean = false) {
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) { ExportUtils.writeHtml(context, textFieldValue.text, currentName) }
                if (share) {
                    ExportUtils.share(context, file, "text/html")
                } else {
                    pendingExportFile = file
                    htmlExportLauncher.launch(exportSuggestedName("html"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message
            }
        }
    }

    fun wrapSelection(prefix: String, suffix: String) {
        val text = textFieldValue.text
        val sel = textFieldValue.selection
        val start = minOf(sel.start, sel.end).coerceIn(0, text.length)
        val end = maxOf(sel.start, sel.end).coerceIn(0, text.length)
        if (start == end) {
            val newText = text.substring(0, start) + prefix + suffix + text.substring(end)
            textFieldValue = TextFieldValue(newText, TextRange(start + prefix.length))
        } else {
            val selected = text.substring(start, end)
            val newText = text.substring(0, start) + prefix + selected + suffix + text.substring(end)
            textFieldValue = TextFieldValue(
                newText,
                TextRange(start + prefix.length, start + prefix.length + selected.length)
            )
        }
    }

    fun insertLink() {
        val text = textFieldValue.text
        val sel = textFieldValue.selection
        val start = minOf(sel.start, sel.end).coerceIn(0, text.length)
        val end = maxOf(sel.start, sel.end).coerceIn(0, text.length)
        val label = text.substring(start, end).ifEmpty { "text" }
        val inserted = "[$label](url)"
        val newText = text.substring(0, start) + inserted + text.substring(end)
        val urlStart = start + label.length + 3
        textFieldValue = TextFieldValue(newText, TextRange(urlStart, urlStart + 3))
    }

    fun applyLineTransform(transform: (MutableList<String>) -> Unit) {
        val text = textFieldValue.text
        val sel = textFieldValue.selection
        val start = minOf(sel.start, sel.end).coerceIn(0, text.length)
        val end = maxOf(sel.start, sel.end).coerceIn(0, text.length)
        val blockStart = if (start == 0) 0 else text.lastIndexOf('\n', start - 1).let { if (it < 0) 0 else it + 1 }
        val blockEnd = if (end == text.length) text.length else {
            val nl = text.indexOf('\n', end)
            if (nl < 0) text.length else nl
        }
        val lines = text.substring(blockStart, blockEnd).split('\n').toMutableList()
        transform(lines)
        val newBlock = lines.joinToString("\n")
        val newText = text.substring(0, blockStart) + newBlock + text.substring(blockEnd)
        textFieldValue = TextFieldValue(newText, TextRange(blockStart, (blockStart + newBlock.length).coerceAtMost(newText.length)))
    }

    fun toggleHeading() = applyLineTransform { lines ->
        val nonEmpty = lines.filter { it.isNotBlank() }
        val levels = nonEmpty.mapNotNull { line ->
            Regex("^\\s*(#{1,6})\\s+").find(line)?.groupValues?.get(1)?.length
        }
        val maxLevel = levels.maxOrNull() ?: 0
        val target = when {
            maxLevel == 0 -> 1
            maxLevel < 3 -> maxLevel + 1
            else -> 0
        }
        for (i in lines.indices) {
            val line = lines[i]
            if (line.isBlank()) continue
            val indent = line.takeWhile { it == ' ' || it == '\t' }
            val body = line.removePrefix(indent).replaceFirst(Regex("^#{1,6}\\s+"), "")
            lines[i] = if (target == 0) indent + body else indent + "#".repeat(target) + " " + body
        }
    }

    fun toggleBulletList() = applyLineTransform { lines ->
        val nonEmpty = lines.filter { it.isNotBlank() }
        val allHave = nonEmpty.isNotEmpty() && nonEmpty.all {
            it.removePrefix(it.takeWhile { ch -> ch == ' ' || ch == '\t' }).startsWith("- ")
        }
        for (i in lines.indices) {
            val line = lines[i]
            if (line.isBlank()) continue
            val indent = line.takeWhile { it == ' ' || it == '\t' }
            val body = line.removePrefix(indent).let { if (it.startsWith("- ")) it.drop(2) else it }
            lines[i] = if (allHave) indent + body else indent + "- " + body
        }
    }

    fun toggleNumberedList() = applyLineTransform { lines ->
        val regex = Regex("^\\d+\\.\\s+")
        val nonEmpty = lines.filter { it.isNotBlank() }
        val allHave = nonEmpty.isNotEmpty() && nonEmpty.all {
            regex.containsMatchIn(it.removePrefix(it.takeWhile { ch -> ch == ' ' || ch == '\t' }))
        }
        var counter = 1
        for (i in lines.indices) {
            val line = lines[i]
            if (line.isBlank()) continue
            val indent = line.takeWhile { it == ' ' || it == '\t' }
            val body = line.removePrefix(indent).replaceFirst(regex, "")
            lines[i] = if (allHave) indent + body else indent + "${counter++}. " + body
        }
    }

    fun toggleQuote() = applyLineTransform { lines ->
        val nonEmpty = lines.filter { it.isNotBlank() }
        val allHave = nonEmpty.isNotEmpty() && nonEmpty.all {
            it.removePrefix(it.takeWhile { ch -> ch == ' ' || ch == '\t' }).startsWith("> ")
        }
        for (i in lines.indices) {
            val line = lines[i]
            if (line.isBlank()) continue
            val indent = line.takeWhile { it == ' ' || it == '\t' }
            val body = line.removePrefix(indent).let { if (it.startsWith("> ")) it.drop(2) else it }
            lines[i] = if (allHave) indent + body else indent + "> " + body
        }
    }

    fun insertCodeBlock() {
        val text = textFieldValue.text
        val sel = textFieldValue.selection
        val start = minOf(sel.start, sel.end).coerceIn(0, text.length)
        val end = maxOf(sel.start, sel.end).coerceIn(0, text.length)
        val selected = text.substring(start, end)
        val block = "```\n$selected\n```"
        val newText = text.substring(0, start) + block + text.substring(end)
        val contentStart = start + 4
        val contentEnd = contentStart + selected.length
        textFieldValue = TextFieldValue(newText, TextRange(contentStart, contentEnd))
    }

    fun currentBaseName(): String =
        currentName.substringBeforeLast('.', currentName).ifBlank {
            defaultNewDocName.substringBeforeLast('.', defaultNewDocName)
        }

    fun applyNewExtension(rawExtension: String) {
        val clean = normalizeExtension(rawExtension) ?: return
        val base = currentBaseName()
        currentName = "$base.$clean"
        showExtensionSheet = false
    }

    fun startRename() {
        val base = currentBaseName()
        renameFieldValue = TextFieldValue(base, selection = TextRange(0, base.length))
        isRenaming = true
    }

    fun cancelRename() {
        isRenaming = false
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun commitRename() {
        val clean = renameFieldValue.text.trim().trimEnd('.')
        if (clean.isEmpty()) return
        val ext = currentName.substringAfterLast('.', "").ifBlank { "txt" }
        currentName = "$clean.$ext"
        isRenaming = false
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun notify(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val saveAsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val target = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
        val thenExit = exitAfterSaveAs
        val fromUntitled = saveAsFromUntitled
        exitAfterSaveAs = false
        saveAsFromUntitled = false
        if (target == null) {
            if (thenExit) showUnsavedDialog = true
            return@rememberLauncherForActivityResult
        }
        val oldUri = currentUri
        scope.launch {
            saving = true
            val saved = try {
                fileRepo.writeText(
                    target,
                    textFieldValue.text,
                    if (fromUntitled) Charsets.UTF_8 else currentCharset,
                    if (fromUntitled) null else currentBom
                )
                fileRepo.persistUriPermission(target, read = true, write = true)
                currentUri = target.toString()
                currentName = fileRepo.displayName(target) ?: currentName
                githubSource = null
                writable = true
                originalText = textFieldValue.text
                loadedDiskText = textFieldValue.text
                draftStore.clear("__new__")
                draftStore.clear(oldUri)
                draftStore.clear(target.toString())
                recentRepo.add(RecentFile(target.toString(), currentName, false))
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            saving = false
            if (saved) {
                notify(context.getString(if (fromUntitled) R.string.saved else R.string.saved_copy))
                if (thenExit) onBack()
            } else {
                notify(context.getString(R.string.save_failed))
            }
        }
    }

    fun saveAs(thenExit: Boolean) {
        exitAfterSaveAs = thenExit
        saveAsFromUntitled = isUntitled
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeTypeForExtension(extension)
            putExtra(Intent.EXTRA_TITLE, currentName)
        }
        saveAsLauncher.launch(intent)
    }

    fun saveCurrent(thenExit: Boolean) {
        if (isUntitled) {
            if (thenExit) showUnsavedDialog = false
            saveAs(thenExit)
            return
        }
        val meta = githubSource
        if (meta != null) {
            if (thenExit) showUnsavedDialog = false
            githubCopyThenExit = thenExit
            showGithubCopyDialog = true
            return
        }
        scope.launch {
            saving = true
            val saved = try {
                fileRepo.writeText(uri, textFieldValue.text, currentCharset, currentBom)
                originalText = textFieldValue.text
                loadedDiskText = textFieldValue.text
                draftStore.clear(currentUri)
                writable = true
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            saving = false
            if (saved) {
                notify(context.getString(R.string.saved))
                if (thenExit) onBack()
            } else {
                if (thenExit) showUnsavedDialog = false
                readOnlyThenExit = thenExit
                showReadOnlyDialog = true
            }
        }
    }

    val hasUnsavedChanges = originalText != null && textFieldValue.text != originalText
    val currentDraftKey = if (isUntitled) "__new__" else currentUri

    LaunchedEffect(textFieldValue.selection, currentUri, isUntitled, loading) {
        if (!isUntitled && !loading && currentUri.isNotBlank()) {
            EditorSession.saveCursor(currentUri, textFieldValue.selection.end.coerceIn(0, textFieldValue.text.length))
        }
    }

    LaunchedEffect(textFieldValue.text, currentDraftKey, loading, error, showRestoreDraftDialog) {
        if (loading || error != null || showRestoreDraftDialog) return@LaunchedEffect
        val hasContentToSave = textFieldValue.text != (originalText ?: "") ||
            (isUntitled && textFieldValue.text.isNotEmpty())
        if (!hasContentToSave) {
            draftStore.clear(currentDraftKey)
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(500)
        draftStore.save(
            currentDraftKey,
            currentName,
            textFieldValue.text,
            textFieldValue.selection.end.coerceIn(0, textFieldValue.text.length)
        )
    }

    BackHandler(enabled = hasUnsavedChanges && !drawerOpen && !showFind && !showQuickAppearance && !showFabMenu && !showUnsavedDialog && !showReadOnlyDialog && !showGithubCopyDialog && !showExtensionSheet && !showCustomExtensionDialog && !isRenaming && !showRestoreDraftDialog) {
        showUnsavedDialog = true
    }

    BackHandler(enabled = drawerOpen || showFind || showQuickAppearance || showFabMenu) {
        when {
            drawerOpen -> drawerOpen = false
            showFind -> showFind = false
            showQuickAppearance -> showQuickAppearance = false
            showFabMenu -> showFabMenu = false
        }
    }

    BackHandler(enabled = isRenaming) {
        cancelRename()
    }

    val useDarkSyntax = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val formattingBarAvailable = isMarkdownFile || isPlainTextFile
    val clearanceDp = when {
        !formattingBarAvailable -> 0.dp
        isMarkdownFile && toolbarTwoRows -> 112.dp
        else -> 60.dp
    }
    val density = LocalDensity.current
    val lineHeightPx = with(density) { (AppearanceManager.fontSize.value * 1.45f).sp.toPx() }
    val topInsetLines = if (!formattingBarAvailable || lineHeightPx <= 0f) 0
        else ceil(with(density) { clearanceDp.toPx() } / lineHeightPx).toInt().coerceAtLeast(2)

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().then(if (showFabMenu) Modifier.blur(8.dp) else Modifier)
        ) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).statusBarsPadding().height(64.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                when {
                    isRenaming -> cancelRename()
                    hasUnsavedChanges -> showUnsavedDialog = true
                    else -> onBack()
                }
            }) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(26.dp))
            }
            if (isUntitled) {
                val baseName = currentBaseName()
                Row(
                    modifier = Modifier.weight(1f).padding(start = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isRenaming) {
                        BasicTextField(
                            value = renameFieldValue,
                            onValueChange = { value ->
                                renameFieldValue = value.copy(text = value.text.replace('\n', ' '))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
                                .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .focusRequester(renameFocusRequester),
                            singleLine = true,
                            textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { commitRename() }),
                            decorationBox = { innerTextField ->
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                    innerTextField()
                                }
                            }
                        )
                        Spacer(Modifier.width(2.dp))
                        val canCommitRename = renameFieldValue.text.trim().trimEnd('.').isNotEmpty()
                        IconButton(
                            onClick = { commitRename() },
                            enabled = canCommitRename,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_check),
                                contentDescription = stringResource(R.string.ok),
                                tint = if (canCommitRename) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            Text(
                                baseName,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 20.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { startRename() }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { showExtensionSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    ".${extension.ifBlank { "txt" }}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Icon(
                                    painterResource(R.drawable.ic_chevron_down),
                                    contentDescription = stringResource(R.string.extension_label),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Text(currentName, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, fontSize = 20.sp, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            }
            if (githubSource != null) {
                Icon(
                    painterResource(R.drawable.ic_github),
                    contentDescription = "GitHub",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 4.dp).size(18.dp)
                )
            }
            if (!writable) {
                IconButton(onClick = {
                    readOnlyThenExit = false
                    showReadOnlyDialog = true
                }) {
                    Icon(
                        painterResource(R.drawable.ic_lock),
                        contentDescription = stringResource(R.string.read_only),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (folderUri != null) {
                IconButton(onClick = { drawerOpen = !drawerOpen }) {
                    Icon(painterResource(R.drawable.ic_folder_outline), contentDescription = stringResource(R.string.sidebar), tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        AnimatedVisibility(
            visible = showFind,
            enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(150)) + fadeIn(tween(150)),
            exit = shrinkVertically(animationSpec = tween(120)) + fadeOut(tween(120))
        ) {
            InlineSearchBar(
                findQuery = findQuery,
                onFindQueryChange = { findQuery = it; currentMatch = 0 },
                replaceQuery = replaceQuery,
                onReplaceQueryChange = { replaceQuery = it },
                replaceMode = replaceMode,
                onToggleReplaceMode = { replaceMode = !replaceMode },
                matchCount = activeMatchCount,
                currentMatch = currentMatch,
                onPrev = { goToMatch(-1) },
                onNext = { goToMatch(1) },
                onReplaceOne = { replaceOne() },
                onReplaceAll = { replaceAll() },
                onClose = { showFind = false }
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (loading) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.loading))
                }
            } else if (error != null) {
                Text(stringResource(R.string.error_prefix, error ?: ""), modifier = Modifier.padding(16.dp))
            } else if (previewMode) {
                MarkdownPreview(
                    text = textFieldValue.text,
                    modifier = Modifier.fillMaxSize(),
                    searchQuery = if (showFind) findQuery else "",
                    currentMatch = currentMatch,
                    onMatchCountChanged = { previewMatchCount = it }
                )
            } else {
                Box(Modifier.fillMaxSize().blur(if (drawerOpen) 2.dp else 0.dp)) {
                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { textFieldValue = it },
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp).padding(bottom = 12.dp).focusRequester(editorFocusRequester),
                        textStyle = CodeTextStyle.merge(TextStyle(color = MaterialTheme.colorScheme.onSurface)),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        visualTransformation = HighlightTransformation(extension, if (showFind) findQuery else "", currentMatch, if (showFind) matches else emptyList(), topInsetLines = topInsetLines, darkTheme = useDarkSyntax)
                    )
                    if (formattingBarAvailable) {
                        EditorFormattingBar(
                            markdown = isMarkdownFile,
                            twoRows = toolbarTwoRows,
                            onToggleRows = {
                                toolbarTwoRows = !toolbarTwoRows
                                settingsRepo.editorToolbarMode = if (toolbarTwoRows) "two_rows" else "scroll"
                            },
                            canCutCopy = textFieldValue.selection.start != textFieldValue.selection.end,
                            onCut = {
                                val sel = textFieldValue.selection
                                val start = minOf(sel.start, sel.end).coerceIn(0, textFieldValue.text.length)
                                val end = maxOf(sel.start, sel.end).coerceIn(0, textFieldValue.text.length)
                                if (start != end) {
                                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(textFieldValue.text.substring(start, end)))
                                    textFieldValue = TextFieldValue(textFieldValue.text.removeRange(start, end), TextRange(start))
                                }
                            },
                            onCopy = {
                                val sel = textFieldValue.selection
                                val start = minOf(sel.start, sel.end).coerceIn(0, textFieldValue.text.length)
                                val end = maxOf(sel.start, sel.end).coerceIn(0, textFieldValue.text.length)
                                if (start != end) clipboard.setText(androidx.compose.ui.text.AnnotatedString(textFieldValue.text.substring(start, end)))
                            },
                            onPaste = {
                                val clip = clipboard.getText()
                                if (clip != null) {
                                    val sel = textFieldValue.selection
                                    val start = minOf(sel.start, sel.end).coerceIn(0, textFieldValue.text.length)
                                    val end = maxOf(sel.start, sel.end).coerceIn(0, textFieldValue.text.length)
                                    val newText = textFieldValue.text.substring(0, start) + clip.text + textFieldValue.text.substring(end)
                                    textFieldValue = TextFieldValue(newText, TextRange(start + clip.text.length))
                                }
                            },
                            onBold = { wrapSelection("**", "**") },
                            onItalic = { wrapSelection("*", "*") },
                            onHeading = { toggleHeading() },
                            onBulletList = { toggleBulletList() },
                            onNumberedList = { toggleNumberedList() },
                            onInlineCode = { wrapSelection("`", "`") },
                            onLink = { insertLink() },
                            onStrike = { wrapSelection("~~", "~~") },
                            onQuote = { toggleQuote() },
                            onCodeBlock = { insertCodeBlock() },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 8.dp)
                                .padding(top = 8.dp)
                                .zIndex(2f)
                        )
                    }
                }
            }
            if (folderUri != null) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = drawerOpen,
                    enter = androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.fadeOut()
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)).clickable { drawerOpen = false }
                    ) {}
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = drawerOpen,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    enter = androidx.compose.animation.slideInHorizontally(initialOffsetX = { it }),
                    exit = androidx.compose.animation.slideOutHorizontally(targetOffsetX = { it })
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width((LocalConfiguration.current.screenWidthDp * 0.75f).dp)
                            .shadow(12.dp)
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { }
                    ) {
                        Column(Modifier.fillMaxSize().padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(painterResource(R.drawable.ic_folder), contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.width(8.dp))
                                Text(folderName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyColumn {
                                items(sidebarChildren, key = { it.uri }) { node ->
                                    Row(
                                        Modifier.fillMaxWidth().clickable {
                                            if (node.isDirectory) {
                                                sidebarUri = Uri.parse(node.uri)
                                            } else {
                                                pendingOpenFile = node.uri to node.name
                                                drawerOpen = false
                                            }
                                        }.padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FileTypeIcon(
                                            name = node.name,
                                            isDirectory = node.isDirectory,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                        Text(node.name)
                                    }
                                }
                            }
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SpeedDialAction(
                        label = stringResource(R.string.edit),
                        iconRes = if (previewMode) R.drawable.ic_edit else R.drawable.ic_visibility,
                        onClick = {
                            previewMode = !previewMode
                            showFabMenu = false
                        }
                    )
                    SpeedDialAction(
                        label = stringResource(R.string.search),
                        iconRes = R.drawable.ic_search,
                        onClick = {
                            showFind = true
                            showFabMenu = false
                        }
                    )
                    SpeedDialAction(
                        label = stringResource(R.string.save),
                        iconRes = R.drawable.ic_save,
                        onClick = {
                            showFabMenu = false
                            saveCurrent(thenExit = false)
                        }
                    )
                    SpeedDialAction(
                        label = stringResource(R.string.save_as),
                        iconRes = R.drawable.ic_save,
                        onClick = {
                            showFabMenu = false
                            saveAs(thenExit = false)
                        }
                    )
                    SpeedDialAction(
                        label = stringResource(R.string.export),
                        iconRes = R.drawable.ic_file,
                        onClick = {
                            showExportDialog = true
                            showFabMenu = false
                        }
                    )
                    SpeedDialAction(
                        label = stringResource(R.string.appearance),
                        iconRes = R.drawable.ic_settings,
                        onClick = {
                            showQuickAppearance = true
                            showFabMenu = false
                        }
                    )
                    if (!isUntitled) {
                        val favEntry = githubSource?.copy(name = currentName)
                            ?: RecentFile(currentUri, currentName, false)
                        val isFav = favoritesRepo.isFavorite(favEntry.uri)
                        SpeedDialAction(
                            label = if (isFav) stringResource(R.string.remove_from_favorites) else stringResource(R.string.add_to_favorites),
                            iconRes = R.drawable.ic_star,
                            onClick = {
                                if (isFav) favoritesRepo.remove(favEntry.uri) else favoritesRepo.add(favEntry)
                                showFabMenu = false
                            }
                        )
                    }
                }
            }
            androidx.compose.material3.FloatingActionButton(
                onClick = { showFabMenu = !showFabMenu },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(painterResource(if (showFabMenu) R.drawable.ic_close else R.drawable.ic_menu), contentDescription = "Menu", modifier = Modifier.size(28.dp))
            }
        }
    }

    if (showExportDialog) {
        ModalBottomSheet(
            onDismissRequest = { showExportDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    stringResource(R.string.export),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.export_pdf)) },
                    supportingContent = { Text(stringResource(R.string.export_pdf_desc)) },
                    leadingContent = {
                        Icon(painterResource(R.drawable.ic_file), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    trailingContent = {
                        IconButton(onClick = {
                            showExportDialog = false
                            exportPdf(share = true)
                        }) {
                            Icon(
                                painterResource(R.drawable.ic_share),
                                contentDescription = stringResource(R.string.share),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    modifier = Modifier.clickable {
                        showExportDialog = false
                        exportPdf(share = false)
                    }
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.export_html)) },
                    supportingContent = { Text(stringResource(R.string.export_html_desc)) },
                    leadingContent = {
                        Icon(painterResource(R.drawable.ic_file), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    trailingContent = {
                        IconButton(onClick = {
                            showExportDialog = false
                            exportHtml(share = true)
                        }) {
                            Icon(
                                painterResource(R.drawable.ic_share),
                                contentDescription = stringResource(R.string.share),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    modifier = Modifier.clickable {
                        showExportDialog = false
                        exportHtml(share = false)
                    }
                )
            }
        }
    }

    if (showRestoreDraftDialog) {
        val draft = pendingDraft
        AppDialog(
            onDismiss = { showRestoreDraftDialog = false },
            title = stringResource(R.string.restore_draft_title),
            message = stringResource(R.string.restore_draft_message),
            iconRes = R.drawable.ic_save,
            actions = {
                TextButton(onClick = {
                    draftStore.clear(currentDraftKey)
                    pendingDraft = null
                    showRestoreDraftDialog = false
                }) { Text(stringResource(R.string.dont_restore)) }
                Button(
                    onClick = {
                        if (draft != null) {
                            val restoredSelection = TextRange(draft.cursor.coerceIn(0, draft.text.length))
                            textFieldValue = TextFieldValue(draft.text, restoredSelection)
                            if (isUntitled && draft.name.isNotBlank()) currentName = draft.name
                        }
                        pendingDraft = null
                        showRestoreDraftDialog = false
                    },
                    shape = RoundedCornerShape(12.dp)
                ) { Text(stringResource(R.string.restore)) }
            }
        )
    }

    if (showUnsavedDialog) {
        AppDialog(
            onDismiss = { showUnsavedDialog = false },
            title = stringResource(R.string.unsaved_title),
            message = stringResource(R.string.unsaved_message),
            iconRes = R.drawable.ic_save,
            actions = {
                TextButton(onClick = {
                    showUnsavedDialog = false
                    draftStore.clear(currentDraftKey)
                    onBack()
                }) {
                    Text(stringResource(R.string.discard))
                }
                if (!isUntitled) {
                    TextButton(onClick = {
                        showUnsavedDialog = false
                        saveAs(thenExit = true)
                    }) { Text(stringResource(R.string.save_as)) }
                }
                Button(
                    onClick = { saveCurrent(thenExit = true) },
                    shape = RoundedCornerShape(12.dp)
                ) { Text(stringResource(R.string.save)) }
            }
        )
    }

    if (showReadOnlyDialog) {
        AppDialog(
            onDismiss = { showReadOnlyDialog = false; readOnlyThenExit = false },
            title = stringResource(R.string.read_only_title),
            message = stringResource(
                if (!hasAccess && StorageAccess.canRequestAccess()) R.string.read_only_message
                else R.string.read_only_message_provider
            ),
            iconRes = R.drawable.ic_lock,
            iconBackground = MaterialTheme.colorScheme.errorContainer,
            iconTint = MaterialTheme.colorScheme.error,
            actions = {
                TextButton(onClick = { showReadOnlyDialog = false; readOnlyThenExit = false }) {
                    Text(stringResource(R.string.cancel))
                }
                if (!hasAccess && StorageAccess.canRequestAccess()) {
                    TextButton(onClick = {
                        showReadOnlyDialog = false
                        requestFileAccess()
                    }) { Text(stringResource(R.string.allow_access)) }
                }
                Button(
                    onClick = {
                        showReadOnlyDialog = false
                        saveAs(thenExit = readOnlyThenExit)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) { Text(stringResource(R.string.save_as)) }
            }
        )
    }

    if (showGithubCopyDialog) {
        AppDialog(
            onDismiss = { showGithubCopyDialog = false; githubCopyThenExit = false },
            title = stringResource(R.string.github_copy_title),
            message = stringResource(R.string.github_copy_message),
            iconRes = R.drawable.ic_github,
            actions = {
                TextButton(onClick = { showGithubCopyDialog = false; githubCopyThenExit = false }) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        showGithubCopyDialog = false
                        saveAs(thenExit = githubCopyThenExit)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) { Text(stringResource(R.string.save_copy)) }
            }
        )
    }

    if (showQuickAppearance) {
        ModalBottomSheet(
            onDismissRequest = {
                settingsRepo.fontSize = AppearanceManager.fontSize.value
                showQuickAppearance = false
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    stringResource(R.string.appearance),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                )
                Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        Triple("system", R.string.auto, R.drawable.ic_auto_mode),
                        Triple("light", R.string.light, R.drawable.ic_light_mode),
                        Triple("dark", R.string.dark, R.drawable.ic_dark_mode)
                    ).forEach { (mode, labelRes, iconRes) ->
                        val selected = AppearanceManager.themeMode.value == mode
                        Surface(
                            onClick = {
                                settingsRepo.themeMode = mode
                                ThemeManager.override.value = when (mode) {
                                    "dark" -> true
                                    "light" -> false
                                    else -> null
                                }
                                AppearanceManager.themeMode.value = mode
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(22.dp))
                                Text(stringResource(labelRes), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.font_size), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${AppearanceManager.fontSize.value} px",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = {
                            val next = (AppearanceManager.fontSize.value - 1).coerceIn(12, 24)
                            AppearanceManager.fontSize.value = next
                            settingsRepo.fontSize = next
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Text("−", fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        }
                    }
                    Slider(
                        value = AppearanceManager.fontSize.value.toFloat(),
                        onValueChange = {
                            val v = it.toInt().coerceIn(12, 24)
                            AppearanceManager.fontSize.value = v
                        },
                        onValueChangeFinished = {
                            settingsRepo.fontSize = AppearanceManager.fontSize.value
                        },
                        valueRange = 12f..24f,
                        steps = 5,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            val next = (AppearanceManager.fontSize.value + 1).coerceIn(12, 24)
                            AppearanceManager.fontSize.value = next
                            settingsRepo.fontSize = next
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Text("+", fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.example),
                            fontSize = AppearanceManager.fontSize.value.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Aa Bb Cc 123",
                            fontSize = AppearanceManager.fontSize.value.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        AppearanceManager.fontSize.value = 16
                        settingsRepo.fontSize = 16
                    }) { Text(stringResource(R.string.reset_default)) }
                    Button(
                        onClick = {
                            settingsRepo.fontSize = AppearanceManager.fontSize.value
                            showQuickAppearance = false
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(stringResource(R.string.close)) }
                }
            }
        }
    }

    if (showExtensionSheet && isUntitled) {
        ExtensionPickerSheet(
            currentExtension = extension,
            onSelect = { applyNewExtension(it) },
            onOther = {
                showExtensionSheet = false
                customExtensionInput = ""
                showCustomExtensionDialog = true
            },
            onDismiss = { showExtensionSheet = false }
        )
    }

    if (showCustomExtensionDialog) {
        val normalized = normalizeExtension(customExtensionInput)
        AppDialog(
            onDismiss = {
                showCustomExtensionDialog = false
                customExtensionInput = ""
            },
            title = stringResource(R.string.custom_extension_title),
            iconRes = R.drawable.ic_edit,
            content = {
                OutlinedTextField(
                    value = customExtensionInput,
                    onValueChange = { value ->
                        customExtensionInput = value.filter { ch ->
                            (ch.isLetterOrDigit() && ch.code < 128) || ch in "_-+"
                        }.take(12)
                    },
                    label = { Text(stringResource(R.string.custom_extension_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            },
            actions = {
                TextButton(onClick = {
                    showCustomExtensionDialog = false
                    customExtensionInput = ""
                }) { Text(stringResource(R.string.cancel)) }
                Button(
                    onClick = {
                        val ext = normalizeExtension(customExtensionInput) ?: return@Button
                        applyNewExtension(ext)
                        customExtensionInput = ""
                        showCustomExtensionDialog = false
                    },
                    enabled = normalized != null,
                    shape = RoundedCornerShape(12.dp)
                ) { Text(stringResource(R.string.ok)) }
            }
        )
    }

    if (showFullName) {
        AppDialog(
            onDismiss = { showFullName = false },
            title = currentName,
            actions = {
                Button(onClick = { showFullName = false }, shape = RoundedCornerShape(12.dp)) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

}

private data class ExtensionTileItem(
    val key: String,
    val label: String,
    val description: String,
    val custom: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExtensionPickerSheet(
    currentExtension: String,
    onSelect: (String) -> Unit,
    onOther: () -> Unit,
    onDismiss: () -> Unit
) {
    val textDesc = stringResource(R.string.extension_desc_text)
    val customDesc = stringResource(R.string.extension_desc_custom)
    val otherLabel = stringResource(R.string.extension_other)
    val common = listOf(
        "txt" to textDesc,
        "md" to "Markdown",
        "json" to "JSON",
        "xml" to "XML",
        "html" to "HTML",
        "css" to "CSS",
        "js" to "JavaScript",
        "py" to "Python",
        "sh" to "Shell",
        "yaml" to "YAML",
        "sql" to "SQL"
    )
    val commonKeys = common.map { it.first }.toSet()
    val items = common.map { (ext, desc) -> ExtensionTileItem(ext, ".$ext", desc) } +
        ExtensionTileItem("__other__", otherLabel, customDesc, custom = true)
    val isCustomSelected = currentExtension !in commonKeys

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(R.string.extension_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                stringResource(R.string.extension_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            items.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        val selected = if (item.custom) isCustomSelected else currentExtension == item.key
                        Surface(
                            onClick = {
                                if (item.custom) onOther() else onSelect(item.key)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    item.label,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (item.custom) 14.sp else 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    item.description,
                                    fontSize = 11.sp,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private fun normalizeExtension(raw: String): String? {
    val clean = raw.trim().trimStart('.').lowercase()
    return clean.takeIf { it.matches(Regex("[a-z0-9][a-z0-9_+-]{0,11}")) }
}

private fun mimeTypeForExtension(ext: String): String = when (ext.lowercase()) {
    "html", "htm" -> "text/html"
    "css", "scss", "less" -> "text/css"
    "js", "jsx", "mjs", "cjs" -> "application/javascript"
    "json" -> "application/json"
    "xml" -> "application/xml"
    "md", "markdown" -> "text/markdown"
    "yaml", "yml" -> "application/yaml"
    "toml" -> "application/toml"
    "csv" -> "text/csv"
    "sql" -> "application/sql"
    "sh", "bash", "zsh" -> "application/x-sh"
    "py" -> "text/x-python"
    "svg" -> "image/svg+xml"
    else -> "text/plain"
}


@Composable
private fun EditorAnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: androidx.compose.animation.EnterTransition,
    exit: androidx.compose.animation.ExitTransition,
    content: @Composable () -> Unit
) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = enter,
        exit = exit
    ) { content() }
}

@Composable
private fun EditorAnimatedVisibility(
    visibleState: MutableTransitionState<Boolean>,
    modifier: Modifier = Modifier,
    enter: androidx.compose.animation.EnterTransition,
    exit: androidx.compose.animation.ExitTransition,
    content: @Composable () -> Unit
) {
    androidx.compose.animation.AnimatedVisibility(
        visibleState = visibleState,
        modifier = modifier,
        enter = enter,
        exit = exit
    ) { content() }
}

@Composable
private fun FormatClickable(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = ripple(bounded = true, color = MaterialTheme.colorScheme.primary),
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun PillButton(label: String, selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    FormatClickable(selected = selected, onClick = onClick) { content() }
}

@Composable
private fun VerticalDivider() {
    androidx.compose.foundation.layout.Box(
        Modifier.width(1.dp).height(20.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    )
}

@Composable
private fun MenuRow(label: String, iconRes: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 15.sp)
        Icon(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun CompactIconButton(iconRes: Int, description: String, onClick: () -> Unit) {
    FormatClickable(
        selected = false,
        onClick = onClick,
        modifier = Modifier.size(36.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Icon(painterResource(iconRes), contentDescription = description, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun InlineSearchBar(
    findQuery: String,
    onFindQueryChange: (String) -> Unit,
    replaceQuery: String,
    onReplaceQueryChange: (String) -> Unit,
    replaceMode: Boolean,
    onToggleReplaceMode: () -> Unit,
    matchCount: Int,
    currentMatch: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onReplaceOne: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (replaceMode) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SearchField(
                            value = findQuery,
                            onValueChange = onFindQueryChange,
                            placeholder = stringResource(R.string.find),
                            modifier = Modifier.fillMaxWidth(),
                            textModifier = Modifier.focusRequester(focusRequester)
                        )
                        SearchField(
                            value = replaceQuery,
                            onValueChange = onReplaceQueryChange,
                            placeholder = stringResource(R.string.replace),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    // Icon sitting on the gap between the fields; closes replace mode.
                    Surface(
                        onClick = onToggleReplaceMode,
                        modifier = Modifier.size(26.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        shadowElevation = 2.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painterResource(R.drawable.ic_replace),
                                contentDescription = stringResource(R.string.replace),
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                SearchField(
                    value = findQuery,
                    onValueChange = onFindQueryChange,
                    placeholder = stringResource(R.string.find),
                    modifier = Modifier.fillMaxWidth(),
                    textModifier = Modifier.focusRequester(focusRequester)
                )
            }
            Box(Modifier.fillMaxWidth().height(34.dp)) {
                Row(
                    Modifier.align(Alignment.CenterStart),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (findQuery.isNotEmpty()) {
                        Text(
                            if (matchCount == 0) "0/0" else "${currentMatch + 1}/$matchCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    SmallIconButton(R.drawable.ic_chevron_up, stringResource(R.string.previous), enabled = matchCount > 0, onClick = onPrev)
                    SmallIconButton(R.drawable.ic_chevron_down, stringResource(R.string.next), enabled = matchCount > 0, onClick = onNext)
                }
                if (!replaceMode) {
                    Box(Modifier.align(Alignment.Center)) {
                        SmallIconButton(
                            R.drawable.ic_replace,
                            stringResource(R.string.replace),
                            onClick = onToggleReplaceMode
                        )
                    }
                }
                Row(
                    Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (replaceMode) {
                        FormatClickable(
                            selected = false,
                            onClick = onReplaceOne,
                            enabled = matchCount > 0,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                stringResource(R.string.replace_one),
                                fontSize = 12.sp,
                                color = if (matchCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                        FormatClickable(
                            selected = false,
                            onClick = onReplaceAll,
                            enabled = findQuery.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                stringResource(R.string.replace_all),
                                fontSize = 12.sp,
                                color = if (findQuery.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                    SmallIconButton(R.drawable.ic_close, stringResource(R.string.close), onClick = onClose)
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.height(38.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(19.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth().then(textModifier),
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@Composable
private fun SmallIconButton(
    iconRes: Int,
    description: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    FormatClickable(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.size(34.dp),
        enabled = enabled,
        contentPadding = PaddingValues(0.dp)
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = description,
            modifier = Modifier.size(18.dp),
            tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
    }
}
