package su.afk.yummy.tv.core.network.yani.realtime

import platform.Foundation.NSLock

internal actual class RealtimeLock actual constructor() {
    private val lock = NSLock()
    actual fun <T> withLock(block: () -> T): T {
        lock.lock()
        return try {
            block()
        } finally {
            lock.unlock()
        }
    }
}
