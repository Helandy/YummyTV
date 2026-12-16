package su.afk.yummy.tv.feature.details.trailers

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.anime.AnimeTrailer
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeTrailersUseCase
import su.afk.yummy.tv.feature.details.DetailsAnalytics

class TrailersViewModel internal constructor(
    private val animeId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val openTrailer: (AnimeTrailer) -> Unit,
    private val getAnimeTrailers: GetAnimeTrailersUseCase,
    private val analytics: DetailsAnalytics,
) : BaseViewModel<TrailersState.State, TrailersState.Event, TrailersState.Effect>() {

    fun interface Factory {
        fun create(animeId: Int): TrailersViewModel
    }

    override fun createInitialState() = TrailersState.State()

    init {
        analytics.eventTrailersScreenOpened(animeId)
        viewModelScope.launch { load() }
    }

    override fun onEvent(event: TrailersState.Event) {
        when (event) {
            TrailersState.Event.BackSelected -> back()
            TrailersState.Event.RetrySelected -> viewModelScope.launch { load() }
            is TrailersState.Event.TrailerSelected -> openTrailer(event.trailer)
        }
    }

    private suspend fun load() {
        setState { copy(isLoading = true, error = null) }
        runSuspendCatching { getAnimeTrailers(animeId) }.fold(
            onSuccess = { trailers ->
                setState { copy(isLoading = false, trailers = trailers.toImmutableList()) }
            },
            onFailure = { setState { copy(isLoading = false, error = UiText.Failure(it)) } },
        )
    }
}
