package su.afk.yummy.tv.domain.library.usecase

import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.error.isRetryableMutationFailure
import su.afk.yummy.tv.core.preferences.api.AccountDataOwner
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.account.model.UserAnimeListItem
import su.afk.yummy.tv.domain.account.repository.AnimeExtrasRepository
import su.afk.yummy.tv.domain.account.repository.UserListsRepository
import su.afk.yummy.tv.domain.library.model.FAVORITE_ONLY_LIBRARY_LIST_ID
import su.afk.yummy.tv.domain.library.model.GuestLibraryTransferResult
import su.afk.yummy.tv.domain.library.model.LibraryItem
import su.afk.yummy.tv.domain.library.repository.GuestDataTransferRepository
import su.afk.yummy.tv.domain.library.repository.LibraryRepository
import su.afk.yummy.tv.domain.library.utils.computeImportRetryDelayMs

/**
 * Дополняет библиотеку, прогресс просмотра и «Посмотреть позже» авторизованного аккаунта
 * данными из локальной гостевой базы (`ownerId = 0`) без перезаписи существующих записей аккаунта.
 * Исходная гостевая база при этом не изменяется и не очищается.
 *
 * Отправка мутаций на `api.yani.tv` выполняется последовательно с паузой [requestDelayMs] и
 * повторами по `Retry-After` / экспоненциальному backoff при HTTP 429 и транзиентных сбоях.
 * Каждый успешно перенесённый тайтл сразу сохраняется локально в аккаунт, а перед прогоном
 * запрашивается свежий снимок сервера (`forceRefresh = true`), поэтому повтор после убийства
 * процесса идемпотентен и досылает только оставшуюся дельту.
 */
