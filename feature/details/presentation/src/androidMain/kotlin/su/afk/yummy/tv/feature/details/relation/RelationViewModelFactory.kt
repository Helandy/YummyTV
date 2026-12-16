package su.afk.yummy.tv.feature.details.relation

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.anime.model.AnimeRelationKind
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeRelationUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind

internal fun createAndroidRelationViewModel(
    kind: DetailsRelationKind,
    id: Int,
    url: String?,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    detailsNavigator: IDetailsNavigator,
    getAnimeRelation: GetAnimeRelationUseCase,
    stringProvider: StringProvider,
): RelationViewModel = RelationViewModel(
    kind = AnimeRelationKind.valueOf(kind.name),
    id = id,
    url = url,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    openGenre = { nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.GENRE, it)) },
    getAnimeRelation = getAnimeRelation,
)

fun interface RelationViewModelFactory {
    fun create(kind: DetailsRelationKind, id: Int, url: String?): RelationViewModel
}
