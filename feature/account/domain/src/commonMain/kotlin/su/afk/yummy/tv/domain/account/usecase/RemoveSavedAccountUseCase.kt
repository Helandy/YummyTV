package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.AccountRepository

/** Удаляет сохранённый аккаунт с устройства вместе с его локальными данными и кэшем. */
class RemoveSavedAccountUseCase(
    private val repository: AccountRepository,
) {
    suspend operator fun invoke(userId: Int) {
        repository.removeSavedAccount(userId)
    }
}
