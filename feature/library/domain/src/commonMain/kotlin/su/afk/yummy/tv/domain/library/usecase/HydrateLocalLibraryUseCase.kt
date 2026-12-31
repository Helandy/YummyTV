package su.afk.yummy.tv.domain.library.usecase

import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.domain.account.model.UserAnimeListItem
import su.afk.yummy.tv.domain.library.model.FAVORITE_ONLY_LIBRARY_LIST_ID
import su.afk.yummy.tv.domain.library.model.LibraryItem
import su.afk.yummy.tv.domain.library.model.RemoteLibrarySnapshot
import su.afk.yummy.tv.domain.library.repository.LibraryRepository
import su.afk.yummy.tv.domain.library.utils.toLibraryItem
import su.afk.yummy.tv.domain.library.utils.updatedAtMillis

/**
 * Приводит локальную библиотеку к удалённому снимку: добавляет и обновляет записи и, при
 * [pruneMissingLocalEntries], удаляет локальные, которых на сервере больше нет.
 */
internal class HydrateLocalLibraryUseCase(
    private val libraryRepository: LibraryRepository,
    private val clock: AppClock,
) {

    suspend operator fun invoke(
        remote: RemoteLibrarySnapshot,
        pruneMissingLocalEntries: Boolean,
        remoteFetchedAt: Long,
    ) {
        val state = HydrationState(
            now = clock.nowMillis(),
            remoteFetchedAt = remoteFetchedAt,
            pruneMissingLocalEntries = pruneMissingLocalEntries,
            localByAnimeId = libraryRepository.getAll().associateBy(LibraryItem::animeId).toMutableMap(),
            remoteAnimeIds = mutableSetOf(),
            remotePrimaryAnimeIds = remote.lists.values.flatten().mapTo(mutableSetOf(), UserAnimeListItem::animeId),
            remoteFavoritesByAnimeId = remote.favorites.associateBy(UserAnimeListItem::animeId),
            remoteFavoriteAnimeIds = remote.lists.values.flatten()
                .filter(UserAnimeListItem::isFavorite)
                .mapTo(mutableSetOf(), UserAnimeListItem::animeId)
                .apply { addAll(remote.favorites.map(UserAnimeListItem::animeId)) },
        )

        hydrateLists(remote, state)
        hydrateFavorites(remote, state)

        if (pruneMissingLocalEntries) {
            state.localByAnimeId.keys
                .filterNot(state.remoteAnimeIds::contains)
                .forEach { animeId -> libraryRepository.delete(animeId) }
        }
    }

    private suspend fun hydrateLists(
        remote: RemoteLibrarySnapshot,
        state: HydrationState,
    ) {
        remote.lists.forEach { (list, items) ->
            items.forEach { remoteItem ->
                state.remoteAnimeIds += remoteItem.animeId
                val current = state.localByAnimeId[remoteItem.animeId]
                val merged = remoteItem.toLibraryItem(
                    current = current,
                    now = state.now,
                    listId = remoteItem.list?.id ?: list.id,
                    isFavorite = if (state.pruneMissingLocalEntries) {
                        remoteItem.animeId in state.remoteFavoriteAnimeIds
                    } else {
                        current?.isFavorite == true || remoteItem.isFavorite
                    },
                    listUpdatedAt = remoteItem.updatedAtMillis(state.remoteFetchedAt),
                    favoriteUpdatedAt = state.remoteFavoritesByAnimeId[remoteItem.animeId]
                        ?.updatedAtMillis(state.remoteFetchedAt)
                        ?: remoteItem.takeIf(UserAnimeListItem::isFavorite)
                            ?.updatedAtMillis(state.remoteFetchedAt)
                        ?: current?.favoriteUpdatedAt
                        ?: 0L,
                )
                state.localByAnimeId[remoteItem.animeId] = merged
                libraryRepository.add(merged)
            }
        }
    }

    private suspend fun hydrateFavorites(
        remote: RemoteLibrarySnapshot,
        state: HydrationState,
    ) {
        remote.favorites.forEach { remoteFavorite ->
            state.remoteAnimeIds += remoteFavorite.animeId
            val current = state.localByAnimeId[remoteFavorite.animeId]
            val merged = remoteFavorite.toLibraryItem(
                current = current,
                now = state.now,
                listId = if (
                    state.pruneMissingLocalEntries &&
                    remoteFavorite.animeId !in state.remotePrimaryAnimeIds
                ) {
                    FAVORITE_ONLY_LIBRARY_LIST_ID
                } else {
                    current?.listId ?: FAVORITE_ONLY_LIBRARY_LIST_ID
                },
                isFavorite = true,
                listUpdatedAt = current?.listUpdatedAt
                    ?: remoteFavorite.updatedAtMillis(state.remoteFetchedAt),
                favoriteUpdatedAt = remoteFavorite.updatedAtMillis(state.remoteFetchedAt),
            )
            state.localByAnimeId[remoteFavorite.animeId] = merged
            libraryRepository.add(merged)
        }
    }

    private data class HydrationState(
        val now: Long,
        val remoteFetchedAt: Long,
        val pruneMissingLocalEntries: Boolean,
        val localByAnimeId: MutableMap<Int, LibraryItem>,
        val remoteAnimeIds: MutableSet<Int>,
        val remotePrimaryAnimeIds: Set<Int>,
        val remoteFavoritesByAnimeId: Map<Int, UserAnimeListItem>,
        val remoteFavoriteAnimeIds: Set<Int>,
    )
}
