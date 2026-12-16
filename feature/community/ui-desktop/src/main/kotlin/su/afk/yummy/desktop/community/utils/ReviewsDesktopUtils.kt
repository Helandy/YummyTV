package su.afk.yummy.desktop.community.utils

private val HtmlTagRegex = Regex("<[^>]+>")
private val WhitespaceRegex = Regex("\\s+")

internal fun String.stripReviewHtml(): String =
    replace(HtmlTagRegex, " ").replace(WhitespaceRegex, " ").trim()
