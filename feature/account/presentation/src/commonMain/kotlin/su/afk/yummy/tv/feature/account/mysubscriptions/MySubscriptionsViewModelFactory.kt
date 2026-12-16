package su.afk.yummy.tv.feature.account.mysubscriptions

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.GetVideoSubscriptionsUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator

internal fun createAndroidMySubscriptionsViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    detailsNavigator: IDetailsNavigator,
    getAccountSession: GetAccountSessionUseCase,
    getVideoSubscriptions: GetVideoSubscriptionsUseCase,
): MySubscriptionsViewModel = MySubscriptionsViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    getAccountSession = getAccountSession,
    getVideoSubscriptions = getVideoSubscriptions,
)
