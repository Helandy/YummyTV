package su.afk.yummy.tv.feature.account.chooser

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.GetSavedAccountsUseCase
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.RemoveSavedAccountUseCase
import su.afk.yummy.tv.domain.account.usecase.SelectSavedAccountUseCase

internal fun createAndroidAccountChooserViewModel(
    getSavedAccounts: GetSavedAccountsUseCase,
    getSession: GetAccountSessionUseCase,
    observeSession: ObserveAccountSessionUseCase,
    selectAccount: SelectSavedAccountUseCase,
    removeAccount: RemoveSavedAccountUseCase,
    lifecycleSettings: AppLifecycleSettingsStore,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
): AccountChooserViewModel = AccountChooserViewModel(
    getSavedAccounts = getSavedAccounts,
    getSession = getSession,
    observeSession = observeSession,
    selectAccount = selectAccount,
    removeAccount = removeAccount,
    viewerPickerOnStart = lifecycleSettings.tvViewerPickerOnStart,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
)
