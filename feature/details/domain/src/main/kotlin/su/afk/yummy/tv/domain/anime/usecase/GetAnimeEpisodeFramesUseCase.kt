package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.core.model.anime.AnimeEpisodeFrames
import su.afk.yummy.tv.domain.anime.repository.AnimeEpisodeMetadataRepository
import javax.inject.Inject

/**
 * Кадры серий для ряда «Скриншоты» деталки: кадры серии 1 из TMDB. Скриншоты Yani
 * вторым источником добавляет экран из деталей тайтла. Пустая модель, если у тайтла нет TMDB.
 */
class GetAnimeEpisodeFramesUseCase @Inject constructor(
    private val animeRepository: AnimeEpisodeMetadataRepository,
) {
    suspend operator fun invoke(animeId: Int, forceRefresh: Boolean = false): AnimeEpisodeFrames = animeRepository.getAnimeEpisodeFrames(animeId, forceRefresh)
}
