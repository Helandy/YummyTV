package su.afk.yummy.tv.feature.details.sitelink

import androidx.navigation3.runtime.NavKey
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Test
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.account.usecase.ResolveNotificationAnimeIdUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination

@OptIn(ExperimentalCoroutinesApi::class)
class DetailsSiteLinkViewModelTest : BaseUnitTest() {
    @Test
    fun `resolution starts only after screen is shown and then replaces route`() {
        val resolve: ResolveNotificationAnimeIdUseCase = mockk()
        val nav: INavigationManager = mockk(relaxed = true)
        val detailsNavigator: IDetailsNavigator = mockk()
        val targetKey: NavKey = mockk()
        every { nav.backStack } returns listOf(DetailsSiteLinkDestination("anime-slug"))
        every { detailsNavigator.getDetailsDest(42) } returns targetKey
        coEvery { resolve("anime-slug") } returns 42
        val viewModel = DetailsSiteLinkViewModel(
            slug = "anime-slug",
            errorHandler = mockk<ErrorHandler>(relaxed = true),
            retryStorage = mockk<RetryStorage>(relaxed = true),
            nav = nav,
            detailsNavigator = detailsNavigator,
            resolveAnimeId = resolve,
        )

        coVerify(exactly = 0) { resolve(any()) }
        viewModel.setEvent(DetailsSiteLinkState.Event.ScreenShown)
        testScheduler.runCurrent()

        coVerify(exactly = 1) { resolve("anime-slug") }
        verify(exactly = 1) { nav.replace(targetKey) }
    }
}
