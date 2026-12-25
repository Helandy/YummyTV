package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.domain.anime.model.AnimeRelationReference
import su.afk.yummy.tv.domain.anime.repository.AnimeTrailersRelationsRepository

/** Находит связанное аниме по переданной ссылке на отношение. */
class GetAnimeRelationUseCase(
    private val repository: AnimeTrailersRelationsRepository,
) {
    suspend operator fun invoke(reference: AnimeRelationReference) =
        repository.getAnimeRelation(reference)
}
