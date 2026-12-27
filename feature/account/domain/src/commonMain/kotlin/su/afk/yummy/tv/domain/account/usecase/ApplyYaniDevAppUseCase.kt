package su.afk.yummy.tv.domain.account.usecase

import kotlinx.coroutines.CancellationException
import su.afk.yummy.tv.domain.account.model.YaniDevAppException
import su.afk.yummy.tv.domain.account.repository.DeveloperAppsRepository

/**
 * Получает `public_token` выбранного developer-приложения (`GET /apps/{id}`),
 * сохраняет его как активный `X-Application` токен и сразу обновляет квоту.
 */
class ApplyYaniDevAppUseCase(
    private val repository: DeveloperAppsRepository,
) {
    suspend operator fun invoke(appId: Int): String {
        val details = repository.getAppById(appId)
        val token = details.publicToken.trim()
        if (token.isEmpty()) {
            throw YaniDevAppException("Application returned an empty public token")
        }
        repository.saveApplicationToken(token)
        try {
            repository.refreshQuota()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Квота обновится со следующего обычного запроса.
        }
        return token
    }
}
