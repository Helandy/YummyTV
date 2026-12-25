package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.AnimeExtrasRepository

/** Загружает оценку текущего пользователя для аниме, если она сохранена. */
class GetAnimeUserRatingUseCase(private val repository: AnimeExtrasRepository) {
    suspend operator fun invoke(animeId: Int): Int? = repository.getUserRating(animeId)
}
