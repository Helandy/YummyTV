package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.model.ProfileNotification
import su.afk.yummy.tv.domain.account.repository.ProfileNotificationsRepository

/** Возвращает первую страницу уведомлений профиля из локального кэша без обращения к сети и проверки свежести. */
class GetCachedProfileNotificationsUseCase(private val repository: ProfileNotificationsRepository) {
    suspend operator fun invoke(limit: Int = 50) = repository.getCachedNotifications(limit)
}
