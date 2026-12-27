package su.afk.yummy.tv.feature.details.screenshots

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeFrames
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeEpisodeFramesUseCase
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.mapper.mergeScreenshotSources
import su.afk.yummy.tv.feature.details.screenshots.utils.screenshotGallery

class ScreenshotsViewModel internal constructor(
    private val animeId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val imageViewNavigator: IImageViewNavigator,
    private val getAnimeDetails: GetAnimeDetailsUseCase,
    private val getAnimeEpisodeFrames: GetAnimeEpisodeFramesUseCase,
    private val analytics: DetailsAnalytics,
) : BaseViewModel<ScreenshotsState.State, ScreenshotsState.Event, ScreenshotsState.Effect>() {

    fun interface Factory {
        fun create(animeId: Int): ScreenshotsViewModel
    }

    override fun createInitialState() = ScreenshotsState.State()

    init {
        analytics.eventScreenshotsScreenOpened(animeId)
        viewModelScope.launch { load() }
    }

    override fun onEvent(event: ScreenshotsState.Event) {
        when (event) {
            ScreenshotsState.Event.BackSelected -> nav.back()

            is ScreenshotsState.Event.ScreenshotSelected -> {
                analytics.eventScreenshotsScreenshotSelected(animeId, event.index, animeName = currentState.title)
                openScreenshot(event.index)
            }

            ScreenshotsState.Event.RetrySelected -> viewModelScope.launch { load() }
        }
    }

    /** Просмотр всех скриншотов галереей, начиная с выбранного. */
    private fun openScreenshot(index: Int) {
        val gallery = currentState.screenshots.screenshotGallery(index) ?: return
        nav.navigate(
            imageViewNavigator.galleryWithFallbacks(
                imageUrls = gallery.urls,
                selectedIndex = gallery.selectedIndex,
                fallbackUrls = gallery.fallbacks,
            ),
        )
    }

    private suspend fun load() {
        setState { copy(isLoading = true, error = null) }
        runSuspendCatching { getAnimeDetails(animeId) }.fold(
            onSuccess = { details ->
                // Как в деталке: у каждой карточки цепочка TMDB, Yani.
                val frames = runSuspendCatching { getAnimeEpisodeFrames(animeId) }.getOrDefault(AnimeEpisodeFrames())
                setState {
                    copy(
                        isLoading = false,
                        title = details.title,
                        screenshots = mergeScreenshotSources(animeId, frames, details.screenshots).toImmutableList(),
                    )
                }
            },
            onFailure = { e -> setState { copy(isLoading = false, error = UiText.Failure(e)) } },
        )
    }

}
