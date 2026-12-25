package su.afk.yummy.tv.di.feature.player.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.data.player.di.PlayerDataModule
import su.afk.yummy.tv.data.player.extractor.extra.ExtraSourceExtractor
import su.afk.yummy.tv.data.player.repository.DefaultAllohaTrackPreferenceRepository
import su.afk.yummy.tv.data.player.repository.DefaultPlayerSourceRepository
import su.afk.yummy.tv.data.player.repository.DefaultPlayerStreamRepository
import su.afk.yummy.tv.data.player.repository.DefaultWatchProgressRepository
import su.afk.yummy.tv.domain.player.repository.AllohaTrackPreferenceRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.domain.player.repository.PlayerSourceRepository
import su.afk.yummy.tv.domain.player.repository.PlayerStreamRepository
import su.afk.yummy.tv.domain.player.repository.WatchProgressRepository
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor

val featurePlayerDataModule = module {
    factory { ExtraSourceExtractor(repositories = getAll<ExtraStreamRepository>().toSet()) }
    factory { DefaultAllohaTrackPreferenceRepository(store = get()) }
    factory { DefaultPlayerSourceRepository(animeRepository = get()) }
    factory { DefaultPlayerStreamRepository(extractors = getAll<PlayerStreamExtractor>().toSet()) }
    factory { DefaultWatchProgressRepository(store = get()) }
    single<PlayerStreamRepository> { PlayerDataModule.providePlayerStreamRepository(repository = get()) }
    single<PlayerSourceRepository> { PlayerDataModule.providePlayerSourceRepository(repository = get()) }
    single<WatchProgressRepository> { PlayerDataModule.provideWatchProgressRepository(repository = get()) }
    single<AllohaTrackPreferenceRepository> {
        PlayerDataModule.provideAllohaTrackPreferenceRepository(
            repository = get(),
        )
    }
    factory<PlayerStreamExtractor>(named("FeaturePlayerData.provideExtraSourceExtractor")) {
        PlayerDataModule.provideExtraSourceExtractor(
            extractor = get(),
        )
    }
}
