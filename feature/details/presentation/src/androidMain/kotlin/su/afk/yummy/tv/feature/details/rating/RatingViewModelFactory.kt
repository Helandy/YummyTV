package su.afk.yummy.tv.feature.details.rating

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.resources.details_rating_auth_required
import su.afk.yummy.tv.feature.details.rating.handler.RatingMutationHandler

internal fun createAndroidRatingViewModel(
    animeId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    ratingMutationHandler: RatingMutationHandler,
    settingsStore: YaniAccountSettingsStore,
    stringProvider: StringProvider,
    analytics: DetailsAnalytics,
): RatingViewModel = RatingViewModel(
    animeId = animeId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    ratingMutationHandler = ratingMutationHandler,
    userIds = settingsStore.yaniUserId,
    loadError = UiText.ComposeRes(Res.string.details_load_error),
    authRequired = { runBlocking { getString(Res.string.details_rating_auth_required) } },
    analytics = analytics,
)
