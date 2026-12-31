// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.fenix.data.utils

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import su.afk.yummy.tv.source.fenix.data.dto.FenixAccessDto
import su.afk.yummy.tv.source.fenix.data.dto.FenixEpisodeDetailDto
import su.afk.yummy.tv.source.fenix.data.dto.FenixEpisodeDto
import su.afk.yummy.tv.source.fenix.data.dto.FenixPlaylistDto
import su.afk.yummy.tv.source.fenix.data.model.FenixEdgeAccess
import su.afk.yummy.tv.source.fenix.data.model.FenixPage

private const val DEFAULT_EDITION = "tv"
private const val FENIX_ORIGIN = "https://fenixplay.xyz"

private val PAGE_URL =
    Regex("""^https://fenixplay\.xyz(/(vod|embed)/[A-Za-z0-9_.-]{1,2048})(?:\?([^#\s]*))?(?:#.*)?$""")
private val MEDIA_URL = Regex("""^https://(?:[a-z0-9-]+\.)*fenixplay\.xyz/""")
private val SLUG = Regex("^[A-Za-z0-9_-]{1,200}$")
private val PLAYLIST_MARKER = Regex("""FENIX_PLAYLIST\s*=\s*(?=\{)""")
private val ACCESS_MARKER = Regex("""FENIX_MEDIA_ACCESS\s*=\s*(?=\{)""")
private val json = Json { ignoreUnknownKeys = true }

/** Страница плеера Fenix (`/vod/{токен}` или `/embed/{токен}?ep=…&edition=…`); другие хосты и пути не принимаются. */
internal fun parseFenixPage(url: String): FenixPage? {
    val match = PAGE_URL.find(url) ?: return null
    val query = match.groupValues[3].split('&').mapNotNull { part ->
        part.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] }
    }.toMap()
    return FenixPage(
        path = match.groupValues[1],
        isVod = match.groupValues[2] == "vod",
        episode = query["ep"]?.toIntOrNull()?.takeIf { it > 0 },
        edition = query["edition"]?.lowercase()?.takeIf { it.isNotEmpty() },
    )
}

/** Адрес страницы `/vod/` для токена серии из ответа сервера; `null` для испорченного токена. */
internal fun fenixVodPageUrl(token: String): String? = "$FENIX_ORIGIN/vod/$token".takeIf { PAGE_URL.matches(it) }

/** Список серий из `window.FENIX_PLAYLIST = {…}`; `null`, если страница устроена иначе. */
internal fun fenixPlaylist(html: String): FenixPlaylistDto? =
    jsonObjectAfter(html, PLAYLIST_MARKER)?.let { decode<FenixPlaylistDto>(it) }

/** Токен доступа к медиа из `window.FENIX_MEDIA_ACCESS = {…}`. */
internal fun fenixAccessToken(html: String): String? =
    jsonObjectAfter(html, ACCESS_MARKER)?.let { decode<FenixAccessDto>(it) }?.token?.takeIf { it.isNotBlank() }

/** Запасной медиа-хост и его токен из `FENIX_MEDIA_ACCESS.edge`; `null`, если страница его не даёт или хост чужой. */
internal fun fenixEdgeAccess(html: String): FenixEdgeAccess? {
    val edge = jsonObjectAfter(html, ACCESS_MARKER)?.let { decode<FenixAccessDto>(it) }?.edge ?: return null
    val origin = edge.origin?.trimEnd('/')?.takeIf { MEDIA_URL.containsMatchIn("$it/") } ?: return null
    val token = edge.token?.takeIf { it.isNotBlank() } ?: return null
    return FenixEdgeAccess(origin, token)
}

/**
 * Тот же мастер на запасном хосте: путь и query сохраняются, origin заменяется, вместо `token` идёт `edge` — так же делает
 * официальный плеер при медленном основном хосте. `null` для чужого адреса мастера.
 */
internal fun signedFenixEdgeMaster(
    master: String,
    edge: FenixEdgeAccess,
): String? {
    val match = MEDIA_URL.find(master) ?: return null
    val rest = master.substring(match.range.last)
    val base = rest.substringBefore('#')
    val path = base.substringBefore('?')
    val query = base.substringAfter('?', "").split('&')
        .filter { it.isNotEmpty() && !it.startsWith("token=") && !it.startsWith("edge=") }
    return edge.origin + path + "?" + (query + "edge=${edge.token}").joinToString("&")
}

