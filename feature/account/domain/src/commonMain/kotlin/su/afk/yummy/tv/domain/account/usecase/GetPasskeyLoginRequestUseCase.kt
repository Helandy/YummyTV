package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.model.PasskeyLoginRequest
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository

/** Получает одноразовый серверный challenge и WebAuthn-запрос для входа по ключу доступа (passkey). */
class GetPasskeyLoginRequestUseCase(
    private val repository: PasskeyRepository,
) {
    suspend operator fun invoke(): PasskeyLoginRequest = repository.getLoginRequest()
}
