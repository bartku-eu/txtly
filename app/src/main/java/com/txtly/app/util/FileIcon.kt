package com.txtly.app.util

import androidx.compose.ui.graphics.Color
import com.txtly.app.ui.theme.TxtlyPrimary

object FileIcon {
    fun tintFor(name: String, isDirectory: Boolean): Color {
        if (isDirectory) return Color(0xFFFFB74D)
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "md", "markdown" -> Color(0xFFB39DDB)
            "html", "htm" -> Color(0xFFFF8A65)
            "css" -> Color(0xFF4FC3F7)
            "js", "ts" -> Color(0xFFFFD54F)
            "json" -> Color(0xFF81C784)
            "xml" -> Color(0xFF90A4AE)
            "kt", "java", "cs", "py", "php" -> Color(0xFF7986CB)
            "yml", "yaml" -> Color(0xFF4DB6AC)
            "txt" -> Color(0xFFE0E0E0)
            else -> Color(0xFFB0BEC5)
        }
    }
}
