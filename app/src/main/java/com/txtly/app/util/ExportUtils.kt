package com.txtly.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.drawable.Drawable
import android.text.Layout
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.ImageSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.txtly.app.R
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.screens.editor.LatexRenderer
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileWriter
import java.util.Base64
import java.util.Locale

object ExportUtils {

    // ---------------------------------------------------------------- HTML

    private data class LatexImage(val base64: String, val width: Float, val height: Float)

    private const val RENDER_SCALE = 3f

    private fun fmt(value: Float): String = String.format(Locale.US, "%.1f", value)

    private fun renderLatex(latex: String, basePx: Float): LatexImage? {
        val bitmap = LatexRenderer.render(latex, basePx * RENDER_SCALE, Color.BLACK) ?: return null
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        val b64 = Base64.getEncoder().encodeToString(out.toByteArray())
        return LatexImage(b64, bitmap.width / RENDER_SCALE, bitmap.height / RENDER_SCALE)
    }

    private fun escapeHtml(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun escapeAttr(s: String): String =
        escapeHtml(s).replace("\"", "&quot;")

    private fun highlightCodeHtml(code: String, language: String): String {
        if (language.isBlank()) return escapeHtml(code)
        val annotated = SyntaxHighlighter.highlight(code, language, false)
        val text = annotated.text
        val spans = annotated.spanStyles
            .filter { it.start < it.end }
            .sortedBy { it.start }
        if (spans.isEmpty()) return escapeHtml(text)
        val sb = StringBuilder()
        var pos = 0
        for (span in spans) {
            val start = span.start.coerceIn(0, text.length)
            val end = span.end.coerceIn(0, text.length)
            if (start < pos) continue
            if (start > pos) sb.append(escapeHtml(text.substring(pos, start)))
            val piece = text.substring(start, end)
            val color = span.item.color
            if (color != androidx.compose.ui.graphics.Color.Unspecified) {
                val hex = String.format("#%06X", 0xFFFFFF and color.toArgb())
                sb.append("<span style='color:").append(hex).append("'>")
                    .append(escapeHtml(piece)).append("</span>")
            } else {
                sb.append(escapeHtml(piece))
            }
            pos = end
        }
        if (pos < text.length) sb.append(escapeHtml(text.substring(pos)))
        return sb.toString()
    }

    private class HtmlRenderer(
        private val fixDiagrams: Boolean,
        private val renderMath: Boolean,
        private val fontBase64: String?
    ) {
        private val latexCache = HashMap<String, LatexImage?>()

        private fun latex(latex: String, basePx: Float): LatexImage? {
            val key = "$latex|$basePx"
            if (latexCache.containsKey(key)) return latexCache[key]
            val image = renderLatex(latex, basePx)
            latexCache[key] = image
            return image
        }

        fun build(markdown: String, title: String): String {
            val sb = StringBuilder()
            sb.append("<!DOCTYPE html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width, initial-scale=1'><title>")
            sb.append(escapeHtml(title))
            sb.append("</title>")
            val monoFamily = if (fontBase64 != null) "'TxtlyMono','DejaVu Sans Mono','Courier New',monospace"
            else "'DejaVu Sans Mono','Courier New',monospace"
            sb.append("<style>")
            if (fontBase64 != null) {
                sb.append("@font-face{font-family:'TxtlyMono';src:url(data:font/ttf;base64,")
                sb.append(fontBase64)
                sb.append(") format('truetype');}")
            }
            sb.append(
                "body{font-family:sans-serif;line-height:1.6;padding:24px;max-width:860px;margin:0 auto;}" +
                    "code{background:#eee;padding:2px 4px;border-radius:4px;}" +
                    "pre{background:#f4f4f4;padding:12px;border-radius:8px;overflow-x:auto;white-space:pre;line-height:1.25;font-family:$monoFamily;}" +
                    "pre code{background:transparent;padding:0;font-family:inherit;}" +
                    "ul,ol{padding-left:24px;} .math-block{text-align:center;margin:14px 0;}" +
                    "img.math-inline{vertical-align:middle;max-width:100%;} img.math-block{max-width:100%;}" +
                    "h1{border-bottom:1px solid #ccc;padding-bottom:6px;} hr{border:0;border-top:1px solid #ddd;margin:16px 0;}" +
                    ".math-raw{font-family:$monoFamily;background:#f4f4f4;padding:8px 12px;border-radius:8px;}" +
                    "table{border-collapse:collapse;width:100%;margin:12px 0;} th,td{border:1px solid #ddd;padding:6px 10px;text-align:left;} th{background:#f4f4f4;font-weight:600;}" +
                    "ul.tasks{list-style:none;padding-left:8px;}"
            )
            sb.append("</style></head><body>")
            val blocks = parseMarkdown(markdown)
            var i = 0
            while (i < blocks.size) {
                when (val b = blocks[i]) {
                    is MdBlock.Heading -> {
                        val level = b.level.coerceIn(1, 6)
                        sb.append("<h$level>").append(inlineHtml(b.text, 13f)).append("</h$level>")
                        i++
                    }
                    is MdBlock.Paragraph -> {
                        sb.append("<p>").append(inlineHtml(b.text, 12f)).append("</p>")
                        i++
                    }
                    is MdBlock.Bullet -> {
                        sb.append("<ul>")
                        while (i < blocks.size && blocks[i] is MdBlock.Bullet) {
                            val item = blocks[i] as MdBlock.Bullet
                            sb.append("<li>").append(inlineHtml(item.text, 12f)).append("</li>")
                            i++
                        }
                        sb.append("</ul>")
                    }
                    is MdBlock.Numbered -> {
                        sb.append("<ol>")
                        while (i < blocks.size && blocks[i] is MdBlock.Numbered) {
                            val item = blocks[i] as MdBlock.Numbered
                            sb.append("<li>").append(inlineHtml(item.text, 12f)).append("</li>")
                            i++
                        }
                        sb.append("</ol>")
                    }
                    is MdBlock.CodeBlock -> {
                        sb.append("<pre><code>")
                            .append(ExportUtils.highlightCodeHtml(b.text, b.language))
                            .append("</code></pre>")
                        i++
                    }
                    is MdBlock.Task -> {
                        sb.append("<ul class='tasks'>")
                        while (i < blocks.size && blocks[i] is MdBlock.Task) {
                            val item = blocks[i] as MdBlock.Task
                            sb.append("<li>").append(if (item.done) "☑ " else "☐ ")
                                .append(inlineHtml(item.text, 12f)).append("</li>")
                            i++
                        }
                        sb.append("</ul>")
                    }
                    is MdBlock.Table -> {
                        sb.append("<table><thead><tr>")
                        b.headers.forEachIndexed { idx, h ->
                            val align = when (b.alignments.getOrElse(idx) { 0 }) {
                                1 -> "center"; 2 -> "right"; else -> "left"
                            }
                            sb.append("<th style='text-align:$align'>").append(inlineHtml(h, 12f)).append("</th>")
                        }
                        sb.append("</tr></thead><tbody>")
                        b.rows.forEach { row ->
                            sb.append("<tr>")
                            row.forEachIndexed { idx, cell ->
                                val align = when (b.alignments.getOrElse(idx) { 0 }) {
                                    1 -> "center"; 2 -> "right"; else -> "left"
                                }
                                sb.append("<td style='text-align:$align'>").append(inlineHtml(cell, 12f)).append("</td>")
                            }
                            sb.append("</tr>")
                        }
                        sb.append("</tbody></table>")
                        i++
                    }
                    is MdBlock.MathBlock -> {
                        if (renderMath) {
                            val img = latex(b.latex, 14f)
                            if (img != null) {
                                sb.append("<div class='math-block'><img class='math-block' src='data:image/png;base64,")
                                    .append(img.base64)
                                    .append("' style='height:").append(fmt(img.height)).append("px' alt='")
                                    .append(escapeAttr(b.latex)).append("'></div>")
                            } else {
                                sb.append("<p class='math-raw'>").append(escapeHtml("$$${b.latex}$$")).append("</p>")
                            }
                        } else {
                            sb.append("<p class='math-raw'>").append(escapeHtml("$$${b.latex}$$")).append("</p>")
                        }
                        i++
                    }
                    is MdBlock.Spacer -> i++
                }
            }
            sb.append("</body></html>")
            return sb.toString()
        }

        private fun inlineHtml(text: String, basePx: Float): String {
            val sb = StringBuilder()
            var i = 0
            val n = text.length
            while (i < n) {
                if (text[i] == '\\' && i + 1 < n && text[i + 1] == '$') {
                    sb.append("$")
                    i += 2
                    continue
                }
                if (renderMath && text[i] == '$') {
                    val block = text.startsWith("$$", i)
                    val delim = if (block) "$$" else "$"
                    val contentStart = i + delim.length
                    val end = text.indexOf(delim, contentStart)
                    if (end != -1 && isMathCandidate(text, i, end, delim)) {
                        val latexText = text.substring(contentStart, end).trim()
                        if (latexText.isNotEmpty()) {
                            val img = latex(latexText, if (block) basePx + 2f else basePx)
                            if (img != null) {
                                sb.append("<img class='math-inline' src='data:image/png;base64,")
                                    .append(img.base64)
                                    .append("' style='height:").append(fmt(img.height)).append("px' alt='")
                                    .append(escapeAttr(latexText)).append("'>")
                                i = end + delim.length
                                continue
                            }
                        }
                    }
                    sb.append("$")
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
                        sb.append("<span style=\"")
                        if (colorHex != null) sb.append("color:").append(escapeAttr(colorHex)).append(";")
                        if (sizePx != null) sb.append("font-size:").append(sizePx).append("px;")
                        sb.append("\">").append(inlineHtml(inner, if (sizePx != null) (sizePx * 0.8f) else basePx)).append("</span>")
                        i = closeTag + "</span>".length
                        continue
                    }
                }
                if (text.startsWith("<u>", i) || text.startsWith("<u ", i)) {
                    val closeTag = text.indexOf("</u>", i)
                    if (closeTag != -1) {
                        val innerStart = i + text.substring(i).indexOf('>') + 1
                        sb.append("<u>").append(inlineHtml(text.substring(innerStart, closeTag), basePx)).append("</u>")
                        i = closeTag + "</u>".length
                        continue
                    }
                }
                if (text.startsWith("**", i)) {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        sb.append("<strong>").append(inlineHtml(text.substring(i + 2, end), basePx)).append("</strong>")
                        i = end + 2
                        continue
                    }
                }
                if (text[i] == '`') {
                    val end = text.indexOf('`', i + 1)
                    if (end != -1) {
                        sb.append("<code>").append(escapeHtml(text.substring(i + 1, end))).append("</code>")
                        i = end + 1
                        continue
                    }
                }
                if (text[i] == '*' && (i == 0 || text[i - 1] != '*')) {
                    val end = text.indexOf('*', i + 1)
                    if (end != -1) {
                        sb.append("<em>").append(inlineHtml(text.substring(i + 1, end), basePx)).append("</em>")
                        i = end + 1
                        continue
                    }
                }
                sb.append(escapeHtml(text[i].toString()))
                i++
            }
            return sb.toString()
        }
    }

    private fun loadDiagramFont(context: Context): String? = try {
        val bytes = context.resources.openRawResource(R.font.dejavu_sans_mono).use { it.readBytes() }
        Base64.getEncoder().encodeToString(bytes)
    } catch (_: Exception) {
        null
    }

    private fun safeFileName(title: String, ext: String): String {
        val base = title.substringBeforeLast('.', title).ifBlank { "document" }
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        return "$base.$ext"
    }

    fun toHtml(markdown: String, title: String): String =
        HtmlRenderer(fixDiagrams = true, renderMath = true, fontBase64 = null).build(markdown, title)

    fun writeHtml(context: Context, markdown: String, title: String): File {
        val settings = SettingsRepository(context)
        val font = if (settings.fixDiagrams) loadDiagramFont(context) else null
        val html = HtmlRenderer(settings.fixDiagrams, settings.renderMath, font).build(markdown, title)
        val file = File(context.cacheDir, safeFileName(title, "html"))
        FileWriter(file).use { it.write(html) }
        return file
    }

    // ---------------------------------------------------------------- PDF

    private class ScaledBitmapDrawable(private val bitmap: Bitmap, private val scale: Float) : Drawable() {
        init {
            setBounds(0, 0, getIntrinsicWidth(), getIntrinsicHeight())
        }

        override fun draw(canvas: Canvas) {
            canvas.drawBitmap(bitmap, null, bounds, null)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        override fun getIntrinsicWidth(): Int = (bitmap.width / scale).toInt().coerceAtLeast(1)
        override fun getIntrinsicHeight(): Int = (bitmap.height / scale).toInt().coerceAtLeast(1)
    }

    private class PdfRenderer(
        private val context: Context,
        private val fixDiagrams: Boolean,
        private val renderMath: Boolean
    ) {
        private val pageWidth = 595
        private val pageHeight = 842
        private val margin = 42f
        private val contentWidth = pageWidth - margin * 2
        private val top = 50f
        private val bottomLimit = pageHeight - 48f

        private val doc = PdfDocument()
        private var pageNumber = 0
        private var page: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var y = top

        private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
        }
        private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val monoTypeface: Typeface? = try {
            ResourcesCompat.getFont(context, R.font.dejavu_sans_mono)
        } catch (_: Exception) {
            null
        }

        private fun startPage() {
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val p = doc.startPage(info)
            page = p
            canvas = p.canvas
            y = top
        }

        private fun finishPage() {
            val p = page ?: return
            val c = p.canvas
            val footer = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.GRAY
                textSize = 9f
            }
            c.drawText(pageNumber.toString(), pageWidth / 2f, pageHeight - 18f, footer)
            doc.finishPage(p)
            page = null
            canvas = null
        }

        private fun newPage() {
            if (page != null) finishPage()
            startPage()
        }

        private fun ensureSpace(needed: Float) {
            if (page == null) startPage()
            if (y + needed > bottomLimit) newPage()
        }

        private fun drawLayout(layout: StaticLayout, x: Float) {
            var startLine = 0
            val count = layout.lineCount
            while (startLine < count) {
                if (page == null) startPage()
                val available = bottomLimit - y
                if (available <= 2f) {
                    newPage()
                    continue
                }
                var endLine = startLine
                val startTop = layout.getLineTop(startLine)
                while (endLine < count && layout.getLineBottom(endLine) - startTop <= available) {
                    endLine++
                }
                if (endLine == startLine) {
                    // A single line is taller than the page - place it anyway.
                    endLine = startLine + 1
                }
                val height = (layout.getLineBottom(endLine - 1) - startTop).toFloat()
                val c = canvas ?: break
                val clippedHeight = height.coerceAtMost(available).coerceAtLeast(1f)
                c.save()
                c.clipRect(
                    x.toInt(),
                    y.toInt(),
                    (x + layout.width).toInt(),
                    (y + clippedHeight).toInt()
                )
                c.translate(x, y - startTop)
                layout.draw(c)
                c.restore()
                y += height
                startLine = endLine
                if (startLine < count) newPage()
            }
        }

        private fun layoutFor(text: CharSequence, paint: TextPaint, width: Int): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(20))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .setLineSpacing(0f, 1.32f)
                .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
                .build()

        private fun buildInline(text: String, baseSize: Float): CharSequence {
            val sb = SpannableStringBuilder()
            appendInline(sb, text, baseSize)
            return sb
        }

        private fun appendInline(sb: SpannableStringBuilder, text: String, baseSize: Float) {
            var i = 0
            val n = text.length
            while (i < n) {
                if (text[i] == '\\' && i + 1 < n && text[i + 1] == '$') {
                    sb.append('$')
                    i += 2
                    continue
                }
                if (renderMath && text[i] == '$') {
                    val block = text.startsWith("$$", i)
                    val delim = if (block) "$$" else "$"
                    val contentStart = i + delim.length
                    val end = text.indexOf(delim, contentStart)
                    if (end != -1 && isMathCandidate(text, i, end, delim)) {
                        val latexText = text.substring(contentStart, end).trim()
                        if (latexText.isNotEmpty()) {
                            val bitmap = LatexRenderer.render(latexText, baseSize * RENDER_SCALE, Color.BLACK)
                            if (bitmap != null) {
                                val drawable = ScaledBitmapDrawable(bitmap, RENDER_SCALE)
                                val start = sb.length
                                sb.append("\uFFFC")
                                sb.setSpan(ImageSpan(drawable, ImageSpan.ALIGN_BASELINE), start, start + 1, SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE)
                                i = end + delim.length
                                continue
                            }
                        }
                    }
                    sb.append('$')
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
                        val start = sb.length
                        appendInline(sb, inner, if (sizePx != null) sizePx * 0.8f else baseSize)
                        val finish = sb.length
                        if (finish > start) {
                            if (colorHex != null) {
                                try {
                                    sb.setSpan(
                                        ForegroundColorSpan(Color.parseColor(colorHex)),
                                        start, finish, SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE
                                    )
                                } catch (_: Exception) {
                                }
                            }
                            if (sizePx != null) {
                                sb.setSpan(
                                    AbsoluteSizeSpan((sizePx * 0.8f).toInt().coerceAtLeast(6)),
                                    start, finish, SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE
                                )
                            }
                        }
                        i = closeTag + "</span>".length
                        continue
                    }
                }
                if (text.startsWith("<u>", i) || text.startsWith("<u ", i)) {
                    val closeTag = text.indexOf("</u>", i)
                    if (closeTag != -1) {
                        val innerStart = i + text.substring(i).indexOf('>') + 1
                        val start = sb.length
                        appendInline(sb, text.substring(innerStart, closeTag), baseSize)
                        if (sb.length > start) {
                            sb.setSpan(UnderlineSpan(), start, sb.length, SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                        i = closeTag + "</u>".length
                        continue
                    }
                }
                if (text.startsWith("**", i)) {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        val start = sb.length
                        appendInline(sb, text.substring(i + 2, end), baseSize)
                        if (sb.length > start) {
                            sb.setSpan(StyleSpan(Typeface.BOLD), start, sb.length, SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                        i = end + 2
                        continue
                    }
                }
                if (text[i] == '`') {
                    val end = text.indexOf('`', i + 1)
                    if (end != -1) {
                        val start = sb.length
                        sb.append(text.substring(i + 1, end))
                        if (sb.length > start) {
                            sb.setSpan(TypefaceSpan("monospace"), start, sb.length, SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                        i = end + 1
                        continue
                    }
                }
                if (text[i] == '*' && (i == 0 || text[i - 1] != '*')) {
                    val end = text.indexOf('*', i + 1)
                    if (end != -1) {
                        val start = sb.length
                        appendInline(sb, text.substring(i + 1, end), baseSize)
                        if (sb.length > start) {
                            sb.setSpan(StyleSpan(Typeface.ITALIC), start, sb.length, SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                        i = end + 1
                        continue
                    }
                }
                sb.append(text[i])
                i++
            }
        }

        private fun drawParagraph(text: String, paint: TextPaint, baseSize: Float, prefix: String = "", leftMargin: Float = margin) {
            val full = if (prefix.isEmpty()) text else prefix + text
            val span = buildInline(full, baseSize)
            val paintCopy = TextPaint(paint)
            paintCopy.textSize = baseSize
            val layout = layoutFor(span, paintCopy, (pageWidth - margin - leftMargin).toInt())
            drawLayout(layout, leftMargin)
        }

        private fun drawCodeBlock(code: String, language: String = "") {
            val highlighted = if (language.isBlank()) null else SyntaxHighlighter.highlight(code, language, false)
            if (fixDiagrams) {
                val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    typeface = monoTypeface ?: Typeface.MONOSPACE
                    textSize = 9f
                }
                val lines = if (code.isEmpty()) listOf("") else code.split('\n')
                val maxWidth = lines.maxOfOrNull { paint.measureText(it) } ?: 0f
                if (maxWidth > contentWidth) {
                    val scale = contentWidth / maxWidth
                    paint.textSize = (9f * scale).coerceAtLeast(4.5f)
                }
                val fm = paint.fontMetrics
                val lineHeight = (fm.descent - fm.ascent) + 2f
                var lineOffset = 0
                lines.forEach { line ->
                    ensureSpace(lineHeight)
                    val c = canvas
                    if (c != null) {
                        if (highlighted == null) {
                            c.drawText(line, margin, y - fm.ascent, paint)
                        } else {
                            drawColoredLine(c, paint, highlighted, line, lineOffset, margin, y - fm.ascent)
                        }
                    }
                    lineOffset += line.length + 1
                    y += lineHeight
                }
                y += 6f
            } else {
                val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = 9f
                }
                val span = SpannableString(code)
                if (code.isNotEmpty()) {
                    span.setSpan(TypefaceSpan("monospace"), 0, code.length, SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE)
                    if (highlighted != null) {
                        highlighted.spanStyles.forEach { range ->
                            val color = range.item.color
                            if (color != androidx.compose.ui.graphics.Color.Unspecified) {
                                span.setSpan(
                                    ForegroundColorSpan(color.toArgb()),
                                    range.start.coerceIn(0, code.length),
                                    range.end.coerceIn(0, code.length),
                                    SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
                                )
                            }
                        }
                    }
                }
                val layout = layoutFor(span, paint, contentWidth.toInt())
                drawLayout(layout, margin)
                y += 6f
            }
        }

        private fun drawColoredLine(
            canvas: Canvas,
            paint: TextPaint,
            highlighted: androidx.compose.ui.text.AnnotatedString,
            line: String,
            lineOffset: Int,
            x: Float,
            baseline: Float
        ) {
            if (line.isEmpty()) return
            var xPos = x
            var i = 0
            val n = line.length
            while (i < n) {
                val global = lineOffset + i
                val span = highlighted.spanStyles.firstOrNull { global >= it.start && global < it.end }
                val colorInt = span?.item?.color?.let { c ->
                    if (c == androidx.compose.ui.graphics.Color.Unspecified) null else c.toArgb()
                } ?: Color.BLACK
                paint.color = colorInt
                var j = i + 1
                while (j < n) {
                    val g = lineOffset + j
                    val next = highlighted.spanStyles.firstOrNull { g >= it.start && g < it.end }
                    val nextColor = next?.item?.color?.let { c ->
                        if (c == androidx.compose.ui.graphics.Color.Unspecified) null else c.toArgb()
                    } ?: Color.BLACK
                    if (nextColor != colorInt) break
                    j++
                }
                val segment = line.substring(i, j)
                canvas.drawText(segment, xPos, baseline, paint)
                xPos += paint.measureText(segment)
                i = j
            }
            paint.color = Color.BLACK
        }

        fun render(markdown: String): PdfDocument {
            val blocks = parseMarkdown(markdown)
            var first = true
            for (block in blocks) {
                when (block) {
                    is MdBlock.Heading -> {
                        val size = when (block.level) {
                            1 -> 20f
                            2 -> 17f
                            3 -> 14.5f
                            4 -> 13f
                            else -> 12f
                        }
                        if (!first) y += 8f
                        ensureSpace(size * 2f)
                        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.BLACK
                            textSize = size
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }
                        val span = buildInline(block.text, size)
                        val layout = layoutFor(span, paint, contentWidth.toInt())
                        drawLayout(layout, margin)
                        y += 5f
                        if (block.level == 1) {
                            ensureSpace(8f)
                            val c = canvas
                            if (c != null) {
                                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = Color.LTGRAY
                                    strokeWidth = 1f
                                }
                                c.drawLine(margin, y, pageWidth - margin, y, linePaint)
                            }
                            y += 8f
                        }
                        first = false
                    }
                    is MdBlock.Paragraph -> {
                        if (!first) y += 5f
                        ensureSpace(16f)
                        drawParagraph(block.text, bodyPaint, 11f)
                        y += 6f
                        first = false
                    }
                    is MdBlock.Bullet -> {
                        ensureSpace(16f)
                        drawParagraph(block.text, bodyPaint, 11f, prefix = "•  ", leftMargin = margin + 8f)
                        y += 4f
                        first = false
                    }
                    is MdBlock.Numbered -> {
                        ensureSpace(16f)
                        drawParagraph(block.text, bodyPaint, 11f, prefix = "${block.number}.  ", leftMargin = margin + 8f)
                        y += 4f
                        first = false
                    }
                    is MdBlock.Task -> {
                        ensureSpace(16f)
                        drawParagraph(
                            block.text, bodyPaint, 11f,
                            prefix = if (block.done) "☑  " else "☐  ",
                            leftMargin = margin + 8f
                        )
                        y += 4f
                        first = false
                    }
                    is MdBlock.Table -> {
                        y += 4f
                        val header = block.headers.joinToString("  |  ")
                        if (header.isNotEmpty()) {
                            drawParagraph(header, bodyPaint, 11f)
                        }
                        block.rows.forEach { row ->
                            drawParagraph(row.joinToString("  |  "), bodyPaint, 11f)
                        }
                        ensureSpace(6f)
                        val c = canvas
                        if (c != null) {
                            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.LTGRAY
                                strokeWidth = 1f
                            }
                            c.drawLine(margin, y, pageWidth - margin, y, linePaint)
                        }
                        y += 8f
                        first = false
                    }
                    is MdBlock.CodeBlock -> {
                        y += 4f
                        drawCodeBlock(block.text, block.language)
                        first = false
                    }
                    is MdBlock.MathBlock -> {
                        y += 4f
                        val bitmap = if (renderMath) LatexRenderer.render(block.latex, 54f, Color.BLACK) else null
                        if (bitmap != null) {
                            var w = bitmap.width / RENDER_SCALE
                            var h = bitmap.height / RENDER_SCALE
                            if (w > contentWidth) {
                                val factor = contentWidth / w
                                w *= factor
                                h *= factor
                            }
                            ensureSpace(h + 12f)
                            val c = canvas
                            if (c != null) {
                                val left = (pageWidth - w) / 2f
                                c.drawBitmap(bitmap, null, RectF(left, y, left + w, y + h), bitmapPaint)
                            }
                            y += h + 10f
                        } else {
                            drawParagraph("$$${block.latex}$$", bodyPaint, 11f)
                            y += 6f
                        }
                        first = false
                    }
                    is MdBlock.Spacer -> {
                        y += 4f
                    }
                }
            }
            if (page == null) startPage()
            finishPage()
            return doc
        }
    }

    fun writePdf(context: Context, markdown: String, title: String): File {
        val settings = SettingsRepository(context)
        val renderer = PdfRenderer(context, settings.fixDiagrams, settings.renderMath)
        val doc = renderer.render(markdown)
        val file = File(context.cacheDir, safeFileName(title, "pdf"))
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun share(context: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share"))
    }
}
