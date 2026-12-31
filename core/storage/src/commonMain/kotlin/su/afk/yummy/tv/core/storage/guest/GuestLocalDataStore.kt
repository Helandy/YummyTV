package su.afk.yummy.tv.core.storage.guest

import su.afk.yummy.tv.core.storage.library.LibraryDao
import su.afk.yummy.tv.core.storage.watchlater.WatchLaterDao
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressDao
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStore

internal class GuestLocalDataStore(
    private val libraryDao: LibraryDao,
    private val watchProgressDao: WatchProgressDao,
    private val watchLaterDao: WatchLaterDao,
) : GuestLocalDataStorage {

    override suspend fun getGuestCounts(): GuestLocalDataCounts = GuestLocalDataCounts(
        continueWatchingCount = watchProgressDao.countContinueWatchingAnime(
            minPositionMs = WatchProgressStore.MIN_CONTINUE_WATCHING_POSITION_MS,
            ownerId = GUEST_OWNER_ID,
        ),
        watchLaterCount = watchLaterDao.countByOwner(ownerId = GUEST_OWNER_ID),
    )

    override suspend fun copyMissingWatchProgressFromGuest(targetOwnerId: Int): Int {
        if (targetOwnerId <= 0) return 0
        val before = watchProgressDao.countByOwner(ownerId = targetOwnerId)
        watchProgressDao.copyMissingSuppressions(
            sourceOwnerId = GUEST_OWNER_ID,
            targetOwnerId = targetOwnerId,
        )
        watchProgressDao.copyMissingProgress(
            sourceOwnerId = GUEST_OWNER_ID,
            targetOwnerId = targetOwnerId,
        )
        val after = watchProgressDao.countByOwner(ownerId = targetOwnerId)
        return (after - before).coerceAtLeast(0)
    }

    override suspend fun copyMissingWatchLaterFromGuest(targetOwnerId: Int): Int {
        if (targetOwnerId <= 0) return 0
        val before = watchLaterDao.countByOwner(ownerId = targetOwnerId)
        watchLaterDao.copyMissingFromOwner(
            sourceOwnerId = GUEST_OWNER_ID,
            targetOwnerId = targetOwnerId,
        )
        val after = watchLaterDao.countByOwner(ownerId = targetOwnerId)
        return (after - before).coerceAtLeast(0)
    }

    override suspend fun hasGuestData(): Boolean =
        libraryDao.getAll(ownerId = GUEST_OWNER_ID).isNotEmpty() ||
            watchProgressDao.countByOwner(ownerId = GUEST_OWNER_ID) > 0 ||
            watchLaterDao.countByOwner(ownerId = GUEST_OWNER_ID) > 0

    override suspend fun clearGuestData() {
        libraryDao.deleteByOwner(ownerId = GUEST_OWNER_ID)
        watchProgressDao.deleteByOwner(ownerId = GUEST_OWNER_ID)
        watchProgressDao.deleteSuppressionsByOwner(ownerId = GUEST_OWNER_ID)
        watchLaterDao.deleteByOwner(ownerId = GUEST_OWNER_ID)
    }

    private companion object {
        const val GUEST_OWNER_ID = 0
    }
}
