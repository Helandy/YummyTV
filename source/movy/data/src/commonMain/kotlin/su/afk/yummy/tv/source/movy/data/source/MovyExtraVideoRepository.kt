package su.afk.yummy.tv.source.movy.data.source

import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.source.availability.domain.model.AvailabilityLookup
import su.afk.yummy.tv.source.availability.domain.usecase.FindSourceAvailabilityUseCase
import su.afk.yummy.tv.source.movy.data.mapper.movyVideos

internal class MovyExtraVideoRepository(
    private val findAvailability: FindSourceAvailabilityUseCase,
    private val sub: String,
    private val dub: String,
) : ExtraVideoRepository {
    override val sourceId = "movy"

    override suspend fun videos(details: AnimeDetails): List<AnimeVideo> {
        val lookup = with(details) { AvailabilityLookup(malId, title, otherTitles, year, type, episodes?.count) }
        val source = findAvailability(sourceId, lookup) ?: return emptyList()
        return source.movyVideos(sub, dub)
    }
}
