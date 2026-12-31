package su.afk.yummy.tv.domain.anime.repository

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeFrames
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.core.model.anime.AnimeSubtitleTarget
import su.afk.yummy.tv.core.model.anime.AnimeTmdbImages
import su.afk.yummy.tv.core.model.anime.EpisodeFlags

interface AnimeEpisodeMetadataRepository {
    suspend fun getAnimeEpisodeInfo(animeId: Int): Map<String, AnimeEpisodeInfo>

    /** Задники, кадры серии 1 и кадры всех серий из TMDB (через YummyTV API); пустая модель, если данных нет. */
    suspend fun getAnimeTmdbImages(animeId: Int): AnimeTmdbImages

    /** Кадры серии 1 из TMDB для ряда «Скриншоты»; пустая модель, если данных нет. */
    suspend fun getAnimeEpisodeFrames(
        animeId: Int,
        forceRefresh: Boolean = false,
    ): AnimeEpisodeFrames

    /**
     * Пометки филлер/рекап по номеру серии (MyAnimeList). У длинных тайтлов сначала приходит первая страница серий,
     * затем полный список; пустая мапа, если данных нет.
     */
    fun observeAnimeEpisodeFlags(animeId: Int): Flow<Map<String, EpisodeFlags>>

    /** Метаданные тайтла для автопоиска субтитров (IMDb id, сезон, смещение серий); null, если данных нет. */
    suspend fun getAnimeSubtitleTarget(animeId: Int): AnimeSubtitleTarget? = null
}
