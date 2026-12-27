package su.afk.yummy.tv.domain.account.usecase

import kotlinx.coroutines.CancellationException
import su.afk.yummy.tv.domain.account.model.YaniDevAppDetails
import su.afk.yummy.tv.domain.account.model.YaniDevAppException
import su.afk.yummy.tv.domain.account.repository.DeveloperAppsRepository

/**
 * Всегда создаёт новое developer-приложение `YummyTV` через `POST /apps` (не переиспользуя дубли),
 * получает его `public_token` (`GET /apps/{id}`), сохраняет как активный `X-Application`
 * и обновляет квоту для нового токена.
 */
class CreateYaniDevAppUseCase(
    private val repository: DeveloperAppsRepository,
) {
    suspend operator fun invoke(
        name: String = EnsureYaniDevAppTokenUseCase.DEFAULT_APP_NAME,
        description: String = EnsureYaniDevAppTokenUseCase.DEFAULT_APP_DESCRIPTION,
    ): YaniDevAppDetails {
        val createdId = repository.createApp(name = name, description = description)
        val details = repository.getAppById(createdId)
        val token = details.publicToken.trim()
        if (token.isEmpty()) {
            throw YaniDevAppException("Created application returned an empty public token")
        }
        repository.saveApplicationToken(token)
        try {
            repository.refreshQuota()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Квота обновится со следующего обычного запроса.
        }
        return details.copy(publicToken = token)
    }
}
