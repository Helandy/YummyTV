package su.afk.yummy.tv.feature.account.profileedit

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.feature.account.profileedit.handler.ProfileEditHandler
import su.afk.yummy.tv.feature.account.profileedit.utils.toIsoDate

internal fun createAndroidProfileEditViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    handler: ProfileEditHandler,
    settingsStore: YaniAccountSettingsStore,
): ProfileEditViewModel = ProfileEditViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    formatDate = { it.toIsoDate() },
    handler = handler,
    settingsStore = settingsStore,
)
