package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.model.PasskeyCreationOptions
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository

/** Запрашивает параметры WebAuthn для создания нового ключа доступа (passkey) текущего пользователя. */
class GetPasskeyCreationOptionsUseCase(
    private val repository: PasskeyRepository,
) {
    suspend operator fun invoke(): PasskeyCreationOptions = repository.getCreationOptions()
}
