package su.afk.yummy.tv.domain.library.usecase

import su.afk.yummy.tv.domain.library.repository.LibraryRepository

/** Наблюдает за локальными элементами библиотеки пользователя. */
class ObserveLibraryItemsUseCase(
    private val repository: LibraryRepository,
) {
    operator fun invoke() = repository.observeAll()
}
