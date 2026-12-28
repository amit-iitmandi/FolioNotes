package com.folionotes.app.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

sealed class MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock()
    data class Paragraph(val text: String) : MarkdownBlock()
    data class BulletItem(val text: String) : MarkdownBlock()
    data class NumberedItem(val number: String, val text: String) : MarkdownBlock()
    data class BlockQuote(val text: String) : MarkdownBlock()
    data class CodeBlock(val code: String) : MarkdownBlock()
    data object Divider : MarkdownBlock()
}

object MarkdownParser {
    fun parseBlocks(raw: String): List<MarkdownBlock> {
        if (raw.isBlank()) return emptyList()
        val lines = raw.replace("\r\n", "\n").split("\n")
        val blocks = mutableListOf<MarkdownBlock>()
        var i = 0

        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            when {
                trimmed.isEmpty() -> {
                    i++
                }
                trimmed.startsWith("```") -> {
                    val codeLines = mutableListOf<String>()
                    i++
                    while (i < lines.size && !lines[i].trim().startsWith("```")) {
                        codeLines.add(lines[i])
                        i++
                    }
                    if (i < lines.size) i++
                    blocks.add(MarkdownBlock.CodeBlock(codeLines.joinToString("\n")))
                }
                trimmed.matches(Regex("^(-{3,}|\\*{3,}|_{3,})$")) -> {
                    blocks.add(MarkdownBlock.Divider)
                    i++
                }
                trimmed.startsWith("#") && trimmed.indexOf(' ') in 1..6 &&
                    trimmed.take(trimmed.indexOf(' ')).all { it == '#' } -> {
                    val level = trimmed.indexOf(' ')
                    blocks.add(MarkdownBlock.Heading(level, trimmed.substring(level + 1).trim()))
                    i++
                }
                trimmed.startsWith(">") -> {
                    val quoteLines = mutableListOf<String>()
                    while (i < lines.size && lines[i].trim().startsWith(">")) {
                        quoteLines.add(lines[i].trim().removePrefix(">").trim())
                        i++
                    }
                    blocks.add(MarkdownBlock.BlockQuote(quoteLines.joinToString("\n")))
                }
                trimmed.matches(Regex("^[-*+]\\s+.*")) -> {
                    blocks.add(MarkdownBlock.BulletItem(trimmed.substring(2).trim()))
                    i++
                }
                trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    val dot = trimmed.indexOf('.')
                    val num = trimmed.substring(0, dot + 1)
                    val text = trimmed.substring(dot + 1).trim()
                    blocks.add(MarkdownBlock.NumberedItem(num, text))
                    i++
                }
                else -> {
                    val paraLines = mutableListOf<String>()
                    while (i < lines.size) {
                        val cur = lines[i].trim()
                        if (cur.isEmpty() ||
                            cur.startsWith("```") ||
                            cur.startsWith(">") ||
                            (cur.startsWith("#") && cur.indexOf(' ') in 1..6 &&
                                cur.take(cur.indexOf(' ')).all { it == '#' }) ||
                            cur.matches(Regex("^[-*+]\\s+.*")) ||
                            cur.matches(Regex("^\\d+\\.\\s+.*")) ||
                            cur.matches(Regex("^(-{3,}|\\*{3,}|_{3,})$"))
                        ) {
                            break
                        }
                        paraLines.add(lines[i])
                        i++
                    }
                    blocks.add(MarkdownBlock.Paragraph(paraLines.joinToString("\n")))
                }
            }
        }
        return blocks
    }

    /** Strips common Markdown syntax for compact note card previews. */
    fun toPlainPreview(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("```[a-zA-Z]*\\n?"), "")
            .replace("```", "")
            .replace(Regex("(?m)^#{1,6}\\s+"), "")
            .replace(Regex("(?m)^>\\s?"), "")
            .replace(Regex("(?m)^[-*+]\\s+"), "• ")
            .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
            .replace(Regex("__(.+?)__"), "$1")
            .replace(Regex("~~(.+?)~~"), "$1")
            .replace(Regex("(?<!\\*)\\*(?!\\*)(.+?)(?<!\\*)\\*(?!\\*)"), "$1")
            .replace(Regex("`([^`]+)`"), "$1")
            .replace(Regex("\\[([^]]+)]\\(([^)]+)\\)"), "$1")
            .trim()
    }

    /** Pure-text helper for wrapping/prefixing editor text when a Markdown toolbar button is tapped. */
    fun applyInlineWrap(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        prefix: String,
        suffix: String = prefix
    ): Triple<String, Int, Int> {
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        val selected = text.substring(start, end)
        val updated = text.substring(0, start) + prefix + selected + suffix + text.substring(end)
        val newCursorStart = start + prefix.length
        val newCursorEnd = newCursorStart + selected.length
        return Triple(updated, newCursorStart, newCursorEnd)
    }

    fun applyLinePrefix(
        text: String,
        cursor: Int,
        prefix: String
    ): Pair<String, Int> {
        val safeCursor = cursor.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', startIndex = (safeCursor - 1).coerceAtLeast(0))
            .let { if (it == -1 || safeCursor == 0) 0 else it + 1 }
        val updated = text.substring(0, lineStart) + prefix + text.substring(lineStart)
        return updated to (safeCursor + prefix.length)
    }
}

object MarkdownSpanRenderer {
    fun renderInline(
        text: String,
        codeBg: Color,
        linkColor: Color
    ): AnnotatedString = buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                // Bold **...**
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        val startPos = length
                        append(text.substring(i + 2, end))
                        addStyle(SpanStyle(fontWeight = FontWeight.Bold), startPos, length)
                        i = end + 2
                    } else {
                        append("**"); i += 2
                    }
                }
                // Strikethrough ~~...~~
                text.startsWith("~~", i) -> {
                    val end = text.indexOf("~~", i + 2)
                    if (end != -1) {
                        val startPos = length
                        append(text.substring(i + 2, end))
                        addStyle(
                            SpanStyle(textDecoration = TextDecoration.LineThrough),
                            startPos,
                            length
                        )
                        i = end + 2
                    } else {
                        append("~~"); i += 2
                    }
                }
                // Inline code `...`
                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end != -1) {
                        val startPos = length
                        append(text.substring(i + 1, end))
                        addStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = codeBg,
                                fontSize = 13.5.sp
                            ),
                            startPos,
                            length
                        )
                        i = end + 1
                    } else {
                        append('`'); i++
                    }
                }
                // Italic *...*
                text[i] == '*' -> {
                    val end = text.indexOf('*', i + 1)
                    if (end != -1 && end > i + 1) {
                        val startPos = length
                        append(text.substring(i + 1, end))
                        addStyle(SpanStyle(fontStyle = FontStyle.Italic), startPos, length)
                        i = end + 1
                    } else {
                        append('*'); i++
                    }
                }
                // Link [label](url)
                text[i] == '[' -> {
                    val closeBracket = text.indexOf(']', i + 1)
                    val openParen = if (closeBracket != -1 && closeBracket + 1 < text.length && text[closeBracket + 1] == '(') closeBracket + 1 else -1
                    val closeParen = if (openParen != -1) text.indexOf(')', openParen + 1) else -1
                    if (closeBracket != -1 && openParen != -1 && closeParen != -1) {
                        val label = text.substring(i + 1, closeBracket)
                        val startPos = length
                        append(label)
                        addStyle(
                            SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline
                            ),
                            startPos,
                            length
                        )
                        i = closeParen + 1
                    } else {
                        append('['); i++
                    }
                }
                else -> {
                    append(text[i])
                    i++
                }
            }
        }
    }
}
