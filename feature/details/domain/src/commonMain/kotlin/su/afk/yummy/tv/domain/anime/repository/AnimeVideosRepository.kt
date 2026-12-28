package su.afk.yummy.tv.domain.anime.repository

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.model.anime.AnimeVideo

interface AnimeVideosRepository {
    suspend fun getAnimeVideos(
        animeId: Int,
        extraSourceIds: Set<String>? = null,
    ): List<AnimeVideo>

    /**
     * Видео поэтапно: сначала основная выдача Yani, затем (если модули-источники что-то добавили)
     * она же с их озвучками. Ошибка основной выдачи завершает поток исключением.
     */
    fun observeAnimeVideos(animeId: Int): Flow<List<AnimeVideo>>

    suspend fun refreshAnimeVideos(
        animeId: Int,
        extraSourceIds: Set<String>? = null,
    ): List<AnimeVideo>

    /** Видео только из сети (с сохранением в кеш); ошибка сети пробрасывается, без отката на кеш. */
    suspend fun fetchAnimeVideos(animeId: Int): List<AnimeVideo>
    suspend fun getCachedAnimeVideos(animeId: Int): List<AnimeVideo>?
}
