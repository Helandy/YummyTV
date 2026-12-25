package su.afk.yummy.tv.di.feature.settings.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrentIndexer
import su.afk.yummy.tv.core.model.settings.TorrentSettings
import su.afk.yummy.tv.domain.settings.repository.TorrServerProbeRepository

private object IosNoOpTorrServerProbe : TorrServerProbeRepository {
    override suspend fun probe(settings: TorrentSettings, index: TorrentIndexer?): TorrServerCheckResult =
        TorrServerCheckResult.Unreachable

    override suspend fun check(address: String): TorrServerCheckResult =
        TorrServerCheckResult.Unreachable
}

val iosSettingsDataModule = module {
    includes(featureSettingsDataModule)
    single<TorrServerProbeRepository> { IosNoOpTorrServerProbe }
}
