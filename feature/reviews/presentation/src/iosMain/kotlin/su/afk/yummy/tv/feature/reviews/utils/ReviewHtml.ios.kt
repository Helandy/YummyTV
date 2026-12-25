package su.afk.yummy.tv.feature.reviews.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import su.afk.yummy.tv.core.utils.formatting.htmlToPlainText
import su.afk.yummy.tv.feature.reviews.model.ReviewContentBlock

private val REVIEW_IMG_REGEX = Regex("""<img\b[^>]*>""", RegexOption.IGNORE_CASE)
private val REVIEW_SRC_REGEX = Regex("""\bsrc\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val REVIEW_ALT_REGEX = Regex("""\balt\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
private val REVIEW_BR_REGEX = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
private val REVIEW_LI_REGEX = Regex("""<li\b[^>]*>""", RegexOption.IGNORE_CASE)
private val REVIEW_BLOCK_SPLIT_REGEX = Regex("""</?(?:p|div|h[1-3]|blockquote)\b[^>]*>""", RegexOption.IGNORE_CASE)

actual fun sanitizeReviewHtml(html: String): String = html.htmlToPlainText()

actual fun parseReviewBlocks(html: String): List<ReviewContentBlock> {
    var id = 0L
    val result = mutableListOf<ReviewContentBlock>()
    var cursor = 0

    fun appendParagraphs(raw: String) {
        val normalized = raw
            .replace(REVIEW_BR_REGEX, "\n")
            .replace(REVIEW_LI_REGEX, "• ")
        normalized.split(REVIEW_BLOCK_SPLIT_REGEX).forEach { chunk ->
            val text = chunk.htmlToPlainText().trim()
            if (text.isNotBlank()) {
                result += ReviewContentBlock.Paragraph(id = ++id, text = text)
            }
        }
    }

    for (match in REVIEW_IMG_REGEX.findAll(html)) {
        if (match.range.first > cursor) {
            appendParagraphs(html.substring(cursor, match.range.first))
        }
        val tag = match.value
        val src = REVIEW_SRC_REGEX.find(tag)?.groupValues?.getOrNull(1)
        val alt = REVIEW_ALT_REGEX.find(tag)?.groupValues?.getOrNull(1).orEmpty()
        if (src != null && src.startsWith("https://")) {
            result += ReviewContentBlock.Image(++id, src, alt)
        }
        cursor = match.range.last + 1
    }
    if (cursor < html.length) {
        appendParagraphs(html.substring(cursor))
    }
    return result.ifEmpty { listOf(ReviewContentBlock.Paragraph(1, "")) }
}

actual fun reviewAnnotatedText(block: ReviewContentBlock.Paragraph): AnnotatedString =
    buildAnnotatedString { append(block.text) }
