package su.afk.yummy.tv.domain.home.usecase

import su.afk.yummy.tv.domain.home.repository.HomeFeedRepository

/** Скрывает тайтл из кешированного и локального продолжения просмотра. */
class RemoveCachedContinueWatchingUseCase(
    private val homeFeedRepository: HomeFeedRepository,
) {
    suspend operator fun invoke(animeId: Int) {
        homeFeedRepository.removeCachedContinueWatching(animeId)
    }
}
