package su.afk.yummy.tv.source.collaps.data.source

import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.source.availability.domain.model.AvailabilityLookup
import su.afk.yummy.tv.source.availability.domain.usecase.FindSourceAvailabilityUseCase
import su.afk.yummy.tv.source.collaps.data.utils.toSourceUrl
import su.afk.yummy.tv.source.collaps.domain.model.CollapsTarget
import javax.inject.Inject

/**
 * Добавляет балансер «Collaps» с его озвучками (`variants` из статического `availability`).
 * Ключ ответа имеет формат `<kind>:<externalId>:<season>` (например `imdb:tt2560140:2` или `kp:370:0`).
 * Ссылки на потоки здесь не хранятся: свежий DASH/HLS поток и субтитры извлекаются при открытии плеера.
 */
internal class CollapsExtraVideoRepository @Inject constructor(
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
        val kind = keyParts[0].trim().lowercase().takeIf { it == "imdb" || it == "kp" } ?: return emptyList()
        val externalId = keyParts[1].trim().takeIf { it.isNotEmpty() } ?: return emptyList()
        val season = keyParts[2].toIntOrNull()?.takeIf { it >= 0 } ?: return emptyList()

        return availability.variants
            .distinctBy { it.key }
            .flatMap { variant ->
                val dubbing = (variant.title ?: variant.key).trim().takeIf { it.isNotEmpty() }
                    ?: return@flatMap emptyList()
                variant.episodes.map { episode ->
                    val collapsEpisode = episode.id?.takeIf { it.isNotBlank() }
                        ?: episode.label?.takeIf { it.isNotBlank() }
                        ?: episode.number.toString()
                    val url = CollapsTarget(
                        kind = kind,
                        externalId = externalId,
                        season = season,
                        episode = collapsEpisode,
                        dubbing = dubbing,
                    ).toSourceUrl()
                    AnimeVideo(
                        // Отрицательный id: серверу Yani такие видео неизвестны, прогресс остаётся локальным.
                        id = -(url.hashCode() and Int.MAX_VALUE) - 1,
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
        const val SOURCE_ID = "collaps"
        const val PLAYER_NAME = "Collaps"
    }
}
