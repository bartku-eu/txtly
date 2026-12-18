package com.txtly.app.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

object SyntaxHighlighter {

    private data class Palette(
        val keyword: Color,
        val string: Color,
        val comment: Color,
        val number: Color,
        val type: Color,
        val tag: Color,
        val attr: Color,
        val heading: Color,
        val link: Color,
        val punctuation: Color
    )

    private val LightPalette = Palette(
        keyword = Color(0xFF1976D2),
        string = Color(0xFF2E7D32),
        comment = Color(0xFF757575),
        number = Color(0xFFEF6C00),
        type = Color(0xFF6A1B9A),
        tag = Color(0xFF1565C0),
        attr = Color(0xFF8E24AA),
        heading = Color(0xFF0D47A1),
        link = Color(0xFF1976D2),
        punctuation = Color(0xFF44546A)
    )

    private val DarkPalette = Palette(
        keyword = Color(0xFF82B1FF),
        string = Color(0xFFA5D6A7),
        comment = Color(0xFF8B9BB0),
        number = Color(0xFFFFB74D),
        type = Color(0xFFCE93D8),
        tag = Color(0xFF82B1FF),
        attr = Color(0xFFCE93D8),
        heading = Color(0xFF90CAF9),
        link = Color(0xFF64B5F6),
        punctuation = Color(0xFFA9B8CC)
    )

    private val plainExtensions = setOf("", "txt", "log")
    private val markdownExtensions = setOf("md", "markdown")
    private val jsonExtensions = setOf("json", "jsonc", "ndjson")
    private val markupExtensions = setOf("xml", "html", "htm", "xhtml", "svg", "vue", "svelte")
    private val cssExtensions = setOf("css", "scss", "less")
    private val hashCommentExtensions = setOf(
        "py", "sh", "bash", "zsh", "ksh", "fish", "yaml", "yml", "toml",
        "ini", "cfg", "conf", "properties", "env", "rb", "pl", "r"
    )
    private val dashCommentExtensions = setOf("sql", "lua")
    private val noSlashCommentExtensions = setOf("bat", "cmd", "ps1")

    private val keywords = setOf(
        "abstract", "as", "break", "case", "catch", "class", "const", "continue", "default",
        "do", "else", "enum", "extends", "final", "finally", "for", "function", "if",
        "implements", "import", "in", "interface", "is", "let", "new", "null", "package",
        "private", "protected", "public", "return", "static", "super", "switch", "this",
        "throw", "throws", "try", "val", "var", "void", "while", "fun", "def", "lambda",
        "async", "await", "yield", "from", "with", "pass", "elif", "except", "raise",
        "using", "namespace", "struct", "trait", "match", "where", "when", "object",
        "companion", "data", "sealed", "suspend", "override", "open", "lateinit", "by",
        "true", "false", "None", "True", "False", "and", "or", "not", "select", "insert",
        "update", "delete", "create", "table", "into", "values", "where", "order", "group"
    )

    private val types = setOf(
        "int", "long", "short", "byte", "float", "double", "boolean", "char", "string",
        "String", "Int", "Long", "Float", "Double", "Boolean", "Char", "List", "Map",
        "Set", "Array", "Any", "Unit", "Nothing", "Object", "void"
    )

    fun highlight(text: String, extension: String, darkTheme: Boolean = false): AnnotatedString {
        if (text.isEmpty()) return AnnotatedString("")
        val ext = extension.lowercase()
        val palette = if (darkTheme) DarkPalette else LightPalette
        return when {
            ext in plainExtensions -> AnnotatedString(text)
            ext in markdownExtensions -> highlightMarkdown(text, palette)
            ext in jsonExtensions -> highlightJson(text, palette)
            ext in markupExtensions -> highlightMarkup(text, palette)
            ext in cssExtensions -> highlightCss(text, palette)
            else -> highlightCode(text, ext, palette)
        }
    }

