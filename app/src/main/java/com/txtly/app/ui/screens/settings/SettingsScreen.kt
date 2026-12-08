package com.txtly.app.ui.screens.settings

import android.app.Activity
import com.txtly.app.TxtlyApplication

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.txtly.app.R
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.theme.AppearanceManager
import com.txtly.app.ui.theme.ThemeManager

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
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
            Text(stringResource(R.string.reader), style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.fix_diagrams))
                    Text(stringResource(R.string.fix_diagrams_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = fixDiagrams, onCheckedChange = { fixDiagrams = it; repo.fixDiagrams = it; AppearanceManager.fixDiagrams.value = it })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.render_math))
                    Text(stringResource(R.string.render_math_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = renderMath, onCheckedChange = { renderMath = it; repo.renderMath = it; AppearanceManager.renderMath.value = it })
            }
        }
    }
}
