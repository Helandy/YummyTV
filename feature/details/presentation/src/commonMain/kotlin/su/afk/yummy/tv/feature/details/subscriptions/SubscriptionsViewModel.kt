package su.afk.yummy.tv.feature.details.subscriptions

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.details.handler.DetailsSubscriptionHandler
import su.afk.yummy.tv.feature.details.details.handler.ScreenSubscriptionBaseResult

class SubscriptionsViewModel internal constructor(
    private val animeId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val subscriptionHandler: DetailsSubscriptionHandler,
    private val analytics: DetailsAnalytics,
    private val appLifecycleSettingsStore: AppLifecycleSettingsStore,
) : BaseViewModel<SubscriptionsState.State, SubscriptionsState.Event, SubscriptionsState.Effect>() {

    fun interface Factory {
        fun create(animeId: Int): SubscriptionsViewModel
    }

    override fun createInitialState() = SubscriptionsState.State()

    init {
        analytics.eventSubscriptionsScreenOpened(animeId)
        appLifecycleSettingsStore.notificationPermissionRequested
            .onEach { requested -> setState { copy(notificationPermissionRequested = requested) } }
            .launchIn(viewModelScope)
        viewModelScope.launch { load() }
    }

    override fun onEvent(event: SubscriptionsState.Event) {
        when (event) {
            SubscriptionsState.Event.BackSelected -> nav.back()
            SubscriptionsState.Event.RetrySelected -> {
                if (!currentState.isMutationInProgress && !currentState.isLoading) {
                    setState { copy(isLoading = true, error = null, mutationFailed = false) }
                    analytics.eventSubscriptionsRetry(animeId)
                    viewModelScope.launch { load() }
                }
            }

            is SubscriptionsState.Event.SubscriptionToggled -> toggleSubscription(event.key)
            SubscriptionsState.Event.NotificationPermissionRequested -> viewModelScope.launch {
                appLifecycleSettingsStore.markNotificationPermissionRequested()
            }
        }
    }

    private suspend fun load(showLoading: Boolean = true) {
        if (showLoading) {
            setState { copy(isLoading = true, error = null, mutationFailed = false) }
        }

        when (val result = subscriptionHandler.loadScreenSubscriptionBase(animeId)) {
            ScreenSubscriptionBaseResult.SignedOut -> {
                setState {
                    copy(isLoading = false, isSignedIn = false, error = null, subscriptions = persistentListOf())
                }
            }

            is ScreenSubscriptionBaseResult.Content -> {
                setState {
                    copy(
                        isLoading = false,
                        isSignedIn = true,
                        error = null,
                        subscriptions = result.base.subscriptions.toImmutableList(),
                    )
                }
            }

            is ScreenSubscriptionBaseResult.Failure -> {
                analytics.eventSubscriptionsLoadError(result.error)
                setState {
                    copy(
                        isLoading = false,
                        isSignedIn = true,
                        error = UiText.Failure(result.error),
                        subscriptions = persistentListOf(),
                    )
                }
            }
        }
    }

    private fun toggleSubscription(key: String) {
        if (currentState.isMutationInProgress || currentState.isLoading || !currentState.isSignedIn) return
        val option = currentState.subscriptions.firstOrNull { it.key == key } ?: return
        val wasSubscribed = option.isSubscribed
        analytics.eventSubscriptionsSubscriptionToggled(
            animeId = animeId,
            videoId = option.subscriptionVideoId,
            targetState = !wasSubscribed,
        )
        setState { copy(isMutationInProgress = true, mutationFailed = false) }
        setSubscriptionState(key, !wasSubscribed)
        viewModelScope.launch {
            try {
                val changed = subscriptionHandler.commitSubscriptionChange(
                    animeId = animeId,
                    option = option,
                    subscribed = !wasSubscribed,
                )
                if (!changed) {
                    setSubscriptionState(key, wasSubscribed)
                    setState { copy(mutationFailed = true) }
                    return@launch
                }
                subscriptionHandler.reloadSubscriptions(animeId).fold(
                    onSuccess = { subscriptions -> setState { copy(subscriptions = subscriptions.toImmutableList()) } },
                    onFailure = { setState { copy(mutationFailed = true) } },
                )
            } finally {
                setState { copy(isMutationInProgress = false) }
            }
        }
    }

    private fun setSubscriptionState(
        key: String,
        subscribed: Boolean,
    ) {
        setState {
            copy(
                subscriptions = subscriptions.map {
                    if (it.key == key) it.copy(isSubscribed = subscribed) else it
                }.toImmutableList(),
            )
        }
    }
}
