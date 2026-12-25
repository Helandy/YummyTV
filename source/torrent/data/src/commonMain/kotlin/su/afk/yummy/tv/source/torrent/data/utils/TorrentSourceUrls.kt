package su.afk.yummy.tv.source.torrent.data.utils

import io.ktor.http.decodeURLQueryComponent
import su.afk.yummy.tv.source.torrent.data.source.TorrentTarget

private const val PREFIX = "source://torrent/"

internal fun isTorrentSourceUrl(url: String): Boolean = url.startsWith(PREFIX, ignoreCase = true)

/** `source://torrent/{animeId}/{episode}?q={запрос}&q={запрос}`: серия и запросы закодированы. */
internal fun TorrentTarget.toSourceUrl(): String =
    PREFIX + animeId + "/" + episode.urlEncoded() +
        queries.joinToString(separator = "&", prefix = "?") { "q=" + it.urlEncoded() }

internal fun parseTorrentSourceUrl(url: String): TorrentTarget? {
    if (!isTorrentSourceUrl(url)) return null
    val body = url.substring(PREFIX.length)
    val path = body.substringBefore('?')
    val query = body.substringAfter('?', "")
    val parts = path.split('/')
    if (parts.size != 2) return null
    val animeId = parts[0].toIntOrNull() ?: return null
    val queries = query.split('&')
        .filter { it.startsWith("q=") }
        .map { it.removePrefix("q=").decodeURLQueryComponent(plusIsSpace = true) }
        .filter { it.isNotBlank() }
    if (queries.isEmpty()) return null
    return TorrentTarget(
        animeId = animeId,
        episode = parts[1].decodeURLQueryComponent(plusIsSpace = true),
        queries = queries,
    )
}
