package su.afk.yummy.tv.domain.home.usecase

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.repository.HomeFeedRepository

/** Наблюдает за объединённым списком продолжения просмотра из ленты и локального прогресса. */
class ObserveContinueWatchingUseCase(
    private val homeFeedRepository: HomeFeedRepository,
) {
    operator fun invoke(): Flow<List<HomeContinueWatchingItem>> =
        homeFeedRepository.observeContinueWatching()
}
