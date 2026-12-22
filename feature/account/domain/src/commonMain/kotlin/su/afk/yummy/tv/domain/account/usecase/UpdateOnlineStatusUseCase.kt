package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.AccountRepository

/** Обновляет онлайн-статус авторизованного аккаунта для текущего устройства. */
class UpdateOnlineStatusUseCase(
    private val repository: AccountRepository,
) {
    suspend operator fun invoke(deviceHash: String) {
        repository.updateOnlineStatus(deviceHash)
    }
}
