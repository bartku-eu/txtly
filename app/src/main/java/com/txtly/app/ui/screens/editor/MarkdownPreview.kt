package com.txtly.app.ui.screens.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.txtly.app.ui.theme.AppearanceManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MarkdownPreview(text: String, modifier: Modifier = Modifier) {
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
                    Text(
                        inline(block.text),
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
                    Text(inline(block.text), style = MaterialTheme.typography.bodyLarge.copy(fontSize = AppearanceManager.fontSize.value.sp), color = MaterialTheme.colorScheme.onSurface)
                }
                is MdBlock.Bullet -> {
                    Row {
                        Text("•  ", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(inline(block.text), style = MaterialTheme.typography.bodyLarge.copy(fontSize = AppearanceManager.fontSize.value.sp), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                is MdBlock.Numbered -> {
                    Row {
                        Text("${block.number}.  ", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(inline(block.text), style = MaterialTheme.typography.bodyLarge.copy(fontSize = AppearanceManager.fontSize.value.sp), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                is MdBlock.CodeBlock -> {
                    Text(
                        block.text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = if (AppearanceManager.fixDiagrams.value) 18.sp else 20.sp,
                        letterSpacing = if (AppearanceManager.fixDiagrams.value) 0.sp else 0.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                is MdBlock.Spacer -> Spacer(Modifier.height(4.dp))
            }
        }
    }
}

private sealed class MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class Paragraph(val text: String) : MdBlock()
    data class Bullet(val text: String) : MdBlock()
    data class Numbered(val number: Int, val text: String) : MdBlock()
    data class CodeBlock(val text: String) : MdBlock()
    object Spacer : MdBlock()
}

@Composable
private fun rememberBlocks(text: String): List<MdBlock> {
    return androidx.compose.runtime.remember(text) { parseMarkdown(text) }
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

private fun AnnotatedString.Builder.appendInline(text: String) {
    var i = 0
    val n = text.length
    while (i < n) {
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
                    fontSize = sizePx?.sp ?: androidx.compose.ui.unit.TextUnit.Unspecified
                )) { appendInline(inner) }
                i = closeTag + "</span>".length
                continue
            }
        }
        if (text.startsWith("<u>", i) || text.startsWith("<u ", i)) {
            val closeTag = text.indexOf("</u>", i)
            if (closeTag != -1) {
                withStyle(SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)) {
                    appendInline(text.substring(i + text.substring(i).indexOf('>') + 1, closeTag))
                }
                i = closeTag + "</u>".length
                continue
            }
        }
        if (text.startsWith("**", i)) {
            val end = text.indexOf("**", i + 2)
            if (end != -1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { appendInline(text.substring(i + 2, end)) }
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
        if (text[i] == '$' && AppearanceManager.renderMath.value) {
            val end = text.indexOf('$', i + 1)
            if (end != -1) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(text.substring(i + 1, end)) }
                i = end + 1
                continue
            }
        }
        if (text[i] == '*' && (i == 0 || text[i - 1] != '*')) {
            val end = text.indexOf('*', i + 1)
            if (end != -1) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { appendInline(text.substring(i + 1, end)) }
                i = end + 1
                continue
            }
        }
        append(text[i])
        i++
    }
}

private fun inline(text: String): AnnotatedString = buildAnnotatedString { appendInline(text) }

private fun parseColor(hex: String): Color {
    return try {
        val h = hex.trim().removePrefix("#")
        Color(android.graphics.Color.parseColor("#$h"))
    } catch (e: Exception) { Color.Unspecified }
}
