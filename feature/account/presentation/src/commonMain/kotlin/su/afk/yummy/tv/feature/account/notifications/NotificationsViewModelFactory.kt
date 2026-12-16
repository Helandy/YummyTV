package su.afk.yummy.tv.feature.account.notifications

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.account.account.AccountAnalytics
import su.afk.yummy.tv.feature.account.account.handler.AccountHubHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountNotificationHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountNotificationMutationHandler
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator

internal fun createAndroidNotificationsViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    settingsStore: YaniAccountSettingsStore,
    observeAccountSession: ObserveAccountSessionUseCase,
    detailsNavigator: IDetailsNavigator,
    commentsNavigator: ICommentsNavigator,
    accountNavigator: IAccountNavigator,
    hubHandler: AccountHubHandler,
    notificationHandler: AccountNotificationHandler,
    notificationMutationHandler: AccountNotificationMutationHandler,
    analytics: AccountAnalytics,
): NotificationsViewModel = NotificationsViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    settingsStore = settingsStore,
    observeAccountSession = observeAccountSession,
    openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    postComments = { nav.navigate(commentsNavigator.getCommentsDest(CommentTargetType.POST, it, showDetailsAction = true)) },
    animeComments = { nav.navigate(commentsNavigator.getAnimeCommentsDest(it, showDetailsAction = true)) },
    openMySubscriptions = { nav.navigate(accountNavigator.getMySubscriptionsDest()) },
    hubHandler = hubHandler,
    notificationHandler = notificationHandler,
    notificationMutationHandler = notificationMutationHandler,
    analytics = analytics,
)
