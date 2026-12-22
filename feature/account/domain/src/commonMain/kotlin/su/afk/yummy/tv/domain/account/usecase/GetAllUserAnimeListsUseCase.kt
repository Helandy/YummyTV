package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.model.UserAnimeListItem
import su.afk.yummy.tv.domain.account.repository.UserListsRepository

/** Загружает все списки аниме пользователя одним запросом. */
class GetAllUserAnimeListsUseCase(
    private val repository: UserListsRepository,
) {
    suspend operator fun invoke(
        userId: Int,
        forceRefresh: Boolean = false,
    ): List<UserAnimeListItem> =
        repository.getAllUserLists(userId, forceRefresh)
}
