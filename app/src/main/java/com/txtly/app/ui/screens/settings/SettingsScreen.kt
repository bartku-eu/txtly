package com.txtly.app.ui.screens.settings

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.txtly.app.TxtlyApplication

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.txtly.app.BuildConfig
import com.txtly.app.R
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.theme.AppearanceManager
import com.txtly.app.ui.theme.ThemeManager
import com.txtly.app.util.StorageAccess
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    var themeMode by remember { mutableStateOf(repo.themeMode) }
    var fontSize by remember { mutableStateOf(repo.fontSize) }
    var fixDiagrams by remember { mutableStateOf(repo.fixDiagrams) }
    var renderMath by remember { mutableStateOf(repo.renderMath) }
    var language by remember { mutableStateOf(repo.language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var hasAccess by remember { mutableStateOf(StorageAccess.hasAccess(context)) }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { hasAccess = StorageAccess.hasAccess(context) }

    fun requestAccess() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                if (!StorageAccess.openAllFilesSettings(context)) {
                    scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.access_not_possible)) }
                }
            }
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.P ->
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            else -> scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.access_not_possible)) }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAccess = StorageAccess.hasAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
                TopAppBar(
                    title = { Text(stringResource(R.string.settings_title)) },
                    modifier = Modifier.statusBarsPadding(),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back))
                        }
                    }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("system" to stringResource(R.string.auto), "light" to stringResource(R.string.light), "dark" to stringResource(R.string.dark)).forEach { (mode, label) ->
                    androidx.compose.material3.FilterChip(
                        selected = themeMode == mode,
                        onClick = {
                            themeMode = mode
                            repo.themeMode = mode
                            ThemeManager.override.value = when (mode) { "dark" -> true; "light" -> false; else -> null }
                            AppearanceManager.themeMode.value = mode
                        },
                        label = { Text(label) }
                    )
                }
            }
            Text(stringResource(R.string.font_size_value, fontSize), style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = fontSize.toFloat(),
                onValueChange = { fontSize = it.toInt() },
                onValueChangeFinished = { repo.fontSize = fontSize; AppearanceManager.fontSize.value = fontSize },
                valueRange = 12f..24f,
                steps = 5
            )
            Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("en" to stringResource(R.string.english), "pl" to stringResource(R.string.polish)).forEach { (code, label) ->
                    androidx.compose.material3.FilterChip(
                        selected = language == code,
                        onClick = {
                            language = code
                            repo.language = code
                            (context as? Activity)?.let { act ->
                                act.recreate()
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }
            Text(stringResource(R.string.file_access), style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (hasAccess) R.string.file_access_full else R.string.file_access_read_only),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { requestAccess() }) { Text(stringResource(R.string.manage_access)) }
            }
            Text(stringResource(R.string.reader), style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                tonalElevation = 1.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(stringResource(R.string.fix_diagrams))
                            Text(stringResource(R.string.fix_diagrams_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = fixDiagrams, onCheckedChange = { fixDiagrams = it; repo.fixDiagrams = it; AppearanceManager.fixDiagrams.value = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(stringResource(R.string.render_math))
                            Text(stringResource(R.string.render_math_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = renderMath, onCheckedChange = { renderMath = it; repo.renderMath = it; AppearanceManager.renderMath.value = it })
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                tonalElevation = 1.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.about_studio), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        AboutIcon(R.drawable.ic_author_home, stringResource(R.string.author_website)) {
                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.not_available_now)) }
                        }
                        AboutIcon(R.drawable.ic_facebook, stringResource(R.string.facebook)) {
                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.not_available_now)) }
                        }
                        AboutIcon(R.drawable.ic_x, stringResource(R.string.twitter_x)) {
                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.not_available_now)) }
                        }
                        AboutIcon(R.drawable.ic_github, stringResource(R.string.github)) {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/baciany")))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.copyright), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text(
                stringResource(R.string.build_line, BuildConfig.BUILD_ID, BuildConfig.PHASE),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun AboutIcon(iconRes: Int, description: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
    ) {
        Icon(painterResource(iconRes), contentDescription = description, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}
