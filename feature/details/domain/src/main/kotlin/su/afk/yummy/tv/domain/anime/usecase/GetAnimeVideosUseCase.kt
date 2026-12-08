package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.anime.repository.AnimeVideosRepository
import javax.inject.Inject

/** Загружает доступные видео для выбранного аниме. */
class GetAnimeVideosUseCase @Inject constructor(private val repository: AnimeVideosRepository) {
    suspend operator fun invoke(animeId: Int): List<AnimeVideo> = repository.getAnimeVideos(animeId)
}
