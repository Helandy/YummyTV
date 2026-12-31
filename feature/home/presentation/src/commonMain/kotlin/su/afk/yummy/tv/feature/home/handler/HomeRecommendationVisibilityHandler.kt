package su.afk.yummy.tv.feature.home.handler

import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.plus
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.feature.home.HomeAnalytics
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_recommendation_auth_required
import su.afk.yummy.tv.feature.home.resources.home_recommendation_error
import su.afk.yummy.tv.feature.home.resources.home_recommendation_hidden

/**
 * Управляет оптимистичным скрытием/восстановлением рекомендаций на главной и откатом при ошибке.
 */
internal class HomeRecommendationVisibilityHandler(
    private val scope: CoroutineScope,
    private val settingsStore: YaniAccountSettingsStore,
    private val recommendationHandler: HomeRecommendationHandler,
    private val analytics: HomeAnalytics,
    private val currentState: () -> HomeState.State,
    private val updateState: (HomeState.State.() -> HomeState.State) -> Unit,
    private val emitEffect: (HomeState.Effect) -> Unit,
    private val onVisibilityChanged: () -> Unit,
) {
    private var latestHiddenRecommendations: Set<Int>? = null
    private val optimisticRecommendationChanges = mutableMapOf<Int, Boolean>()

    // Скрытия приходят и с других экранов («Похожее» в деталях), поэтому набор берём из стора.
    fun observeHidden() {
        settingsStore.hiddenRecommendationIds
            .onEach { hiddenIds ->
                latestHiddenRecommendations = hiddenIds.toSet()
                val visibleState = hiddenIds.toMutableSet()
                optimisticRecommendationChanges.forEach { (id, hidden) ->
                    if (hidden) visibleState.add(id) else visibleState.remove(id)
                }
                updateState { copy(hiddenRecommendationIds = visibleState.toPersistentSet()) }
                onVisibilityChanged()
            }
            .launchIn(scope)
    }

    /** Скрывает тайтл из рекомендаций или возвращает обратно, откатываясь при отказе сервера. */
    fun setHidden(
        animeId: Int,
        hidden: Boolean,
        findAnimeTitle: (Int) -> String?,
    ) {
        if (animeId in currentState().pendingRecommendationIds) return
        // Reserve before waiting for the account flow, so rapid clicks cannot enqueue duplicates.
        updateState { copy(pendingRecommendationIds = pendingRecommendationIds + animeId) }
        scope.launch {
            try {
                val authorization = runSuspendCatching { recommendationHandler.isAuthorized() }
                currentCoroutineContext().ensureActive()
                if (authorization.isFailure) {
                    emitEffect(HomeState.Effect.ShowToast(UiText.ComposeRes(Res.string.home_recommendation_error)))
                    return@launch
                }
                if (!authorization.getOrThrow()) {
                    emitEffect(
                        HomeState.Effect.ShowToast(UiText.ComposeRes(Res.string.home_recommendation_auth_required)),
                    )
                    return@launch
                }
                val wasHidden = animeId in currentState().hiddenRecommendationIds
                optimisticRecommendationChanges[animeId] = hidden
                updateState {
                    copy(
                        hiddenRecommendationIds = if (hidden) {
                            hiddenRecommendationIds + animeId
                        } else {
                            hiddenRecommendationIds - animeId
                        },
                    )
                }
                onVisibilityChanged()
                val succeeded = recommendationHandler.setIgnored(animeId, hidden)
                currentCoroutineContext().ensureActive()
                if (succeeded) {
                    val animeName = findAnimeTitle(animeId)
                    if (hidden) {
                        analytics.eventRecommendationHidden(animeId, animeName)
                        emitEffect(
                            HomeState.Effect.ShowRecommendationUndo(
                                UiText.ComposeRes(Res.string.home_recommendation_hidden),
                                animeId,
                            ),
                        )
                    } else {
                        analytics.eventRecommendationRestored(animeId, animeName)
                    }
                } else {
                    optimisticRecommendationChanges.remove(animeId)
                    rollback(animeId, wasHidden)
                }
            } finally {
                optimisticRecommendationChanges.remove(animeId)
                updateState { copy(pendingRecommendationIds = pendingRecommendationIds - animeId) }
            }
        }
    }

    /** Возвращает тайтл в исходное состояние, если сервер не принял изменение. */
    private fun rollback(
        animeId: Int,
        wasHidden: Boolean,
    ) {
        val restoreHidden = latestHiddenRecommendations?.contains(animeId) ?: wasHidden
        updateState {
            copy(
                hiddenRecommendationIds = if (restoreHidden) {
                    hiddenRecommendationIds + animeId
                } else {
                    hiddenRecommendationIds - animeId
                },
                pendingRecommendationIds = pendingRecommendationIds - animeId,
            )
        }
        onVisibilityChanged()
        emitEffect(
            HomeState.Effect.ShowToast(
                UiText.ComposeRes(Res.string.home_recommendation_error),
            ),
        )
    }
}
