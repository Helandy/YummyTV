package su.afk.yummy.tv.feature.home.ui.desktop.mapper

import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.ui.desktop.model.HomeNotice

internal fun HomeState.Effect.toHomeNotice(serial: Long): HomeNotice? = when (this) {
    is HomeState.Effect.ShowToast -> HomeNotice(serial, message)
    is HomeState.Effect.ShowRecommendationUndo -> HomeNotice(
        serial,
        message,
        HomeState.Event.RecommendationRestoreRequested(animeId),
    )
    is HomeState.Effect.ShowContinueWatchingUndo -> HomeNotice(
        serial,
        message,
        HomeState.Event.ContinueWatchingRemoveUndone(animeId),
    )
    is HomeState.Effect.OpenUri -> null
}
