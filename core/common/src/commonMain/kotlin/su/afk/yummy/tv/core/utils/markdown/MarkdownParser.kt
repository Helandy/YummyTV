package su.afk.yummy.tv.core.utils.markdown

private const val MAX_DEPTH = 3
private val headingRegex = Regex("""^(#{1,6})\s+(.*?)\s*#*\s*$""")
private val dividerRegex = Regex("""^(-{3,}|\*{3,}|_{3,})$""")
private val listRegex = Regex("""^(\s*)([-*+]|\d{1,9}[.)])\s+(.*)$""")
private val checkboxRegex = Regex("""^\[([ xX])]\s+(.*)$""")
private val htmlTagRegex = Regex("""</?[a-zA-Z][^<>]*>|<!--.*?-->""")
private val lineBreakRegex = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
private const val URL_TRAILING = ".,;:!?)"

/**
 * Разбирает markdown из описания GitHub-релиза в блоки: заголовки, абзацы, списки (с вложенностью,
 * нумерованные, чекбоксы), цитаты, блоки кода и разделители. Внутри строк понимает `**жирный**`,
 * `*курсив*`, `~~зачёркнутый~~`, `` `код` ``, `[ссылки](url)` и голые URL; картинки и HTML-теги
 * отбрасываются. Подряд идущие пустые строки схлопываются.
 */
fun String.parseMarkdown(): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    val code = StringBuilder()
    var inCode = false

    for (raw in replace("\r\n", "\n").replace(lineBreakRegex, "\n").lines()) {
        val line = raw.trimEnd()
        val content = line.trimStart()

        when {
            content.startsWith("```") || content.startsWith("~~~") -> {
                if (inCode) {
                    blocks += MarkdownBlock.Code(code.toString().trimEnd('\n'))
                    code.clear()
                }
                inCode = !inCode
            }

            inCode -> code.append(line).append('\n')
            content.isNotEmpty() -> parseLine(line, content)?.let { blocks += it }
        }
    }
    if (inCode && code.isNotBlank()) blocks += MarkdownBlock.Code(code.toString().trimEnd('\n'))
    return blocks
}

private fun parseLine(
    line: String,
    content: String,
): MarkdownBlock? {
    val headingMatch = headingRegex.matchEntire(content)
    val listMatch = if (headingMatch == null) listRegex.matchEntire(line) else null
    return when {
        headingMatch != null -> parseHeading(headingMatch)
        dividerRegex.matches(content) -> MarkdownBlock.Divider
        content.startsWith(">") ->
            parseInline(content.trimStart('>', ' ')).takeIf { it.isNotEmpty() }?.let(MarkdownBlock::Quote)
        listMatch != null -> parseListBlock(listMatch)
        else -> parseInline(content).takeIf { it.isNotEmpty() }?.let(MarkdownBlock::Paragraph)
    }
}

private fun parseHeading(match: MatchResult): MarkdownBlock? {
    val spans = parseInline(match.groupValues[2])
    return if (spans.isEmpty()) null else MarkdownBlock.Heading(match.groupValues[1].length, spans)
}

private fun parseListBlock(match: MatchResult): MarkdownBlock? {
    val indent = match.groupValues[1].replace("\t", "    ").length
    val depth = (indent / 2).coerceAtMost(MAX_DEPTH)
    val marker = match.groupValues[2]
    var text = match.groupValues[3]
    var prefix = ""
    checkboxRegex.matchEntire(text)?.let { box ->
        prefix = if (box.groupValues[1] == " ") "☐ " else "☑ "
        text = box.groupValues[2]
    }
    val spans = parseInline(text).let { if (prefix.isEmpty()) it else listOf(MarkdownSpan(prefix)) + it }
    if (spans.isEmpty()) return null
    val number = marker.takeIf { it.first().isDigit() }?.dropLast(1)?.toIntOrNull()
    return if (number != null) MarkdownBlock.Numbered(number, depth, spans) else MarkdownBlock.Bullet(depth, spans)
}

/** Инлайн-разметка одной строки; соседние фрагменты с одинаковым оформлением склеиваются. */
internal fun parseInline(text: String): List<MarkdownSpan> = InlineMarkdownParser(text).parse()

private class InlineMarkdownParser(private val text: String) {
    private val spans = mutableListOf<MarkdownSpan>()
    private val buffer = StringBuilder()
    private var bold = false
    private var italic = false
    private var strike = false
    private var index = 0

    fun parse(): List<MarkdownSpan> {
        while (index < text.length) {
            step()
        }
        flush()
        return spans.mergeNeighbours().trimEdges()
    }

    private fun step() {
        val c = text[index]
        val next = text.getOrNull(index + 1)
        when {
            c == '\\' && next != null && next in ESCAPABLE_CHARS -> {
                buffer.append(next)
                index += 2
            }

            c == '`' -> consumeInlineCode()
            c == '!' && next == '[' && tryConsumeImage() -> Unit
            c == '[' -> consumeMarkdownLink()
            c == '<' && tryConsumeHtmlTag() -> Unit
            isBareUrlStart() -> consumeBareUrl()
            text.startsWith("**", index) || text.startsWith("__", index) -> toggleBold()
            text.startsWith("~~", index) -> toggleStrike()
            tryToggleItalic(c) -> Unit
            else -> {
                buffer.append(c)
                index++
            }
        }
    }

