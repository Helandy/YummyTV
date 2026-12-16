package su.afk.yummy.tv.feature.account.account

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.account.account.handler.AccountHubHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountLocalAuthHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountSessionHandler
import su.afk.yummy.tv.feature.account.localauth.LocalAuthAnalytics
import su.afk.yummy.tv.feature.account.navigator.AccountNotificationsDestination
import su.afk.yummy.tv.feature.faq.IFaqNavigator
import su.afk.yummy.tv.feature.pages.ISitePagesNavigator
import su.afk.yummy.tv.feature.settings.ISettingsNavigator
import su.afk.yummy.tv.feature.videodownload.IVideoDownloadNavigator

internal fun createAndroidAccountViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    settingsStore: YaniAccountSettingsStore,
    observeAccountSession: ObserveAccountSessionUseCase,
    videoDownloadNavigator: IVideoDownloadNavigator,
    accountNavigator: IAccountNavigator,
    faqNavigator: IFaqNavigator,
    sitePagesNavigator: ISitePagesNavigator,
    settingsNavigator: ISettingsNavigator,
    sessionHandler: AccountSessionHandler,
    hubHandler: AccountHubHandler,
    localAuthHandler: AccountLocalAuthHandler,
    analytics: AccountAnalytics,
    localAuthAnalytics: LocalAuthAnalytics,
): AccountViewModel = AccountViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    openNotifications = { nav.navigate(AccountNotificationsDestination) },
    settingsStore = settingsStore,
    observeAccountSession = observeAccountSession,
    openVideoDownload = { nav.navigate(videoDownloadNavigator.getVideoDownloadDest()) },
    openProfileEdit = { nav.navigate(accountNavigator.getProfileEditDest()) },
    openPasswordReset = { nav.navigate(accountNavigator.getPasswordResetDest()) },
    openRegistration = { nav.navigate(accountNavigator.getRegistrationDest()) },
    openFaq = { nav.navigate(faqNavigator.getFaqDest()) },
    openSitepagesPages = { nav.navigate(sitePagesNavigator.pages()) },
    openSettings = { nav.navigate(settingsNavigator.getSettingsDest()) },
    sessionHandler = sessionHandler,
    hubHandler = hubHandler,
    localAuthHandler = localAuthHandler,
    analytics = analytics,
    localAuthAnalytics = localAuthAnalytics,
)
