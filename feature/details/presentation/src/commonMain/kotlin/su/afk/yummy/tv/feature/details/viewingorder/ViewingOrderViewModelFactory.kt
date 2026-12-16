package su.afk.yummy.tv.feature.details.viewingorder

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.IDetailsNavigator

internal fun createAndroidViewingOrderViewModel(
    animeId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    detailsNavigator: IDetailsNavigator,
    getAnimeDetails: GetAnimeDetailsUseCase,
    analytics: DetailsAnalytics,
): ViewingOrderViewModel = ViewingOrderViewModel(
    animeId = animeId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    getAnimeDetails = getAnimeDetails,
    analytics = analytics,
)
