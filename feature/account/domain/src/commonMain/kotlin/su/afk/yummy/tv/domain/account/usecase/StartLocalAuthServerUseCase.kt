package su.afk.yummy.tv.domain.account.usecase

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository

/**
 * Starts the local authentication server on TV.
 */
class StartLocalAuthServerUseCase(
    private val repository: LocalAuthRepository,
) {
    operator fun invoke(): Flow<LocalAuthServerState> = repository.startServer()
}
