package su.afk.yummy.tv.domain.catalog.usecase

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.domain.catalog.repository.SearchHistoryRepository

/** Наблюдает за историей поисковых запросов каталога: последние запросы, от новых к старым. */
class ObserveSearchHistoryUseCase(
    private val repository: SearchHistoryRepository,
) {
    operator fun invoke(): Flow<List<String>> = repository.observe()
}
