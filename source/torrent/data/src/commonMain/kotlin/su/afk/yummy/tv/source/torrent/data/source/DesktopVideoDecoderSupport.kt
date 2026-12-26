package su.afk.yummy.tv.source.torrent.data.source

/** VLC декодирует HEVC Main10 в том числе программно. */
internal class DesktopVideoDecoderSupport : VideoDecoderSupport {
    override fun supportsHevcMain10() = true
}
