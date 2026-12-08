package com.txtly.app.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

object SyntaxHighlighter {

    private val keywordColor = Color(0xFF1976D2)
    private val stringColor = Color(0xFF2E7D32)
    private val commentColor = Color(0xFF757575)
    private val numberColor = Color(0xFFEF6C00)
    private val typeColor = Color(0xFF6A1B9A)

    private val keywords = setOf(
        "abstract", "as", "break", "case", "catch", "class", "const", "continue", "default",
        "do", "else", "enum", "extends", "final", "finally", "for", "function", "if",
        "implements", "import", "in", "interface", "is", "let", "new", "null", "package",
        "private", "protected", "public", "return", "static", "super", "switch", "this",
        "throw", "throws", "try", "val", "var", "void", "while", "fun", "def", "lambda",
        "async", "await", "yield", "from", "with", "pass", "elif", "except", "raise",
        "using", "namespace", "struct", "trait", "match", "where", "when", "object",
        "companion", "data", "sealed", "suspend", "override", "open", "lateinit", "by",
        "true", "false", "None", "True", "False"
    )

    private val types = setOf(
        "int", "long", "short", "byte", "float", "double", "boolean", "char", "string",
        "String", "Int", "Long", "Float", "Double", "Boolean", "Char", "List", "Map",
        "Set", "Array", "Any", "Unit", "Nothing", "Object", "void"
    )

    fun highlight(text: String, extension: String): AnnotatedString {
        if (extension in setOf("txt", "md", "yml", "yaml", "json", "xml", "html", "css")) {
            // minimal highlighting for markup/json
        }
        return buildAnnotatedString {
            var i = 0
            val n = text.length
            while (i < n) {
                val c = text[i]
                // line comments
                if (c == '/' && i + 1 < n && text[i + 1] == '/') {
                    val end = text.indexOf('\n', i).let { if (it == -1) n else it }
                    withStyle(SpanStyle(color = commentColor)) { append(text.substring(i, end)) }
                    i = end
                    continue
                }
                if (c == '#' && (i == 0 || text[i - 1] == '\n' || text[i - 1].isWhitespace())) {
                    val end = text.indexOf('\n', i).let { if (it == -1) n else it }
                    withStyle(SpanStyle(color = commentColor)) { append(text.substring(i, end)) }
                    i = end
                    continue
                }
                // block comments /* */
                if (c == '/' && i + 1 < n && text[i + 1] == '*') {
                    val end = text.indexOf("*/", i + 2).let { if (it == -1) n else it + 2 }
                    withStyle(SpanStyle(color = commentColor)) { append(text.substring(i, end)) }
                    i = end
                    continue
                }
                // strings
                if (c == '"' || c == '\'' || c == '`') {
                    val quote = c
                    var j = i + 1
                    while (j < n) {
                        if (text[j] == '\\') { j += 2; continue }
                        if (text[j] == quote) { j++; break }
                        j++
                    }
                    withStyle(SpanStyle(color = stringColor)) { append(text.substring(i, j.coerceAtMost(n))) }
                    i = j.coerceAtMost(n)
                    continue
                }
                // numbers
                if (c.isDigit()) {
                    var j = i
                    while (j < n && (text[j].isDigit() || text[j] == '.' || text[j] == 'x' || text[j] in 'a'..'f' || text[j] in 'A'..'F')) j++
                    withStyle(SpanStyle(color = numberColor)) { append(text.substring(i, j)) }
                    i = j
                    continue
                }
                // identifiers / keywords
                if (c.isLetter() || c == '_') {
                    var j = i
                    while (j < n && (text[j].isLetterOrDigit() || text[j] == '_')) j++
                    val word = text.substring(i, j)
                    val color = when {
                        word in keywords -> keywordColor
                        word in types -> typeColor
                        else -> null
                    }
                    if (color != null) {
                        withStyle(SpanStyle(color = color, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)) {
                            append(word)
                        }
                    } else {
                        append(word)
                    }
                    i = j
                    continue
                }
                append(c)
                i++
            }
        }
    }
}
