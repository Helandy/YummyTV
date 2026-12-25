package su.afk.yummy.tv.source.torrent.data.source

/** libmpv и VLC декодируют HEVC Main10 в том числе программно. */
internal class DesktopVideoDecoderSupport : VideoDecoderSupport {
    override fun supportsHevcMain10() = true
}
