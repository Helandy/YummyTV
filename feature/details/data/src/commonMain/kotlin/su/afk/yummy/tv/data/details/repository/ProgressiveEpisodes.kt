package su.afk.yummy.tv.data.details.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Первая выдача доступна сразу, сбой дополнений не отменяет основной запрос. */
internal fun <T, Extra> progressiveEpisodes(
    primary: suspend () -> List<T>,
    additional: suspend () -> Extra,
    merge: (List<T>, Extra) -> List<T>,
): Flow<List<T>> = flow {
    coroutineScope {
        val deferred = async {
            try {
                Result.success(additional())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        val base = primary()
        emit(base)
        val merged = merge(base, deferred.await().getOrThrow())
        if (merged.size != base.size) emit(merged)
    }
}
