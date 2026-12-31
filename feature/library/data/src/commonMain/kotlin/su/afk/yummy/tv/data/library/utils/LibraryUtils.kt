package su.afk.yummy.tv.data.library.utils

import su.afk.yummy.tv.domain.library.model.LibraryList

/** Избранное хранится отдельным флагом и не заменяет статус просмотра. */
internal fun Int?.watchListOrNull(): LibraryList? = LibraryList.entries.firstOrNull {
    it.id == this &&
        it != LibraryList.Favorites
}

/** Сохраняет порядок выдачи и первую запись каждого корректного тайтла. */
internal inline fun <T> Iterable<T>.uniqueAnimeBy(id: (T) -> Int): List<T> {
    val seen = mutableSetOf<Int>()
    return filter { row ->
        val animeId = id(row)
        animeId > 0 && seen.add(animeId)
    }
}