class TransferGuestLibraryToAccountUseCase internal constructor(
    private val libraryRepository: LibraryRepository,
    private val guestDataTransferRepository: GuestDataTransferRepository,
    private val loadRemoteSnapshot: LoadRemoteLibrarySnapshotUseCase,
    private val userListsRepository: UserListsRepository,
    private val animeExtrasRepository: AnimeExtrasRepository,
    private val syncRemoteLibrary: SyncRemoteLibraryUseCase,
    private val requestDelayMs: Long = DEFAULT_REQUEST_DELAY_MS,
) {

    suspend operator fun invoke(
        userId: Int,
        onProgress: suspend (processed: Int, total: Int) -> Unit = { _, _ -> },
    ): GuestLibraryTransferResult {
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
            transferGuestLibraryLocked(
                userId = userId,
                guestItems = guestItems,
                copiedWatchProgress = copiedWatchProgress,
                copiedWatchLater = copiedWatchLater,
                onProgress = onProgress,
            )
        }
    }

    private suspend fun transferGuestLibraryLocked(
        userId: Int,
        guestItems: List<LibraryItem>,
        copiedWatchProgress: Int,
        copiedWatchLater: Int,
        onProgress: suspend (processed: Int, total: Int) -> Unit,
    ): GuestLibraryTransferResult {
        val remote = loadRemoteSnapshot(userId, forceRefresh = true)
        val state = GuestTransferState(
            localByAnimeId = libraryRepository.getAll().associateBy(LibraryItem::animeId).toMutableMap(),
            remoteListAnimeIds = remote.lists.values.flatten().mapTo(mutableSetOf(), UserAnimeListItem::animeId),
            remoteFavoriteAnimeIds = buildSet {
                remote.favorites.forEach { add(it.animeId) }
                remote.lists.values.flatten().forEach { if (it.isFavorite) add(it.animeId) }
            },
            remoteRatedAnimeIds = buildSet {
                remote.lists.values.flatten().forEach { if ((it.userRating ?: 0) > 0) add(it.animeId) }
                remote.favorites.forEach { if ((it.userRating ?: 0) > 0) add(it.animeId) }
            },
        )
        val total = guestItems.size
        onProgress(0, total)
        guestItems.forEachIndexed { index, guest ->
            transferSingleGuestItem(guest, state)
            onProgress(index + 1, total)
        }
        if (state.changedRemote) {
            runSuspendCatching { syncRemoteLibrary(userId, forceRefresh = true) }
        }
        return GuestLibraryTransferResult(
            transferredLibraryCount = state.transferredLibraryCount,
            skippedLibraryCount = state.skippedLibraryCount,
            failedLibraryCount = state.failedLibraryCount,
            transferredWatchProgressCount = copiedWatchProgress,
            transferredWatchLaterCount = copiedWatchLater,
        )
    }

    private suspend fun transferSingleGuestItem(
        guest: LibraryItem,
        state: GuestTransferState,
    ) {
        val guestList = guest.userAnimeList()
        val needList = guestList != null && guest.animeId !in state.remoteListAnimeIds
        val needFavorite = guest.isFavorite && guest.animeId !in state.remoteFavoriteAnimeIds
        val guestRating = guest.userRating?.takeIf { it in MIN_RATING..MAX_RATING }
        val needRating = guestRating != null && guest.animeId !in state.remoteRatedAnimeIds

        if (!needList && !needFavorite && !needRating) {
            state.skippedLibraryCount++
            return
        }

        var appliedList: UserAnimeList? = null
        var appliedFavorite = false
        var appliedRating: Int? = null
        var itemFailed = false

        if (needList) {
            if (sendThrottledMutation(state) { userListsRepository.setAnimeList(guest.animeId, guestList) }) {
                appliedList = guestList
            } else {
                itemFailed = true
            }
        }
        if (needFavorite) {
            if (sendThrottledMutation(state) { userListsRepository.setFavorite(guest.animeId, true) }) {
                appliedFavorite = true
            } else {
                itemFailed = true
            }
        }
        if (needRating) {
            if (sendThrottledMutation(state) { animeExtrasRepository.setRating(guest.animeId, guestRating) }) {
                appliedRating = guestRating
            } else {
                itemFailed = true
            }
        }

        val anyApplied = appliedList != null || appliedFavorite || appliedRating != null
        if (anyApplied) {
            val merged = mergeGuestLibraryItem(
                guest = guest,
                existing = state.localByAnimeId[guest.animeId],
                appliedList = appliedList,
                appliedFavorite = appliedFavorite,
                appliedRating = appliedRating,
            )
            state.localByAnimeId[guest.animeId] = merged
            runSuspendCatching { libraryRepository.add(merged) }
        }
        if (itemFailed) {
            state.failedLibraryCount++
        } else if (anyApplied) {
            state.transferredLibraryCount++
        }
    }

    private suspend fun sendThrottledMutation(
        state: GuestTransferState,
        block: suspend () -> Unit,
    ): Boolean {
        if (state.mutationsSent > 0 && requestDelayMs > 0L) delay(requestDelayMs)
        state.mutationsSent++
        return executeWithRetry(block).also { if (it) state.changedRemote = true }
    }

    private fun mergeGuestLibraryItem(
        guest: LibraryItem,
        existing: LibraryItem?,
        appliedList: UserAnimeList?,
        appliedFavorite: Boolean,
        appliedRating: Int?,
    ): LibraryItem = LibraryItem(
        animeId = guest.animeId,
        title = existing?.title?.ifBlank { guest.title } ?: guest.title,
        poster = existing?.poster ?: guest.poster,
        addedAt = existing?.addedAt ?: guest.addedAt,
        listId = appliedList?.id ?: existing?.listId ?: FAVORITE_ONLY_LIBRARY_LIST_ID,
        isFavorite = existing?.isFavorite == true || appliedFavorite,
        listUpdatedAt = existing?.listUpdatedAt ?: guest.listUpdatedAt,
        favoriteUpdatedAt = existing?.favoriteUpdatedAt ?: guest.favoriteUpdatedAt,
        userRating = existing?.userRating ?: appliedRating,
        year = existing?.year ?: guest.year,
        rating = existing?.rating ?: guest.rating,
        nextEpisodeAtSeconds = existing?.nextEpisodeAtSeconds ?: guest.nextEpisodeAtSeconds,
        season = existing?.season ?: guest.season,
        kind = existing?.kind ?: guest.kind,
        releaseStatus = existing?.releaseStatus ?: guest.releaseStatus,
    )

    private class GuestTransferState(
        val localByAnimeId: MutableMap<Int, LibraryItem>,
        val remoteListAnimeIds: Set<Int>,
        val remoteFavoriteAnimeIds: Set<Int>,
        val remoteRatedAnimeIds: Set<Int>,
    ) {
        var transferredLibraryCount = 0
        var skippedLibraryCount = 0
        var failedLibraryCount = 0
        var changedRemote = false
        var mutationsSent = 0
    }

    private suspend fun executeWithRetry(block: suspend () -> Unit): Boolean {
        for (attempt in 0..MAX_RETRY_ATTEMPTS) {
            val error = runSuspendCatching { block() }.exceptionOrNull() ?: return true
            val canRetry = attempt < MAX_RETRY_ATTEMPTS && error.isRetryableMutationFailure()
            if (!canRetry) return false
            delay(error.computeImportRetryDelayMs(attempt))
        }
        return false
    }

    private companion object {
        const val GUEST_OWNER_ID = 0
        const val MIN_RATING = 1
        const val MAX_RATING = 10
        const val DEFAULT_REQUEST_DELAY_MS = 400L
        const val MAX_RETRY_ATTEMPTS = 3

        fun LibraryItem.userAnimeList(): UserAnimeList? = UserAnimeList.entries.firstOrNull { it.id == listId }
    }
}
