package su.afk.yummy.tv.source.dreamerscast.data.mapper

import su.afk.yummy.tv.source.dreamerscast.data.dto.AvailabilityDto
import su.afk.yummy.tv.source.dreamerscast.data.utils.dreamerscastPageUrl
import su.afk.yummy.tv.source.dreamerscast.domain.model.Episode

private val release = Regex("""/home/release/(\d{1,7}-[A-Za-z0-9_-]{1,300})/?$""")

// С зеркала берём только идентификатор релиза, хост запроса всегда фиксирован.
internal fun releasePage(url: String): String? =
    release.find(url)?.groupValues?.get(1)?.let(::dreamerscastPageUrl)

internal fun AvailabilityDto.toEpisodes(): List<Episode> {
    val source = sources.firstOrNull { it.sourceId == "dreamerscast" } ?: return emptyList()
    val page = releasePage(source.url) ?: return emptyList()
    val count = source.episodesAvailable?.takeIf { it in 1..9999 } ?: return emptyList()
    return (1..count).map { Episode(it.toString(), "Dream Cast", "Dream Cast", page) }
}
