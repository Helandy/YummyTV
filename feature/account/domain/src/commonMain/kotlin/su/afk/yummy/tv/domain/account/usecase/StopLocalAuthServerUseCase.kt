package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository

/**
 * Stops the local authentication server on TV.
 */
class StopLocalAuthServerUseCase(
    private val repository: LocalAuthRepository,
) {
    suspend operator fun invoke() = repository.stopServer()
}