    private fun highlightCode(text: String, extension: String, p: Palette): AnnotatedString =
        buildAnnotatedString {
            val slashComments = extension !in hashCommentExtensions &&
                extension !in dashCommentExtensions &&
                extension !in noSlashCommentExtensions
            val hashComments = extension in hashCommentExtensions
            val dashComments = extension in dashCommentExtensions
            var i = 0
            val n = text.length
            while (i < n) {
                val c = text[i]
                if (slashComments && c == '/' && i + 1 < n && text[i + 1] == '/') {
                    val end = text.indexOf('\n', i).let { if (it == -1) n else it }
                    withStyle(SpanStyle(color = p.comment)) { append(text.substring(i, end)) }
                    i = end
                } else if (slashComments && c == '/' && i + 1 < n && text[i + 1] == '*') {
                    val close = text.indexOf("*/", i + 2)
                    val end = if (close == -1) n else close + 2
                    withStyle(SpanStyle(color = p.comment)) { append(text.substring(i, end)) }
                    i = end
                } else if (hashComments && c == '#') {
                    val end = text.indexOf('\n', i).let { if (it == -1) n else it }
                    withStyle(SpanStyle(color = p.comment)) { append(text.substring(i, end)) }
                    i = end
                } else if (dashComments && c == '-' && i + 1 < n && text[i + 1] == '-') {
                    val end = text.indexOf('\n', i).let { if (it == -1) n else it }
                    withStyle(SpanStyle(color = p.comment)) { append(text.substring(i, end)) }
                    i = end
                } else if (c == '"' || c == '\'' || c == '`') {
                    val quote = c
                    var j = i + 1
                    while (j < n) {
                        if (text[j] == '\\') { j += 2; continue }
                        if (text[j] == quote) { j++; break }
                        j++
                    }
                    val end = j.coerceAtMost(n)
                    withStyle(SpanStyle(color = p.string)) { append(text.substring(i, end)) }
                    i = end
                } else if (c.isDigit()) {
                    var j = i
                    while (j < n && (text[j].isDigit() || text[j] == '.' || text[j] == 'x' ||
                            text[j] in 'a'..'f' || text[j] in 'A'..'F')) j++
                    withStyle(SpanStyle(color = p.number)) { append(text.substring(i, j)) }
                    i = j
                } else if (c.isLetter() || c == '_') {
                    var j = i
                    while (j < n && (text[j].isLetterOrDigit() || text[j] == '_')) j++
                    val word = text.substring(i, j)
                    val color = when {
                        word in keywords -> p.keyword
                        word in types -> p.type
                        else -> null
                    }
                    if (color != null) {
                        withStyle(SpanStyle(color = color, fontWeight = FontWeight.Medium)) {
                            append(word)
                        }
                    } else {
                        append(word)
                    }
                    i = j
                } else {
                    append(c)
                    i++
                }
            }
        }

