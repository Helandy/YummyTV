package su.afk.yummy.tv.core.utils.formatting

private val HTML_TAG_REGEX = Regex("<[^>]+>|<[a-zA-Z/][^>]*$")
private val WHITESPACE_REGEX = Regex("\\s+")

/** Removes HTML tags like `<b>`, replacing each with [replacement]; also drops a tag cut off at the end by truncation. */
fun String.stripHtmlTags(replacement: String = ""): String =
    replace(HTML_TAG_REGEX, replacement)

/** Decodes the small set of HTML entities that show up in API responses. */
fun String.decodeCommonHtmlEntities(): String =
    replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")

/** Converts HTML markup to readable plain text: tags become spaces, entities are decoded. */
fun String.htmlToPlainText(): String =
    stripHtmlTags(" ")
        .decodeCommonHtmlEntities()
        .replace(WHITESPACE_REGEX, " ")
        .trim()

/** Preserve paragraph breaks in long posts and reviews and omit non-visible content. */
fun String.htmlToParagraphs(): String = this
    .replace(Regex("""(?is)<(script|style)[^>]*>.*?</\1>"""), "")
    .replace(Regex("""(?i)<br\s*/?>"""), "\n")
    .replace(Regex("""(?i)</(p|div|li|blockquote|h[1-6])\s*>"""), "\n\n")
    .stripHtmlTags()
    .decodeCommonHtmlEntities()
    .trim()
