package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.model.YaniDevAppSummary
import su.afk.yummy.tv.domain.account.repository.DeveloperAppsRepository

/** Загружает список developer-приложений текущего пользователя из API Yani (`GET /apps`). */
class GetYaniDevAppsUseCase(
    private val repository: DeveloperAppsRepository,
) {
    suspend operator fun invoke(
        limit: Int = 100,
        offset: Int = 0,
        forceRefresh: Boolean = false,
    ): List<YaniDevAppSummary> = repository.getApps(
        limit = limit,
        offset = offset,
        forceRefresh = forceRefresh,
    )
}