    private fun highlightMarkdown(text: String, p: Palette): AnnotatedString = buildAnnotatedString {
        var inFence = false
        var start = 0
        val n = text.length
        while (start <= n) {
            val nl = text.indexOf('\n', start)
            val end = if (nl == -1) n else nl
            val line = text.substring(start, end)
            val trimmed = line.trimStart()
            val indentLen = line.length - trimmed.length
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                withStyle(SpanStyle(color = p.comment)) { append(line) }
                inFence = !inFence
            } else if (inFence) {
                withStyle(SpanStyle(color = p.string)) { append(line) }
            } else if (trimmed.startsWith("#")) {
                val hashes = trimmed.takeWhile { it == '#' }.length
                if (hashes in 1..6 && (hashes == trimmed.length ||
                        trimmed[hashes] == ' ' || trimmed[hashes] == '\t')) {
                    withStyle(SpanStyle(color = p.heading, fontWeight = FontWeight.Bold)) { append(line) }
                } else {
                    append(highlightMarkdownInline(line, p))
                }
            } else if (trimmed.startsWith(">")) {
                withStyle(SpanStyle(color = p.comment)) { append(line) }
            } else {
                val markerLen = listMarkerLength(trimmed)
                if (markerLen > 0) {
                    append(line.substring(0, indentLen))
                    withStyle(SpanStyle(color = p.keyword, fontWeight = FontWeight.Bold)) {
                        append(trimmed.substring(0, markerLen))
                    }
                    append(highlightMarkdownInline(trimmed.substring(markerLen), p))
                } else if (trimmed.startsWith("---") || trimmed.startsWith("***") || trimmed.startsWith("___")) {
                    withStyle(SpanStyle(color = p.comment)) { append(line) }
                } else {
                    append(highlightMarkdownInline(line, p))
                }
            }
            if (nl == -1) break
            append('\n')
            start = end + 1
        }
    }

    private fun listMarkerLength(s: String): Int {
        if (s.isEmpty()) return 0
        if ((s[0] == '-' || s[0] == '*' || s[0] == '+') && s.length > 1 && s[1] == ' ') return 2
        var i = 0
        while (i < s.length && s[i].isDigit()) i++
        if (i in 1..4 && i + 1 < s.length && (s[i] == '.' || s[i] == ')') && s[i + 1] == ' ') return i + 2
        return 0
    }

    private fun highlightMarkdownInline(text: String, p: Palette): AnnotatedString = buildAnnotatedString {
        var i = 0
        val n = text.length
        while (i < n) {
            val c = text[i]
            if (c == '`') {
                val end = text.indexOf('`', i + 1)
                if (end == -1) {
                    append(c); i++
                } else {
                    withStyle(SpanStyle(color = p.string)) { append(text.substring(i, end + 1)) }
                    i = end + 1
                }
            } else if (c == '!' && i + 1 < n && text[i + 1] == '[') {
                val close = text.indexOf(']', i + 2)
                val endParen = if (close != -1 && close + 1 < n && text[close + 1] == '(') {
                    text.indexOf(')', close + 2)
                } else -1
                if (close != -1 && endParen != -1) {
                    append("![")
                    withStyle(SpanStyle(color = p.link)) { append(text.substring(i + 2, close)) }
                    append("](")
                    withStyle(SpanStyle(color = p.string)) { append(text.substring(close + 2, endParen)) }
                    append(')')
                    i = endParen + 1
                } else {
                    append(c); i++
                }
            } else if (c == '[') {
                val close = text.indexOf(']', i + 1)
                val endParen = if (close != -1 && close + 1 < n && text[close + 1] == '(') {
                    text.indexOf(')', close + 2)
                } else -1
                if (close != -1 && endParen != -1) {
                    append('[')
                    withStyle(SpanStyle(color = p.link)) { append(text.substring(i + 1, close)) }
                    append("](")
                    withStyle(SpanStyle(color = p.string)) { append(text.substring(close + 2, endParen)) }
                    append(')')
                    i = endParen + 1
                } else {
                    append(c); i++
                }
            } else if ((c == '*' || c == '_') && i + 1 < n && text[i + 1] == c) {
                val marker = "$c$c"
                val end = text.indexOf(marker, i + 2)
                if (end != -1) {
                    withStyle(SpanStyle(color = p.keyword, fontWeight = FontWeight.Bold)) {
                        append(text.substring(i, end + 2))
                    }
                    i = end + 2
                } else {
                    append(c); i++
                }
            } else if (c == '*' || c == '_') {
                val end = text.indexOf(c, i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(color = p.type, fontStyle = FontStyle.Italic)) {
                        append(text.substring(i, end + 1))
                    }
                    i = end + 1
                } else {
                    append(c); i++
                }
            } else if (c == '~' && i + 1 < n && text[i + 1] == '~') {
                val end = text.indexOf("~~", i + 2)
                if (end != -1) {
                    withStyle(SpanStyle(color = p.comment)) { append(text.substring(i, end + 2)) }
                    i = end + 2
                } else {
                    append(c); i++
                }
            } else {
                append(c); i++
            }
        }
    }

    private fun highlightJson(text: String, p: Palette): AnnotatedString = buildAnnotatedString {
        var i = 0
        val n = text.length
        while (i < n) {
            val c = text[i]
            if (c == '/' && i + 1 < n && text[i + 1] == '/') {
                val end = text.indexOf('\n', i).let { if (it == -1) n else it }
                withStyle(SpanStyle(color = p.comment)) { append(text.substring(i, end)) }
                i = end
            } else if (c == '/' && i + 1 < n && text[i + 1] == '*') {
                val close = text.indexOf("*/", i + 2)
                val end = if (close == -1) n else close + 2
                withStyle(SpanStyle(color = p.comment)) { append(text.substring(i, end)) }
                i = end
            } else if (c == '"') {
                var j = i + 1
                while (j < n) {
                    if (text[j] == '\\') { j += 2; continue }
                    if (text[j] == '"') { j++; break }
                    j++
                }
                val end = j.coerceAtMost(n)
                var k = end
                while (k < n && text[k].isWhitespace()) k++
                val isKey = k < n && text[k] == ':'
                withStyle(
                    SpanStyle(
                        color = if (isKey) p.keyword else p.string,
                        fontWeight = if (isKey) FontWeight.Medium else FontWeight.Normal
                    )
                ) { append(text.substring(i, end)) }
                i = end
            } else if ((c == '-' && i + 1 < n && text[i + 1].isDigit()) || c.isDigit()) {
                var j = i
                if (text[j] == '-') j++
                while (j < n && (text[j].isDigit() || text[j] in ".eE+-")) j++
                withStyle(SpanStyle(color = p.number)) { append(text.substring(i, j)) }
                i = j
            } else if (c.isLetter()) {
                var j = i
                while (j < n && (text[j].isLetterOrDigit() || text[j] == '_')) j++
                val word = text.substring(i, j)
                if (word == "true" || word == "false" || word == "null") {
                    withStyle(SpanStyle(color = p.keyword, fontWeight = FontWeight.Medium)) { append(word) }
                } else {
                    append(word)
                }
                i = j
            } else if (c in "{}[]:,") {
                withStyle(SpanStyle(color = p.punctuation)) { append(c) }
                i++
            } else {
                append(c); i++
            }
        }
    }

    private fun highlightMarkup(text: String, p: Palette): AnnotatedString = buildAnnotatedString {
        var i = 0
        val n = text.length
        while (i < n) {
            val c = text[i]
            if (text.startsWith("<!--", i)) {
                val close = text.indexOf("-->", i + 4)
                val end = if (close == -1) n else close + 3
                withStyle(SpanStyle(color = p.comment)) { append(text.substring(i, end)) }
                i = end
            } else if (c == '<') {
                val close = text.indexOf('>', i + 1)
                if (close == -1) {
                    append(text.substring(i))
                    i = n
                } else {
                    appendMarkupTag(text, i, close, p)
                    i = close + 1
                }
            } else if (c == '&') {
                val semi = text.indexOf(';', i + 1)
                if (semi > i && semi <= i + 12) {
                    withStyle(SpanStyle(color = p.number)) { append(text.substring(i, semi + 1)) }
                    i = semi + 1
                } else {
                    append(c); i++
                }
            } else {
                append(c); i++
            }
        }
    }

    private fun AnnotatedString.Builder.appendMarkupTag(
        text: String,
        start: Int,
        close: Int,
        p: Palette
    ) {
        withStyle(SpanStyle(color = p.punctuation)) { append('<') }
        var i = start + 1
        val prefix = if (i < close) text[i] else '\u0000'
        val isDeclaration = prefix == '!' || prefix == '?'
        if (prefix == '/' || prefix == '?' || prefix == '!') {
            withStyle(SpanStyle(color = p.punctuation)) { append(prefix) }
            i++
        }
        val nameStart = i
        while (i < close && (text[i].isLetterOrDigit() || text[i] == ':' ||
                text[i] == '_' || text[i] == '-')) i++
        if (i > nameStart) {
            withStyle(
                SpanStyle(
                    color = if (isDeclaration) p.keyword else p.tag,
                    fontWeight = FontWeight.Medium
                )
            ) { append(text.substring(nameStart, i)) }
        }
        while (i < close) {
            val c = text[i]
            when {
                c.isWhitespace() -> { append(c); i++ }
                c == '"' || c == '\'' -> {
                    val quote = c
                    var j = i + 1
                    while (j < close && text[j] != quote) j++
                    if (j < close) j++
                    withStyle(SpanStyle(color = p.string)) { append(text.substring(i, j)) }
                    i = j
                }
                c == '=' || c == '/' || c == '?' -> {
                    withStyle(SpanStyle(color = p.punctuation)) { append(c) }
                    i++
                }
                c.isLetter() || c == '_' || c == ':' || c == '-' || c == '@' -> {
                    val attrStart = i
                    while (i < close && (text[i].isLetterOrDigit() || text[i] == '_' ||
                            text[i] == ':' || text[i] == '-' || text[i] == '@' || text[i] == '.')) i++
                    withStyle(SpanStyle(color = p.attr)) { append(text.substring(attrStart, i)) }
                }
                else -> { append(c); i++ }
            }
        }
        if (close < text.length) {
            withStyle(SpanStyle(color = p.punctuation)) { append(text[close]) }
        }
    }

    private fun highlightCss(text: String, p: Palette): AnnotatedString = buildAnnotatedString {
        var i = 0
        val n = text.length
        var inBlock = false
        var inValue = false
        while (i < n) {
            val c = text[i]
            when {
                c == '/' && i + 1 < n && text[i + 1] == '*' -> {
                    val close = text.indexOf("*/", i + 2)
                    val end = if (close == -1) n else close + 2
                    withStyle(SpanStyle(color = p.comment)) { append(text.substring(i, end)) }
                    i = end
                }
                c == '"' || c == '\'' -> {
                    val quote = c
                    var j = i + 1
                    while (j < n) {
                        if (text[j] == '\\') { j += 2; continue }
                        if (text[j] == quote) { j++; break }
                        j++
                    }
                    val end = j.coerceAtMost(n)
                    withStyle(SpanStyle(color = p.string)) { append(text.substring(i, end)) }
                    i = end
                }
                c == '@' -> {
                    var j = i + 1
                    while (j < n && (text[j].isLetterOrDigit() || text[j] == '-' || text[j] == '_')) j++
                    withStyle(SpanStyle(color = p.keyword, fontWeight = FontWeight.Medium)) {
                        append(text.substring(i, j))
                    }
                    i = j
                }
                c == '#' -> {
                    var j = i + 1
                    while (j < n && text[j].isLetterOrDigit()) j++
                    if (j > i + 1) {
                        withStyle(SpanStyle(color = p.number)) { append(text.substring(i, j)) }
                        i = j
                    } else {
                        append(c); i++
                    }
                }
                c.isDigit() || (c == '.' && i + 1 < n && text[i + 1].isDigit()) -> {
                    var j = i
                    while (j < n && (text[j].isDigit() || text[j] == '.' || text[j] == '%')) j++
                    while (j < n && text[j].isLetter()) j++
                    withStyle(SpanStyle(color = p.number)) { append(text.substring(i, j)) }
                    i = j
                }
                c.isLetter() || c == '_' || c == '-' -> {
                    var j = i
                    while (j < n && (text[j].isLetterOrDigit() || text[j] == '_' || text[j] == '-')) j++
                    val word = text.substring(i, j)
                    val color = when {
                        !inBlock -> p.tag
                        !inValue -> p.attr
                        else -> null
                    }
                    if (color != null) {
                        withStyle(SpanStyle(color = color, fontWeight = if (!inBlock) FontWeight.Medium else FontWeight.Normal)) {
                            append(word)
                        }
                    } else {
                        append(word)
                    }
                    i = j
                }
                c == '!' -> {
                    var j = i + 1
                    while (j < n && text[j].isLetter()) j++
                    if (j > i + 1) {
                        withStyle(SpanStyle(color = p.keyword, fontWeight = FontWeight.Medium)) {
                            append(text.substring(i, j))
                        }
                        i = j
                    } else {
                        append(c); i++
                    }
                }
                c == '{' -> {
                    inBlock = true
                    inValue = false
                    withStyle(SpanStyle(color = p.punctuation)) { append(c) }
                    i++
                }
                c == '}' -> {
                    inBlock = false
                    inValue = false
                    withStyle(SpanStyle(color = p.punctuation)) { append(c) }
                    i++
                }
                c == ':' -> {
                    if (inBlock && !inValue) inValue = true
                    withStyle(SpanStyle(color = p.punctuation)) { append(c) }
                    i++
                }
                c == ';' -> {
                    inValue = false
                    withStyle(SpanStyle(color = p.punctuation)) { append(c) }
                    i++
                }
                else -> {
                    append(c); i++
                }
            }
        }
    }
}
