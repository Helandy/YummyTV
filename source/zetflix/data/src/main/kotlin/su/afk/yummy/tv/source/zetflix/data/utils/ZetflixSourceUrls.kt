package su.afk.yummy.tv.source.zetflix.data.utils

import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixTarget
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private const val ZETFLIX_URL_PREFIX = "source://zetflix/"
private const val DUB_QUERY_PREFIX = "dub="

/**
 * Формат внутренней ссылки: `source://zetflix/<kind>/<externalId>/<season>/<episode>?dub=<encodedDubbing>&catalog=<encodedUrl>`.
 * Позволяет плееру однозначно разрешить нужную серию и озвучку без хранения протухающих CDN-ссылок.
 */
internal fun ZetflixTarget.toSourceUrl(): String {
    val encodedDub = URLEncoder.encode(dubbing, StandardCharsets.UTF_8.name())
    val encodedEp = URLEncoder.encode(episode, StandardCharsets.UTF_8.name())
    val catalog = URLEncoder.encode(catalogUrl, StandardCharsets.UTF_8.name())
    return "$ZETFLIX_URL_PREFIX$kind/$externalId/$season/$encodedEp?$DUB_QUERY_PREFIX$encodedDub&catalog=$catalog"
}

internal fun isZetflixSourceUrl(url: String): Boolean =
    url.startsWith(ZETFLIX_URL_PREFIX, ignoreCase = true)

internal fun parseZetflixSourceUrl(url: String): ZetflixTarget? {
    if (!isZetflixSourceUrl(url)) return null
    val withoutPrefix = url.substring(ZETFLIX_URL_PREFIX.length)
    val pathPart = withoutPrefix.substringBefore('?')
    val queryPart = withoutPrefix.substringAfter('?', "")
    val segments = pathPart.split('/')
    if (segments.size != 4) return null

    val kind = segments[0].trim().lowercase().takeIf { it == "kp" } ?: return null
    val externalId = segments[1].trim().takeIf { (it.toLongOrNull() ?: 0) > 0 } ?: return null
    val season = segments[2].toIntOrNull()?.takeIf { it >= 0 } ?: return null
    val episode = decodeUtf8(segments[3]).trim().takeIf { it.isNotEmpty() } ?: return null
    val dubbing = queryPart.split('&')
        .firstOrNull { it.startsWith(DUB_QUERY_PREFIX) }
        ?.removePrefix(DUB_QUERY_PREFIX)
        ?.let(::decodeUtf8)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: return null

    val catalog = queryPart.split('&').singleOrNull { it.startsWith("catalog=") } ?: return null
    val address = decodeUtf8(catalog.removePrefix("catalog="))
    if (publicHttps(address) == null) return null
    return ZetflixTarget(
        kind = kind,
        externalId = externalId,
        season = season,
        episode = episode,
        dubbing = dubbing,
        catalogUrl = address,
    )
}

private fun decodeUtf8(value: String): String =
    runCatching { URLDecoder.decode(value, StandardCharsets.UTF_8.name()) }.getOrDefault(value)
