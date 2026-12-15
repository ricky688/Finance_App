package com.example.vibefinance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class BulletItem(val indentLevel: Int, val text: String) : MarkdownBlock
    data class NumberedItem(val indentLevel: Int, val number: String, val text: String) : MarkdownBlock
    data class Quote(val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data object Divider : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
}

private val headingRegex = Regex("^(#{1,6})\\s+(.+?)\\s*#*$")
private val bulletRegex = Regex("^(\\s*)[-*+•]\\s+(.+)$")
private val numberedRegex = Regex("^(\\s*)(\\d+)\\.\\s+(.+)$")
private val dividerRegex = Regex("^\\s*(?:-{3,}|\\*{3,}|_{3,})\\s*$")
private val quoteRegex = Regex("^\\s*>\\s?(.*)$")

internal fun parseMarkdownBlocks(markdown: String): List<MarkdownBlock> {
    val normalized = markdown.replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.split('\n')
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraphBuffer = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            blocks += MarkdownBlock.Paragraph(paragraphBuffer.joinToString(" ").trim())
            paragraphBuffer.clear()
        }
    }

    var index = 0
    while (index < lines.size) {
        val rawLine = lines[index]
        val trimmed = rawLine.trim()

        if (trimmed.isEmpty()) {
            flushParagraph()
            index++
            continue
        }

        if (trimmed.startsWith("```")) {
            flushParagraph()
            val language = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            index++
            while (index < lines.size && !lines[index].trim().startsWith("```")) {
                codeLines += lines[index]
                index++
            }
            if (index < lines.size) index++ // skip closing fence
            blocks += MarkdownBlock.CodeBlock(language = language, code = codeLines.joinToString("\n").trimEnd())
            continue
        }

        if (dividerRegex.matches(rawLine)) {
            flushParagraph()
            blocks += MarkdownBlock.Divider
            index++
            continue
        }

        val headingMatch = headingRegex.matchEntire(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            blocks += MarkdownBlock.Heading(
                level = headingMatch.groupValues[1].length.coerceIn(1, 6),
                text = headingMatch.groupValues[2].trim()
            )
            index++
            continue
        }

        val quoteMatch = quoteRegex.matchEntire(rawLine)
        if (quoteMatch != null) {
            flushParagraph()
            val quoteLines = mutableListOf<String>()
            while (index < lines.size) {
                val m = quoteRegex.matchEntire(lines[index]) ?: break
                quoteLines += m.groupValues[1].trim()
                index++
            }
            blocks += MarkdownBlock.Quote(quoteLines.filter { it.isNotEmpty() }.joinToString("\n"))
            continue
        }

        val bulletMatch = bulletRegex.matchEntire(rawLine)
        if (bulletMatch != null) {
            flushParagraph()
            val leadingSpaces = bulletMatch.groupValues[1].replace("\t", "  ").length
            blocks += MarkdownBlock.BulletItem(
                indentLevel = (leadingSpaces / 2).coerceIn(0, 3),
                text = bulletMatch.groupValues[2].trim()
            )
            index++
            continue
        }

        val numberedMatch = numberedRegex.matchEntire(rawLine)
        if (numberedMatch != null) {
            flushParagraph()
            val leadingSpaces = numberedMatch.groupValues[1].replace("\t", "  ").length
            blocks += MarkdownBlock.NumberedItem(
                indentLevel = (leadingSpaces / 2).coerceIn(0, 3),
                number = numberedMatch.groupValues[2],
                text = numberedMatch.groupValues[3].trim()
            )
            index++
            continue
        }

        paragraphBuffer += trimmed
        index++
    }
    flushParagraph()
    return blocks
}

