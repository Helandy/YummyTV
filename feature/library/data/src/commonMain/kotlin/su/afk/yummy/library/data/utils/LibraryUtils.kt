package su.afk.yummy.library.data.utils

import su.afk.yummy.library.domain.model.LibraryList

/** Избранное хранится отдельным флагом и не заменяет статус просмотра. */
internal fun Int?.watchListOrNull(): LibraryList? =
    LibraryList.entries.firstOrNull { it.id == this && it != LibraryList.Favorites }

/** Сохраняет порядок выдачи и первую запись каждого корректного тайтла. */
internal inline fun <T> Iterable<T>.uniqueAnimeBy(id: (T) -> Int): List<T> {
    val seen = mutableSetOf<Int>()
    return filter { row ->
        val animeId = id(row)
        animeId > 0 && seen.add(animeId)
    }
}
