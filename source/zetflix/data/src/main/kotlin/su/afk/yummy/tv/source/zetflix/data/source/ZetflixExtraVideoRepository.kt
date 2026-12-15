package su.afk.yummy.tv.source.zetflix.data.source

import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.source.availability.domain.model.AvailabilityLookup
import su.afk.yummy.tv.source.availability.domain.usecase.FindSourceAvailabilityUseCase
import su.afk.yummy.tv.source.zetflix.data.utils.toSourceUrl
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixTarget
import javax.inject.Inject

/**
 * Добавляет балансер «Zetflix» с его озвучками (`variants` из статического `availability`).
 * Ключ ответа имеет формат `<kind>:<externalId>:<season>` (например `kp:749374:1` или `kp:370:0`).
 * Ссылки на потоки здесь не хранятся: свежий HLS/MP4 поток извлекается при открытии плеера.
 */
internal class ZetflixExtraVideoRepository @Inject constructor(
    private val findAvailability: FindSourceAvailabilityUseCase,
) : ExtraVideoRepository {

    override val sourceId: String = SOURCE_ID

    override suspend fun videos(details: AnimeDetails): List<AnimeVideo> {
        val lookup = AvailabilityLookup(
            malId = details.malId,
            title = details.title,
            otherTitles = details.otherTitles,
            year = details.year,
            type = details.type,
            episodes = details.episodes?.count,
        )
        val availability = findAvailability(SOURCE_ID, lookup) ?: return emptyList()
        val keyParts = availability.key.split(':')
        if (keyParts.size != 3) return emptyList()
        val kind = keyParts[0].trim().lowercase().takeIf { it == "kp" } ?: return emptyList()
        val externalId = keyParts[1].trim().takeIf { (it.toLongOrNull() ?: 0) > 0 } ?: return emptyList()
        val season = keyParts[2].toIntOrNull()?.takeIf { it >= 0 } ?: return emptyList()

        return availability.variants
            .distinctBy { it.key }
            .flatMap { variant ->
                val dubbing = (variant.title ?: variant.key).trim().takeIf { it.isNotEmpty() }
                    ?: return@flatMap emptyList()
                variant.episodes.map { episode ->
                    val zetflixEpisode = episode.id?.takeIf { it.isNotBlank() }
                        ?: episode.label?.takeIf { it.isNotBlank() }
                        ?: episode.number.toString()
                    val url = ZetflixTarget(
                        kind = kind,
                        externalId = externalId,
                        season = season,
                        episode = zetflixEpisode,
                        dubbing = dubbing,
                        catalogUrl = availability.url,
                    ).toSourceUrl()
                    AnimeVideo(
                        // Отрицательный id: серверу Yani такие видео неизвестны, прогресс остаётся локальным.
                        id = -(url.substringBefore("&catalog=").hashCode() and Int.MAX_VALUE) - 1,
                        episode = episode.label?.takeIf { it.isNotBlank() } ?: episode.number.toString(),
                        dubbing = dubbing,
                        player = PLAYER_NAME,
                        playerId = null,
                        iframeUrl = url,
                        durationSeconds = episode.durationSec,
                    )
                }
            }
    }

    private companion object {
        const val SOURCE_ID = "zetflix"
        const val PLAYER_NAME = "Zetflix"
    }
}
