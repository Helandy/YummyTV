package su.afk.yummy.tv.feature.details.relation

import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.anime.model.AnimeRelationKind
import su.afk.yummy.tv.domain.anime.model.AnimeRelationReference
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeRelationUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.relation.model.RelationType

class RelationViewModel internal constructor(
    private val kind: AnimeRelationKind,
    private val id: Int,
    private val url: String?,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val detailsNavigator: IDetailsNavigator,
    private val getAnimeRelation: GetAnimeRelationUseCase,
) : BaseViewModel<RelationState.State, RelationState.Event, RelationState.Effect>() {

    fun interface Factory {
        fun create(
            kind: DetailsRelationKind,
            id: Int,
            url: String?,
        ): RelationViewModel
    }

    private var loadJob: Job? = null

    override fun createInitialState() = RelationState.State(
        relationType = when (kind) {
            AnimeRelationKind.STUDIO -> RelationType.STUDIO
            AnimeRelationKind.DIRECTOR -> RelationType.DIRECTOR
            AnimeRelationKind.GENRE -> RelationType.GENRE
        },
    )

    init {
        load()
    }

    override fun onEvent(event: RelationState.Event) {
        when (event) {
            RelationState.Event.BackSelected -> nav.back()
            RelationState.Event.RetrySelected -> load()
            is RelationState.Event.AnimeSelected ->
                nav.navigate(detailsNavigator.getDetailsDest(event.animeId))

            is RelationState.Event.SubGenreSelected ->
                nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.GENRE, event.id))
        }
    }

    private fun load() {
        loadJob?.cancel()
        setState { copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch {
            val reference = AnimeRelationReference(
                kind = kind,
                id = id,
                url = url,
            )
            val result = runSuspendCatching { getAnimeRelation(reference) }
            currentCoroutineContext().ensureActive()
            result.fold(
                onSuccess = { setState { copy(isLoading = false, relation = it) } },
                onFailure = { error ->
                    setState {
                        copy(
                            isLoading = false,
                            error = UiText.Failure(error),
                        )
                    }
                },
            )
        }
    }
}

typealias RelationViewModelFactory = RelationViewModel.Factory
