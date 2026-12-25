package su.afk.yummy.tv.data.player.repository

import platform.Foundation.NSRecursiveLock

internal actual class PlayerDataLock actual constructor() {
    private val lock = NSRecursiveLock()

    actual fun <T> withLock(block: () -> T): T {
        lock.lock()
        return try {
            block()
        } finally {
            lock.unlock()
        }
    }
}
