package su.afk.yummy.tv.feature.main.desktop.model

data class DesktopAnimeDestination(
    val id: Int,
    val title: String,
    val posterUrl: String? = null,
    val showEpisodes: Boolean = false,
    val pendingEpisode: String? = null,
)
