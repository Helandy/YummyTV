package su.afk.yummy.tv.core.preferences.api

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/** Сохраняет владельца записи плеера, если она пережила экран или смену аккаунта. */
class AccountDataOwner(val userId: Int) : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<AccountDataOwner>
}

suspend fun Flow<Int>.currentAccountDataOwner(): Int =
    currentCoroutineContext()[AccountDataOwner]?.userId ?: first()
