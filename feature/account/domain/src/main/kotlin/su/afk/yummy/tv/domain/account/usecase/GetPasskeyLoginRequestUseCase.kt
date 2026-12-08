package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.model.PasskeyLoginRequest
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository
import javax.inject.Inject

/** Получает одноразовый серверный challenge и WebAuthn-запрос для входа по ключу доступа (passkey). */
class GetPasskeyLoginRequestUseCase @Inject constructor(
    private val repository: PasskeyRepository,
) {
    suspend operator fun invoke(): PasskeyLoginRequest = repository.getLoginRequest()
}
