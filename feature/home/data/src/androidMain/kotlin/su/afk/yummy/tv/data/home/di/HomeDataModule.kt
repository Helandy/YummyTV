package su.afk.yummy.tv.data.home.di

import su.afk.yummy.tv.data.home.R
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.network.yani.YaniHttpClientProvider
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.home.HomeFeedStorage
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.core.tv.api.TvChannelContentProvider
import su.afk.yummy.tv.data.home.network.YaniHomeApi
import su.afk.yummy.tv.data.home.repository.YaniHomeFeedRepository
import su.afk.yummy.tv.data.home.repository.YaniRemoteContinueWatchingRepository
import su.afk.yummy.tv.data.home.tv.HomeTvChannelContentProvider
import su.afk.yummy.tv.domain.home.repository.HomeFeedRepository
import su.afk.yummy.tv.domain.home.repository.RemoteContinueWatchingRepository

internal interface HomeTvIntegrationModule {

}

object HomeDataModule {

    fun provideYaniHomeApi(clientProvider: YaniHttpClientProvider): YaniHomeApi =
        YaniHomeApi(clientProvider::get)

    fun provideHomeFeedRepository(
        api: YaniHomeApi,
        homeFeedStore: HomeFeedStorage,
        stringProvider: StringProvider,
        settingsStore: YaniAccountSettingsStore,
        playerSettingsStore: PlayerSettingsStore,
        watchProgressStore: WatchProgressStorage,
        animeStorage: AnimeStorage,
        analyticsTracker: AnalyticsTracker,
    ): HomeFeedRepository =
        YaniHomeFeedRepository(
            api,
            homeFeedStore,
            stringProvider::sectionTitle,
            settingsStore,
            playerSettingsStore.suggestNextEpisodeOnWatched,
            watchProgressStore,
            animeStorage,
            analyticsTracker,
        )

    fun provideRemoteContinueWatchingRepository(
        api: YaniHomeApi,
        documentCache: DocumentCacheStorage,
        settingsStore: YaniAccountSettingsStore,
        analyticsTracker: AnalyticsTracker,
    ): RemoteContinueWatchingRepository =
        YaniRemoteContinueWatchingRepository(api, documentCache, settingsStore, analyticsTracker)
}

internal fun StringProvider.sectionTitle(type: HomeFeedSectionType): String = when (type) {
    HomeFeedSectionType.NEW_RELEASES -> get(R.string.home_section_new)
    HomeFeedSectionType.NEW_TITLES -> get(R.string.home_section_new_titles)
    HomeFeedSectionType.RECOMMENDATIONS -> get(R.string.home_section_recommends)
    HomeFeedSectionType.ANNOUNCEMENTS -> get(R.string.home_section_announcements)
    HomeFeedSectionType.COLLECTIONS -> get(R.string.home_section_collections)
    HomeFeedSectionType.MY_NEW_EPISODES -> error("Local section has its own title")
}
