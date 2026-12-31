package su.afk.yummy.tv.data.watchlater.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.domain.watchlater.model.WatchLaterItem
import su.afk.yummy.tv.domain.watchlater.repository.WatchLaterRepository

/**
 * Номер серии нормализуется на входе и на выходе: разные озвучки присылают его по-разному
 * («01» против «1»), иначе одна и та же серия попадёт в список дважды.
 */
class DefaultWatchLaterRepository(
    private val observe: () -> Flow<List<WatchLaterItem>>,
    private val episodes: (Int) -> Flow<List<String>>,
    private val save: suspend (WatchLaterItem) -> Unit,
    private val delete: suspend (Int, String) -> Unit,
) : WatchLaterRepository {
    override fun observeAll(): Flow<List<WatchLaterItem>> = observe()

    override fun observeEpisodes(animeId: Int): Flow<Set<String>> =
        episodes(animeId).map { values -> values.mapTo(mutableSetOf()) { it.episodeGroupKey() } }

    override suspend fun add(item: WatchLaterItem) {
        save(item.copy(episode = item.episode.episodeGroupKey()))
    }

    override suspend fun remove(
        animeId: Int,
        episode: String,
    ) {
        delete(animeId, episode.episodeGroupKey())
    }
}
