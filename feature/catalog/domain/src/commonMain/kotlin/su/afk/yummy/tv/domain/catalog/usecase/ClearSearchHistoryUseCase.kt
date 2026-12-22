package su.afk.yummy.tv.domain.catalog.usecase

import su.afk.yummy.tv.domain.catalog.repository.SearchHistoryRepository

/** Очищает историю поисковых запросов каталога. */
class ClearSearchHistoryUseCase(
    private val repository: SearchHistoryRepository,
) {
    suspend operator fun invoke() = repository.clear()
}
