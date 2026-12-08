package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.PasskeyRepository
import javax.inject.Inject

/** Сохраняет на сервере созданный на устройстве ключ доступа (passkey) текущего пользователя. */
class RegisterPasskeyUseCase @Inject constructor(
    private val repository: PasskeyRepository,
) {
    suspend operator fun invoke(registrationResponseJson: String) {
        repository.registerPasskey(registrationResponseJson)
    }
}
