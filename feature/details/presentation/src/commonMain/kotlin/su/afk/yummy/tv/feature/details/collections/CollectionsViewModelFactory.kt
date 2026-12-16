package su.afk.yummy.tv.feature.details.collections

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.account.usecase.GetAnimeCollectionsUseCase
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.details.DetailsAnalytics

internal fun createAndroidCollectionsViewModel(
    animeId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    collectionNavigator: ICollectionNavigator,
    getAnimeCollections: GetAnimeCollectionsUseCase,
    analytics: DetailsAnalytics,
): CollectionsViewModel = CollectionsViewModel(
    animeId = animeId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    openCollection = { nav.navigate(collectionNavigator.getCollectionDest(it)) },
    getAnimeCollections = getAnimeCollections,
    analytics = analytics,
)
