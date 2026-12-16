package su.afk.yummy.details.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import su.afk.yummy.catalog.domain.model.Episode
import su.afk.yummy.catalog.domain.model.Title
import su.afk.yummy.catalog.domain.repository.CatalogRepository

fun episodeFeed(catalog: CatalogRepository, title: Title): Flow<List<Episode>> =
    progressiveEpisodes(
        primary = { catalog.episodes(title.id) },
        additional = { title.malId?.let { catalog.additionalEpisodes(it) }.orEmpty() },
        merge = { base, extras -> base + extras },
    )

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
