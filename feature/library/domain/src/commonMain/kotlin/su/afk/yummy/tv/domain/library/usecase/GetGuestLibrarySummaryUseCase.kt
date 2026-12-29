package su.afk.yummy.tv.domain.library.usecase

import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.preferences.api.AccountDataOwner
import su.afk.yummy.tv.domain.library.model.GuestLibraryTransferSummary
import su.afk.yummy.tv.domain.library.repository.GuestDataTransferRepository
import su.afk.yummy.tv.domain.library.repository.LibraryRepository

/** Возвращает сводку гостевых данных (списки/избранное, «Продолжить просмотр», «Посмотреть позже»). */
class GetGuestLibrarySummaryUseCase(
    private val libraryRepository: LibraryRepository,
    private val guestDataTransferRepository: GuestDataTransferRepository,
) {

    suspend operator fun invoke(): GuestLibraryTransferSummary {
        val guestLibraryCount = withContext(AccountDataOwner(GUEST_OWNER_ID)) {
            libraryRepository.getAll().size
        }
        val localCounts = guestDataTransferRepository.getLocalGuestCounts()
        return GuestLibraryTransferSummary(
            libraryCount = guestLibraryCount,
            continueWatchingCount = localCounts.continueWatchingCount,
            watchLaterCount = localCounts.watchLaterCount,
        )
    }

    private companion object {
        const val GUEST_OWNER_ID = 0
    }
}
