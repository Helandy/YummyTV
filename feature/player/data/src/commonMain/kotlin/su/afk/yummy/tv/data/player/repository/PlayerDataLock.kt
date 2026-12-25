package su.afk.yummy.tv.data.player.repository

internal expect class PlayerDataLock() {
    fun <T> withLock(block: () -> T): T
}
