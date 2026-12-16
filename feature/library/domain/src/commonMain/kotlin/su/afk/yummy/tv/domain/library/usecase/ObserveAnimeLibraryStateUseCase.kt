package su.afk.yummy.tv.domain.library.usecase

import su.afk.yummy.tv.domain.library.model.AnimeLibraryState
import kotlinx.coroutines.flow.combine
import su.afk.yummy.tv.domain.library.repository.LibraryRepository

/** Наблюдает, находится ли выбранное аниме в библиотеке и избранном. */
class ObserveAnimeLibraryStateUseCase(
    private val repository: LibraryRepository,
) {
    operator fun invoke(animeId: Int) = combine(
        repository.observeIsInLibrary(animeId),
        repository.observeIsFavorite(animeId),
    ) { isInLibrary, isFavorite ->
        AnimeLibraryState(
            isInLibrary = isInLibrary,
            isFavorite = isFavorite,
        )
    }
}
