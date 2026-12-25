package su.afk.yummy.tv.external.s3mirror

import platform.Foundation.NSLock

internal actual class S3Lock actual constructor() {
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
