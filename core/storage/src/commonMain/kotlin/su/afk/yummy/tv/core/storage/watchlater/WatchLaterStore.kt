package su.afk.yummy.tv.core.storage.watchlater

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import su.afk.yummy.tv.core.preferences.api.currentAccountDataOwner

/**
 * Список отложенных серий чисто ручной: запись появляется по действию «Отложить просмотр»
 * и исчезает только когда пользователь сам её убирает. Прогресс просмотра на список не влияет.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchLaterStore(
    private val dao: WatchLaterDao,
    private val owner: Flow<Int> = kotlinx.coroutines.flow.flowOf(0),
) : WatchLaterStorage {

    override fun observeAll(): Flow<List<WatchLaterEntry>> = owner.flatMapLatest { dao.observeAll(ownerId = it) }

    override fun observeByAnimeId(animeId: Int): Flow<List<WatchLaterEntry>> =
        owner.flatMapLatest { dao.observeByAnimeId(animeId, ownerId = it) }

    override suspend fun save(
        animeId: Int,
        episode: String,
        animeTitle: String,
        posterUrl: String,
        screenshotUrl: String,
        addedAt: Long,
    ) {
        dao.save(
            WatchLaterEntry(
                animeId = animeId,
                episode = episode,
                animeTitle = animeTitle,
                posterUrl = posterUrl,
                screenshotUrl = screenshotUrl,
                addedAt = addedAt,
                ownerId = owner.currentAccountDataOwner(),
            ),
        )
    }

    override suspend fun delete(
        animeId: Int,
        episode: String,
    ) = dao.delete(animeId, episode, owner.currentAccountDataOwner())

    override suspend fun deleteByAnimeId(animeId: Int) = dao.deleteByAnimeId(animeId, owner.currentAccountDataOwner())
}
