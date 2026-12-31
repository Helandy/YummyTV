package su.afk.yummy.tv.feature.details.utils

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/** Parses only the same site hosts and catalog path accepted by Android; never fetches the supplied URL. */
fun desktopAnimeSiteSlug(input: String): String? {
    val uri = runCatching { URI(input.trim()) }.getOrNull() ?: return null
    if (uri.scheme?.lowercase(Locale.ROOT) !in setOf("http", "https")) return null
    if (uri.host?.lowercase(Locale.ROOT) !in SITE_HOSTS || uri.userInfo != null) return null
    val parts = uri.rawPath?.split('/') ?: return null
    val hasCatalogPrefix = parts.size >= 4 && parts[0].isEmpty() && parts[1] == CATALOG_ITEM_SEGMENT
    if (!hasCatalogPrefix || parts[2] != CATALOG_ITEM_SUBSEGMENT) {
        return null
    }
    // URLDecoder treats + as a space in form data; in a path it is a literal plus.
    val slug =
        runCatching { URLDecoder.decode(parts[3].replace("+", "%2B"), StandardCharsets.UTF_8.name()) }.getOrNull()
            ?: return null
    if (slug.isBlank() || slug.length > 255 || slug in setOf(".", "..")) return null
    // The shared resolver interpolates this into an API path; do not admit URL delimiters,
    // escapes or whitespace that could alter its request target after decoding.
    if (slug.any { !it.isLetterOrDigit() && it !in "-_." }) return null
    return slug
}
