package su.afk.yummy.tv.di.source.torrent.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.torrent.domain.usecase.BuildTorrentStreamUseCase
import su.afk.yummy.tv.source.torrent.domain.usecase.GetKnownTorrentHashesUseCase
import su.afk.yummy.tv.source.torrent.domain.usecase.GetTorrentContentUseCase
import su.afk.yummy.tv.source.torrent.domain.usecase.SearchTorrentsUseCase

val sourceTorrentDomainModule = module {
    factory { BuildTorrentStreamUseCase(torrServer = get()) }
    factory { GetKnownTorrentHashesUseCase(torrServer = get()) }
    factory { GetTorrentContentUseCase(torrServer = get()) }
    factory { SearchTorrentsUseCase(indexer = get()) }
}
