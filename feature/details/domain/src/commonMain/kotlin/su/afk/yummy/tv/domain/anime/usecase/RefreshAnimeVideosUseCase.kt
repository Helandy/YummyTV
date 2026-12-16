package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.anime.repository.AnimeVideosRepository

/** Обновляет видео аниме из сети, обходя локальный кеш. */
class RefreshAnimeVideosUseCase(private val repository: AnimeVideosRepository) {
    suspend operator fun invoke(animeId: Int): List<AnimeVideo> =
        repository.refreshAnimeVideos(animeId)
}
