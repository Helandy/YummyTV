package su.afk.yummy.tv.feature.details.full

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.resources.details_similar_auth_required
import su.afk.yummy.tv.feature.details.resources.details_similar_mutation_error
internal fun createAndroidFullDetailsViewModel(
    animeId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    getAnimeDetails: GetAnimeDetailsUseCase,
    stringProvider: StringProvider,
    analytics: DetailsAnalytics,
    detailsNavigator: IDetailsNavigator,
): FullDetailsViewModel = FullDetailsViewModel(
    animeId = animeId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    getAnimeDetails = getAnimeDetails,
    authRequired = { runBlocking { getString(Res.string.details_similar_auth_required) } },
    mutationError = { runBlocking { getString(Res.string.details_similar_mutation_error) } },
    analytics = analytics,
    loadError = UiText.ComposeRes(Res.string.details_load_error),
    openGenre = { nav.navigate(
                detailsNavigator.getRelationDest(DetailsRelationKind.GENRE, it)
            ) },
    openStudio = { id, url -> nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.STUDIO, id, url)) },
    openDirector = { nav.navigate(
                detailsNavigator.getRelationDest(DetailsRelationKind.DIRECTOR, it)
            ) },
)
