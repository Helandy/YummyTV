package su.afk.yummy.tv.feature.library.di

import androidx.lifecycle.SavedStateHandle
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.library.ILibraryNavigator
import su.afk.yummy.tv.feature.library.history.LibraryHistoryViewModel
import su.afk.yummy.tv.feature.library.navigator.LibraryNavigator
import su.afk.yummy.tv.feature.library.transfer.ListTransferAnalytics
import su.afk.yummy.tv.feature.library.transfer.ListTransferViewModel

val featureLibraryPresentationModule = module {
    includes(featureLibraryCommonPresentationModule)
    factory<LibraryTabStateStorage> {
        val savedStateHandle = get<SavedStateHandle>()
        object : LibraryTabStateStorage {
            override fun read(key: String): String? = savedStateHandle.get<String>(key)
            override fun contains(key: String): Boolean = savedStateHandle.contains(key)
            override fun save(
                key: String,
                value: String,
            ) {
                savedStateHandle[key] = value
            }
        }
    }
    factory {
        LibraryHistoryViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            detailsNavigator = get(),
            settingsStore = get(),
            getWatchHistoryPage = get(),
            getMeaningfulVideoProgress = get(),
        )
    }
    factory { LibraryNavigator() }
    factory { ListTransferAnalytics(tracker = get()) }
    factory {
        val navigator = get<INavigationManager>()
        ListTransferViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = navigator::back,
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
