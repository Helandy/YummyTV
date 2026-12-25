package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.PasskeyRepository

/** Сохраняет на сервере созданный на устройстве ключ доступа (passkey) текущего пользователя. */
class RegisterPasskeyUseCase(
    private val repository: PasskeyRepository,
) {
    suspend operator fun invoke(registrationResponseJson: String) {
        repository.registerPasskey(registrationResponseJson)
    }
}
