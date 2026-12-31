package su.afk.yummy.tv.feature.home.recommendations

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.domain.home.usecase.GetCachedHomeFeedUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.home.HomeAnalytics

/**
 * Показывает все рекомендации из кешированной главной ленты. Скрытые пользователем тайтлы
 * убираются и на лету, если скрытие изменилось.
 */

class HomeRecommendationsViewModel internal constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val detailsNavigator: IDetailsNavigator,
    private val getCachedHomeFeed: GetCachedHomeFeedUseCase,
    private val settingsStore: YaniAccountSettingsStore,
    private val analytics: HomeAnalytics,
) : BaseViewModel<HomeRecommendationsState.State, HomeRecommendationsState.Event, HomeRecommendationsState.Effect>() {

    override fun createInitialState() = HomeRecommendationsState.State()

    private var loadJob: Job? = null

    init {
        load()
    }

    private fun load() {
        loadJob?.cancel()
        setState { copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val section = getCachedHomeFeed()?.sections
                    ?.firstOrNull { it.type == HomeFeedSectionType.RECOMMENDATIONS }
                // A repository may return after cancellation; never publish its stale result.
                currentCoroutineContext().ensureActive()
                setState { copy(title = section?.title.orEmpty()) }
                settingsStore.hiddenRecommendationIds.collect { hiddenIds ->
                    val visible = section?.items.orEmpty().filterNot { it.id in hiddenIds }
                    setState { copy(items = visible.toImmutableList(), isLoading = false, error = null) }
                }
            } catch (error: Throwable) {
                // Preserve cancellation, but report cache, timeout and preference-flow failures.
                currentCoroutineContext().ensureActive()
                setState { copy(isLoading = false, error = UiText.Failure(error)) }
            }
        }
    }

    override fun onEvent(event: HomeRecommendationsState.Event) {
        when (event) {
            HomeRecommendationsState.Event.BackSelected -> nav.back()
            HomeRecommendationsState.Event.RetrySelected -> if (!currentState.isLoading) load()
            is HomeRecommendationsState.Event.AnimeSelected -> {
                analytics.eventAnimeSelected(event.animeId, event.animeName)
                nav.navigate(detailsNavigator.getDetailsDest(event.animeId))
            }
        }
    }
}
