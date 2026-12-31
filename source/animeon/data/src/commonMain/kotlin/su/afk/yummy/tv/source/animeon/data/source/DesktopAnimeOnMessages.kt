package su.afk.yummy.tv.source.animeon.data.source

internal class DesktopAnimeOnMessages : AnimeOnMessages {
    override val notFound = "This episode is unavailable on AnimeON"
    override val regionBlocked = "This video is not available in your region " +
        "(the AnimeON player blocks it). Try a VPN or another source"
}
