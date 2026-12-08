package com.txtly.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider

import android.graphics.Canvas
import android.graphics.Color as GColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import java.io.File
import java.io.FileWriter

object ExportUtils {
    fun toHtml(markdown: String, title: String): String {
        val sb = StringBuilder()
        sb.append("<!DOCTYPE html><html><head><meta charset='utf-8'><title>")
        sb.append(escape(title))
        sb.append("</title><style>body{font-family:sans-serif;line-height:1.6;padding:24px;}code{background:#eee;padding:2px 4px;border-radius:4px;}pre{background:#f4f4f4;padding:12px;border-radius:8px;overflow:auto;}h1{border-bottom:1px solid #ccc;}</style></head><body>")
        val lines = markdown.split("\n")
        var inCode = false
        val para = StringBuilder()
        fun flushPara() {
            if (para.isNotEmpty()) {
                sb.append("<p>").append(inline(para.toString())).append("</p>")
                para.setLength(0)
            }
        }
        for (line in lines) {
            val t = line.trim()
            if (t.startsWith("```")) {
                flushPara()
                if (inCode) { sb.append("</code></pre>"); inCode = false } else { sb.append("<pre><code>"); inCode = true }
                continue
            }
            if (inCode) { sb.append(escape(line)).append("\n"); continue }
            if (t.isEmpty()) { flushPara(); continue }
            val hm = Regex("^(#{1,6})\\s+(.*)$").find(t)
            if (hm != null) {
                flushPara()
                val lvl = hm.groupValues[1].length
                sb.append("<h$lvl>").append(inline(hm.groupValues[2])).append("</h$lvl>")
                continue
            }
            if (Regex("^[-*+]\\s+(.*)$").matches(t)) {
                flushPara()
                sb.append("<li>").append(inline(t.substringAfter(' ').trim())).append("</li>")
                continue
            }
            para.append(line).append(" ")
        }
        flushPara()
        if (inCode) sb.append("</code></pre>")
        sb.append("</body></html>")
        return sb.toString()
    }

    private fun inline(text: String): String {
        var s = escape(text)
        s = s.replace(Regex("\\*\\*(.+?)\\*\\*")) { "<strong>${it.groupValues[1]}</strong>" }
        s = s.replace(Regex("`(.+?)`")) { "<code>${it.groupValues[1]}</code>" }
        // pass through span tags already escaped? We escaped all, so unescape span? Simpler: don't escape span tags by handling before escape. We'll leave spans as text.
        return s
    }

    private fun escape(s: String): String = s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")

    fun writeHtml(context: Context, markdown: String, title: String): File {
        val file = File(context.cacheDir, "${title}.html")
        FileWriter(file).use { it.write(toHtml(markdown, title)) }
        return file
    }

    fun writePdf(context: Context, markdown: String, title: String): File {
        val file = File(context.cacheDir, "${title}.pdf")
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint().apply { color = GColor.BLACK; textSize = 12f; isAntiAlias = true }
        var y = 40f
        for (line in markdown.split("\n")) {
            if (y > 800f) break
            canvas.drawText(line.take(90), 40f, y, paint)
            y += 16f
        }
        doc.finishPage(page)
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
