package su.afk.yummy.tv.feature.player.utils

import java.net.SocketTimeoutException

internal actual val isPlayerVolumeStabilizationSupported: Boolean = false

internal actual fun Throwable.isSocketTimeout(): Boolean = this is SocketTimeoutException

internal actual class PlayerPresentationLock actual constructor() {
    actual fun <T> withLock(block: () -> T): T = synchronized(this) { block() }
}
