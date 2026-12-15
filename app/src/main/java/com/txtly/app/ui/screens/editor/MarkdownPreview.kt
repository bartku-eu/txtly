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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.TextLayoutResult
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
fun MarkdownPreview(
    text: String,
    modifier: Modifier = Modifier,
    searchQuery: String = "",
    currentMatch: Int = 0,
    onMatchCountChanged: (Int) -> Unit = {}
) {
    val blocks = rememberBlocks(text)
    val color = MaterialTheme.colorScheme.onSurface
    val bodySize = AppearanceManager.fontSize.value.sp

    val inlineRenders = ArrayList<InlineRender?>(blocks.size)
    for (block in blocks) {
        inlineRenders.add(
            when (block) {
                is MdBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> 26.sp
                        2 -> 22.sp
                        3 -> 19.sp
                        else -> 17.sp
                    }
                    rememberInline(block.text, size, color)
                }
                is MdBlock.Paragraph -> rememberInline(block.text, bodySize, color)
                is MdBlock.Bullet -> rememberInline(block.text, bodySize, color)
                is MdBlock.Numbered -> rememberInline(block.text, bodySize, color)
                else -> null
            }
        )
    }

    val plainTexts = inlineRenders.map { it?.annotated?.text }
    val matches = remember(plainTexts, searchQuery) {
        findPreviewMatches(inlineRenders, searchQuery)
    }

    LaunchedEffect(matches.size, searchQuery) {
        onMatchCountChanged(if (searchQuery.isEmpty()) 0 else matches.size)
    }

    val safeCurrent = if (matches.isEmpty()) -1 else currentMatch.coerceIn(0, matches.lastIndex)
    val matchesByBlock = remember(matches) {
        val map = HashMap<Int, MutableList<Int>>()
        matches.forEachIndexed { globalIdx, m ->
            map.getOrPut(m.blockIndex) { mutableListOf() }.add(globalIdx)
        }
        map
    }

    val highlighted = ArrayList<InlineRender?>(inlineRenders.size)
    inlineRenders.forEachIndexed { idx, inline ->
        if (inline == null) {
            highlighted.add(null)
            return@forEachIndexed
        }
        val blockMatches = matchesByBlock[idx]
        if (searchQuery.isEmpty() || blockMatches.isNullOrEmpty()) {
            highlighted.add(inline)
            return@forEachIndexed
        }
        val builder = AnnotatedString.Builder(inline.annotated)
        for (globalIdx in blockMatches) {
            val m = matches[globalIdx]
            val style = if (globalIdx == safeCurrent) {
                SpanStyle(background = Color(0xFFFF9800))
            } else {
                SpanStyle(background = Color(0x55FFEB3B))
            }
            builder.addStyle(style, m.start, m.end)
        }
        highlighted.add(InlineRender(builder.toAnnotatedString(), inline.content))
    }

    val scrollState = rememberScrollState()
    val blockTops = remember { mutableStateMapOf<Int, Float>() }
    val lineTops = remember { mutableStateMapOf<Int, Float>() }
    val targetMatch = matches.getOrNull(safeCurrent)
    val targetBlock = targetMatch?.blockIndex ?: -1
    val targetBlockTop = blockTops[targetBlock]
    val targetLineTop = lineTops[targetBlock] ?: 0f
    val targetY = if (targetBlock >= 0 && targetBlockTop != null) targetBlockTop + targetLineTop else null

    LaunchedEffect(searchQuery, safeCurrent, targetY) {
        if (searchQuery.isNotEmpty() && targetY != null) {
            val y = (targetY.toInt() - 80).coerceAtLeast(0).coerceAtMost(scrollState.maxValue)
            scrollState.animateScrollTo(y)
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(scrollState).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            Box(
                Modifier.fillMaxWidth().onGloballyPositioned { coords ->
                    blockTops[index] = coords.positionInParent().y
                }
            ) {
                val inline = highlighted.getOrNull(index)
                val target = targetMatch?.takeIf { index == targetBlock }
                val onLayout: (TextLayoutResult) -> Unit = { result ->
                    if (target != null) {
                        try {
                            if (target.start < result.layoutInput.text.length) {
                                lineTops[index] = result.getBoundingBox(target.start).top
                            }
                        } catch (_: Exception) {
                        }
                    }
                }

                when (block) {
                    is MdBlock.Heading -> {
                        val size = when (block.level) {
                            1 -> 26.sp
                            2 -> 22.sp
                            3 -> 19.sp
                            else -> 17.sp
                        }
                        if (inline != null) {
                            Text(
                                inline.annotated,
                                inlineContent = inline.content,
                                style = MaterialTheme.typography.headlineSmall.copy(fontSize = size),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                onTextLayout = onLayout
                            )
                        }
                        if (block.level == 1) {
                            Spacer(Modifier.height(4.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                    is MdBlock.Paragraph -> {
                        if (inline != null) {
                            Text(
                                inline.annotated,
                                inlineContent = inline.content,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = bodySize),
                                color = MaterialTheme.colorScheme.onSurface,
                                onTextLayout = onLayout
                            )
                        }
                    }
                    is MdBlock.Bullet -> {
                        Row {
                            Text("•  ", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            if (inline != null) {
                                Text(
                                    inline.annotated,
                                    inlineContent = inline.content,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = bodySize),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    onTextLayout = onLayout
                                )
                            }
                        }
                    }
                    is MdBlock.Numbered -> {
                        Row {
                            Text("${block.number}.  ", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            if (inline != null) {
                                Text(
                                    inline.annotated,
                                    inlineContent = inline.content,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = bodySize),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    onTextLayout = onLayout
                                )
                            }
                        }
                    }
                    is MdBlock.CodeBlock -> CodeBlockView(block.text)
                    is MdBlock.MathBlock -> MathBlockView(block.latex)
                    is MdBlock.Spacer -> Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

private data class PreviewMatch(
    val blockIndex: Int,
    val start: Int,
    val end: Int
)

private fun findPreviewMatches(inlineRenders: List<InlineRender?>, query: String): List<PreviewMatch> {
    if (query.isEmpty()) return emptyList()
    val lowerQuery = query.lowercase()
    if (lowerQuery.length != query.length) return emptyList()
    val result = mutableListOf<PreviewMatch>()
    inlineRenders.forEachIndexed { idx, inline ->
        val text = inline?.annotated?.text ?: return@forEachIndexed
        val lowerText = text.lowercase()
        if (lowerText.length != text.length) return@forEachIndexed
        var idxFrom = 0
        while (idxFrom <= lowerText.length - lowerQuery.length) {
            val i = lowerText.indexOf(lowerQuery, idxFrom)
            if (i < 0) break
            result.add(PreviewMatch(idx, i, i + query.length))
            idxFrom = i + query.length.coerceAtLeast(1)
        }
    }
    return result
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
private fun rememberInline(text: String, fontSize: TextUnit, color: Color): InlineRender {
    val density = LocalDensity.current
    val sizePx = with(density) { fontSize.toPx() }
    val argb = color.toArgb()
    val mathEnabled = AppearanceManager.renderMath.value
    val densityScale = density.density
    val fontScale = density.fontScale

    return remember(text, sizePx, argb, mathEnabled, densityScale, fontScale) {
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
        InlineRender(builder.toAnnotatedString(), content)
    }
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
