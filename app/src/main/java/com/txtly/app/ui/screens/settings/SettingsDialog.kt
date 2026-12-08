package com.txtly.app.ui.screens.settings

import android.app.Activity
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.txtly.app.R
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.theme.ThemeManager
import com.txtly.app.TxtlyApplication

@Composable
fun SettingsDialog(
    onDismiss: () -> Unit,
    settingsRepo: SettingsRepository
) {
    val context = LocalContext.current
    var themeMode by remember { mutableStateOf(settingsRepo.themeMode) }
    var language by remember { mutableStateOf(settingsRepo.language) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_title)) },
        text = {
            Column {
                Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
                listOf("system" to stringResource(R.string.system), "light" to stringResource(R.string.light), "dark" to stringResource(R.string.dark)).forEach { (mode, label) ->
                    RowItem(label, selected = themeMode == mode) {
                        themeMode = mode
                        settingsRepo.themeMode = mode
                        ThemeManager.override.value = when (mode) {
                            "dark" -> true
                            "light" -> false
                            else -> null
                        }
                    }
                }
                Spacer16()
                Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
                listOf("en" to stringResource(R.string.english), "pl" to stringResource(R.string.polish)).forEach { (code, label) ->
                    RowItem(label, selected = language == code) {
                        language = code
                        settingsRepo.language = code
                        (context as? Activity)?.let { act ->
                            act.recreate()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}

@Composable
private fun RowItem(label: String, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        modifier = androidx.compose.ui.Modifier.fillMaxWidth()
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, modifier = androidx.compose.ui.Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun Spacer16() {
    androidx.compose.foundation.layout.Spacer(
        modifier = androidx.compose.ui.Modifier.height(16.dp)
    )
}
