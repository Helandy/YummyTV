package su.afk.yummy.tv.feature.details.subscriptions

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.details.handler.DetailsSubscriptionHandler

internal fun createAndroidSubscriptionsViewModel(
    animeId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    subscriptionHandler: DetailsSubscriptionHandler,
    analytics: DetailsAnalytics,
    appLifecycleSettingsStore: AppLifecycleSettingsStore,
): SubscriptionsViewModel = SubscriptionsViewModel(
    animeId = animeId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    subscriptionHandler = subscriptionHandler,
    analytics = analytics,
    permissionRequested = appLifecycleSettingsStore.notificationPermissionRequested,
    markRequested = appLifecycleSettingsStore::markNotificationPermissionRequested,
)