internal fun parseMarkdownInline(
    text: String,
    boldColor: Color,
    codeColor: Color,
    codeBackground: Color,
    linkColor: Color,
): AnnotatedString = buildAnnotatedString {
    var i = 0
    val len = text.length
    while (i < len) {
        // Escaped punctuation: \* \` \[ etc.
        if (text[i] == '\\' && i + 1 < len && text[i + 1] in "\\`*_{}[]()#+-.!~") {
            append(text[i + 1])
            i += 2
            continue
        }

        // Inline code: `code`
        if (text[i] == '`') {
            val end = text.indexOf('`', startIndex = i + 1)
            if (end > i + 1) {
                val startOffset = length
                append(" ")
                append(text.substring(i + 1, end))
                append(" ")
                addStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        color = codeColor,
                        background = codeBackground,
                    ),
                    start = startOffset,
                    end = length,
                )
                i = end + 1
                continue
            }
        }

        // Markdown link: [label](https://...)
        if (text[i] == '[') {
            val closeBracket = text.indexOf(']', startIndex = i + 1)
            if (closeBracket > i + 1 && closeBracket + 1 < len && text[closeBracket + 1] == '(') {
                val closeParen = text.indexOf(')', startIndex = closeBracket + 2)
                if (closeParen > closeBracket + 2) {
                    val label = text.substring(i + 1, closeBracket)
                    val url = text.substring(closeBracket + 2, closeParen).trim()
                    val safeUrl = url.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                    val startOffset = length
                    append(parseMarkdownInline(label, boldColor, codeColor, codeBackground, linkColor))
                    if (safeUrl != null) {
                        addLink(
                            url = LinkAnnotation.Url(
                                url = safeUrl,
                                styles = TextLinkStyles(
                                    style = SpanStyle(
                                        color = linkColor,
                                        textDecoration = TextDecoration.Underline,
                                    )
                                )
                            ),
                            start = startOffset,
                            end = length,
                        )
                    }
                    i = closeParen + 1
                    continue
                }
            }
        }

        // Bold + Italic: ***text***
        if (text.startsWith("***", i)) {
            val end = text.indexOf("***", startIndex = i + 3)
            if (end > i + 3) {
                val startOffset = length
                append(parseMarkdownInline(text.substring(i + 3, end), boldColor, codeColor, codeBackground, linkColor))
                addStyle(
                    SpanStyle(
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Italic,
                        color = boldColor,
                    ),
                    start = startOffset,
                    end = length,
                )
                i = end + 3
                continue
            }
        }

        // Bold: **text** or __text__
        if (text.startsWith("**", i) || text.startsWith("__", i)) {
            val delim = text.substring(i, i + 2)
            val end = text.indexOf(delim, startIndex = i + 2)
            if (end > i + 2) {
                val startOffset = length
                append(parseMarkdownInline(text.substring(i + 2, end), boldColor, codeColor, codeBackground, linkColor))
                addStyle(
                    SpanStyle(
                        fontWeight = FontWeight.SemiBold,
                        color = boldColor,
                    ),
                    start = startOffset,
                    end = length,
                )
                i = end + 2
                continue
            }
        }

        // Strikethrough: ~~text~~
        if (text.startsWith("~~", i)) {
            val end = text.indexOf("~~", startIndex = i + 2)
            if (end > i + 2) {
                val startOffset = length
                append(parseMarkdownInline(text.substring(i + 2, end), boldColor, codeColor, codeBackground, linkColor))
                addStyle(
                    SpanStyle(textDecoration = TextDecoration.LineThrough),
                    start = startOffset,
                    end = length,
                )
                i = end + 2
                continue
            }
        }

        // Italic: *text* (and word-boundary safe _text_)
        if (text[i] == '*' || (text[i] == '_' && (i == 0 || !text[i - 1].isLetterOrDigit()))) {
            val delim = text[i]
            val end = text.indexOf(delim, startIndex = i + 1)
            val validBoundary = end > i + 1 &&
                (delim == '*' || end + 1 >= len || !text[end + 1].isLetterOrDigit()) &&
                !text[i + 1].isWhitespace()
            if (validBoundary) {
                val startOffset = length
                append(parseMarkdownInline(text.substring(i + 1, end), boldColor, codeColor, codeBackground, linkColor))
                addStyle(
                    SpanStyle(fontStyle = FontStyle.Italic),
                    start = startOffset,
                    end = length,
                )
                i = end + 1
                continue
            }
        }

        append(text[i])
        i++
    }
}

@Composable
internal fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val colorScheme = MaterialTheme.colorScheme
    val boldColor = colorScheme.onSurface
    val codeColor = colorScheme.primary
    val codeBackground = colorScheme.surfaceContainerHighest
    val linkColor = colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        blocks.forEachIndexed { idx, block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    if (idx > 0) {
                        Spacer(Modifier.height(if (block.level <= 2) 4.dp else 2.dp))
                    }
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        2 -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        else -> MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    }
                    val color = if (block.level <= 2) colorScheme.onSurface else colorScheme.primary
                    val annotated = remember(block.text, boldColor, codeColor, codeBackground, linkColor) {
                        parseMarkdownInline(block.text, boldColor, codeColor, codeBackground, linkColor)
                    }
                    Text(
                        text = annotated,
                        style = style,
                        color = color,
                    )
                }

                is MarkdownBlock.BulletItem -> {
                    val annotated = remember(block.text, boldColor, codeColor, codeBackground, linkColor) {
                        parseMarkdownInline(block.text, boldColor, codeColor, codeBackground, linkColor)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 14).dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (block.indentLevel == 0) "•" else "◦",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 19.sp,
                            ),
                            color = colorScheme.primary,
                        )
                        Text(
                            text = annotated,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.NumberedItem -> {
                    val annotated = remember(block.text, boldColor, codeColor, codeBackground, linkColor) {
                        parseMarkdownInline(block.text, boldColor, codeColor, codeBackground, linkColor)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 14).dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${block.number}.",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 19.sp,
                            ),
                            color = colorScheme.primary,
                        )
                        Text(
                            text = annotated,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.Quote -> {
                    val annotated = remember(block.text, boldColor, codeColor, codeBackground, linkColor) {
                        parseMarkdownInline(block.text, boldColor, codeColor, codeBackground, linkColor)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colorScheme.primary.copy(alpha = 0.7f))
                            )
                            Text(
                                text = annotated,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = block.code,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                            ),
                            color = colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    val annotated = remember(block.text, boldColor, codeColor, codeBackground, linkColor) {
                        parseMarkdownInline(block.text, boldColor, codeColor, codeBackground, linkColor)
                    }
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
