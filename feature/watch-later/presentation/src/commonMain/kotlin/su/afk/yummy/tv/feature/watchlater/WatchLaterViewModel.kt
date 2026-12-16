package su.afk.yummy.tv.feature.watchlater

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.domain.watchlater.usecase.ObserveWatchLaterUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.RemoveWatchLaterEpisodeUseCase

class WatchLaterViewModel(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val observeWatchLater: ObserveWatchLaterUseCase,
    private val removeWatchLaterEpisode: RemoveWatchLaterEpisodeUseCase,
    private val openEpisode: (Int, String) -> Unit,
) : BaseViewModel<WatchLaterState.State, WatchLaterState.Event, WatchLaterState.Effect>() {

    init {
        observeWatchLater()
            .onEach { items -> setState { copy(items = items.toImmutableList()) } }
            .launchIn(viewModelScope)
    }

    override fun createInitialState() = WatchLaterState.State()

    override fun onEvent(event: WatchLaterState.Event) {
        when (event) {
            WatchLaterState.Event.BackSelected -> back()

            is WatchLaterState.Event.ItemSelected -> openEpisode(event.animeId, event.episode)

            is WatchLaterState.Event.RemoveSelected -> viewModelScope.launch {
                removeWatchLaterEpisode(event.animeId, event.episode)
            }
        }
    }
}