/**
 * Серия страницы. На `/vod/` серия одна, на `/embed/` — по `ep` и `edition`. `null`, если серии нет.
 */
internal fun fenixEpisode(
    playlist: FenixPlaylistDto,
    page: FenixPage,
): FenixEpisodeDto? = if (page.isVod) {
    playlist.episodes.firstOrNull()
} else {
    val number = page.episode
    val edition = page.edition ?: playlist.defaultEdition?.lowercase() ?: DEFAULT_EDITION
    number?.let { playlist.episodes.firstOrNull { it.number == number && it.editionKey() == edition } }
}

/** Отдаёт ли серия потоки сама: у страниц нового вида в индексе серий их нет, они приходят отдельным запросом. */
internal fun FenixEpisodeDto.hasStreams(): Boolean = hlsMasterUrl != null || tracks.any { it.hlsUrl != null }

/** Ключ версии серии (`tv`, …) в нижнем регистре, как его ждёт `GET /api/playback/{slug}/episodes/{edition}/{номер}`. */
internal fun FenixEpisodeDto.editionKey(): String = (edition ?: DEFAULT_EDITION).lowercase()

/** Путь запроса потоков серии; `null` для испорченного `slug` страницы. */
internal fun fenixEpisodeDetailPath(
    slug: String?,
    episode: FenixEpisodeDto,
): String? =
    slug?.takeIf { SLUG.matches(it) }?.let { "/api/playback/$it/episodes/${episode.editionKey()}/${episode.number}" }

/** Серия из ответа `GET /api/playback/…/episodes/…`; `null` для чужого вида ответа. */
internal fun fenixEpisodeDetail(body: String): FenixEpisodeDto? = decode<FenixEpisodeDetailDto>(body)?.episode

/**
 * HLS-мастер выбранной озвучки серии. На `/vod/` озвучка — та, чей `vod_url` равен адресу страницы. На `/embed/` — по
 * названию [track] без учёта регистра. Без совпадения играет дорожка по умолчанию (оригинал). `null`, если потоков нет.
 */
internal fun fenixEpisodeMaster(
    episode: FenixEpisodeDto,
    page: FenixPage,
    track: String?,
): String? {
    val chosen = episode.tracks.firstOrNull { page.isVod && it.vodUrl == page.path }
        ?: track?.let { wanted -> episode.tracks.firstOrNull { it.label.equals(wanted, ignoreCase = true) } }
        ?: episode.tracks.firstOrNull { it.isDefault }
        ?: episode.tracks.firstOrNull()
    return chosen?.hlsUrl ?: episode.hlsMasterUrl
}

/** Мастер серии прямо из индекса страницы (старый вид страниц); `null`, если серии или потоков в индексе нет. */
internal fun fenixMasterUrl(
    playlist: FenixPlaylistDto,
    page: FenixPage,
    track: String?,
): String? = fenixEpisode(playlist, page)?.let { fenixEpisodeMaster(it, page, track) }

/** Мастер с токеном доступа в query. Токен уходит только на хосты Fenix: чужой адрес в плейлисте даёт `null`. */
internal fun signedFenixMaster(
    master: String,
    token: String,
): String? {
    if (!MEDIA_URL.containsMatchIn(master)) return null
    if (master.contains("token=")) return master
    return master + (if ('?' in master) "&" else "?") + "token=" + token
}

private inline fun <reified T> decode(source: String): T? = try {
    json.decodeFromString<T>(source)
} catch (_: SerializationException) {
    null
}

/** Объект `{…}`, начинающийся сразу после первого совпадения [marker]: скобки считаются с учётом строк и экранирования. */
private fun jsonObjectAfter(
    html: String,
    marker: Regex,
): String? {
    val start = marker.find(html)?.range?.last?.plus(1) ?: return null
    var depth = 0
    var inString = false
    var escaped = false
    for (i in start until html.length) {
        val c = html[i]
        when {
            escaped -> escaped = false
            inString -> when (c) {
                '\\' -> escaped = true
                '"' -> inString = false
            }
            c == '"' -> inString = true
            c == '{' -> depth++
            c == '}' -> if (--depth == 0) return html.substring(start, i + 1)
        }
    }
    return null
}
