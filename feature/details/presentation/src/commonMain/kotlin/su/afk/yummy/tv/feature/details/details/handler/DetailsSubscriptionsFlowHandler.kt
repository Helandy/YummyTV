package su.afk.yummy.tv.feature.details.details.handler

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.details.model.VideosUiState

/**
 * Управляет загрузкой и переключением подписок на озвучки/уведомления на экране деталей.
 */
internal class DetailsSubscriptionsFlowHandler(
    private val animeId: Int,
    private val scope: CoroutineScope,
    private val subscriptionHandler: DetailsSubscriptionHandler,
    private val analytics: DetailsAnalytics,
    private val currentState: () -> DetailsState.State,
    private val updateState: (DetailsState.State.() -> DetailsState.State) -> Unit,
) {
    fun loadForPicker(loadVideosWithSubscriptions: suspend () -> Unit) {
        val state = currentState()
        if (!state.isSignedIn || state.isSubscriptionsLoading) return
        when (state.videosState) {
            is VideosUiState.Content -> scope.launch { loadSubscriptions() }
            VideosUiState.NotLoaded,
            VideosUiState.Empty,
            is VideosUiState.Error,
            -> scope.launch { loadVideosWithSubscriptions() }

            VideosUiState.Loading -> updateState { copy(isSubscriptionsLoading = true) }
        }
    }

    suspend fun loadSubscriptions() {
        if (!currentState().isSignedIn) {
            updateState { copy(isSubscriptionsLoading = false, subscriptions = persistentListOf()) }
            return
        }
        updateState { copy(isSubscriptionsLoading = true) }
        subscriptionHandler.reloadSubscriptions(animeId).fold(
            onSuccess = { subscriptions ->
                updateState {
                    copy(
                        isSubscriptionsLoading = false,
                        subscriptions = subscriptions.toImmutableList(),
                    )
                }
            },
            onFailure = { updateState { copy(isSubscriptionsLoading = false) } },
        )
    }

    fun toggleSubscription(key: String) {
        val state = currentState()
        if (!state.isSignedIn) return
        val option = state.subscriptions.firstOrNull { it.key == key } ?: return
        val wasSubscribed = option.isSubscribed
        analytics.eventDetailsSubscriptionTvToggled(
            animeId = animeId,
            animeName = state.details?.title,
            videoId = option.subscriptionVideoId,
            targetState = !wasSubscribed,
        )
        setSubscriptionState(key, !wasSubscribed)
        scope.launch {
            val changed = subscriptionHandler.commitSubscriptionChange(
                animeId = animeId,
                option = option,
                subscribed = !wasSubscribed,
            )
            if (!changed) {
                setSubscriptionState(key, wasSubscribed)
                return@launch
            }
            subscriptionHandler.reloadSubscriptions(animeId).onSuccess { subscriptions ->
                updateState { copy(subscriptions = subscriptions.toImmutableList()) }
            }
        }
    }

    private fun setSubscriptionState(
        key: String,
        subscribed: Boolean,
    ) {
        updateState {
            copy(
                subscriptions = subscriptions.map {
                    if (it.key == key) it.copy(isSubscribed = subscribed) else it
                }.toImmutableList(),
            )
        }
    }
}
