package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.navigation3.runtime.NavKey

sealed interface DesktopNavKey : NavKey {
    data class Details(val animeId: Int) : DesktopNavKey
    data class Comments(val animeId: Int) : DesktopNavKey
    data class Reviews(val animeId: Int) : DesktopNavKey
    data class Player(
        val streamUrl: String,
        val resumeFromMs: Long = 0L,
        val animeId: Int = 0,
        val episode: String = "",
        val videoId: Int = 0,
        val animeTitle: String = "",
        val posterUrl: String = "",
        val playerName: String = "",
        val dubbing: String = "",
        val screenshotUrl: String = "",
    ) : DesktopNavKey
    data object Schedule : DesktopNavKey
    data object Downloads : DesktopNavKey
    data object Settings : DesktopNavKey
    data object NoOp : DesktopNavKey
}
