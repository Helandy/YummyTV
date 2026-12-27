package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.DeveloperAppsRepository

/** Удаляет developer-приложение пользователя по ID в API Yani (`DELETE /apps/{id}`). */
class DeleteYaniDevAppUseCase(
    private val repository: DeveloperAppsRepository,
) {
    suspend operator fun invoke(appId: Int): Boolean = repository.deleteApp(appId)
}
