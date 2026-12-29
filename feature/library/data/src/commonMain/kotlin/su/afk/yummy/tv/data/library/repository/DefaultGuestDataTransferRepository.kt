package su.afk.yummy.tv.data.library.repository

import su.afk.yummy.tv.core.storage.guest.GuestLocalDataStorage
import su.afk.yummy.tv.domain.library.model.GuestLibraryTransferSummary
import su.afk.yummy.tv.domain.library.repository.GuestDataTransferRepository

internal class DefaultGuestDataTransferRepository(
    private val storage: GuestLocalDataStorage,
) : GuestDataTransferRepository {

    override suspend fun getLocalGuestCounts(): GuestLibraryTransferSummary {
        val counts = storage.getGuestCounts()
        return GuestLibraryTransferSummary(
            continueWatchingCount = counts.continueWatchingCount,
            watchLaterCount = counts.watchLaterCount,
        )
    }

    override suspend fun copyMissingWatchProgressFromGuest(targetUserId: Int): Int =
        storage.copyMissingWatchProgressFromGuest(targetUserId)

    override suspend fun copyMissingWatchLaterFromGuest(targetUserId: Int): Int =
        storage.copyMissingWatchLaterFromGuest(targetUserId)
}
