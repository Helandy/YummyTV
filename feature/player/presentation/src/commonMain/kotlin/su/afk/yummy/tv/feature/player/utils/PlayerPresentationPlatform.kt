package su.afk.yummy.tv.feature.player.utils

internal expect val isPlayerVolumeStabilizationSupported: Boolean

internal expect fun Throwable.isSocketTimeout(): Boolean

internal expect class PlayerPresentationLock() {
    fun <T> withLock(block: () -> T): T
}
