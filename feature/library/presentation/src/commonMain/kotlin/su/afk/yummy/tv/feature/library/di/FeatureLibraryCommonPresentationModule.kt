package su.afk.yummy.tv.feature.library.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.feature.library.LibraryAnalytics
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.handler.RemoteLibrarySyncHandler

interface LibraryTabStateStorage {
    fun read(key: String): String?
    fun contains(key: String): Boolean
    fun save(
        key: String,
        value: String,
    )
}

val featureLibraryCommonPresentationModule = module {
    factory { LibraryAnalytics(tracker = get()) }
    factory {
        RemoteLibrarySyncHandler(
            syncRemoteLibrary = get(),
            removeAnimeList = get(),
            setAnimeFavorite = get(),
        )
    }
    factory {
        val settingsStore = get<SettingsStore>()
        LibraryViewModel(
            tabStorage = get(),
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            detailsNavigator = get(),
            playerNavigator = get(),
            observeLibraryItems = get(),
            removeLibraryItem = get(),
            setLibraryFavorite = get(),
            settingsStore = settingsStore,
            appearance = settingsStore,
            getCachedHomeFeed = get(),
            observeContinueWatching = get(),
            removeCachedContinueWatching = get(),
            remoteLibrarySyncHandler = get(),
            resolveContinueWatchingLaunch = get(),
            getWatchHistoryPage = get(),
            getMeaningfulVideoProgress = get(),
            analytics = get(),
        )
    }
}
