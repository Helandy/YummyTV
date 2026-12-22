// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.cvh.data.source

import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.source.availability.domain.model.AvailabilityLookup
import su.afk.yummy.tv.source.availability.domain.usecase.FindSourceAvailabilityUseCase
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Добавляет балансер «CVH» (CdnVideoHub) из статического `availability` (`sourceId = "cdnvideohub"`).
 * Если у пары (озвучка, серия) уже есть видео CVH от Yani, оно имеет приоритет ([dropDuplicatesInBase] = `true`).
 */
internal class CvhExtraVideoRepository(
    private val findAvailability: FindSourceAvailabilityUseCase,
) : ExtraVideoRepository {

    override val sourceId: String = SOURCE_ID

    override val dropDuplicatesInBase: Boolean = true

    override suspend fun videos(details: AnimeDetails): List<AnimeVideo> {
        val malId = details.malId?.takeIf { it > 0 } ?: return emptyList()
        val lookup = AvailabilityLookup(
            malId = details.malId,
            title = details.title,
            otherTitles = details.otherTitles,
            year = details.year,
            type = details.type,
            episodes = details.episodes?.count,
        )
        val availability = findAvailability(SOURCE_ID, lookup) ?: return emptyList()

        return availability.variants
            .distinctBy { it.title ?: it.key }
            .flatMap { variant ->
                val dubbing = (variant.title ?: variant.key).trim().takeIf { it.isNotEmpty() }
                    ?: return@flatMap emptyList()
                val dubbingCode = variant.key.trim()
                variant.episodes.map { episode ->
                    val episodeNumber = episode.label?.takeIf { it.isNotBlank() } ?: episode.number.toString()
                    val url = buildCvhSourceUrl(
                        malId = malId,
                        episode = episodeNumber,
                        dubbingCode = dubbingCode,
                        dubbingLabel = dubbing,
                    )
                    AnimeVideo(
                        // Отрицательный id: серверу Yani такие видео неизвестны, прогресс остаётся локальным.
                        id = -(url.hashCode() and Int.MAX_VALUE) - 1,
                        episode = episodeNumber,
                        dubbing = dubbing,
                        player = PLAYER_NAME,
                        playerId = null,
                        iframeUrl = url,
                        durationSeconds = episode.durationSec,
                    )
                }
            }
    }

    internal companion object {
        const val SOURCE_ID = "cdnvideohub"
        const val PLAYER_NAME = "CVH"

        fun buildCvhSourceUrl(
            malId: Int,
            episode: String,
            dubbingCode: String,
            dubbingLabel: String,
        ): String = buildString {
            append("source://cvh/?anime_id=")
            append(malId)
            append("&episode=")
            append(encode(episode))
            if (dubbingCode.isNotEmpty()) {
                append("&dubbing_code=")
                append(encode(dubbingCode))
            }
            if (dubbingLabel.isNotEmpty()) {
                append("&dubbing=")
                append(encode(dubbingLabel))
            }
        }

        private fun encode(value: String): String =
            URLEncoder.encode(value, StandardCharsets.UTF_8.name())
    }
}
