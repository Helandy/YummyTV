package su.afk.yummy.tv.feature.player.utils

import platform.Foundation.NSRecursiveLock

internal actual val isPlayerVolumeStabilizationSupported: Boolean = false

internal actual fun Throwable.isSocketTimeout(): Boolean =
    this::class.simpleName?.contains("Timeout", ignoreCase = true) == true

internal actual class PlayerPresentationLock actual constructor() {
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
