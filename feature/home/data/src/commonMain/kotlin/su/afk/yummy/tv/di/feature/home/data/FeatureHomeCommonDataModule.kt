package su.afk.yummy.tv.di.feature.home.data

import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.data.home.network.YaniHomeApi
import su.afk.yummy.tv.data.home.repository.YaniHomeFeedRepository
import su.afk.yummy.tv.data.home.repository.YaniRemoteContinueWatchingRepository
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.domain.home.repository.HomeFeedRepository
import su.afk.yummy.tv.domain.home.repository.RemoteContinueWatchingRepository

internal fun featureHomeCommonDataModule(title: Scope.() -> (HomeFeedSectionType) -> String): Module = module {
    single {
        val clientProvider = get<YaniClientProvider>()
        YaniHomeApi(clientProvider::get, get())
    }
    single<HomeFeedRepository> {
        YaniHomeFeedRepository(
            api = get(),
            homeFeedStore = get(),
            sectionTitle = title(),
            settingsStore = get(),
            suggestNextEpisode = get<PlayerSettingsStore>().suggestNextEpisodeOnWatched,
            watchProgressStore = get(),
            animeStorage = get(),
            analyticsTracker = get(),
        )
    }
    single<RemoteContinueWatchingRepository> {
        YaniRemoteContinueWatchingRepository(
            api = get(),
            documentCache = get(),
            settingsStore = get(),
            analyticsTracker = get(),
        )
    }
}
