package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.model.LinkedAccountProvider
import su.afk.yummy.tv.domain.account.repository.AccountRepository

/** Отвязывает выбранного внешнего провайдера от текущего аккаунта. */
class UnlinkAccountUseCase(
    private val repository: AccountRepository,
) {
    suspend operator fun invoke(provider: LinkedAccountProvider) =
        repository.unlinkAccount(provider)
}
