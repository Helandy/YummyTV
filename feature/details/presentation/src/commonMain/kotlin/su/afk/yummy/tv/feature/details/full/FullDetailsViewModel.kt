package su.afk.yummy.tv.feature.details.full

import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.feature.details.DetailsAnalytics

class FullDetailsViewModel internal constructor(
    private val animeId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val getAnimeDetails: GetAnimeDetailsUseCase,
    private val authRequired: () -> String,
    private val mutationError: () -> String,
    private val analytics: DetailsAnalytics,
    private val loadError: UiText,
    private val openGenre: (Int) -> Unit,
    private val openStudio: (Int, String?) -> Unit,
    private val openDirector: (Int) -> Unit,
) : BaseViewModel<FullDetailsState.State, FullDetailsState.Event, FullDetailsState.Effect>() {

    fun interface Factory {
        fun create(animeId: Int): FullDetailsViewModel
    }

    override fun createInitialState() = FullDetailsState.State()

    init {
        analytics.eventFullScreenOpened(animeId, animeName = currentState.details?.title)
        load()
    }

    override fun onEvent(event: FullDetailsState.Event) {
        when (event) {
            FullDetailsState.Event.BackSelected -> back()
            FullDetailsState.Event.RetrySelected -> {
                analytics.eventFullRetry(animeId, animeName = currentState.details?.title)
                load()
            }

            is FullDetailsState.Event.GenreSelected -> openGenre(event.id)

            is FullDetailsState.Event.StudioSelected -> openStudio(event.id, event.url)

            is FullDetailsState.Event.DirectorSelected -> openDirector(event.id)
        }
    }

    private fun load() {
        viewModelScope.launch {
            setState { copy(isLoading = true, error = null) }
            runSuspendCatching { getAnimeDetails(animeId) }.fold(
                onSuccess = { details -> setState { copy(isLoading = false, details = details) } },
                onFailure = { e ->
                    setState {
                        copy(
                            isLoading = false,
                            error = UiText.Failure(e, loadError),
                        )
                    }
                },
            )
        }
    }
}
