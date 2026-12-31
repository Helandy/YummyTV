package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.domain.anime.repository.AnimeRecommendationsRepository

/** Скрывает рекомендацию аниме для пользователя или возвращает её в список. */
class SetAnimeRecommendationIgnoredUseCase(private val repository: AnimeRecommendationsRepository) {
    suspend operator fun invoke(
        animeId: Int,
        ignored: Boolean,
    ): Boolean = repository.setAnimeRecommendationIgnored(animeId, ignored)
}
