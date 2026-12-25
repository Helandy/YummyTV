package su.afk.yummy.tv.di.source.torrent.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.torrent.data.source.DesktopTorrentMessages
import su.afk.yummy.tv.source.torrent.data.source.DesktopVideoDecoderSupport
import su.afk.yummy.tv.source.torrent.data.source.TorrentMessages
import su.afk.yummy.tv.source.torrent.data.source.VideoDecoderSupport

internal actual fun Module.platformBindings() {
    factory { DesktopTorrentMessages() }
    single { DesktopVideoDecoderSupport() }
    factory<VideoDecoderSupport> { get<DesktopVideoDecoderSupport>() }
    factory<TorrentMessages> { get<DesktopTorrentMessages>() }
}
