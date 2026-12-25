package su.afk.yummy.tv.domain.watchlater.usecase

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.domain.watchlater.model.WatchLaterItem
import su.afk.yummy.tv.domain.watchlater.repository.WatchLaterRepository

/** Все отложенные серии, свежие сверху. Досмотренные отсеиваются хранилищем. */
class ObserveWatchLaterUseCase(
    private val repository: WatchLaterRepository,
) {
    operator fun invoke(): Flow<List<WatchLaterItem>> = repository.observeAll()
}
