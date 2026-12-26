package su.afk.yummy.tv.feature.library.di

import org.koin.dsl.module
import platform.Foundation.NSUserDefaults
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.player.usecase.GetMeaningfulVideoProgressUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.library.ILibraryNavigator
import su.afk.yummy.tv.feature.library.history.LibraryHistoryViewModel
import su.afk.yummy.tv.feature.library.navigator.LibraryNavigator
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_transfer_picker_unavailable
import su.afk.yummy.tv.feature.library.transfer.ListTransferAnalytics
import su.afk.yummy.tv.feature.library.transfer.ListTransferViewModel
import su.afk.yummy.tv.feature.library.utils.toExportErrorUi
import su.afk.yummy.tv.feature.library.utils.toImportErrorUi
import su.afk.yummy.tv.feature.library.utils.toParseErrorUi
import su.afk.yummy.tv.feature.library.utils.toSaveErrorUi

val iosLibraryPresentationModule = module {
    includes(featureLibraryCommonPresentationModule)
    single<LibraryTabStateStorage> {
        val defaults = NSUserDefaults.standardUserDefaults
        val prefix = "yummytv.library_tab_state."
        object : LibraryTabStateStorage {
            override fun read(key: String): String? = defaults.stringForKey(prefix + key)
            override fun contains(key: String): Boolean = defaults.objectForKey(prefix + key) != null
            override fun save(key: String, value: String) {
                defaults.setObject(value, forKey = prefix + key)
            }
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        val getMeaningfulVideoProgress = get<GetMeaningfulVideoProgressUseCase>()
        LibraryHistoryViewModel(
            errorHandler = get(),
            retryStorage = get(),
            settingsStore = get(),
            openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
            openEpisodes = { id, episode -> nav.navigate(detailsNavigator.getEpisodesDest(id, episode)) },
            getWatchHistoryPage = get(),
            getMeaningfulVideoProgress = getMeaningfulVideoProgress::invoke,
        )
    }
    factory { LibraryNavigator() }
    factory { ListTransferAnalytics(tracker = get()) }
    factory {
        val navigator = get<INavigationManager>()
        ListTransferViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = { navigator.back() },
            pickerUnavailable = UiText.ComposeRes(Res.string.library_transfer_picker_unavailable),
            mapParseError = { it.toParseErrorUi() },
            mapImportError = { it.toImportErrorUi() },
            mapExportError = { it.toExportErrorUi() },
            mapSaveError = { it.toSaveErrorUi(canRetry = true) },
            observeAccountSession = get(),
            parseExternalAnimeList = get(),
            importAnimeList = get(),
            exportAnimeList = get(),
            saveExportedAnimeList = get(),
            shareExportedAnimeList = get(),
            analytics = get(),
        )
    }
    single<ILibraryNavigator> { get<LibraryNavigator>() }
}
