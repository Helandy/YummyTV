package su.afk.yummy.tv.data.details.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.storage.mapper.toAnimeWatchProgress
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.domain.anime.repository.AnimeWatchProgressRepository
import su.afk.yummy.tv.domain.anime.repository.EpisodeMarkRepository

internal class DefaultAnimeWatchProgressRepository(private val watchProgressStore: WatchProgressStorage) :
    AnimeWatchProgressRepository,
    EpisodeMarkRepository {
    override suspend fun mark(
        animeId: Int,
        episode: String,
        video: AnimeVideo,
        duration: Long,
        title: String,
        poster: String,
    ) {
        watchProgressStore.save(
            animeId = animeId, episode = episode, videoId = video.id, episodeUrl = video.iframeUrl,
            positionMs = duration, durationMs = duration, animeTitle = title, posterUrl = poster,
            playerName = video.player, dubbing = video.dubbing,
        )
    }

    override suspend fun clear(
        animeId: Int,
        episode: String,
    ) = watchProgressStore.delete(animeId, episode)

    override suspend fun allMeaningfulVideoProgress(): List<AnimeWatchProgress> =
        watchProgressStore.allMeaningfulVideoProgress().map { it.toAnimeWatchProgress() }

    override fun observeWatchProgress(animeId: Int): Flow<List<AnimeWatchProgress>> =
        watchProgressStore.observeByAnimeId(animeId)
            .map { entries -> entries.map { it.toAnimeWatchProgress() } }
            .distinctUntilChanged()
}
