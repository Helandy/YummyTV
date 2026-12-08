package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.domain.anime.repository.AnimeDetailsRepository
import javax.inject.Inject

/** Загружает полную карточку выбранного аниме. */
class GetAnimeDetailsUseCase @Inject constructor(
    private val animeRepository: AnimeDetailsRepository,
) {
    suspend operator fun invoke(animeId: Int, forceRefresh: Boolean = false): AnimeDetails =
        animeRepository.getAnimeDetails(animeId, forceRefresh)
}
