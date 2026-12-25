package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.utils.notifyMutationFailure
import su.afk.yummy.tv.domain.account.model.AccountMutationAction
import su.afk.yummy.tv.domain.account.repository.AccountMutationErrorRepository
import su.afk.yummy.tv.domain.account.repository.UserListsRepository

/** Обновляет признак избранного для аниме в списках пользователя. */
class SetAnimeFavoriteUseCase(
    private val repository: UserListsRepository,
    private val mutationErrorNotifier: AccountMutationErrorRepository,
) {
    suspend operator fun invoke(animeId: Int, favorite: Boolean) =
        notifyMutationFailure(
            mutationErrorNotifier,
            if (favorite) AccountMutationAction.SET_FAVORITE else AccountMutationAction.REMOVE_FAVORITE,
        ) {
            repository.setFavorite(animeId, favorite)
        }
}
