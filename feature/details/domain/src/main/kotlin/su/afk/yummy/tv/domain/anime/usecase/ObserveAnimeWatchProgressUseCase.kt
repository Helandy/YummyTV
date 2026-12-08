package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.domain.anime.repository.AnimeWatchProgressRepository
import javax.inject.Inject

/** Наблюдает за локальным прогрессом просмотра выбранного аниме. */
class ObserveAnimeWatchProgressUseCase @Inject constructor(
    private val repository: AnimeWatchProgressRepository,
) {
    operator fun invoke(animeId: Int) = repository.observeWatchProgress(animeId)
}
