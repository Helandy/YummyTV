package su.afk.yummy.tv.di.source.torrent.data

import org.koin.core.module.Module
import su.afk.yummy.tv.source.torrent.data.source.AndroidTorrentMessages
import su.afk.yummy.tv.source.torrent.data.source.AndroidVideoDecoderSupport
import su.afk.yummy.tv.source.torrent.data.source.TorrentMessages
import su.afk.yummy.tv.source.torrent.data.source.VideoDecoderSupport

internal actual fun Module.platformBindings() {
    factory { AndroidTorrentMessages(context = get()) }
    single { AndroidVideoDecoderSupport() }
    factory<VideoDecoderSupport> { get<AndroidVideoDecoderSupport>() }
    factory<TorrentMessages> { get<AndroidTorrentMessages>() }
}
