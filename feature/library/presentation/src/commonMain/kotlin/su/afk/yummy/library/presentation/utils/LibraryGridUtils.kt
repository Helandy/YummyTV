package su.afk.yummy.library.presentation.utils

/**
 * Грид использует animeId как ключ. После объединения списков оставляем первую
 * карточку каждого тайтла. Без локальной сортировки сохраняем порядок сервера.
 */
internal fun <T> Iterable<T>.libraryGridRows(
    id: (T) -> Int,
    comparator: Comparator<T>? = null,
): List<T> {
    val unique = distinctBy(id)
    return if (comparator == null) unique else unique.sortedWith(comparator)
}
