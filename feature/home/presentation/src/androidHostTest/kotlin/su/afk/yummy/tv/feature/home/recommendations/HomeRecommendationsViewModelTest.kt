package su.afk.yummy.tv.feature.home.recommendations

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.home.model.HomeFeed
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItemAction
import su.afk.yummy.tv.domain.home.model.HomeFeedSection
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.domain.home.usecase.GetCachedHomeFeedUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.home.HomeAnalytics

@OptIn(ExperimentalCoroutinesApi::class)
class HomeRecommendationsViewModelTest : BaseUnitTest() {
    private val errorHandler: ErrorHandler = mockk(relaxed = true)
    private val retryStorage: RetryStorage = mockk(relaxed = true)
    private val nav: INavigationManager = mockk(relaxed = true)
    private val detailsNavigator: IDetailsNavigator = mockk(relaxed = true)
    private val getCachedHomeFeed: GetCachedHomeFeedUseCase = mockk()
    private val settings: YaniAccountSettingsStore = mockk()
    private val analytics: HomeAnalytics = mockk(relaxed = true)
    private val hidden = MutableStateFlow<Set<Int>>(emptySet())

    private fun createViewModel() = HomeRecommendationsViewModel(
        errorHandler = errorHandler,
        retryStorage = retryStorage,
        nav = nav,
        detailsNavigator = detailsNavigator,
        getCachedHomeFeed = getCachedHomeFeed,
        settingsStore = settings,
        analytics = analytics,
    )

    private fun feed(): HomeFeed {
        val items = listOf(1, 2).map { id ->
            HomeFeedItem(
                id = id,
                title = "Anime $id",
                description = "",
                poster = null,
                rating = null,
                year = null,
                action = HomeFeedItemAction.OpenSeries(id),
            )
        }
        return HomeFeed(
            heroItems = emptyList(),
            sections = listOf(HomeFeedSection(HomeFeedSectionType.RECOMMENDATIONS, "Recommended", items)),
        )
    }

    @Test
    fun `failed cache read can be retried and hidden IDs update the list`() {
        coEvery { getCachedHomeFeed() } throws IllegalStateException("cache failed")
        every { settings.hiddenRecommendationIds } returns hidden
        val vm = createViewModel()
        assertFalse(vm.currentState.isLoading)
        assertEquals("cache failed", (vm.currentState.error as UiText.Failure).cause.message)

        coEvery { getCachedHomeFeed() } returns feed()
        vm.setEvent(HomeRecommendationsState.Event.RetrySelected)
        testScheduler.runCurrent()
        assertNull(vm.currentState.error)
        assertEquals(listOf(1, 2), vm.currentState.items.map { it.id })
        hidden.value = setOf(1)
        testScheduler.runCurrent()
        assertEquals(listOf(2), vm.currentState.items.map { it.id })
    }

    @Test
    fun `preference flow failure is surfaced and retry replaces the observer`() {
        coEvery { getCachedHomeFeed() } returns feed()
        every { settings.hiddenRecommendationIds } returns flow { throw IllegalStateException("preferences failed") }
        val vm = createViewModel()
        assertEquals("preferences failed", (vm.currentState.error as UiText.Failure).cause.message)
        every { settings.hiddenRecommendationIds } returns hidden
        vm.setEvent(HomeRecommendationsState.Event.RetrySelected)
        testScheduler.runCurrent()
        assertNull(vm.currentState.error)
        assertEquals(listOf(1, 2), vm.currentState.items.map { it.id })
    }

    @Test
    fun `retry during an active load does not start another cache read`() {
        val result = CompletableDeferred<HomeFeed?>()
        coEvery { getCachedHomeFeed() } coAnswers { result.await() }
        every { settings.hiddenRecommendationIds } returns hidden
        val vm = createViewModel()
        assertTrue(vm.currentState.isLoading)
        vm.setEvent(HomeRecommendationsState.Event.RetrySelected)
        coVerify(exactly = 1) { getCachedHomeFeed() }
        result.complete(feed())
        testScheduler.runCurrent()
        assertFalse(vm.currentState.isLoading)
        assertEquals(listOf(1, 2), vm.currentState.items.map { it.id })
    }
}
