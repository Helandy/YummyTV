package su.afk.yummy.tv.feature.posts.utils

import su.afk.yummy.tv.core.utils.formatting.htmlToPlainText
import su.afk.yummy.tv.core.utils.network.toHttpsUrl
import su.afk.yummy.tv.feature.posts.model.PostContentBlock

private val IMG_TAG_REGEX = Regex("""<img\b[^>]*>""", RegexOption.IGNORE_CASE)
private val SRC_ATTR_REGEX = Regex("""\bsrc\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val ALT_ATTR_REGEX = Regex("""\balt\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
private val BR_TAG_REGEX = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
private val LI_OPEN_REGEX = Regex("""<li\b[^>]*>""", RegexOption.IGNORE_CASE)
private val BLOCK_CLOSE_REGEX = Regex("""</(?:p|div|li|h[1-4]|blockquote)>""", RegexOption.IGNORE_CASE)
private val MULTI_NEWLINES_REGEX = Regex("""\n{3,}""")

actual fun String.parsePostContent(excludedImageUrl: String?): List<PostContentBlock> {
    val normalizedExcluded = excludedImageUrl?.toHttpsUrl()
    val result = mutableListOf<PostContentBlock>()
    var cursor = 0

    fun appendTextSegment(rawHtml: String) {
        val text = rawHtml
            .replace(BR_TAG_REGEX, "\n")
            .replace(LI_OPEN_REGEX, "• ")
            .replace(BLOCK_CLOSE_REGEX, "\n")
            .htmlToPlainText()
            .replace(MULTI_NEWLINES_REGEX, "\n\n")
            .trim()
        if (text.isNotBlank()) {
            result += PostContentBlock.Text(text)
        }
    }

    for (match in IMG_TAG_REGEX.findAll(this)) {
        if (match.range.first > cursor) {
            appendTextSegment(substring(cursor, match.range.first))
        }
        val tag = match.value
        val src = SRC_ATTR_REGEX.find(tag)?.groupValues?.getOrNull(1)?.toHttpsUrl()
        val alt = ALT_ATTR_REGEX.find(tag)?.groupValues?.getOrNull(1).orEmpty()
        if (src != null && src.startsWith("https://") && src != normalizedExcluded) {
            result += PostContentBlock.Image(src, alt)
        }
        cursor = match.range.last + 1
    }
    if (cursor < length) {
        appendTextSegment(substring(cursor))
    }
    return result
}
