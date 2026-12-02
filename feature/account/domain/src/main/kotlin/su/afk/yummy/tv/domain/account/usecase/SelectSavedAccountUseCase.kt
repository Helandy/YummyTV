package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.AccountRepository
import javax.inject.Inject

/** Переключает зрителя. Возвращает false, если сервер отклонил сессию и нужен повторный вход. */
class SelectSavedAccountUseCase @Inject constructor(private val repository: AccountRepository) {
    suspend operator fun invoke(userId: Int): Boolean {
        if (repository.getSession().userId == userId) return true
        if (repository.isSavedAccountRejected(userId)) return false
        repository.selectSavedAccount(userId)
        return true
    }
}
