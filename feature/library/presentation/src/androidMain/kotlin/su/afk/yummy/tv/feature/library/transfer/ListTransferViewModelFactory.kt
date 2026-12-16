package su.afk.yummy.tv.feature.library.transfer

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.library.usecase.ExportAnimeListUseCase
import su.afk.yummy.tv.domain.library.usecase.ImportAnimeListUseCase
import su.afk.yummy.tv.domain.library.usecase.ParseExternalAnimeListUseCase
import su.afk.yummy.tv.domain.library.usecase.SaveExportedAnimeListUseCase
import su.afk.yummy.tv.domain.library.usecase.ShareExportedAnimeListUseCase
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_transfer_picker_unavailable
import su.afk.yummy.tv.feature.library.utils.toExportErrorUi
import su.afk.yummy.tv.feature.library.utils.toImportErrorUi
import su.afk.yummy.tv.feature.library.utils.toParseErrorUi
import su.afk.yummy.tv.feature.library.utils.toSaveErrorUi

internal fun createAndroidListTransferViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    navigator: INavigationManager,
    observeAccountSession: ObserveAccountSessionUseCase,
    parseExternalAnimeList: ParseExternalAnimeListUseCase,
    importAnimeList: ImportAnimeListUseCase,
    exportAnimeList: ExportAnimeListUseCase,
    saveExportedAnimeList: SaveExportedAnimeListUseCase,
    shareExportedAnimeList: ShareExportedAnimeListUseCase,
    analytics: ListTransferAnalytics,
): ListTransferViewModel = ListTransferViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { navigator.back() },
    pickerUnavailable = UiText.ComposeRes(Res.string.library_transfer_picker_unavailable),
    mapParseError = { it.toParseErrorUi() },
    mapImportError = { it.toImportErrorUi() },
    mapExportError = { it.toExportErrorUi() },
    mapSaveError = { it.toSaveErrorUi(canRetry = true) },
    observeAccountSession = observeAccountSession,
    parseExternalAnimeList = parseExternalAnimeList,
    importAnimeList = importAnimeList,
    exportAnimeList = exportAnimeList,
    saveExportedAnimeList = saveExportedAnimeList,
    shareExportedAnimeList = shareExportedAnimeList,
    analytics = analytics,
)
