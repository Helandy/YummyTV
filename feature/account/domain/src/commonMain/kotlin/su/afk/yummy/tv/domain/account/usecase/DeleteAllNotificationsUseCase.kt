package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.ProfileNotificationsRepository

/** Удаляет все уведомления текущего профиля. */
class DeleteAllNotificationsUseCase(
    private val repository: ProfileNotificationsRepository,
) {
    suspend operator fun invoke(): Boolean = repository.deleteAllNotifications()
}
