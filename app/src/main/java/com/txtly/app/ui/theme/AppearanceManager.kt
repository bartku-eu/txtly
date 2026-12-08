package com.txtly.app.ui.theme

import androidx.compose.runtime.mutableStateOf

object AppearanceManager {
    val themeMode = mutableStateOf("system")
    val fontSize = mutableStateOf(16)
    val fixDiagrams = mutableStateOf(true)
    val renderMath = mutableStateOf(true)
}
