package su.afk.yummy.tv.feature.library.di

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.player.usecase.GetMeaningfulVideoProgressUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.library.LibraryAnalytics
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.handler.RemoteLibrarySyncHandler
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_remote_continue_progress_toast
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.getPlayerDest

interface LibraryTabStateStorage {
    fun read(key: String): String?
    fun contains(key: String): Boolean
    fun save(key: String, value: String)
}

private class InMemoryLibraryTabStateStorage : LibraryTabStateStorage {
    private val map = HashMap<String, String>()
    override fun read(key: String): String? = map[key]
    override fun contains(key: String): Boolean = map.containsKey(key)
    override fun save(key: String, value: String) {
        map[key] = value
    }
}

private fun formatMillisClock(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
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
        val tabStorage = getOrNull<LibraryTabStateStorage>() ?: InMemoryLibraryTabStateStorage()
        val resolveLaunch = getOrNull<ResolveContinueWatchingLaunchUseCase>()
        val getProgress = getOrNull<GetMeaningfulVideoProgressUseCase>()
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
            openCatalog = { nav.switchRoot(RootTab.CATALOG) },
            navigateDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
            openEpisodes = { id, episode -> nav.navigate(detailsNavigator.getEpisodesDest(id, episode)) },
            remoteLibrarySyncHandler = get(),
            resolveContinueWatchingLaunch = { item, refresh ->
                resolveLaunch?.invoke(item, refresh)
            },
            openPlayer = { nav.navigate(playerNavigator.getPlayerDest(it)) },
            getWatchHistoryPage = get(),
            getMeaningfulVideoProgress = { getProgress?.invoke().orEmpty() },
            progressText = { progress ->
                runBlocking {
                    getString(
                        Res.string.library_remote_continue_progress_toast,
                        progress.episode,
                        formatMillisClock(progress.positionMs),
                    )
                }
            },
            analytics = get(),
        )
    }
}
