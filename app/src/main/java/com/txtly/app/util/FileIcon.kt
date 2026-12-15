package com.txtly.app.util

import androidx.compose.ui.graphics.Color
import com.txtly.app.R

data class FileIconSpec(val iconRes: Int, val color: Color)

object FileIcon {
    private val scriptExtensions = setOf(
        "sh", "bash", "zsh", "ksh", "fish", "bat", "cmd", "ps1", "js", "ts"
    )
    private val codeExtensions = setOf(
        "kt", "kts", "java", "cs", "php", "c", "cpp", "cc", "h", "hpp",
        "go", "rs", "rb", "swift", "dart", "lua", "pl", "r", "sql", "vue", "svelte"
    )
    private val markupExtensions = setOf("html", "htm", "xhtml", "xml", "svg")
    private val configExtensions = setOf("yml", "yaml", "toml", "ini", "conf", "cfg", "properties", "env")

    fun specFor(name: String, isDirectory: Boolean): FileIconSpec {
        if (isDirectory) return FileIconSpec(R.drawable.ic_folder, Color(0xFFFB8C00))
        val ext = name.substringAfterLast('.', "").lowercase()
        return when {
            ext == "md" || ext == "markdown" ->
                FileIconSpec(R.drawable.ic_markdown, Color(0xFFAB47BC))
            ext == "py" ->
                FileIconSpec(R.drawable.ic_python, Color(0xFF42A5F5))
            ext in scriptExtensions ->
                FileIconSpec(R.drawable.ic_terminal, Color(0xFF78909C))
            ext == "json" ->
                FileIconSpec(R.drawable.ic_braces, Color(0xFF43A047))
            ext in markupExtensions ->
                FileIconSpec(R.drawable.ic_code, Color(0xFFFB8C00))
            ext == "css" || ext == "scss" || ext == "sass" || ext == "less" ->
                FileIconSpec(R.drawable.ic_css, Color(0xFF29B6F6))
            ext in codeExtensions ->
                FileIconSpec(R.drawable.ic_code, Color(0xFF5C6BC0))
            ext in configExtensions ->
                FileIconSpec(R.drawable.ic_text, Color(0xFF26A69A))
            ext == "txt" || ext == "log" ->
                FileIconSpec(R.drawable.ic_text, Color(0xFF78909C))
            else ->
                FileIconSpec(R.drawable.ic_file, Color(0xFF90A4AE))
        }
    }

    fun tintFor(name: String, isDirectory: Boolean): Color = specFor(name, isDirectory).color
}
