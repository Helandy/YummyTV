package su.afk.yummy.tv.domain.library.usecase

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.preferences.api.AccountDataOwner
import su.afk.yummy.tv.domain.account.usecase.HasCachedUserListsUseCase
import su.afk.yummy.tv.domain.library.model.RemoteLibrarySyncResult
import su.afk.yummy.tv.domain.library.repository.LibraryRepository
import javax.inject.Inject

/** Reconciles the account library with local library state without exposing storage to UI. */
class SyncRemoteLibraryUseCase @Inject internal constructor(
    private val libraryRepository: LibraryRepository,
    private val hasCachedUserLists: HasCachedUserListsUseCase,
    private val loadRemoteSnapshot: LoadRemoteLibrarySnapshotUseCase,
    private val pushLocalChanges: PushLocalLibraryChangesUseCase,
    private val hydrateLocalLibrary: HydrateLocalLibraryUseCase,
    private val clock: AppClock,
    private val pendingMutationFlusher: PendingMutationFlusher,
) {

    suspend operator fun invoke(
        userId: Int,
        forceRefresh: Boolean = false,
    ): RemoteLibrarySyncResult = withContext(AccountDataOwner(userId)) {
        try {
            // Невыгруженное удаление (RemoveList в очереди) ещё живо на сервере: подтяжка вернула бы
            // тайтл в библиотеку, а досылка потом убрала бы его на сервере, но не локально.
            runSuspendCatching { pendingMutationFlusher.flush() }
            val hasKnownRemoteState =
                libraryRepository.hasSyncState(userId) || hasCachedUserLists(userId)
            val allowMissingRemoteUpload = !hasKnownRemoteState
            val remoteFetchedAt = clock.nowMillis()
            val initialRemote = loadRemoteSnapshot(userId, forceRefresh)
            val pushResult = pushLocalChanges(
                remote = initialRemote,
                allowMissingRemoteUpload = allowMissingRemoteUpload,
                remoteFetchedAt = remoteFetchedAt,
            )
            val resolvedRemote = if (pushResult.changedRemote) {
                loadRemoteSnapshot(userId, forceRefresh = true)
            } else {
                initialRemote
            }

            hydrateLocalLibrary(
                remote = resolvedRemote,
                pruneMissingLocalEntries = forceRefresh && hasKnownRemoteState,
                remoteFetchedAt = remoteFetchedAt,
            )
            if (pushResult.errors.isEmpty()) {
                libraryRepository.markSynced(userId)
            }
            RemoteLibrarySyncResult.Success(pushErrors = pushResult.errors)
        } catch (error: Throwable) {
            currentCoroutineContext().ensureActive()
            RemoteLibrarySyncResult.Failure(error)
        }
    }
}
