package su.afk.yummy.tv.domain.anime.repository

import su.afk.yummy.tv.core.model.anime.AnimeTrailer
import su.afk.yummy.tv.domain.anime.model.AnimeRelation
import su.afk.yummy.tv.domain.anime.model.AnimeRelationReference

interface AnimeTrailersRelationsRepository {
    suspend fun getAnimeTrailers(
        animeId: Int,
        forceRefresh: Boolean = false,
    ): List<AnimeTrailer>
    suspend fun getAnimeRelation(reference: AnimeRelationReference): AnimeRelation
}
