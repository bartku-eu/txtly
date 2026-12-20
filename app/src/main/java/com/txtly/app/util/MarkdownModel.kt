package com.txtly.app.util

sealed class MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class Paragraph(val text: String) : MdBlock()
    data class Bullet(val text: String) : MdBlock()
    data class Numbered(val number: Int, val text: String) : MdBlock()
    data class CodeBlock(val text: String, val language: String = "") : MdBlock()
    data class Task(val text: String, val done: Boolean) : MdBlock()
    data class Table(
        val headers: List<String>,
        val alignments: List<Int>,
        val rows: List<List<String>>
    ) : MdBlock()
    data class MathBlock(val latex: String) : MdBlock()
    object Spacer : MdBlock()
}

fun parseMarkdown(text: String): List<MdBlock> {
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
        if (trimmed.startsWith("```")) {
            flushPara()
            val language = trimmed.removePrefix("```").trim().substringBefore(' ').lowercase()
            val code = StringBuilder()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                code.append(lines[i]).append('\n')
                i++
            }
            blocks.add(MdBlock.CodeBlock(code.toString().trimEnd(), language))
            i++
            continue
        }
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
        val headingMatch = Regex("^(#{1,6})\\s+(.*)$").find(trimmed)
        if (headingMatch != null) {
            flushPara()
            blocks.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2]))
            i++
            continue
        }
        // GFM table: header line starting with a pipe (or containing one) followed by separator row.
        if (trimmed.contains('|') && i + 1 < lines.size && isTableSeparator(lines[i + 1].trim())) {
            flushPara()
            val headers = splitTableRow(trimmed)
            val sepCells = splitTableRow(lines[i + 1].trim())
            val aligns = headers.indices.map { col ->
                val sep = sepCells.getOrNull(col)?.trim().orEmpty()
                when {
                    sep.startsWith(":") && sep.endsWith(":") -> 1
                    sep.endsWith(":") -> 2
                    else -> 0
                }
            }
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size) {
                val rowLine = lines[i].trim()
                if (rowLine.isEmpty() || !rowLine.contains('|')) break
                val cells = splitTableRow(rowLine)
                rows.add(headers.indices.map { cells.getOrNull(it).orEmpty() })
                i++
            }
            blocks.add(MdBlock.Table(headers, aligns, rows))
            continue
        }
        val taskMatch = Regex("^[-*+]\\s+\\[([ xX])\\]\\s+(.*)$").find(trimmed)
        if (taskMatch != null) {
            flushPara()
            blocks.add(MdBlock.Task(taskMatch.groupValues[2], taskMatch.groupValues[1].equals("x", true)))
            i++
            continue
        }
        if (Regex("^[-*+]\\s+(.*)$").matches(trimmed)) {
            flushPara()
            blocks.add(MdBlock.Bullet(trimmed.substringAfter(' ').trim()))
            i++
            continue
        }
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

private fun isTableSeparator(line: String): Boolean {
    if (!line.contains('-')) return false
    val cells = splitTableRow(line)
    if (cells.isEmpty()) return false
    return cells.all { cell ->
        val c = cell.trim().removePrefix(":").removeSuffix(":")
        c.length >= 3 && c.all { it == '-' }
    }
}

private fun splitTableRow(line: String): List<String> {
    var s = line.trim()
    if (s.startsWith("|")) s = s.removePrefix("|")
    if (s.endsWith("|")) s = s.removeSuffix("|")
    return s.split('|').map { it.trim() }
}

/** Shared math delimiter heuristic (keeps prices such as `$5 and $10` intact). */
fun isMathCandidate(text: String, start: Int, end: Int, delim: String): Boolean {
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
