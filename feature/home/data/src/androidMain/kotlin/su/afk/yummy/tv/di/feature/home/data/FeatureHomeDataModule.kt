package su.afk.yummy.tv.di.feature.home.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.tv.api.TvChannelContentProvider
import su.afk.yummy.tv.data.home.di.HomeDataModule
import su.afk.yummy.tv.data.home.network.YaniHomeApi
import su.afk.yummy.tv.data.home.tv.HomeTvChannelContentProvider
import su.afk.yummy.tv.domain.home.repository.HomeFeedRepository
import su.afk.yummy.tv.domain.home.repository.RemoteContinueWatchingRepository

val featureHomeDataModule = module {
    factory { HomeTvChannelContentProvider(getHomeFeed = get(), refreshHomeFeed = get()) }
    single<TvChannelContentProvider> { get<HomeTvChannelContentProvider>() }
    single<YaniHomeApi> { HomeDataModule.provideYaniHomeApi(clientProvider = get()) }
    single<HomeFeedRepository> { HomeDataModule.provideHomeFeedRepository(
            api = get(),
            homeFeedStore = get(),
            stringProvider = get(),
            settingsStore = get(),
            playerSettingsStore = get(),
            watchProgressStore = get(),
            animeStorage = get(),
            analyticsTracker = get(),
        ) }
    single<RemoteContinueWatchingRepository> { HomeDataModule.provideRemoteContinueWatchingRepository(
            api = get(),
            documentCache = get(),
            settingsStore = get(),
            analyticsTracker = get(),
        ) }
}
