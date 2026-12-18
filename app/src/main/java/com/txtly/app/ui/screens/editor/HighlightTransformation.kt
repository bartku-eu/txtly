package com.txtly.app.ui.screens.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.txtly.app.util.SyntaxHighlighter

class HighlightTransformation(
    private val extension: String,
    private val searchQuery: String = "",
    private val currentMatch: Int = -1,
    private val matches: List<IntRange> = emptyList(),
    private val topInsetLines: Int = 0,
    private val darkTheme: Boolean = false
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val base = SyntaxHighlighter.highlight(text.text, extension, darkTheme)
        val prefix = if (topInsetLines > 0) "\n".repeat(topInsetLines) else ""
        val prefixLen = prefix.length
        val originalLength = base.text.length

        val builder = AnnotatedString.Builder(prefix + base.text)
        for (range in base.spanStyles) {
            builder.addStyle(range.item, range.start + prefixLen, range.end + prefixLen)
        }
        if (searchQuery.isNotEmpty()) {
            val highlight = SpanStyle(background = Color(0x55FFEB3B))
            val current = SpanStyle(background = Color(0xFFFF9800))
            var idx = 0
            while (true) {
                val i = base.text.indexOf(searchQuery, idx, ignoreCase = true)
                if (i < 0) break
                val range = i until i + searchQuery.length
                val style = if (matches.indexOf(range) == currentMatch) current else highlight
                builder.addStyle(style, prefixLen + i, prefixLen + i + searchQuery.length)
                idx = i + searchQuery.length.coerceAtLeast(1)
            }
        }
        val mapping = if (prefixLen == 0) {
            OffsetMapping.Identity
        } else {
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int =
                    (offset + prefixLen).coerceIn(0, prefixLen + originalLength)

                override fun transformedToOriginal(offset: Int): Int =
                    (offset - prefixLen).coerceIn(0, originalLength)
            }
        }
        return TransformedText(builder.toAnnotatedString(), mapping)
    }
}
