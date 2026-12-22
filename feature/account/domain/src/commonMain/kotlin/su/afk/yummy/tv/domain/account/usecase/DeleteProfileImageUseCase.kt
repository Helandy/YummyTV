package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.model.ProfileImageKind
import su.afk.yummy.tv.domain.account.repository.ProfileSettingsRepository

/** Удаляет изображение выбранного типа из профиля текущего пользователя. */
class DeleteProfileImageUseCase(private val repository: ProfileSettingsRepository) {
    suspend operator fun invoke(kind: ProfileImageKind) = repository.deleteImage(kind)
}
