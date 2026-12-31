package su.afk.yummy.tv.di.source.torrent.data

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.anime.repository.VideoOpenConfirmation
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.source.torrent.data.repository.TorrServerCheckerImpl
import su.afk.yummy.tv.source.torrent.data.repository.TorrServerRepositoryImpl
import su.afk.yummy.tv.source.torrent.data.repository.TorrentIndexerRepositoryImpl
import su.afk.yummy.tv.source.torrent.data.source.TorrentExtraStreamRepository
import su.afk.yummy.tv.source.torrent.data.source.TorrentExtraVideoRepository
import su.afk.yummy.tv.source.torrent.data.source.TorrentPicker
import su.afk.yummy.tv.source.torrent.data.source.TorrentSelectionHolder
import su.afk.yummy.tv.source.torrent.domain.repository.TorrServerRepository
import su.afk.yummy.tv.source.torrent.domain.repository.TorrentIndexerRepository

val sourceTorrentDataModule = module {
    platformBindings()
    factory { TorrServerCheckerImpl(client = get(named("TorrentHttpClient"))) }
    factory { TorrServerRepositoryImpl(client = get(named("TorrentHttpClient")), settingsStore = get()) }
    factory {
        TorrentIndexerRepositoryImpl(
            client = get(named("TorrentHttpClient")),
            settingsStore = get(),
            analyticsTracker = get(),
        )
    }
    factory {
        TorrentExtraStreamRepository(
            settingsStore = get(),
            selections = get(),
            picker = get(),
            buildStream = get(),
            messages = get(),
        )
    }
    single {
        TorrentExtraVideoRepository(
            settingsStore = get(),
            picker = get(),
            selections = get(),
            messages = get(),
            analyticsTracker = get(),
        )
    }
    factory {
        TorrentPicker(
            search = get(),
            getContent = get(),
            getKnownHashes = get(),
            messages = get(),
            settingsStore = get(),
            selections = get(),
            decoders = get(),
            analyticsTracker = get(),
        )
    }
    single { TorrentSelectionHolder() }
    single<TorrentIndexerRepository> { get<TorrentIndexerRepositoryImpl>() }
    single<TorrServerRepository> { get<TorrServerRepositoryImpl>() }
    single<TorrServerChecker> { get<TorrServerCheckerImpl>() }
    single<VideoOpenConfirmation>(named("SourceTorrentData.confirmOpen")) { get<TorrentExtraVideoRepository>() }
    single<ExtraVideoRepository>(named("SourceTorrentData.bindExtraVideoRepository")) {
        get<TorrentExtraVideoRepository>()
    }
    factory<ExtraStreamRepository>(named("SourceTorrentData.bindExtraStreamRepository")) {
        get<TorrentExtraStreamRepository>()
    }
}

internal expect fun Module.platformBindings()
