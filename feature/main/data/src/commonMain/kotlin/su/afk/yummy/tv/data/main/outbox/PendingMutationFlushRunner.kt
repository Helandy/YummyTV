package su.afk.yummy.tv.data.main.outbox

import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.error.isNetworkError
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.preferences.api.AccountSessionLock
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.outbox.AnimeIdPayload
import su.afk.yummy.tv.core.storage.outbox.MarkWatchedPayload
import su.afk.yummy.tv.core.storage.outbox.PendingMutationEntry
import su.afk.yummy.tv.core.storage.outbox.PendingMutationOutbox
import su.afk.yummy.tv.core.storage.outbox.PendingMutationTypes
import su.afk.yummy.tv.core.storage.outbox.RemoveWatchedPayload
import su.afk.yummy.tv.core.storage.outbox.SetFavoritePayload
import su.afk.yummy.tv.core.storage.outbox.SetListPayload
import su.afk.yummy.tv.core.storage.outbox.SetRatingPayload
import su.afk.yummy.tv.core.storage.outbox.VoteReviewPayload
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.account.usecase.DeleteAnimeRatingUseCase
import su.afk.yummy.tv.domain.account.usecase.RemoveAnimeListUseCase
import su.afk.yummy.tv.domain.account.usecase.RemoveWatchedVideosUseCase
import su.afk.yummy.tv.domain.account.usecase.SaveVideoWatchProgressUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeFavoriteUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeListUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeRatingUseCase
import su.afk.yummy.tv.domain.reviews.model.ReviewVote
import su.afk.yummy.tv.domain.reviews.usecase.VoteReviewUseCase

