package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.ProfileNotificationsRepository

/** Загружает страницу уведомлений профиля для авторизованного аккаунта Yani. */
class GetProfileNotificationsUseCase(private val repository: ProfileNotificationsRepository) {
    suspend operator fun invoke(
        limit: Int = 50,
        offset: Int = 0,
    ) = repository.getNotifications(limit, offset)
}
