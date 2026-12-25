package su.afk.yummy.tv.core.network.yani.realtime

internal actual class RealtimeLock actual constructor() {
    private val monitor = Any()
    actual fun <T> withLock(block: () -> T): T = synchronized(monitor, block)
}
