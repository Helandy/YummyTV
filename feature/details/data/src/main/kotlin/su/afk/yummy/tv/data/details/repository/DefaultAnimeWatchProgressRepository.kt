package su.afk.yummy.tv.data.details.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeWatchProgress
import su.afk.yummy.tv.domain.anime.repository.AnimeWatchProgressRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class DefaultAnimeWatchProgressRepository @Inject constructor(
    private val watchProgressStore: WatchProgressStorage,
) : AnimeWatchProgressRepository {

    override fun observeWatchProgress(animeId: Int): Flow<List<AnimeWatchProgress>> =
        watchProgressStore.observeByAnimeId(animeId)
            .map { entries -> entries.map { it.toAnimeWatchProgress() } }
            .distinctUntilChanged()
}
