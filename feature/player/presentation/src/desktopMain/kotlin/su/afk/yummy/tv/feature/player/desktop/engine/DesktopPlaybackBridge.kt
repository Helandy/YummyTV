package su.afk.yummy.tv.feature.player.desktop.engine

import kotlinx.coroutines.flow.StateFlow
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination

/** Мост между навигационными маршрутами плеера Desktop и сессией воспроизведения с сохранением прогресса. */
interface DesktopPlaybackBridge {
    val currentLink: StateFlow<String>
    fun updateLink(url: String)
    fun open(destination: PlayerDestination, url: String = destination.localFileUri.ifBlank { destination.iframeUrl }, headers: Map<String, String> = emptyMap())
    fun openRawUrl(url: String)
}
