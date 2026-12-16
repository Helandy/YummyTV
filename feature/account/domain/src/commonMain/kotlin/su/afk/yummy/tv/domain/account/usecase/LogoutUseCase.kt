package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.AccountRepository

/** Выходит из аккаунта Yani и очищает сохранённую сессию. */
class LogoutUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke() = repository.logout()
}
