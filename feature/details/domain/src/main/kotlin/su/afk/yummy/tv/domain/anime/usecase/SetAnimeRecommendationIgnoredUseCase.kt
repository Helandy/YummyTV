package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.domain.anime.repository.AnimeRecommendationsRepository
import javax.inject.Inject

/** Скрывает рекомендацию аниме для пользователя или возвращает её в список. */
class SetAnimeRecommendationIgnoredUseCase @Inject constructor(
    private val repository: AnimeRecommendationsRepository,
) {
    suspend operator fun invoke(animeId: Int, ignored: Boolean): Boolean =
        repository.setAnimeRecommendationIgnored(animeId, ignored)
}
