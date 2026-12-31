package su.afk.yummy.tv.domain.library.usecase

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.anime.defaultUrl
import su.afk.yummy.tv.core.model.error.isRetryableMutationFailure
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.account.repository.AnimeExtrasRepository
import su.afk.yummy.tv.domain.account.repository.UserListsRepository
import su.afk.yummy.tv.domain.library.model.AnimeListImportOptions
import su.afk.yummy.tv.domain.library.model.AnimeListImportPhase
import su.afk.yummy.tv.domain.library.model.AnimeListImportProgress
import su.afk.yummy.tv.domain.library.model.AnimeListImportResult
import su.afk.yummy.tv.domain.library.model.ExportableLibraryAnime
import su.afk.yummy.tv.domain.library.model.ExternalListEntry
import su.afk.yummy.tv.domain.library.model.ImportConflictPolicy
import su.afk.yummy.tv.domain.library.model.LibraryItem
import su.afk.yummy.tv.domain.library.model.ParsedExternalList
import su.afk.yummy.tv.domain.library.model.ResolvedExternalAnime
import su.afk.yummy.tv.domain.library.model.UnmatchedExternalAnime
import su.afk.yummy.tv.domain.library.repository.AnimeListTransferRepository
import su.afk.yummy.tv.domain.library.repository.LibraryRepository
import su.afk.yummy.tv.domain.library.utils.computeImportRetryDelayMs
import su.afk.yummy.tv.domain.library.utils.normalizedExternalScore
import su.afk.yummy.tv.domain.library.utils.selectPrimaryCandidate
import su.afk.yummy.tv.domain.library.utils.supportsLocalEpisodeImport

/**
 * Импортирует разобранный список аниме (Shikimori / MyAnimeList) в библиотеку пользователя:
 * пакетно сопоставляет внешние ID с каталогом yani, вычисляет дельту относительно текущего списка
 * и последовательно применяет изменения с троттлингом и повторами при HTTP 429 / 5xx.
 *
 * Оценка `0` во внешних файлах нормализуется в `null` и не снимает существующую оценку на сервере.
 */
