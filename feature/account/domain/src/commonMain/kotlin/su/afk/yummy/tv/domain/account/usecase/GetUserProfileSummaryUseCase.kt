package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.UserProfileRepository

/** Загружает краткую сводку профиля пользователя Yani. */
class GetUserProfileSummaryUseCase(
    private val repository: UserProfileRepository,
) {
    suspend operator fun invoke(userId: Int) = repository.getUserProfileSummary(userId)
}
