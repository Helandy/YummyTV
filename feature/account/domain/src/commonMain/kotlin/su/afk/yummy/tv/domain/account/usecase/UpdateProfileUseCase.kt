package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.model.ProfileUpdate
import su.afk.yummy.tv.domain.account.repository.ProfileSettingsRepository

/** Обновляет редактируемые данные профиля текущего пользователя. */
class UpdateProfileUseCase(private val repository: ProfileSettingsRepository) {
    suspend operator fun invoke(update: ProfileUpdate) = repository.updateProfile(update)
}
