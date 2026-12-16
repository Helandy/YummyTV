package su.afk.yummy.tv.feature.library.history

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.library.usecase.GetWatchHistoryPageUseCase
import su.afk.yummy.tv.domain.player.usecase.GetMeaningfulVideoProgressUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator

internal fun createAndroidLibraryHistoryViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    settingsStore: SettingsStore,
    nav: INavigationManager,
    detailsNavigator: IDetailsNavigator,
    getWatchHistoryPage: GetWatchHistoryPageUseCase,
    getMeaningfulVideoProgress: GetMeaningfulVideoProgressUseCase,
): LibraryHistoryViewModel = LibraryHistoryViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    settingsStore = settingsStore,
    openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    openEpisodes = { id, episode -> nav.navigate(detailsNavigator.getEpisodesDest(id, episode)) },
    getWatchHistoryPage = getWatchHistoryPage,
    getMeaningfulVideoProgress = getMeaningfulVideoProgress::invoke,
)
