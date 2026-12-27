package su.afk.yummy.tv.feature.details.full

import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_load_error

class FullDetailsViewModel internal constructor(
    private val animeId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val detailsNavigator: IDetailsNavigator,
    private val getAnimeDetails: GetAnimeDetailsUseCase,
    private val analytics: DetailsAnalytics,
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
            FullDetailsState.Event.BackSelected -> nav.back()
            FullDetailsState.Event.RetrySelected -> {
                analytics.eventFullRetry(animeId, animeName = currentState.details?.title)
                load()
            }

            is FullDetailsState.Event.GenreSelected ->
                nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.GENRE, event.id))

            is FullDetailsState.Event.StudioSelected ->
                nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.STUDIO, event.id, event.url))

            is FullDetailsState.Event.DirectorSelected ->
                nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.DIRECTOR, event.id))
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
                            error = UiText.Failure(e, UiText.ComposeRes(Res.string.details_load_error)),
                        )
                    }
                },
            )
        }
    }
}
