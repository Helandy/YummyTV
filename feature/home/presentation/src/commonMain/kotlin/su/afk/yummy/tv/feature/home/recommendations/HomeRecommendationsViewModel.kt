package su.afk.yummy.tv.feature.home.recommendations

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.domain.home.usecase.GetCachedHomeFeedUseCase
import su.afk.yummy.tv.feature.home.HomeAnalytics

/**
 * Показывает все рекомендации из кешированной главной ленты. Скрытые пользователем тайтлы
 * убираются и на лету, если скрытие изменилось.
 */

class HomeRecommendationsViewModel internal constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val navigateDetails: (Int) -> Unit,
    private val getCachedHomeFeed: GetCachedHomeFeedUseCase,
    private val settingsStore: YaniAccountSettingsStore,
    private val analytics: HomeAnalytics,
) : BaseViewModel<HomeRecommendationsState.State, HomeRecommendationsState.Event, HomeRecommendationsState.Effect>() {

    override fun createInitialState() = HomeRecommendationsState.State()

    init {
        viewModelScope.launch {
            val section = getCachedHomeFeed()?.sections
                ?.firstOrNull { it.type == HomeFeedSectionType.RECOMMENDATIONS }
            setState { copy(title = section?.title.orEmpty()) }
            settingsStore.hiddenRecommendationIds
                .onEach { hiddenIds ->
                    val visible = section?.items.orEmpty().filterNot { it.id in hiddenIds }
                    setState { copy(items = visible.toImmutableList(), isLoading = false) }
                }
                .launchIn(this)
        }
    }

    override fun onEvent(event: HomeRecommendationsState.Event) {
        when (event) {
            HomeRecommendationsState.Event.BackSelected -> back()
            is HomeRecommendationsState.Event.AnimeSelected -> {
                analytics.eventAnimeSelected(event.animeId, event.animeName)
                navigateDetails(event.animeId)
            }
        }
    }
}
