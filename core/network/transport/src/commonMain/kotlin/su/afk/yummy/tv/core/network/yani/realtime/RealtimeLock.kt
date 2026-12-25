package su.afk.yummy.tv.core.network.yani.realtime

internal expect class RealtimeLock() {
    fun <T> withLock(block: () -> T): T
}