class ImportAnimeListUseCase(
    private val transferRepository: AnimeListTransferRepository,
    private val libraryRepository: LibraryRepository,
    private val userListsRepository: UserListsRepository,
    private val animeExtrasRepository: AnimeExtrasRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke(
        parsed: ParsedExternalList,
        options: AnimeListImportOptions,
        mutationDelayMs: Long = DEFAULT_MUTATION_DELAY_MS,
        pendingScoreExternalIds: Set<Int> = emptySet(),
        isCancelled: () -> Boolean = { false },
        onProgress: suspend (AnimeListImportProgress) -> Unit = {},
    ): AnimeListImportResult {
        val entries = parsed.entries
        if (entries.isEmpty()) {
            return AnimeListImportResult(
                addedCount = 0,
                updatedCount = 0,
                skippedExistingCount = 0,
                unmatched = emptyList(),
                failedCount = 0,
            )
        }

        val lookupResult = resolveExternalIdsWithProgress(parsed, onProgress)
        if (isCancelled()) {
            return emptyCancelledResult()
        }

        onProgress(
            AnimeListImportProgress(
                phase = AnimeListImportPhase.LOADING_CURRENT_LIST,
                processed = 0,
                total = 1,
            ),
        )
        val userId = transferRepository.currentUserId()
        val isSignedIn = userId > 0
        val config = ImportRunConfig(
            isSignedIn = isSignedIn,
            options = options,
            mutationDelayMs = mutationDelayMs,
            pendingScoreExternalIds = pendingScoreExternalIds,
            isCancelled = isCancelled,
        )
        val state = buildInitialImportState(
            config = config,
            resolvedByExternalId = lookupResult.resolvedByExternalId,
            lookupFailedIds = lookupResult.failedExternalIds,
        )

        onProgress(applyingProgress(0, entries.size))

        var cancelled = false
        for ((index, entry) in entries.withIndex()) {
            currentCoroutineContext().ensureActive()
            if (isCancelled() || !processEntry(entry, state)) {
                cancelled = true
                break
            }
            onProgress(applyingProgress(index + 1, entries.size))
        }

        val canMarkSynced = !cancelled && isSignedIn && state.failedCount == 0
        val hasAppliedChanges = state.addedCount > 0 || state.updatedCount > 0
        if (canMarkSynced && hasAppliedChanges) {
            libraryRepository.markSynced(userId)
        }

        return state.toResult(wasCancelled = cancelled)
    }

    private suspend fun resolveExternalIdsWithProgress(
        parsed: ParsedExternalList,
        onProgress: suspend (AnimeListImportProgress) -> Unit,
    ) = parsed.entries.map { it.externalId }.distinct().let { externalIds ->
        onProgress(
            AnimeListImportProgress(
                phase = AnimeListImportPhase.RESOLVING_TITLES,
                processed = 0,
                total = externalIds.size,
            ),
        )
        transferRepository.resolveByExternalIds(
            format = parsed.format,
            externalIds = externalIds,
        ) { processedIds, totalIds ->
            onProgress(
                AnimeListImportProgress(
                    phase = AnimeListImportPhase.RESOLVING_TITLES,
                    processed = processedIds,
                    total = totalIds,
                ),
            )
        }
    }

    private suspend fun buildInitialImportState(
        config: ImportRunConfig,
        resolvedByExternalId: Map<Int, List<ResolvedExternalAnime>>,
        lookupFailedIds: Set<Int>,
    ): ImportSessionState {
        val localByAnimeId = libraryRepository.getAll()
            .associateBy(LibraryItem::animeId)
            .toMutableMap()
        val remoteByAnimeId: Map<Int, ExportableLibraryAnime> = if (config.isSignedIn) {
            transferRepository.loadExportableLibrary().associateBy(ExportableLibraryAnime::animeId)
        } else {
            emptyMap()
        }

        val currentListByAnimeId = mutableMapOf<Int, UserAnimeList?>()
        val currentRatingByAnimeId = mutableMapOf<Int, Int?>()
        val favoriteByAnimeId = mutableMapOf<Int, Boolean>()
        (localByAnimeId.keys + remoteByAnimeId.keys).forEach { animeId ->
            val local = localByAnimeId[animeId]
            val remote = remoteByAnimeId[animeId]
            currentListByAnimeId[animeId] = remote?.list ?: local?.listId?.toUserAnimeListOrNull()
            currentRatingByAnimeId[animeId] = remote?.userRating.normalizedExternalScore()
                ?: local?.userRating.normalizedExternalScore()
            favoriteByAnimeId[animeId] = remote?.isFavorite == true || local?.isFavorite == true
        }
        val librarySnapshot = ImportLibrarySnapshot(
            localByAnimeId = localByAnimeId,
            currentListByAnimeId = currentListByAnimeId,
            currentRatingByAnimeId = currentRatingByAnimeId,
            favoriteByAnimeId = favoriteByAnimeId,
            knownAnimeIds = currentListByAnimeId.keys.toMutableSet(),
        )
        return ImportSessionState(
            config = config,
            resolvedByExternalId = resolvedByExternalId,
            lookupFailedIds = lookupFailedIds,
            library = librarySnapshot,
        )
    }

    /** Обрабатывает одну запись импорта. Возвращает `false`, если импорт был отменён. */
    private suspend fun processEntry(
        entry: ExternalListEntry,
        state: ImportSessionState,
    ): Boolean {
        if (entry.externalId in state.lookupFailedIds) {
            state.recordLookupFailure(entry)
            return true
        }

        val candidate = state.resolvedByExternalId[entry.externalId]
            .orEmpty()
            .selectPrimaryCandidate(state.library.knownAnimeIds)
        if (candidate == null) {
            state.unmatched += UnmatchedExternalAnime(
                externalId = entry.externalId,
                title = entry.title,
                list = entry.list,
            )
            return true
        }

        return applyCandidateEntry(entry, candidate, state)
    }

    private suspend fun applyCandidateEntry(
        entry: ExternalListEntry,
        candidate: ResolvedExternalAnime,
        state: ImportSessionState,
    ): Boolean {
        val animeId = candidate.animeId
        val currentList = state.library.currentListByAnimeId[animeId]
        val currentRating = state.library.currentRatingByAnimeId[animeId]
        val wasInList = currentList != null
        val retryScoreOnly = wasInList &&
            state.config.options.conflictPolicy == ImportConflictPolicy.SKIP_EXISTING &&
            entry.externalId in state.config.pendingScoreExternalIds

        if (wasInList && state.config.options.conflictPolicy == ImportConflictPolicy.SKIP_EXISTING && !retryScoreOnly) {
            state.skippedExistingCount++
            return true
        }

        val effectiveList = if (retryScoreOnly) checkNotNull(currentList) else entry.list
        val needListUpdate = !retryScoreOnly && currentList != effectiveList
        val targetScore = if (state.config.options.importScores) entry.score.normalizedExternalScore() else null
        val needScoreUpdate = targetScore != null && currentRating != targetScore
        val shouldMarkLocalEpisodes = state.config.options.importWatchedEpisodesLocally &&
            entry.watchedEpisodes > 0 &&
            effectiveList.supportsLocalEpisodeImport()

        if (!needListUpdate && !needScoreUpdate) {
            if (shouldMarkLocalEpisodes) {
                markLocalEpisodesSafely(candidate, entry.watchedEpisodes)
            }
            state.skippedExistingCount++
            return true
        }

        val plan = EntryUpdatePlan(
            entry = entry,
            candidate = candidate,
            effectiveList = effectiveList,
            wasInList = wasInList,
            needListUpdate = needListUpdate,
            targetScore = targetScore,
            needScoreUpdate = needScoreUpdate,
            currentRating = currentRating,
            shouldMarkLocalEpisodes = shouldMarkLocalEpisodes,
        )
        val mutation = applyRemoteMutations(plan, state) ?: return false

        if (mutation.listFailed || (mutation.ratingFailed && !needListUpdate)) {
            state.recordFailure(entry, pendingScore = mutation.ratingFailed)
            return true
        }

        persistLocalUpdate(plan, mutation, state)
        return true
    }

    /** Возвращает `null`, если импорт был отменён во время сетевых вызовов. */
    private suspend fun applyRemoteMutations(
        plan: EntryUpdatePlan,
        state: ImportSessionState,
    ): RemoteMutationOutcome? {
        if (!state.config.isSignedIn) {
            return RemoteMutationOutcome(
                appliedRating = if (plan.needScoreUpdate) plan.targetScore else plan.currentRating,
                listFailed = false,
                ratingFailed = false,
            )
        }

        if (plan.needListUpdate) {
            state.throttleRemoteMutation()
            val listApplied = executeWithRetry(state.config.isCancelled) {
                userListsRepository.setAnimeList(plan.candidate.animeId, plan.effectiveList)
            }
            if (!listApplied) {
                return if (state.config.isCancelled()) {
                    null
                } else {
                    RemoteMutationOutcome(appliedRating = plan.currentRating, listFailed = true, ratingFailed = false)
                }
            }
        }

        val targetScore = plan.targetScore
        if (!plan.needScoreUpdate || targetScore == null) {
            return RemoteMutationOutcome(appliedRating = plan.currentRating, listFailed = false, ratingFailed = false)
        }

        state.throttleRemoteMutation()
        val scoreApplied = executeWithRetry(state.config.isCancelled) {
            animeExtrasRepository.setRating(plan.candidate.animeId, targetScore)
        }
        return when {
            scoreApplied -> RemoteMutationOutcome(appliedRating = targetScore, listFailed = false, ratingFailed = false)
            state.config.isCancelled() -> {
                if (plan.needListUpdate) {
                    savePartialListUpdateOnCancel(plan, state)
                }
                null
            }
            else -> RemoteMutationOutcome(appliedRating = plan.currentRating, listFailed = false, ratingFailed = true)
        }
    }

    private suspend fun savePartialListUpdateOnCancel(
        plan: EntryUpdatePlan,
        state: ImportSessionState,
    ) {
        val animeId = plan.candidate.animeId
        libraryRepository.add(
            buildMergedLibraryItem(
                candidate = plan.candidate,
                previous = state.library.localByAnimeId[animeId],
                list = plan.effectiveList,
                isFavorite = state.library.favoriteByAnimeId[animeId] == true,
                userRating = plan.currentRating,
                now = clock.nowMillis(),
            ),
        )
        if (plan.wasInList) state.updatedCount++ else state.addedCount++
    }

    private suspend fun persistLocalUpdate(
        plan: EntryUpdatePlan,
        mutation: RemoteMutationOutcome,
        state: ImportSessionState,
    ) {
        val animeId = plan.candidate.animeId
        val updatedItem = buildMergedLibraryItem(
            candidate = plan.candidate,
            previous = state.library.localByAnimeId[animeId],
            list = plan.effectiveList,
            isFavorite = state.library.favoriteByAnimeId[animeId] == true,
            userRating = mutation.appliedRating,
            now = clock.nowMillis(),
        )
        libraryRepository.add(updatedItem)
        state.library.localByAnimeId[animeId] = updatedItem
        state.library.currentListByAnimeId[animeId] = plan.effectiveList
        state.library.currentRatingByAnimeId[animeId] = mutation.appliedRating
        state.library.knownAnimeIds += animeId

        if (plan.shouldMarkLocalEpisodes) {
            markLocalEpisodesSafely(plan.candidate, plan.entry.watchedEpisodes)
        }

        if (plan.wasInList) state.updatedCount++ else state.addedCount++
        if (mutation.ratingFailed) {
            state.recordFailure(plan.entry, pendingScore = true)
        }
    }

    private suspend fun executeWithRetry(
        isCancelled: () -> Boolean,
        block: suspend () -> Unit,
    ): Boolean {
        var attempt = 0
        while (attempt <= MAX_RETRY_ATTEMPTS && !isCancelled()) {
            val error = runSuspendCatching { block() }.exceptionOrNull() ?: return true
            if (attempt >= MAX_RETRY_ATTEMPTS || !error.isRetryableMutationFailure() || isCancelled()) {
                return false
            }
            delay(error.computeImportRetryDelayMs(attempt))
            attempt++
        }
        return false
    }

    private class ImportRunConfig(
        val isSignedIn: Boolean,
        val options: AnimeListImportOptions,
        val mutationDelayMs: Long,
        val pendingScoreExternalIds: Set<Int>,
        val isCancelled: () -> Boolean,
    )

    private class ImportLibrarySnapshot(
        val localByAnimeId: MutableMap<Int, LibraryItem>,
        val currentListByAnimeId: MutableMap<Int, UserAnimeList?>,
        val currentRatingByAnimeId: MutableMap<Int, Int?>,
        val favoriteByAnimeId: MutableMap<Int, Boolean>,
        val knownAnimeIds: MutableSet<Int>,
    )

    private class ImportSessionState(
        val config: ImportRunConfig,
        val resolvedByExternalId: Map<Int, List<ResolvedExternalAnime>>,
        val lookupFailedIds: Set<Int>,
        val library: ImportLibrarySnapshot,
    ) {
        var addedCount = 0
        var updatedCount = 0
        var skippedExistingCount = 0
        var failedCount = 0
        var lookupFailedCount = 0
        val unmatched = mutableListOf<UnmatchedExternalAnime>()
        val failedEntries = mutableListOf<ExternalListEntry>()
        val nextPendingScoreIds = linkedSetOf<Int>()
        private var hasSentRemoteMutation = false

        suspend fun throttleRemoteMutation() {
            if (hasSentRemoteMutation && config.mutationDelayMs > 0L) {
                delay(config.mutationDelayMs)
            }
            hasSentRemoteMutation = true
        }

        fun recordLookupFailure(entry: ExternalListEntry) {
            failedCount++
            lookupFailedCount++
            failedEntries += entry
        }

        fun recordFailure(
            entry: ExternalListEntry,
            pendingScore: Boolean,
        ) {
            failedCount++
            failedEntries += entry
            if (pendingScore) nextPendingScoreIds += entry.externalId
        }

        fun toResult(wasCancelled: Boolean): AnimeListImportResult = AnimeListImportResult(
            addedCount = addedCount,
            updatedCount = updatedCount,
            skippedExistingCount = skippedExistingCount,
            unmatched = unmatched,
            failedCount = failedCount,
            lookupFailedCount = lookupFailedCount,
            failedEntries = failedEntries,
            pendingScoreExternalIds = nextPendingScoreIds,
            wasCancelled = wasCancelled,
        )
    }

    private data class EntryUpdatePlan(
        val entry: ExternalListEntry,
        val candidate: ResolvedExternalAnime,
        val effectiveList: UserAnimeList,
        val wasInList: Boolean,
        val needListUpdate: Boolean,
        val targetScore: Int?,
        val needScoreUpdate: Boolean,
        val currentRating: Int?,
        val shouldMarkLocalEpisodes: Boolean,
    )

    private data class RemoteMutationOutcome(
        val appliedRating: Int?,
        val listFailed: Boolean,
        val ratingFailed: Boolean,
    )

    private suspend fun markLocalEpisodesSafely(
        candidate: ResolvedExternalAnime,
        watchedEpisodes: Int,
    ) {
        runSuspendCatching {
            transferRepository.markEpisodesWatchedLocally(
                animeId = candidate.animeId,
                animeTitle = candidate.title,
                posterUrl = candidate.poster.defaultUrl().orEmpty(),
                watchedEpisodes = watchedEpisodes,
            )
        }
    }

    private companion object {
        const val DEFAULT_MUTATION_DELAY_MS = 350L
        const val MAX_RETRY_ATTEMPTS = 3

        fun emptyCancelledResult(): AnimeListImportResult = AnimeListImportResult(
            addedCount = 0,
            updatedCount = 0,
            skippedExistingCount = 0,
            unmatched = emptyList(),
            failedCount = 0,
            wasCancelled = true,
        )

        fun applyingProgress(
            processed: Int,
            total: Int,
        ): AnimeListImportProgress = AnimeListImportProgress(
            phase = AnimeListImportPhase.APPLYING_CHANGES,
            processed = processed,
            total = total,
        )

        fun Int.toUserAnimeListOrNull(): UserAnimeList? = UserAnimeList.entries.firstOrNull { it.id == this }

        fun buildMergedLibraryItem(
            candidate: ResolvedExternalAnime,
            previous: LibraryItem?,
            list: UserAnimeList,
            isFavorite: Boolean,
            userRating: Int?,
            now: Long,
        ): LibraryItem = LibraryItem(
            animeId = candidate.animeId,
            title = candidate.title.ifBlank { previous?.title.orEmpty() },
            poster = candidate.poster ?: previous?.poster,
            addedAt = previous?.addedAt?.takeIf { it > 0L } ?: now,
            listId = list.id,
            isFavorite = isFavorite,
            listUpdatedAt = now,
            favoriteUpdatedAt = previous?.favoriteUpdatedAt
                ?: if (isFavorite) now else 0L,
            userRating = userRating,
            year = candidate.year ?: previous?.year,
            rating = candidate.rating ?: previous?.rating,
            nextEpisodeAtSeconds = previous?.nextEpisodeAtSeconds,
            season = candidate.season ?: previous?.season,
            kind = candidate.kind ?: previous?.kind,
            releaseStatus = candidate.releaseStatus ?: previous?.releaseStatus,
        )
    }
}
