package su.afk.yummy.tv.feature.player.ui.mobile.pip.model

internal data class MobilePlayerPipCallbacks(
    val onSeekBackward: () -> Unit,
    val onPlayPause: () -> Unit,
    val onSeekForward: () -> Unit,
)
