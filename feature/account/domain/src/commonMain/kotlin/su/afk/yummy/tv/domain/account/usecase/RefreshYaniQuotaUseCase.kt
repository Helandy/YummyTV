package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.DeveloperAppsRepository

/** Делает лёгкий запрос к `api.yani.tv`, чтобы обновить заголовки `X-Quota-*` для текущего токена. */
class RefreshYaniQuotaUseCase(
    private val repository: DeveloperAppsRepository,
) {
    suspend operator fun invoke() = repository.refreshQuota()
}
