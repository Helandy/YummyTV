package su.afk.yummy.tv.domain.library.usecase

import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.preferences.api.AccountDataOwner
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.account.model.UserAnimeListItem
import su.afk.yummy.tv.domain.account.usecase.SetAnimeFavoriteUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeListUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeRatingUseCase
import su.afk.yummy.tv.domain.library.model.GuestLibraryTransferResult
import su.afk.yummy.tv.domain.library.model.LibraryItem
import su.afk.yummy.tv.domain.library.repository.GuestDataTransferRepository
import su.afk.yummy.tv.domain.library.repository.LibraryRepository

/**
 * Дополняет библиотеку, прогресс просмотра и «Посмотреть позже» авторизованного аккаунта
 * данными из локальной гостевой базы (`ownerId = 0`) без перезаписи существующих записей аккаунта.
 * Исходная гостевая база при этом не изменяется и не очищается.
 */
class TransferGuestLibraryToAccountUseCase internal constructor(
    private val libraryRepository: LibraryRepository,
    private val guestDataTransferRepository: GuestDataTransferRepository,
    private val loadRemoteSnapshot: LoadRemoteLibrarySnapshotUseCase,
    private val setAnimeList: SetAnimeListUseCase,
    private val setAnimeFavorite: SetAnimeFavoriteUseCase,
    private val setAnimeRating: SetAnimeRatingUseCase,
    private val syncRemoteLibrary: SyncRemoteLibraryUseCase,
    private val requestDelayMs: Long = DEFAULT_REQUEST_DELAY_MS,
) {

    suspend operator fun invoke(userId: Int): GuestLibraryTransferResult {
        if (userId <= 0) return GuestLibraryTransferResult()

        val guestItems = withContext(AccountDataOwner(GUEST_OWNER_ID)) {
            libraryRepository.getAll()
        }

        val copiedWatchProgress = guestDataTransferRepository.copyMissingWatchProgressFromGuest(userId)
        val copiedWatchLater = guestDataTransferRepository.copyMissingWatchLaterFromGuest(userId)

        if (guestItems.isEmpty()) {
            return GuestLibraryTransferResult(
                transferredWatchProgressCount = copiedWatchProgress,
                transferredWatchLaterCount = copiedWatchLater,
            )
        }

        return withContext(AccountDataOwner(userId)) {
            val remote = loadRemoteSnapshot(userId, forceRefresh = false)
            val remoteListAnimeIds = remote.lists.values
                .flatten()
                .mapTo(mutableSetOf(), UserAnimeListItem::animeId)
            val remoteFavoriteAnimeIds = buildSet {
                remote.favorites.forEach { add(it.animeId) }
                remote.lists.values.flatten().forEach { if (it.isFavorite) add(it.animeId) }
            }
            val remoteRatedAnimeIds = buildSet {
                remote.lists.values.flatten().forEach { item ->
                    if ((item.userRating ?: 0) > 0) add(item.animeId)
                }
                remote.favorites.forEach { item ->
                    if ((item.userRating ?: 0) > 0) add(item.animeId)
                }
            }

            var transferredLibraryCount = 0
            var skippedLibraryCount = 0
            var failedLibraryCount = 0
            var changedRemote = false
            var mutationsSent = 0

            guestItems.forEach { guest ->
                val guestList = guest.userAnimeList()
                val needList = guestList != null && guest.animeId !in remoteListAnimeIds
                val needFavorite = guest.isFavorite && guest.animeId !in remoteFavoriteAnimeIds
                val guestRating = guest.userRating?.takeIf { it in MIN_RATING..MAX_RATING }
                val needRating = guestRating != null && guest.animeId !in remoteRatedAnimeIds

                if (!needList && !needFavorite && !needRating) {
                    skippedLibraryCount++
                    return@forEach
                }

                var itemChanged = false
                var itemFailed = false

                if (needList) {
                    if (mutationsSent > 0 && requestDelayMs > 0L) delay(requestDelayMs)
                    mutationsSent++
                    runSuspendCatching { setAnimeList(guest.animeId, guestList) }
                        .onSuccess {
                            itemChanged = true
                            changedRemote = true
                        }
                        .onFailure { itemFailed = true }
                }

                if (needFavorite) {
                    if (mutationsSent > 0 && requestDelayMs > 0L) delay(requestDelayMs)
                    mutationsSent++
                    runSuspendCatching { setAnimeFavorite(guest.animeId, true) }
                        .onSuccess {
                            itemChanged = true
                            changedRemote = true
                        }
                        .onFailure { itemFailed = true }
                }

                if (needRating) {
                    if (mutationsSent > 0 && requestDelayMs > 0L) delay(requestDelayMs)
                    mutationsSent++
                    runSuspendCatching { setAnimeRating(guest.animeId, guestRating) }
                        .onSuccess {
                            itemChanged = true
                            changedRemote = true
                        }
                        .onFailure { itemFailed = true }
                }

                if (itemFailed) {
                    failedLibraryCount++
                } else if (itemChanged) {
                    transferredLibraryCount++
                }
            }

            if (changedRemote) {
                runSuspendCatching { syncRemoteLibrary(userId, forceRefresh = true) }
            }

            GuestLibraryTransferResult(
                transferredLibraryCount = transferredLibraryCount,
                skippedLibraryCount = skippedLibraryCount,
                failedLibraryCount = failedLibraryCount,
                transferredWatchProgressCount = copiedWatchProgress,
                transferredWatchLaterCount = copiedWatchLater,
            )
        }
    }

    private companion object {
        const val GUEST_OWNER_ID = 0
        const val MIN_RATING = 1
        const val MAX_RATING = 10
        const val DEFAULT_REQUEST_DELAY_MS = 150L

        fun LibraryItem.userAnimeList(): UserAnimeList? =
            UserAnimeList.entries.firstOrNull { it.id == listId }
    }
}
