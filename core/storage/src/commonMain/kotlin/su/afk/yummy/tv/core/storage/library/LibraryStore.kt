package su.afk.yummy.tv.core.storage.library

import kotlin.time.Clock

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import su.afk.yummy.tv.core.preferences.api.currentAccountDataOwner

@OptIn(ExperimentalCoroutinesApi::class)
internal class LibraryStore(
    private val dao: LibraryDao,
    private val owner: Flow<Int> = flowOf(0),
) : LibraryStorage {
    override fun observeAll(): Flow<List<LibraryEntry>> =
        owner.flatMapLatest { dao.observeAll(ownerId = it) }

    override suspend fun getAll(): List<LibraryEntry> =
        dao.getAll(ownerId = owner.currentAccountDataOwner())

    override fun observeIsInLibrary(animeId: Int): Flow<Boolean> =
        owner.flatMapLatest { dao.observeIsInLibrary(animeId, ownerId = it) }

    override fun observeIsFavorite(animeId: Int): Flow<Boolean> =
        owner.flatMapLatest { dao.observeIsFavorite(animeId, ownerId = it) }

    override suspend fun add(entry: LibraryEntry) {
        dao.add(entry.copy(ownerId = owner.currentAccountDataOwner()))
    }

    override suspend fun hasSyncState(userId: Int): Boolean = dao.hasSyncState(userId)

    override suspend fun markSynced(userId: Int) =
        dao.saveSyncState(LibrarySyncStateEntry(userId = userId))

    override suspend fun refreshMetadata(
        animeId: Int,
        title: String,
        poster: LibraryPoster?,
        year: Int?,
    ) {
        val ownerId = owner.currentAccountDataOwner()
        val entry = dao.getByAnimeId(animeId, ownerId) ?: return
        dao.add(
            entry.copy(
                title = title.ifBlank { entry.title },
                posterSmallUrl = poster?.small ?: entry.posterSmallUrl,
                posterMediumUrl = poster?.medium ?: entry.posterMediumUrl,
                posterBigUrl = poster?.big ?: entry.posterBigUrl,
                posterFullsizeUrl = poster?.fullsize ?: entry.posterFullsizeUrl,
                posterMegaUrl = poster?.mega ?: entry.posterMegaUrl,
                year = year ?: entry.year,
            ),
        )
    }

    override suspend fun setUserRating(animeId: Int, rating: Int?) {
        val ownerId = owner.currentAccountDataOwner()
        val entry = dao.getByAnimeId(animeId, ownerId) ?: return
        if (entry.userRating != rating) dao.add(entry.copy(userRating = rating))
    }

    override suspend fun remove(animeId: Int) {
        val ownerId = owner.currentAccountDataOwner()
        val entry = dao.getByAnimeId(animeId, ownerId) ?: return
        if (entry.isFavorite) {
            dao.add(
                entry.copy(
                    listId = FAVORITE_ONLY_LIST_ID,
                    listUpdatedAt = Clock.System.now().toEpochMilliseconds(),
                ),
            )
        } else {
            dao.delete(animeId, ownerId)
        }
    }

    override suspend fun delete(animeId: Int) =
        dao.delete(animeId, owner.currentAccountDataOwner())

    override suspend fun setFavorite(
        animeId: Int,
        title: String,
        poster: LibraryPoster?,
        year: Int?,
        favorite: Boolean,
    ) {
        val ownerId = owner.currentAccountDataOwner()
        val entry = dao.getByAnimeId(animeId, ownerId)
        if (favorite) {
            dao.add(
                entry?.copy(
                    title = title.ifBlank { entry.title },
                    posterSmallUrl = poster?.small ?: entry.posterSmallUrl,
                    posterMediumUrl = poster?.medium ?: entry.posterMediumUrl,
                    posterBigUrl = poster?.big ?: entry.posterBigUrl,
                    posterFullsizeUrl = poster?.fullsize ?: entry.posterFullsizeUrl,
                    posterMegaUrl = poster?.mega ?: entry.posterMegaUrl,
                    year = year ?: entry.year,
                    isFavorite = true,
                    favoriteUpdatedAt = Clock.System.now().toEpochMilliseconds(),
                ) ?: LibraryEntry(
                    animeId = animeId,
                    title = title,
                    posterSmallUrl = poster?.small,
                    posterMediumUrl = poster?.medium,
                    posterBigUrl = poster?.big,
                    posterFullsizeUrl = poster?.fullsize,
                    posterMegaUrl = poster?.mega,
                    year = year,
                    listId = FAVORITE_ONLY_LIST_ID,
                    isFavorite = true,
                    ownerId = ownerId,
                ),
            )
            return
        }

        if (entry == null) return
        if (entry.listId >= 0) {
            dao.add(
                entry.copy(
                    isFavorite = false,
                    favoriteUpdatedAt = Clock.System.now().toEpochMilliseconds(),
                ),
            )
        } else {
            dao.delete(animeId, ownerId)
        }
    }
}
