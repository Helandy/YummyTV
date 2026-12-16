package su.afk.yummy.tv.di.feature.home.data

import org.koin.core.module.Module
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.data.home.network.YaniHomeApi
import su.afk.yummy.tv.data.home.repository.YaniHomeFeedRepository
import su.afk.yummy.tv.data.home.repository.YaniRemoteContinueWatchingRepository
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.domain.home.repository.HomeFeedRepository
import su.afk.yummy.tv.domain.home.repository.RemoteContinueWatchingRepository

fun desktopHomeDataModule(): Module = module {
    single {
        val clientProvider = get<YaniClientProvider>()
        YaniHomeApi(clientProvider::get)
    }
    single<HomeFeedRepository> {
        YaniHomeFeedRepository(
            api = get(),
            homeFeedStore = get(),
            sectionTitle = ::desktopHomeSectionTitle,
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

private fun desktopHomeSectionTitle(type: HomeFeedSectionType): String = when (type) {
    HomeFeedSectionType.NEW_RELEASES -> "Новые серии"
    HomeFeedSectionType.NEW_TITLES -> "Новые тайтлы"
    HomeFeedSectionType.RECOMMENDATIONS -> "Рекомендации"
    HomeFeedSectionType.ANNOUNCEMENTS -> "Анонсы"
    HomeFeedSectionType.COLLECTIONS -> "Коллекции"
    HomeFeedSectionType.MY_NEW_EPISODES -> "Новые серии из списков"
}
