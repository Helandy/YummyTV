package su.afk.yummy.tv.feature.details.sitelink

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.account.usecase.ResolveNotificationAnimeIdUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination

internal fun createAndroidDetailsSiteLinkViewModel(
    slug: String,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    detailsNavigator: IDetailsNavigator,
    resolveAnimeId: ResolveNotificationAnimeIdUseCase,
): DetailsSiteLinkViewModel = DetailsSiteLinkViewModel(
    slug = slug,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    isCurrent = { nav.backStack.lastOrNull() == DetailsSiteLinkDestination(slug) },
    replaceWithAnime = { nav.replace(detailsNavigator.getDetailsDest(it)) },
    resolveAnimeId = resolveAnimeId,
)
