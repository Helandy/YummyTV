package su.afk.yummy.account.domain.repository

import kotlinx.coroutines.flow.StateFlow
import su.afk.yummy.account.domain.model.Profile

interface AccountRepository {
    val active: StateFlow<Profile?>
    suspend fun signIn(login: String?, secret: String, key: String)
    suspend fun logout()
    suspend fun savedIds(key: String): List<Int>
    suspend fun switchTo(id: Int, key: String)
    suspend fun forget(id: Int, key: String)

    class VaultFailure : Exception()
    class CaptchaRequired : Exception()
}
