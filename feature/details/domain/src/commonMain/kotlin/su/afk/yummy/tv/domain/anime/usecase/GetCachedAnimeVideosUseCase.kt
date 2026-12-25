package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.anime.repository.AnimeVideosRepository

/** Читает кешированные видео аниме без сетевого обновления. */
class GetCachedAnimeVideosUseCase(
    private val repository: AnimeVideosRepository,
) {
    suspend operator fun invoke(animeId: Int): List<AnimeVideo>? =
        repository.getCachedAnimeVideos(animeId)
}
