package su.afk.yummy.tv.android.outbox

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
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Дожимает мутации из [PendingMutationOutbox], поставленные в очередь presentation-хендлерами при
 * сетевом сбое (см. `EpisodeWatchedHandler`, `DetailsLibraryHandler`, `RatingMutationHandler`,
 * `ReviewsListViewModel`/`ReviewDetailsViewModel`). Живёт в `:app`, а не в `core`, потому что ему
 * нужен доступ к use case'ам сразу нескольких фич — так делает и [su.afk.yummy.tv.android.episodepush.NewEpisodePushWorker].
 * Общий для воркера и выхода из аккаунта: оба прогона разводит один замок.
 */
@Singleton
class PendingMutationFlushRunner @Inject constructor(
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
        for (entry in entries) {
            if (entry.ownerId != ownerId) continue
            val result = AccountSessionLock.mutex.withLock {
                // Проверяем владельца под тем же замком, который защищает смену токена.
                if (settings.yaniUserId.first() == ownerId) flushEntry(entry) else null
            }
            if (result == null) return true
            if (!result) return false
        }
        true
    }

    private suspend fun flushEntry(entry: PendingMutationEntry): Boolean {
        val error = runSuspendCatching { apply(entry) }.exceptionOrNull()
        return when {
            error == null || error.isPermanentRejection() -> {
                outbox.remove(entry.id)
                true
            }

            // Офлайн может длиться днями, поэтому не тратим попытки без сети.
            error.isNetworkError() -> false

            entry.attemptCount + 1 >= MAX_ATTEMPTS -> {
                outbox.remove(entry.id)
                true
            }

            else -> {
                outbox.recordAttemptFailure(entry.id)
                false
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

    private suspend fun apply(entry: PendingMutationEntry) {
        when (entry.type) {
            PendingMutationTypes.MARK_WATCHED -> {
                val payload = MarkWatchedPayload.decode(entry.payloadJson)
                saveVideoWatchProgress(
                    videoId = payload.videoId,
                    timeSeconds = payload.timeSeconds,
                    durationSeconds = payload.durationSeconds,
                    times = payload.times,
                )
            }

            PendingMutationTypes.REMOVE_WATCHED ->
                removeWatchedVideos(RemoveWatchedPayload.decode(entry.payloadJson).videoIds)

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

    private companion object {
        const val MAX_ATTEMPTS = 8
        val RETRYABLE_CLIENT_STATUSES = setOf(401, 408, 425, 429)
    }
}
