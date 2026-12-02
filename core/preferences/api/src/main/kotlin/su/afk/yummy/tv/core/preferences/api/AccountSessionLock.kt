package su.afk.yummy.tv.core.preferences.api

import kotlinx.coroutines.sync.Mutex

/** Смена активной сессии ждёт завершения отправки отложенных действий её владельца. */
object AccountSessionLock {
    val mutex = Mutex()
}
