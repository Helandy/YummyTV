package su.afk.yummy.tv.feature.library.di

import androidx.lifecycle.SavedStateHandle
import org.koin.dsl.module
import su.afk.yummy.tv.feature.library.ILibraryNavigator
import su.afk.yummy.tv.feature.library.history.createAndroidLibraryHistoryViewModel
import su.afk.yummy.tv.feature.library.navigator.LibraryNavigator
import su.afk.yummy.tv.feature.library.transfer.ListTransferAnalytics
import su.afk.yummy.tv.feature.library.transfer.createAndroidListTransferViewModel

val featureLibraryPresentationModule = module {
    includes(featureLibraryCommonPresentationModule)
    factory<LibraryTabStateStorage> {
        val savedStateHandle = get<SavedStateHandle>()
        object : LibraryTabStateStorage {
            override fun read(key: String): String? = savedStateHandle.get<String>(key)
            override fun contains(key: String): Boolean = savedStateHandle.contains(key)
            override fun save(key: String, value: String) {
                savedStateHandle[key] = value
            }
        }
    }
    factory {
        createAndroidLibraryHistoryViewModel(
            errorHandler = get(),
            retryStorage = get(),
            settingsStore = get(),
            nav = get(),
            detailsNavigator = get(),
            getWatchHistoryPage = get(),
            getMeaningfulVideoProgress = get(),
        )
    }
    factory { LibraryNavigator() }
    factory { ListTransferAnalytics(tracker = get()) }
    factory {
        createAndroidListTransferViewModel(
            errorHandler = get(),
            retryStorage = get(),
            navigator = get(),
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
