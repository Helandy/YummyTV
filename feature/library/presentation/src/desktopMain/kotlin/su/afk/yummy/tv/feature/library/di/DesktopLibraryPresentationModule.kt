package su.afk.yummy.tv.feature.library.di

import su.afk.yummy.tv.feature.library.transfer.createDesktopListTransferViewModel

import org.koin.dsl.module

private class InMemoryLibraryTabStateStorage : LibraryTabStateStorage {
    private val map = HashMap<String, String>()
    override fun read(key: String): String? = map[key]
    override fun contains(key: String): Boolean = map.containsKey(key)
    override fun save(key: String, value: String) {
        map[key] = value
    }
}

val desktopLibraryPresentationModule = module {
    factory { (back: () -> Unit) ->
        createDesktopListTransferViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = back,
            observeAccountSession = get(),
            parseExternalAnimeList = get(),
            importAnimeList = get(),
            exportAnimeList = get(),
            saveExportedAnimeList = get(),
            shareExportedAnimeList = get(),
            analytics = get(),
        )
    }
    factory<LibraryTabStateStorage> { InMemoryLibraryTabStateStorage() }
}
