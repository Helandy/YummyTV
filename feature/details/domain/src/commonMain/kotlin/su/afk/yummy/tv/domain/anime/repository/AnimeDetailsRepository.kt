package su.afk.yummy.tv.domain.anime.repository

import su.afk.yummy.tv.core.model.anime.AnimeDetails

interface AnimeDetailsRepository {
    suspend fun getAnimeDetails(
        animeId: Int,
        forceRefresh: Boolean = false,
    ): AnimeDetails
    suspend fun getCachedAnimeDetails(animeId: Int): AnimeDetails?
}