/** Синхронизирует очередь текущего аккаунта. Фоновый запуск и выход из аккаунта используют общий замок. */
class PendingMutationFlushRunner(
    private val outbox: PendingMutationOutbox,
    private val settings: YaniAccountSettingsStore,
    private val saveVideoWatchProgress: SaveVideoWatchProgressUseCase,
    private val removeWatchedVideos: RemoveWatchedVideosUseCase,
    private val setAnimeList: SetAnimeListUseCase,
    private val removeAnimeList: RemoveAnimeListUseCase,
    private val setAnimeFavorite: SetAnimeFavoriteUseCase,
    private val setAnimeRating: SetAnimeRatingUseCase,
    private val deleteAnimeRating: DeleteAnimeRatingUseCase,
    private val voteReview: VoteReviewUseCase,
) : PendingMutationFlusher {

    // Одноразовый и периодический воркеры могут запуститься одновременно.
    private val flushLock = Mutex()

    override suspend fun flush(): Boolean = flushLock.withLock {
        val (ownerId, entries) = AccountSessionLock.mutex.withLock {
            val owner = settings.yaniUserId.first()
            owner to if (owner > 0) outbox.pending() else emptyList()
        }
        // Последняя запись побеждает: после первой временной ошибки ждём следующего прогона.
        val batches = coalesce(entries.filter { it.ownerId == ownerId })
        for (batch in batches) {
            val result = AccountSessionLock.mutex.withLock {
                // Проверяем владельца под тем же замком, который защищает смену токена.
                if (settings.yaniUserId.first() == ownerId) flushBatch(batch) else null
            }
            if (result == null) return true
            if (!result) return false
        }
        true
    }

    /**
     * Схлопывает несколько `MARK_WATCHED` для одного `videoId` в один `PUT /video/{id}`:
     * позиция и длительность берутся из последней записи, а просмотренные секунды объединяются.
     * Через `REMOVE_WATCHED` того же `videoId` записи не сливаются, чтобы не нарушить порядок.
     */
    private fun coalesce(entries: List<PendingMutationEntry>): List<FlushBatch> {
        val batches = mutableListOf<FlushBatch>()
        val openMarkWatchedByVideoId = mutableMapOf<Int, Int>()
        for (entry in entries) {
            when (entry.type) {
                PendingMutationTypes.MARK_WATCHED -> {
                    val payload = MarkWatchedPayload.decode(entry.payloadJson)
                    val existingIndex = openMarkWatchedByVideoId[payload.videoId]
                    if (existingIndex != null) {
                        val existing = batches[existingIndex] as FlushBatch.MarkWatched
                        batches[existingIndex] = FlushBatch.MarkWatched(
                            entries = existing.entries + entry,
                            payload = MarkWatchedPayload(
                                videoId = payload.videoId,
                                timeSeconds = payload.timeSeconds,
                                durationSeconds = payload.durationSeconds,
                                times = (existing.payload.times + payload.times).distinct().sorted(),
                            ),
                        )
                    } else {
                        openMarkWatchedByVideoId[payload.videoId] = batches.size
                        batches += FlushBatch.MarkWatched(listOf(entry), payload)
                    }
                }

                PendingMutationTypes.REMOVE_WATCHED -> {
                    RemoveWatchedPayload.decode(entry.payloadJson).videoIds.forEach(openMarkWatchedByVideoId::remove)
                    batches += FlushBatch.Single(entry)
                }

                else -> batches += FlushBatch.Single(entry)
            }
        }
        return batches
    }

    private suspend fun flushBatch(batch: FlushBatch): Boolean {
        val error = runSuspendCatching { apply(batch) }.exceptionOrNull()
        return when {
            error is ServerDidNotApplyMutation -> false
            error == null || error.isPermanentRejection() -> {
                batch.entries.forEach { outbox.remove(it.id) }
                true
            }

            // Офлайн может длиться днями, поэтому не тратим попытки без сети.
            error.isNetworkError() -> false

            else -> {
                var allDropped = true
                for (entry in batch.entries) {
                    if (entry.attemptCount + 1 >= MAX_ATTEMPTS) {
                        outbox.remove(entry.id)
                    } else {
                        outbox.recordAttemptFailure(entry.id)
                        allDropped = false
                    }
                }
                allDropped
            }
        }
    }

    /**
     * 4xx, кроме «повторить позже» (408/425/429) и 401: запрос заведомо не пройдёт и при повторе.
     * 401 — не отказ по сути мутации, а проблема сессии (токен ещё не подхвачен, сбой авторизации
     * на стороне сервера): запись оставляем и считаем попытку, чтобы не терять оценку или список.
     * Повтор отправляется только под сессией владельца записи.
     */
    private fun Throwable.isPermanentRejection(): Boolean {
        val status = (this as? ResponseException)?.response?.status?.value ?: return false
        return status in 400..499 && status !in RETRYABLE_CLIENT_STATUSES
    }

    private suspend fun apply(batch: FlushBatch) {
        when (batch) {
            is FlushBatch.MarkWatched -> {
                val payload = batch.payload
                val applied = saveVideoWatchProgress(
                    videoId = payload.videoId,
                    timeSeconds = payload.timeSeconds,
                    durationSeconds = payload.durationSeconds,
                    times = payload.times,
                )
                if (!applied) throw ServerDidNotApplyMutation()
            }

            is FlushBatch.Single -> apply(batch.entry)
        }
    }

    private suspend fun apply(entry: PendingMutationEntry) {
        when (entry.type) {
            PendingMutationTypes.MARK_WATCHED -> {
                val payload = MarkWatchedPayload.decode(entry.payloadJson)
                val applied = saveVideoWatchProgress(
                    videoId = payload.videoId,
                    timeSeconds = payload.timeSeconds,
                    durationSeconds = payload.durationSeconds,
                    times = payload.times,
                )
                if (!applied) throw ServerDidNotApplyMutation()
            }

            PendingMutationTypes.REMOVE_WATCHED -> {
                val applied = removeWatchedVideos(RemoveWatchedPayload.decode(entry.payloadJson).videoIds)
                if (!applied) throw ServerDidNotApplyMutation()
            }

            PendingMutationTypes.SET_LIST -> {
                val payload = SetListPayload.decode(entry.payloadJson)
                val list = UserAnimeList.entries.first { it.id == payload.listId }
                setAnimeList(payload.animeId, list)
            }

            PendingMutationTypes.REMOVE_LIST ->
                removeAnimeList(AnimeIdPayload.decode(entry.payloadJson).animeId)

            PendingMutationTypes.SET_FAVORITE -> {
                val payload = SetFavoritePayload.decode(entry.payloadJson)
                setAnimeFavorite(payload.animeId, payload.favorite)
            }

            PendingMutationTypes.SET_RATING -> {
                val payload = SetRatingPayload.decode(entry.payloadJson)
                setAnimeRating(payload.animeId, payload.rating)
            }

            PendingMutationTypes.DELETE_RATING ->
                deleteAnimeRating(AnimeIdPayload.decode(entry.payloadJson).animeId)

            PendingMutationTypes.VOTE_REVIEW -> {
                val payload = VoteReviewPayload.decode(entry.payloadJson)
                val vote = ReviewVote.entries.first { it.apiValue == payload.voteApiValue }
                voteReview(payload.reviewId, vote)
            }

            else -> Unit
        }
    }

    private sealed interface FlushBatch {
        val entries: List<PendingMutationEntry>

        data class Single(val entry: PendingMutationEntry) : FlushBatch {
            override val entries: List<PendingMutationEntry> = listOf(entry)
        }

        data class MarkWatched(
            override val entries: List<PendingMutationEntry>,
            val payload: MarkWatchedPayload,
        ) : FlushBatch
    }

    // A successful HTTP response can still report that the mutation was not applied.
    // Keep the row without spending attempts until a later retry can confirm delivery.
    private class ServerDidNotApplyMutation : Exception()

    private companion object {
        const val MAX_ATTEMPTS = 8
        val RETRYABLE_CLIENT_STATUSES = setOf(401, 408, 425, 429)
    }
}
