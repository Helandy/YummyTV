package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.ProfileSettingsRepository

/** Заменяет пароль текущего пользователя после проверки старого пароля. */
class ChangePasswordUseCase(private val repository: ProfileSettingsRepository) {
    suspend operator fun invoke(
        oldPassword: String,
        newPassword: String,
    ) = repository.changePassword(oldPassword, newPassword)
}
