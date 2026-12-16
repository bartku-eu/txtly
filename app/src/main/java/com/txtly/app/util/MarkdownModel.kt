package com.txtly.app.util

sealed class MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class Paragraph(val text: String) : MdBlock()
    data class Bullet(val text: String) : MdBlock()
    data class Numbered(val number: Int, val text: String) : MdBlock()
    data class CodeBlock(val text: String) : MdBlock()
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
