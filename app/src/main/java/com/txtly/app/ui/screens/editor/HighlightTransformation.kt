package com.txtly.app.ui.screens.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.txtly.app.util.SyntaxHighlighter

class HighlightTransformation(
    private val extension: String,
    private val searchQuery: String = "",
    private val currentMatch: Int = -1,
    private val matches: List<IntRange> = emptyList()
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val base = SyntaxHighlighter.highlight(text.text, extension)
        val builder = AnnotatedString.Builder(base)
        if (searchQuery.isNotEmpty()) {
            val highlight = SpanStyle(background = Color(0x55FFEB3B))
            val current = SpanStyle(background = Color(0xFFFF9800))
            var idx = 0
            while (true) {
                val i = text.text.indexOf(searchQuery, idx, ignoreCase = true)
                if (i < 0) break
                val range = i until i + searchQuery.length
                val style = if (matches.indexOf(range) == currentMatch) current else highlight
                builder.addStyle(style, i, i + searchQuery.length)
                idx = i + searchQuery.length.coerceAtLeast(1)
            }
        }
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}
