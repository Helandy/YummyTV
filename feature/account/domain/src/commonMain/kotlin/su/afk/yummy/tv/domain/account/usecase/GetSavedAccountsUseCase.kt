package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.AccountRepository

/** Загружает сохранённые на устройстве аккаунты для выбора зрителя. */
class GetSavedAccountsUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke() = repository.getSavedAccounts()
}
