package su.afk.yummy.tv.domain.anime.repository

import su.afk.yummy.tv.core.model.anime.AnimeVideo

interface EpisodeMarkRepository {
    suspend fun mark(
        animeId: Int,
        episode: String,
        video: AnimeVideo,
        duration: Long,
        title: String,
        poster: String,
    )
    suspend fun clear(
        animeId: Int,
        episode: String,
    )
}
