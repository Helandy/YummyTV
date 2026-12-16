package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.domain.anime.repository.AnimeWatchProgressRepository

/** Наблюдает за локальным прогрессом просмотра выбранного аниме. */
class ObserveAnimeWatchProgressUseCase(
    private val repository: AnimeWatchProgressRepository,
) {
    operator fun invoke(animeId: Int) = repository.observeWatchProgress(animeId)
}
