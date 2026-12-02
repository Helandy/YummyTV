package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.AccountRepository
import javax.inject.Inject

/** Удаляет сохранённый аккаунт с устройства вместе с его локальными данными и кэшем. */
class RemoveSavedAccountUseCase @Inject constructor(
    private val repository: AccountRepository,
) {
    suspend operator fun invoke(userId: Int) {
        repository.removeSavedAccount(userId)
    }
}