    private fun consumeInlineCode() {
        val end = text.indexOf('`', index + 1)
        if (end > index + 1) {
            flush()
            flush(code = true, override = text.substring(index + 1, end))
            index = end + 1
        } else {
            buffer.append('`')
            index++
        }
    }

    private fun tryConsumeImage(): Boolean {
        val end = imageEnd(text, index + 1)
        if (end == -1) return false
        index = end
        return true
    }

    private fun consumeMarkdownLink() {
        val parsed = parseMarkdownLink(text, index)
        if (parsed != null) {
            flush()
            flush(link = parsed.url, override = parsed.label)
            index = parsed.nextIndex
        } else {
            buffer.append('[')
            index++
        }
    }

    private fun tryConsumeHtmlTag(): Boolean {
        val match = htmlTagRegex.matchAt(text, index) ?: return false
        index = match.range.last + 1
        return true
    }

    private fun isBareUrlStart(): Boolean = text.startsWith("http://", index) || text.startsWith("https://", index)

    private fun consumeBareUrl() {
        val end = bareUrlEnd(text, index)
        flush()
        val url = text.substring(index, end)
        flush(link = url, override = url)
        index = end
    }

    private fun toggleBold() {
        if (bold || canOpen(text, index + 2)) {
            flush()
            bold = !bold
        } else {
            buffer.append(text, index, index + 2)
        }
        index += 2
    }

    private fun toggleStrike() {
        if (strike || canOpen(text, index + 2)) {
            flush()
            strike = !strike
        } else {
            buffer.append("~~")
        }
        index += 2
    }

    private fun tryToggleItalic(c: Char): Boolean {
        if (c != '*' && c != '_') return false
        if (!italic && !canOpen(text, index + 1)) return false
        val prev = text.getOrNull(index - 1)
        if (c == '_' && !italic && prev?.isLetterOrDigit() == true) return false
        flush()
        italic = !italic
        index++
        return true
    }

    private fun flush(
        link: String? = null,
        code: Boolean = false,
        override: String? = null,
    ) {
        val value = override ?: buffer.toString()
        buffer.clear()
        if (value.isEmpty()) return
        spans += MarkdownSpan(value, bold = bold, italic = italic, strike = strike, code = code, link = link)
    }

    private companion object {
        const val ESCAPABLE_CHARS = "\\`*_{}[]()#+-.!~>"
    }
}

private data class ParsedLink(
    val label: String,
    val url: String,
    val nextIndex: Int,
)

private fun parseMarkdownLink(
    text: String,
    start: Int,
): ParsedLink? {
    val labelEnd = text.indexOf("](", start + 1)
    val urlEnd = if (labelEnd == -1) -1 else text.indexOf(')', labelEnd + 2)
    if (labelEnd == -1 || urlEnd == -1) return null
    val label = text.substring(start + 1, labelEnd).replace(Regex("""[*_`~]"""), "")
    val url = text.substring(labelEnd + 2, urlEnd).trim().substringBefore(' ')
    return ParsedLink(label = label.ifEmpty { url }, url = url, nextIndex = urlEnd + 1)
}

private fun bareUrlEnd(
    text: String,
    start: Int,
): Int {
    var end = start
    while (end < text.length && !text[end].isWhitespace() && text[end] != '<') end++
    while (end > start && text[end - 1] in URL_TRAILING) end--
    return end
}

/** Индекс за концом `![alt](url)`, начинающегося с `[` в [bracket], либо -1. */
private fun imageEnd(
    text: String,
    bracket: Int,
): Int {
    val mid = text.indexOf("](", bracket)
    if (mid == -1) return -1
    val end = text.indexOf(')', mid + 2)
    return if (end == -1) -1 else end + 1
}

private fun canOpen(
    text: String,
    index: Int,
): Boolean {
    val ch = text.getOrNull(index) ?: return false
    return !ch.isWhitespace()
}

private fun List<MarkdownSpan>.mergeNeighbours(): List<MarkdownSpan> {
    val result = mutableListOf<MarkdownSpan>()
    for (span in this) {
        val last = result.lastOrNull()
        val unlinked = last?.link == null && span.link == null
        if (last != null && unlinked && last.copy(text = "") == span.copy(text = "")) {
            result[result.lastIndex] = last.copy(text = last.text + span.text)
        } else {
            result += span
        }
    }
    return result
}

private fun List<MarkdownSpan>.trimEdges(): List<MarkdownSpan> {
    if (isEmpty()) return this
    val trimmed = toMutableList()
    trimmed[0] = trimmed[0].copy(text = trimmed[0].text.trimStart())
    trimmed[trimmed.lastIndex] = trimmed.last().copy(text = trimmed.last().text.trimEnd())
    return trimmed.filter { it.text.isNotEmpty() }
}
