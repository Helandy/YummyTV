package su.afk.yummy.tv.domain.account.usecase

import kotlinx.coroutines.CancellationException
import su.afk.yummy.tv.domain.account.model.YaniDevAppDetails
import su.afk.yummy.tv.domain.account.model.YaniDevAppException
import su.afk.yummy.tv.domain.account.model.YaniDevAppSummary
import su.afk.yummy.tv.domain.account.model.YaniDevAppTokenResult
import su.afk.yummy.tv.domain.account.repository.DeveloperAppsRepository

/**
 * Автоматически подбирает или создаёт developer-приложение пользователя в API Yani,
 * получает его `public_token` и сохраняет как персональный `X-Application` токен.
 *
 * 1. Если у пользователя уже есть приложение с именем `YummyTV`, переиспользует его токен.
 * 2. Иначе создаёт новое приложение `YummyTV` через `POST /apps` и забирает `public_token`.
 * 3. Если создание отклонено (например, достигнут лимит приложений), пробует подключить токен
 *    первого существующего приложения пользователя из `GET /apps`.
 */
class EnsureYaniDevAppTokenUseCase(
    private val repository: DeveloperAppsRepository,
) {
    suspend operator fun invoke(): YaniDevAppTokenResult {
        val existingApps = runCatchingNonCancellation { repository.getApps() }.getOrElse { emptyList() }

        val existingYummy = existingApps.firstOrNull { it.name.trim().equals(DEFAULT_APP_NAME, ignoreCase = true) }
        if (existingYummy != null) {
            val details = fetchWithTokenOrNull(existingYummy.appId)
            if (details != null) {
                saveAndRefreshQuota(details.publicToken)
                return YaniDevAppTokenResult.Reused(
                    appName = details.name.ifBlank { existingYummy.name },
                    publicToken = details.publicToken,
                )
            }
        }

        val createError = try {
            val createdId = repository.createApp(
                name = DEFAULT_APP_NAME,
                description = DEFAULT_APP_DESCRIPTION,
            )
            val details = repository.getAppById(createdId)
            val token = details.publicToken.trim()
            if (token.isEmpty()) {
                throw YaniDevAppException("Created application returned an empty public token")
            }
            saveAndRefreshQuota(token)
            return YaniDevAppTokenResult.Created(
                appName = details.name.ifBlank { DEFAULT_APP_NAME },
                publicToken = token,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            e
        }

        val fallback = findFirstUsableExistingApp(existingApps, excludeId = existingYummy?.appId)
        if (fallback != null) {
            saveAndRefreshQuota(fallback.publicToken)
            return YaniDevAppTokenResult.ReusedAfterLimit(
                appName = fallback.name.ifBlank { DEFAULT_APP_NAME },
                publicToken = fallback.publicToken,
            )
        }

        throw createError
    }

    private suspend fun saveAndRefreshQuota(token: String) {
        repository.saveApplicationToken(token)
        runCatchingNonCancellation { repository.refreshQuota() }
    }

    private suspend fun findFirstUsableExistingApp(
        apps: List<YaniDevAppSummary>,
        excludeId: Int?,
    ): YaniDevAppDetails? {
        for (app in apps) {
            if (app.appId == excludeId) continue
            val details = fetchWithTokenOrNull(app.appId)
            if (details != null) return details
        }
        return null
    }

    private suspend fun fetchWithTokenOrNull(appId: Int): YaniDevAppDetails? {
        val details = runCatchingNonCancellation { repository.getAppById(appId) }.getOrNull() ?: return null
        val token = details.publicToken.trim()
        return if (token.isNotEmpty()) details.copy(publicToken = token) else null
    }

    private inline fun <T> runCatchingNonCancellation(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }

    companion object {
        const val DEFAULT_APP_NAME = "YummyTV"
        const val DEFAULT_APP_DESCRIPTION = "Personal API token for YummyTV client"
    }
}
