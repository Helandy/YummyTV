package su.afk.yummy.tv.feature.details.similar

import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.plus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.anime.AnimeRecommendation
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationVote
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeRecommendationsUseCase
import su.afk.yummy.tv.domain.anime.usecase.SetAnimeRecommendationIgnoredUseCase
import su.afk.yummy.tv.domain.anime.usecase.VoteAnimeRecommendationUseCase
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.details.model.SimilarUiState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_similar_auth_required
import su.afk.yummy.tv.feature.details.resources.details_similar_mutation_error
import su.afk.yummy.tv.feature.details.similar.utils.updateItem

class SimilarViewModel internal constructor(
    private val animeId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val detailsNavigator: IDetailsNavigator,
    private val getAnimeRecommendations: GetAnimeRecommendationsUseCase,
    private val setAnimeRecommendationIgnored: SetAnimeRecommendationIgnoredUseCase,
    private val voteAnimeRecommendation: VoteAnimeRecommendationUseCase,
    private val settingsStore: YaniAccountSettingsStore,
    private val analytics: DetailsAnalytics,
) : BaseViewModel<SimilarState.State, SimilarState.Event, SimilarState.Effect>() {

    fun interface Factory {
        fun create(animeId: Int): SimilarViewModel
    }

    override fun createInitialState() = SimilarState.State()

    private var loadJob: Job? = null
    private var loadGeneration = 0L
    private var latestHiddenState: Boolean? = null

    init {
        analytics.eventSimilarScreenOpened(animeId)
        // Скрытие живёт в сторе и переживает перезапуск — кнопка должна показывать его состояние.
        settingsStore.hiddenRecommendationIds
            .onEach { hiddenIds ->
                val ignored = animeId in hiddenIds
                latestHiddenState = ignored
                if (!currentState.isRecommendationMutationPending) {
                    setState { copy(isRecommendationIgnored = ignored) }
                }
            }
            .launchIn(viewModelScope)
        requestLoad(currentState.fromAi)
    }

    override fun onEvent(event: SimilarState.Event) {
        when (event) {
            SimilarState.Event.BackSelected -> nav.back()
            is SimilarState.Event.AnimeSelected -> {
                analytics.eventSimilarAnimeSelected(
                    animeId = animeId,
                    targetAnimeId = event.animeId,
                    targetAnimeName = currentState.contentItems().firstOrNull { it.animeId == event.animeId }?.title,
                )
                nav.navigate(detailsNavigator.getDetailsDest(event.animeId))
            }

            is SimilarState.Event.SourceSelected -> selectSource(event.fromAi)
            SimilarState.Event.SourceToggled -> selectSource(!currentState.fromAi)
            SimilarState.Event.RetrySelected -> requestLoad(currentState.fromAi)
            SimilarState.Event.RecommendationVisibilityToggled -> toggleRecommendationVisibility()
            is SimilarState.Event.VoteSelected -> vote(event.similarAnimeId, event.vote)
        }
    }

    private fun selectSource(fromAi: Boolean) {
        if (currentState.fromAi == fromAi) return
        analytics.eventSimilarSourceSelected(animeId, fromAi)
        setState { copy(fromAi = fromAi) }
        requestLoad(fromAi)
    }

    private fun requestLoad(fromAi: Boolean) {
        loadGeneration++
        loadJob?.cancel()
        setState { copy(similarState = SimilarUiState.Loading) }
        loadJob = viewModelScope.launch { load(fromAi) }
    }

    private suspend fun load(fromAi: Boolean) {
        val result = runSuspendCatching { getAnimeRecommendations(animeId, fromAi) }
        // A data source may ignore cancellation and return after another request wins.
        currentCoroutineContext().ensureActive()
        result.fold(
            // Выдача (особенно AI) может повторить тайтл — в lazy-списке это дубль ключа и краш.
            onSuccess = { loaded ->
                val items = loaded.distinctBy { it.animeId }
                setState {
                    if (this.fromAi == fromAi) {
                        val nextState = if (items.isEmpty()) {
                            SimilarUiState.Empty
                        } else {
                            SimilarUiState.Content(items.toImmutableList())
                        }
                        copy(similarState = nextState)
                    } else {
                        this
                    }
                }
            },
            onFailure = {
                setState {
                    if (this.fromAi == fromAi) {
                        copy(similarState = SimilarUiState.Error(UiText.Failure(it)))
                    } else {
                        this
                    }
                }
            },
        )
    }

    private fun toggleRecommendationVisibility() {
        if (currentState.isRecommendationMutationPending) return
        // Reserve before the first suspension (including reading the account), not after it.
        setState { copy(isRecommendationMutationPending = true) }
        viewModelScope.launch {
            var previous: Boolean? = null
            var changed = false
            try {
                if (!canMutate()) return@launch
                // The preference stream may emit while account lookup is suspended. Read its
                // latest value, and wait for the first one instead of guessing an initial false.
                if (latestHiddenState == null) {
                    val initial = runSuspendCatching { animeId in settingsStore.hiddenRecommendationIds.first() }
                    currentCoroutineContext().ensureActive()
                    if (initial.isFailure) {
                        showMutationError()
                        return@launch
                    }
                    if (latestHiddenState == null) latestHiddenState = initial.getOrThrow()
                }
                previous = latestHiddenState ?: return@launch
                val target = !previous
                setState { copy(isRecommendationIgnored = target) }
                val result = runSuspendCatching { setAnimeRecommendationIgnored(animeId, target) }
                currentCoroutineContext().ensureActive()
                changed = result.getOrDefault(false)
                if (!changed) showMutationError()
            } finally {
                setState {
                    copy(
                        isRecommendationMutationPending = false,
                        // Reconcile preference updates that arrived while the request was pending.
                        isRecommendationIgnored = if (changed) {
                            isRecommendationIgnored
                        } else {
                            latestHiddenState ?: previous ?: isRecommendationIgnored
                        },
                    )
                }
            }
        }
    }

    private fun vote(
        similarAnimeId: Int,
        selectedVote: AnimeRecommendationVote,
    ) {
        if (currentState.fromAi || similarAnimeId in currentState.pendingVoteAnimeIds) return
        if (currentState.contentItems().none { it.animeId == similarAnimeId }) return
        // Disable duplicate votes even while the account flow has not emitted yet.
        setState { copy(pendingVoteAnimeIds = pendingVoteAnimeIds + similarAnimeId) }
        viewModelScope.launch {
            try {
                if (!canMutate() || currentState.fromAi) return@launch
                val currentItem = currentState.contentItems()
                    .firstOrNull { it.animeId == similarAnimeId } ?: return@launch
                val targetVote = if (currentItem.vote == selectedVote) {
                    AnimeRecommendationVote.NONE
                } else {
                    selectedVote
                }
                val generation = loadGeneration
                setState { copy(similarState = similarState.updateItem(currentItem.optimistic(targetVote))) }
                val result = runSuspendCatching { voteAnimeRecommendation(animeId, similarAnimeId, targetVote) }
                currentCoroutineContext().ensureActive()
                result.fold(
                    onSuccess = { reaction ->
                        setState {
                            // Keep metadata from the latest list, only replace authoritative vote fields.
                            val latest = contentItems().firstOrNull { it.animeId == similarAnimeId }
                            if (!fromAi && latest != null) {
                                copy(
                                    similarState = similarState.updateItem(
                                        latest.copy(
                                            likes = reaction.likes,
                                            dislikes = reaction.dislikes,
                                            vote = reaction.vote,
                                        ),
                                    ),
                                )
                            } else {
                                this
                            }
                        }
                    },
                    onFailure = {
                        setState {
                            // Do not overwrite a list loaded after this optimistic change.
                            if (!fromAi && generation == loadGeneration) {
                                copy(similarState = similarState.updateItem(currentItem))
                            } else {
                                this
                            }
                        }
                        showMutationError()
                    },
                )
            } finally {
                setState { copy(pendingVoteAnimeIds = pendingVoteAnimeIds - similarAnimeId) }
            }
        }
    }

    private suspend fun canMutate(): Boolean {
        val userId = runSuspendCatching { settingsStore.yaniUserId.first() }
        currentCoroutineContext().ensureActive()
        if (userId.isFailure) {
            showMutationError()
            return false
        }
        if (userId.getOrThrow() > 0) return true
        setEffect(
            SimilarState.Effect.ShowToast(
                UiText.ComposeRes(Res.string.details_similar_auth_required),
            ),
        )
        return false
    }

    private fun showMutationError() {
        setEffect(
            SimilarState.Effect.ShowToast(
                UiText.ComposeRes(Res.string.details_similar_mutation_error),
            ),
        )
    }

    private fun SimilarState.State.contentItems(): List<AnimeRecommendation> =
        (similarState as? SimilarUiState.Content)?.items.orEmpty()
}
