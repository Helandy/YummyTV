package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository
import javax.inject.Inject

/** Проверяет подпись ключа доступа (passkey) на сервере, сохраняет сессию и возвращает активный аккаунт. */
class LoginWithPasskeyUseCase @Inject constructor(
    private val repository: PasskeyRepository,
) {
    suspend operator fun invoke(
        challengeId: Long,
        authenticationResponseJson: String,
    ): YaniAccount = repository.loginWithPasskey(challengeId, authenticationResponseJson)
}
