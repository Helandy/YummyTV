package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.core.model.anime.AnimeRecommendation
import su.afk.yummy.tv.domain.anime.repository.AnimeRecommendationsRepository
import javax.inject.Inject

/** Загружает рекомендации для выбранного аниме. */
class GetAnimeRecommendationsUseCase @Inject constructor(private val repo: AnimeRecommendationsRepository) {
    suspend operator fun invoke(animeId: Int, fromAi: Boolean): List<AnimeRecommendation> =
        repo.getAnimeRecommendations(animeId, fromAi)
}
