package su.afk.yummy.community.presentation

import kotlinx.coroutines.CancellationException

// Сначала показываем сохранённую ленту. Сбой её чтения не должен отменять сеть.
internal suspend fun <T> loadCommunityFeed(
    cached: suspend () -> List<T>? = { null },
    fetch: suspend () -> List<T>,
    show: (List<T>) -> Unit,
    failed: (Throwable) -> Unit,
) {
    try {
        cached()?.let(show)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // Кеш необязателен.
    }
    try {
        show(fetch())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        failed(e)
    }
}
