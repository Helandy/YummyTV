package su.afk.yummy.tv.data.catalog.repository

import su.afk.yummy.tv.core.storage.offlinefirst.offlineFirstCache
import kotlin.time.Clock

/** Одинаковые правила обновления страницы для Room и кеша текущей сессии. */
internal class CatalogPageRepository<Row, Cache : Any, Page>(
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    suspend fun load(
        forceRefresh: Boolean,
        read: suspend () -> Cache?,
        isFresh: (Cache, Long) -> Boolean,
        toDomain: (Cache) -> Page,
        fetch: suspend () -> Pair<List<Row>, Boolean>,
        save: suspend (rows: List<Row>, cachedAt: Long, pruneBefore: Long) -> Cache,
        checkMirror: suspend () -> Unit = {},
    ): Page = offlineFirstCache(
        forceRefresh = forceRefresh,
        read = read,
        isFresh = { isFresh(it, TTL_MS) },
        toDomain = toDomain,
        fetchAndSave = {
            val (items, mirror) = fetch()
            val timestamp = now()
            // Неполная выдача зеркала не должна вытеснять сохранённые результаты основного API.
            if (mirror) checkMirror()
            save(
                items,
                if (mirror) timestamp - TTL_MS + MIRROR_TTL_MS else timestamp,
                if (mirror) 0L else timestamp - RETENTION_MS,
            )
        },
    )

    companion object {
        const val TTL_MS = 60 * 60 * 1000L
        private const val RETENTION_MS = 24 * TTL_MS
        private const val MIRROR_TTL_MS = 5 * 60 * 1000L
    }
}
