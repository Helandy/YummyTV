package su.afk.yummy.tv.domain.player.usecase

import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.domain.player.repository.WatchProgressRepository

/** Возвращает локальный прогресс просмотра серии тайтла или null, если серия ещё не открывалась. */
class GetWatchProgressUseCase(private val repository: WatchProgressRepository) {
    suspend operator fun invoke(
        animeId: Int,
        episode: String,
    ): AnimeWatchProgress? = repository.get(animeId, episode)
}
