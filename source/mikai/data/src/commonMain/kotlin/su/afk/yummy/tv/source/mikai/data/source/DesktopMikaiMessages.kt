package su.afk.yummy.tv.source.mikai.data.source

internal class DesktopMikaiMessages : MikaiMessages {
    override val notFound = "This episode is unavailable on Mikai"
    override val regionBlocked = "This video is not available in your region " +
        "(the Ashdi player used by Mikai blocks it). Try a VPN or another source"
    override val subsSuffix = " (subtitles)"
}
