package su.afk.yummy.tv.feature.library.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.library.transfer.ListTransferAnalytics
import su.afk.yummy.tv.feature.library.transfer.ListTransferViewModel

private class InMemoryLibraryTabStateStorage : LibraryTabStateStorage {
    private val map = HashMap<String, String>()
    override fun read(key: String): String? = map[key]
    override fun contains(key: String): Boolean = map.containsKey(key)
    override fun save(
        key: String,
        value: String,
    ) {
        map[key] = value
    }
}

val desktopLibraryPresentationModule = module {
    factory { (back: () -> Unit) ->
        ListTransferViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = back,
            observeAccountSession = get(),
            parseExternalAnimeList = get(),
            importAnimeList = get(),
            exportAnimeList = get(),
            saveExportedAnimeList = get(),
            shareExportedAnimeList = get(),
            analytics = ListTransferAnalytics(get()),
        )
    }
    factory<LibraryTabStateStorage> { InMemoryLibraryTabStateStorage() }
}
