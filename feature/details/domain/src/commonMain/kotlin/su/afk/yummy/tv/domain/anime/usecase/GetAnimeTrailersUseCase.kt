package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.core.model.anime.AnimeTrailer
import su.afk.yummy.tv.domain.anime.repository.AnimeTrailersRelationsRepository

/** Загружает iframe-ссылки трейлеров для выбранного аниме. */
class GetAnimeTrailersUseCase(private val repo: AnimeTrailersRelationsRepository) {
    suspend operator fun invoke(
        animeId: Int,
        forceRefresh: Boolean = false,
    ): List<AnimeTrailer> = repo.getAnimeTrailers(animeId, forceRefresh)
}
