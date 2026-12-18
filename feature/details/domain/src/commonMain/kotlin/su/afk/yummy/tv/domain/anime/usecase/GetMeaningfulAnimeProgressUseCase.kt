package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.domain.anime.repository.AnimeWatchProgressRepository

/** Возвращает прогресс всех серий, прошедших порог отображения в истории. */
class GetMeaningfulAnimeProgressUseCase(private val repository: AnimeWatchProgressRepository) {
    suspend operator fun invoke() = repository.allMeaningfulVideoProgress()
}
