package su.afk.yummy.tv.core.utils.kodik

fun normalizeIframeUrl(url: String): String = when {
    url.startsWith("//") -> "https:$url"
    url.startsWith("http") -> url
    else -> "https://$url"
}
