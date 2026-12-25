package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.UserListsRepository

/** Проверяет, есть ли на устройстве кешированные страницы списков пользователя. */
class HasCachedUserListsUseCase(
    private val repository: UserListsRepository,
) {
    suspend operator fun invoke(userId: Int): Boolean =
        repository.hasCachedUserLists(userId)
}
