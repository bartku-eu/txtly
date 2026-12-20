package com.txtly.app.ui.screens.editor

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txtly.app.R
import com.txtly.app.ui.theme.AppearanceManager
import com.txtly.app.util.MdBlock
import com.txtly.app.util.SyntaxHighlighter
import com.txtly.app.util.isMathCandidate
import com.txtly.app.util.parseMarkdown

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
    val mathEnabled = AppearanceManager.renderMath.value

    val matches = remember(blocks, searchQuery, mathEnabled) {
        if (searchQuery.isEmpty()) {
            emptyList()
        } else {
            val texts = blocks.map { block ->
                when (block) {
                    is MdBlock.Heading, is MdBlock.Paragraph, is MdBlock.Bullet, is MdBlock.Numbered, is MdBlock.Task -> {
                        val raw = when (block) {
                            is MdBlock.Heading -> block.text
                            is MdBlock.Paragraph -> block.text
                            is MdBlock.Bullet -> block.text
                            is MdBlock.Numbered -> block.text
                            is MdBlock.Task -> block.text
                            else -> ""
                        }
                        renderedText(raw, mathEnabled)
                    }
                    else -> null
                }
            }
            findPreviewMatches(texts, searchQuery)
        }
    }

    LaunchedEffect(matches.size, searchQuery) {
        onMatchCountChanged(if (searchQuery.isEmpty()) 0 else matches.size)
    }

    val safeCurrent = if (matches.isEmpty()) -1 else currentMatch.coerceIn(0, matches.lastIndex)
    val matchesByBlock = remember(matches, searchQuery) {
        val map = HashMap<Int, MutableList<Int>>()
        matches.forEachIndexed { globalIdx, m ->
            map.getOrPut(m.blockIndex) { mutableListOf() }.add(globalIdx)
        }
        map
    }

    val listState = rememberLazyListState()
    val lineTops = remember { mutableStateMapOf<Int, Float>() }
    val targetMatch = matches.getOrNull(safeCurrent)
    val targetBlock = targetMatch?.blockIndex ?: -1

    LaunchedEffect(searchQuery) {
        if (searchQuery.isEmpty()) lineTops.clear()
    }

    val targetLineTop = lineTops[targetBlock]
    LaunchedEffect(searchQuery, safeCurrent, targetBlock, targetLineTop) {
        if (searchQuery.isNotEmpty() && targetBlock >= 0) {
            listState.animateScrollToItem(targetBlock)
            val lineTop = targetLineTop
            if (lineTop != null && lineTop > 80f) {
                listState.animateScrollBy(lineTop - 80f)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(blocks, key = { index, _ -> index }) { index, block ->
            // Build the inline content lazily, only for items that are composed.
            val base: InlineRender? = when (block) {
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
                is MdBlock.Task -> rememberInline(block.text, bodySize, color)
                is MdBlock.Table -> rememberInline(block.headers.joinToString(" | "), bodySize, color)
                else -> null
            }

            val inline: InlineRender? = if (base != null && searchQuery.isNotEmpty()) {
                val blockMatches = matchesByBlock[index]
                if (blockMatches.isNullOrEmpty()) {
                    base
                } else {
                    remember(base.annotated, blockMatches, safeCurrent, searchQuery) {
                        val builder = AnnotatedString.Builder(base.annotated)
                        for (globalIdx in blockMatches) {
                            val m = matches[globalIdx]
                            val style = if (globalIdx == safeCurrent) {
                                SpanStyle(background = Color(0xFFFF9800))
                            } else {
                                SpanStyle(background = Color(0x55FFEB3B))
                            }
                            builder.addStyle(style, m.start, m.end)
                        }
                        InlineRender(builder.toAnnotatedString(), base.content)
                    }
                }
            } else {
                base
            }

            val target = targetMatch?.takeIf { index == targetBlock }
            val onLayout: (TextLayoutResult) -> Unit = { result ->
                if (target != null) {
                    try {
                        if (target.start < result.layoutInput.text.length) {
                            val top = result.getBoundingBox(target.start).top
                            if (lineTops[index] != top) lineTops[index] = top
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
                is MdBlock.Task -> {
                    Row {
                        Text(
                            if (block.done) "☑  " else "☐  ",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (block.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                is MdBlock.Table -> {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        TableRowView(block.headers, block.alignments, bodySize, header = true)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        block.rows.forEach { row ->
                            TableRowView(row, block.alignments, bodySize, header = false)
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
                is MdBlock.CodeBlock -> CodeBlockView(block.text, block.language)
                is MdBlock.MathBlock -> MathBlockView(block.latex)
                is MdBlock.Spacer -> Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun TableRowView(cells: List<String>, alignments: List<Int>, fontSize: TextUnit, header: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        cells.forEachIndexed { idx, cell ->
            val align = alignments.getOrElse(idx) { 0 }
            val textAlign = when (align) {
                2 -> androidx.compose.ui.text.style.TextAlign.End
                1 -> androidx.compose.ui.text.style.TextAlign.Center
                else -> androidx.compose.ui.text.style.TextAlign.Start
            }
            Text(
                cell,
                modifier = Modifier.weight(1f),
                fontSize = fontSize,
                fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = textAlign,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CodeBlockView(code: String, language: String) {
    val color = MaterialTheme.colorScheme.onSurface
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val highlighted = remember(code, language, darkTheme) {
        if (language.isBlank()) null
        else SyntaxHighlighter.highlight(code, language, darkTheme)
    }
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
                highlighted ?: AnnotatedString(code),
                fontFamily = DiagramFont,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                softWrap = false,
                color = color
            )
        }
    } else {
        Text(
            highlighted ?: AnnotatedString(code),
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

private data class PreviewMatch(
    val blockIndex: Int,
    val start: Int,
    val end: Int
)

private fun findPreviewMatches(texts: List<String?>, query: String): List<PreviewMatch> {
    if (query.isEmpty()) return emptyList()
    val lowerQuery = query.lowercase()
    if (lowerQuery.length != query.length) return emptyList()
    val result = mutableListOf<PreviewMatch>()
    texts.forEachIndexed { idx, text ->
        if (text == null) return@forEachIndexed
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

/** Mirrors [appendRich] text output without Compose so search runs without rendering blocks. */
private fun renderedText(source: String, mathEnabled: Boolean): String {
    val sb = StringBuilder()
    var i = 0
    val n = source.length
    while (i < n) {
        if (source[i] == '\\' && i + 1 < n && source[i + 1] == '$') {
            sb.append('$')
            i += 2
            continue
        }
        if (mathEnabled && source[i] == '$') {
            val block = source.startsWith("$$", i)
            val delim = if (block) "$$" else "$"
            val contentStart = i + delim.length
            val end = source.indexOf(delim, contentStart)
            if (end != -1 && isMathCandidate(source, i, end, delim)) {
                val latex = source.substring(contentStart, end).trim()
                if (latex.isNotEmpty()) {
                    sb.append(latex)
                    i = end + delim.length
                    continue
                }
            }
            sb.append(source[i])
            i++
            continue
        }
        if (source.startsWith("<span", i)) {
            val styleEnd = source.indexOf(">", i)
            val closeTag = source.indexOf("</span>", i)
            if (styleEnd != -1 && closeTag != -1 && styleEnd < closeTag) {
                sb.append(renderedText(source.substring(styleEnd + 1, closeTag), mathEnabled))
                i = closeTag + "</span>".length
                continue
            }
        }
        if (source.startsWith("<u>", i) || source.startsWith("<u ", i)) {
            val closeTag = source.indexOf("</u>", i)
            if (closeTag != -1) {
                sb.append(renderedText(source.substring(i + source.substring(i).indexOf('>') + 1, closeTag), mathEnabled))
                i = closeTag + "</u>".length
                continue
            }
        }
        if (source.startsWith("**", i)) {
            val end = source.indexOf("**", i + 2)
            if (end != -1) {
                sb.append(renderedText(source.substring(i + 2, end), mathEnabled))
                i = end + 2
                continue
            }
        }
        if (source[i] == '`') {
            val end = source.indexOf('`', i + 1)
            if (end != -1) {
                sb.append(source, i + 1, end)
                i = end + 1
                continue
            }
        }
        if (source[i] == '*' && (i == 0 || source[i - 1] != '*')) {
            val end = source.indexOf('*', i + 1)
            if (end != -1) {
                sb.append(renderedText(source.substring(i + 1, end), mathEnabled))
                i = end + 1
                continue
            }
        }
        sb.append(source[i])
        i++
    }
    return sb.toString()
}

@Composable
private fun rememberBlocks(text: String): List<MdBlock> {
    return remember(text) { parseMarkdown(text) }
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

private fun parseColor(hex: String): Color {
    return try {
        val h = hex.trim().removePrefix("#")
        Color(android.graphics.Color.parseColor("#$h"))
    } catch (e: Exception) { Color.Unspecified }
}
