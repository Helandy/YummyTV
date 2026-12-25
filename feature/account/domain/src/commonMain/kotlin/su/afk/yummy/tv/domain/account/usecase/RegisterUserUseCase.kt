package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.model.UserRegistration
import su.afk.yummy.tv.domain.account.repository.AccountRepository

/** Регистрирует новый аккаунт Yani по введённым данным пользователя. */
class RegisterUserUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(registration: UserRegistration) = repository.register(registration)
}
