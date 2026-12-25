package su.afk.yummy.tv.domain.library.usecase

import su.afk.yummy.tv.domain.library.repository.LibraryRepository

/** Удаляет тайтл из локального списка библиотеки. */
class RemoveLibraryItemUseCase(
    private val repository: LibraryRepository,
) {
    suspend operator fun invoke(animeId: Int) = repository.remove(animeId)
}
