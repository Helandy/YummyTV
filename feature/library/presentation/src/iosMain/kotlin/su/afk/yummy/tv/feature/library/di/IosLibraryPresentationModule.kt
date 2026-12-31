package su.afk.yummy.tv.feature.library.di

import org.koin.dsl.module
import platform.Foundation.NSUserDefaults
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.library.ILibraryNavigator
import su.afk.yummy.tv.feature.library.history.LibraryHistoryViewModel
import su.afk.yummy.tv.feature.library.navigator.LibraryNavigator
import su.afk.yummy.tv.feature.library.transfer.ListTransferAnalytics
import su.afk.yummy.tv.feature.library.transfer.ListTransferViewModel

val iosLibraryPresentationModule = module {
    includes(featureLibraryCommonPresentationModule)
    single<LibraryTabStateStorage> {
        val defaults = NSUserDefaults.standardUserDefaults
        val prefix = "yummytv.library_tab_state."
        object : LibraryTabStateStorage {
            override fun read(key: String): String? = defaults.stringForKey(prefix + key)
            override fun contains(key: String): Boolean = defaults.objectForKey(prefix + key) != null
            override fun save(
                key: String,
                value: String,
            ) {
                defaults.setObject(value, forKey = prefix + key)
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
