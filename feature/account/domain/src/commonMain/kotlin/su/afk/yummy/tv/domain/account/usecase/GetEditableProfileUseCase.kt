package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.ProfileSettingsRepository

/** Загружает редактируемые данные профиля текущего пользователя. */
class GetEditableProfileUseCase(private val repository: ProfileSettingsRepository) {
    suspend operator fun invoke() = repository.getProfile()
}
