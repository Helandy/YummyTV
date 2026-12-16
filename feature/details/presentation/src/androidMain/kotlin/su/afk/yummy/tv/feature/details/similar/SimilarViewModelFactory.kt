package su.afk.yummy.tv.feature.details.similar

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.plus
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeRecommendationsUseCase
import su.afk.yummy.tv.domain.anime.usecase.SetAnimeRecommendationIgnoredUseCase
import su.afk.yummy.tv.domain.anime.usecase.VoteAnimeRecommendationUseCase
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_similar_auth_required
import su.afk.yummy.tv.feature.details.resources.details_similar_mutation_error
internal fun createAndroidSimilarViewModel(
    animeId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    detailsNavigator: IDetailsNavigator,
    getAnimeRecommendations: GetAnimeRecommendationsUseCase,
    setAnimeRecommendationIgnored: SetAnimeRecommendationIgnoredUseCase,
    voteAnimeRecommendation: VoteAnimeRecommendationUseCase,
    settingsStore: YaniAccountSettingsStore,
    stringProvider: StringProvider,
    analytics: DetailsAnalytics,
): SimilarViewModel = SimilarViewModel(
    animeId = animeId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    getAnimeRecommendations = getAnimeRecommendations,
    setAnimeRecommendationIgnored = setAnimeRecommendationIgnored,
    voteAnimeRecommendation = voteAnimeRecommendation,
    hiddenIdsFlow = settingsStore.hiddenRecommendationIds,
    userIds = settingsStore.yaniUserId,
    authRequired = { runBlocking { getString(Res.string.details_similar_auth_required) } },
    mutationError = { runBlocking { getString(Res.string.details_similar_mutation_error) } },
    analytics = analytics,
)
