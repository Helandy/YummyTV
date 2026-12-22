package su.afk.yummy.tv.feature.details.utils

import android.net.Uri

/** Slug тайтла из ссылки сайта `https://<хост yani>/catalog/item/{slug}`; для других ссылок — null. */
fun Uri.toAnimeSiteSlug(): String? {
    if (scheme != "https" && scheme != "http") return null
    if (host?.lowercase() !in SITE_HOSTS) return null
    val segments = pathSegments
    if (segments.size < 3) return null
    if (segments[0] != CATALOG_ITEM_SEGMENT || segments[1] != CATALOG_ITEM_SUBSEGMENT) return null
    return segments[2].takeIf { it.isNotBlank() }
}
