package su.afk.yummy.tv.data.player.repository

internal actual class PlayerDataLock actual constructor() {
    actual fun <T> withLock(block: () -> T): T = synchronized(this) { block() }
}
