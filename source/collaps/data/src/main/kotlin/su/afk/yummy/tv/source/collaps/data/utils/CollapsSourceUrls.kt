package su.afk.yummy.tv.source.collaps.data.utils

import su.afk.yummy.tv.source.collaps.domain.model.CollapsTarget
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private const val COLLAPS_URL_PREFIX = "source://collaps/"
private const val DUB_QUERY_PREFIX = "dub="

/**
 * Формат внутренней ссылки: `source://collaps/<kind>/<externalId>/<season>/<episode>?dub=<encodedDubbing>`.
 * Позволяет плееру однозначно разрешить нужную серию и озвучку без хранения протухающих CDN-ссылок.
 */
internal fun CollapsTarget.toSourceUrl(): String {
    val encodedDub = URLEncoder.encode(dubbing, StandardCharsets.UTF_8.name())
    val encodedEp = URLEncoder.encode(episode, StandardCharsets.UTF_8.name())
    return "$COLLAPS_URL_PREFIX$kind/$externalId/$season/$encodedEp?$DUB_QUERY_PREFIX$encodedDub"
}

internal fun isCollapsSourceUrl(url: String): Boolean =
    url.startsWith(COLLAPS_URL_PREFIX, ignoreCase = true)

internal fun parseCollapsSourceUrl(url: String): CollapsTarget? {
    if (!isCollapsSourceUrl(url)) return null
    val withoutPrefix = url.substring(COLLAPS_URL_PREFIX.length)
    val pathPart = withoutPrefix.substringBefore('?')
    val queryPart = withoutPrefix.substringAfter('?', "")
    val segments = pathPart.split('/')
    if (segments.size != 4) return null

    val kind = segments[0].trim().lowercase().takeIf { it == "imdb" || it == "kp" } ?: return null
    val externalId = segments[1].trim().takeIf { it.isNotEmpty() } ?: return null
    val season = segments[2].toIntOrNull()?.takeIf { it >= 0 } ?: return null
    val episode = decodeUtf8(segments[3]).trim().takeIf { it.isNotEmpty() } ?: return null
    val dubbing = queryPart.split('&')
        .firstOrNull { it.startsWith(DUB_QUERY_PREFIX) }
        ?.removePrefix(DUB_QUERY_PREFIX)
        ?.let(::decodeUtf8)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: return null

    return CollapsTarget(
        kind = kind,
        externalId = externalId,
        season = season,
        episode = episode,
        dubbing = dubbing,
    )
}

private fun decodeUtf8(value: String): String =
    runCatching { URLDecoder.decode(value, StandardCharsets.UTF_8.name()) }.getOrDefault(value)
