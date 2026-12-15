package com.txtly.app.ui.screens.editor

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txtly.app.R
import com.txtly.app.ui.theme.AppearanceManager

private val DiagramFont = FontFamily(Font(R.font.dejavu_sans_mono))

@Composable
fun MarkdownPreview(text: String, modifier: Modifier = Modifier, searchQuery: String = "") {
    val blocks = rememberBlocks(text)
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> 26.sp
                        2 -> 22.sp
                        3 -> 19.sp
                        else -> 17.sp
                    }
                    val inline = rememberInline(
                        text = block.text,
                        fontSize = size,
                        color = MaterialTheme.colorScheme.onSurface,
                        searchQuery = searchQuery
                    )
                    Text(
                        inline.annotated,
                        inlineContent = inline.content,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = size),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (block.level == 1) {
                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                is MdBlock.Paragraph -> {
                    val fontSize = AppearanceManager.fontSize.value.sp
                    val inline = rememberInline(
                        text = block.text,
                        fontSize = fontSize,
                        color = MaterialTheme.colorScheme.onSurface,
                        searchQuery = searchQuery
                    )
                    Text(
                        inline.annotated,
                        inlineContent = inline.content,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = fontSize),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                is MdBlock.Bullet -> {
                    val fontSize = AppearanceManager.fontSize.value.sp
                    val inline = rememberInline(
                        text = block.text,
                        fontSize = fontSize,
                        color = MaterialTheme.colorScheme.onSurface,
                        searchQuery = searchQuery
                    )
                    Row {
                        Text("•  ", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            inline.annotated,
                            inlineContent = inline.content,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = fontSize),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                is MdBlock.Numbered -> {
                    val fontSize = AppearanceManager.fontSize.value.sp
                    val inline = rememberInline(
                        text = block.text,
                        fontSize = fontSize,
                        color = MaterialTheme.colorScheme.onSurface,
                        searchQuery = searchQuery
                    )
                    Row {
                        Text("${block.number}.  ", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            inline.annotated,
                            inlineContent = inline.content,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = fontSize),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                is MdBlock.CodeBlock -> CodeBlockView(block.text)
                is MdBlock.MathBlock -> MathBlockView(block.latex)
                is MdBlock.Spacer -> Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun CodeBlockView(code: String) {
    val color = MaterialTheme.colorScheme.onSurface
    if (AppearanceManager.fixDiagrams.value) {
        // Diagrams must never wrap and every glyph must share the same advance width,
        // hence the bundled monospace font with full box-drawing/arrow coverage.
        Box(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(8.dp)
        ) {
            Text(
                code,
                fontFamily = DiagramFont,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                softWrap = false,
                color = color
            )
        }
    } else {
        Text(
            code,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            color = color,
            modifier = Modifier.padding(8.dp)
        )
    }
}

@Composable
private fun MathBlockView(latex: String) {
    val density = LocalDensity.current
    val color = MaterialTheme.colorScheme.onSurface
    val fontSize = (AppearanceManager.fontSize.value + 2).sp
    val sizePx = with(density) { fontSize.toPx() }
    val argb = color.toArgb()
    val bitmap = remember(latex, sizePx, argb) { LatexRenderer.render(latex, sizePx, argb) }

    if (bitmap != null) {
        Box(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = latex,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }
    } else {
        Text(
            "\$\$" + latex + "\$\$",
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private data class InlineRender(
    val annotated: AnnotatedString,
    val content: Map<String, InlineTextContent>
)

@Composable
private fun rememberInline(text: String, fontSize: TextUnit, color: Color, searchQuery: String = ""): InlineRender {
    val density = LocalDensity.current
    val sizePx = with(density) { fontSize.toPx() }
    val argb = color.toArgb()
    val mathEnabled = AppearanceManager.renderMath.value
    val densityScale = density.density
    val fontScale = density.fontScale

    return remember(text, sizePx, argb, mathEnabled, densityScale, fontScale, searchQuery) {
        val builder = AnnotatedString.Builder()
        val content = linkedMapOf<String, InlineTextContent>()
        val spPerPx = 1f / (densityScale * fontScale)
        builder.appendRich(text, mathEnabled) { latex ->
            val bitmap = LatexRenderer.render(latex, sizePx, argb) ?: return@appendRich false
            val id = "math_${content.size}"
            content[id] = InlineTextContent(
                Placeholder(
                    width = (bitmap.width * spPerPx).sp,
                    height = (bitmap.height * spPerPx).sp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                )
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = latex,
                    modifier = Modifier.fillMaxSize()
                )
            }
            builder.appendInlineContent(id, latex)
            true
        }
        val result = highlightSearch(builder.toAnnotatedString(), searchQuery)
        InlineRender(result, content)
    }
}

private fun highlightSearch(annotated: AnnotatedString, query: String): AnnotatedString {
    if (query.isEmpty()) return annotated
    val text = annotated.text
    val lowerQuery = query.lowercase()
    val lowerText = text.lowercase()
    if (lowerQuery.length != query.length) {
        // Case folding changed lengths (rare exotic characters) - skip highlighting.
        return annotated
    }
    var idx = 0
    var builder: AnnotatedString.Builder? = null
    while (idx <= lowerText.length - lowerQuery.length) {
        val i = lowerText.indexOf(lowerQuery, idx)
        if (i < 0) break
        if (builder == null) builder = AnnotatedString.Builder(annotated)
        builder.addStyle(SpanStyle(background = Color(0x55FFEB3B)), i, i + query.length)
        idx = i + query.length.coerceAtLeast(1)
    }
    return builder?.toAnnotatedString() ?: annotated
}

private sealed class MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class Paragraph(val text: String) : MdBlock()
    data class Bullet(val text: String) : MdBlock()
    data class Numbered(val number: Int, val text: String) : MdBlock()
    data class CodeBlock(val text: String) : MdBlock()
    data class MathBlock(val latex: String) : MdBlock()
    object Spacer : MdBlock()
}

@Composable
private fun rememberBlocks(text: String): List<MdBlock> {
    return remember(text) { parseMarkdown(text) }
}

private fun parseMarkdown(text: String): List<MdBlock> {
    val lines = text.split('\n')
    val blocks = mutableListOf<MdBlock>()
    var i = 0
    val para = StringBuilder()
    fun flushPara() {
        val t = para.toString().trim()
        if (t.isNotEmpty()) blocks.add(MdBlock.Paragraph(t.replace('\n', ' ')))
        para.setLength(0)
    }
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        if (trimmed.isEmpty()) {
            flushPara()
            blocks.add(MdBlock.Spacer)
            i++
            continue
        }
        // code block
        if (trimmed.startsWith("```")) {
            flushPara()
            val code = StringBuilder()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                code.append(lines[i]).append('\n')
                i++
            }
            blocks.add(MdBlock.CodeBlock(code.toString().trimEnd()))
            i++
            continue
        }
        // display math block: $$ ... $$ (may span multiple lines)
        if (trimmed.startsWith("$$")) {
            flushPara()
            val math = StringBuilder()
            var closed = false
            val rest = trimmed.removePrefix("$$")
            if (rest.contains("$$")) {
                math.append(rest.substringBefore("$$"))
                closed = true
                i++
            } else {
                if (rest.isNotBlank()) math.append(rest).append('\n')
                i++
                while (i < lines.size) {
                    val idx = lines[i].indexOf("$$")
                    if (idx != -1) {
                        math.append(lines[i].substring(0, idx))
                        closed = true
                        i++
                        break
                    }
                    math.append(lines[i]).append('\n')
                    i++
                }
            }
            val formula = math.toString().trim()
            when {
                closed && formula.isNotEmpty() -> blocks.add(MdBlock.MathBlock(formula))
                formula.isNotEmpty() -> blocks.add(MdBlock.Paragraph("$$" + formula))
            }
            continue
        }
        // heading
        val headingMatch = Regex("^(#{1,6})\\s+(.*)$").find(trimmed)
        if (headingMatch != null) {
            flushPara()
            blocks.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2]))
            i++
            continue
        }
        // bullet
        if (Regex("^[-*+]\\s+(.*)$").matches(trimmed)) {
            flushPara()
            blocks.add(MdBlock.Bullet(trimmed.substringAfter(' ').trim()))
            i++
            continue
        }
        // numbered
        val numMatch = Regex("^(\\d+)\\.\\s+(.*)$").find(trimmed)
        if (numMatch != null) {
            flushPara()
            blocks.add(MdBlock.Numbered(numMatch.groupValues[1].toInt(), numMatch.groupValues[2]))
            i++
            continue
        }
        para.append(line).append(' ')
        i++
    }
    flushPara()
    return blocks
}

private fun AnnotatedString.Builder.appendRich(
    text: String,
    mathEnabled: Boolean,
    appendMath: (String) -> Boolean
) {
    var i = 0
    val n = text.length
    while (i < n) {
        // Escaped dollar: \$ renders as a literal $.
        if (text[i] == '\\' && i + 1 < n && text[i + 1] == '$') {
            append('$')
            i += 2
            continue
        }
        if (mathEnabled && text[i] == '$') {
            val block = text.startsWith("$$", i)
            val delim = if (block) "$$" else "$"
            val contentStart = i + delim.length
            val end = text.indexOf(delim, contentStart)
            if (end != -1 && isMathCandidate(text, i, end, delim)) {
                val latex = text.substring(contentStart, end).trim()
                if (latex.isNotEmpty() && appendMath(latex)) {
                    i = end + delim.length
                    continue
                }
            }
            append(text[i])
            i++
            continue
        }
        if (text.startsWith("<span", i)) {
            val styleEnd = text.indexOf(">", i)
            val closeTag = text.indexOf("</span>", i)
            if (styleEnd != -1 && closeTag != -1 && styleEnd < closeTag) {
                val styleStr = text.substring(i, styleEnd + 1)
                val colorHex = Regex("color:\\s*([^;]+)").find(styleStr)?.groupValues?.get(1)?.trim()
                val sizePx = Regex("font-size:\\s*(\\d+)").find(styleStr)?.groupValues?.get(1)?.toIntOrNull()
                val inner = text.substring(styleEnd + 1, closeTag)
                withStyle(SpanStyle(
                    color = colorHex?.let { parseColor(it) } ?: Color.Unspecified,
                    fontSize = sizePx?.sp ?: TextUnit.Unspecified
                )) { appendRich(inner, mathEnabled, appendMath) }
                i = closeTag + "</span>".length
                continue
            }
        }
        if (text.startsWith("<u>", i) || text.startsWith("<u ", i)) {
            val closeTag = text.indexOf("</u>", i)
            if (closeTag != -1) {
                withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                    appendRich(
                        text.substring(i + text.substring(i).indexOf('>') + 1, closeTag),
                        mathEnabled,
                        appendMath
                    )
                }
                i = closeTag + "</u>".length
                continue
            }
        }
        if (text.startsWith("**", i)) {
            val end = text.indexOf("**", i + 2)
            if (end != -1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    appendRich(text.substring(i + 2, end), mathEnabled, appendMath)
                }
                i = end + 2
                continue
            }
        }
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end != -1) {
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x33808080))) {
                    append(text.substring(i + 1, end))
                }
                i = end + 1
                continue
            }
        }
        if (text[i] == '*' && (i == 0 || text[i - 1] != '*')) {
            val end = text.indexOf('*', i + 1)
            if (end != -1) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    appendRich(text.substring(i + 1, end), mathEnabled, appendMath)
                }
                i = end + 1
                continue
            }
        }
        append(text[i])
        i++
    }
}

/**
 * Decides whether a pair of `$` delimiters really wraps math.
 * Follows the Pandoc rules closely enough to keep prices such as `$5 i $10` intact.
 */
private fun isMathCandidate(text: String, start: Int, end: Int, delim: String): Boolean {
    val contentStart = start + delim.length
    if (contentStart >= end) return false
    val first = text[contentStart]
    val last = text[end - 1]
    if (first.isWhitespace() || last.isWhitespace()) return false
    if (delim == "$") {
        val afterClosing = text.getOrNull(end + 1)
        if (afterClosing != null && afterClosing.isDigit()) return false
    }
    return true
}

private fun parseColor(hex: String): Color {
    return try {
        val h = hex.trim().removePrefix("#")
        Color(android.graphics.Color.parseColor("#$h"))
    } catch (e: Exception) { Color.Unspecified }
}
