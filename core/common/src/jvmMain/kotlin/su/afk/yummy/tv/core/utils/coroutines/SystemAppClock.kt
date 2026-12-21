package su.afk.yummy.tv.core.utils.coroutines

import su.afk.yummy.tv.core.common.coroutines.AppClock

class SystemAppClock() : AppClock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
