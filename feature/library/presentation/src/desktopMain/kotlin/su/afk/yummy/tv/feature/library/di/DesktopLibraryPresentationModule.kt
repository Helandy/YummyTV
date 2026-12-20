package su.afk.yummy.tv.feature.library.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_transfer_picker_unavailable
import su.afk.yummy.tv.feature.library.transfer.ListTransferAnalytics
import su.afk.yummy.tv.feature.library.transfer.ListTransferViewModel
import su.afk.yummy.tv.feature.library.utils.toExportErrorUi
import su.afk.yummy.tv.feature.library.utils.toImportErrorUi
import su.afk.yummy.tv.feature.library.utils.toParseErrorUi
import su.afk.yummy.tv.feature.library.utils.toSaveErrorUi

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
        ListTransferViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = back,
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
            analytics = ListTransferAnalytics(get()),
        )
    }
    factory<LibraryTabStateStorage> { InMemoryLibraryTabStateStorage() }
}
