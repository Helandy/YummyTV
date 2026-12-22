package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.ProfileNotificationsRepository

/** Загружает количество непрочитанных уведомлений по типам, считая их по флагу `viewed` в ленте (серверные счётчики включают и прочитанные). */
class GetNotificationCountsUseCase(private val repository: ProfileNotificationsRepository) {
    suspend operator fun invoke() = repository.getNotificationCounts()
}
