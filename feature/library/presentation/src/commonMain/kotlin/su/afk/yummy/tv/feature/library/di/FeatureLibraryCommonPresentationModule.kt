package su.afk.yummy.tv.feature.library.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.anime.usecase.GetMeaningfulAnimeProgressUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.domain.watching.utils.formatWatchProgressClock
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.library.LibraryAnalytics
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.handler.RemoteLibrarySyncHandler
import su.afk.yummy.tv.feature.library.navigator.LibraryListTransferDestination
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_remote_continue_progress_toast
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.getPlayerDest

interface LibraryTabStateStorage {
    fun read(key: String): String?
    fun contains(key: String): Boolean
    fun save(key: String, value: String)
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
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        val playerNavigator = get<IPlayerNavigator>()
        val settingsStore = get<SettingsStore>()
        val tabStorage = get<LibraryTabStateStorage>()
        val resolveLaunch = get<ResolveContinueWatchingLaunchUseCase>()
        val getProgress = get<GetMeaningfulAnimeProgressUseCase>()
        LibraryViewModel(
            readTab = tabStorage::read,
            hasTab = tabStorage::contains,
            saveTab = tabStorage::save,
            errorHandler = get(),
            retryStorage = get(),
            observeLibraryItems = get(),
            removeLibraryItem = get(),
            setLibraryFavorite = get(),
            settingsStore = settingsStore,
            appearance = settingsStore,
            getCachedHomeFeed = get(),
            observeContinueWatching = get(),
            removeCachedContinueWatching = get(),
            openAccount = { nav.switchRoot(RootTab.ACCOUNT) },
            openTransfer = { nav.navigate(LibraryListTransferDestination) },
            openCatalog = { nav.switchRoot(RootTab.CATALOG) },
            navigateDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
            openEpisodes = { id, episode -> nav.navigate(detailsNavigator.getEpisodesDest(id, episode)) },
            remoteLibrarySyncHandler = get(),
            resolveContinueWatchingLaunch = resolveLaunch::invoke,
            openPlayer = { nav.navigate(playerNavigator.getPlayerDest(it)) },
            getWatchHistoryPage = get(),
            getMeaningfulVideoProgress = getProgress::invoke,
            progressText = { progress ->
                UiText.ComposeRes(
                    Res.string.library_remote_continue_progress_toast,
                    listOf(progress.episode, formatWatchProgressClock(progress.positionMs)),
                )
            },
            analytics = get(),
        )
    }
}
