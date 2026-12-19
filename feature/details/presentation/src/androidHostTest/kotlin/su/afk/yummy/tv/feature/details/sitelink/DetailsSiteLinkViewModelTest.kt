package su.afk.yummy.tv.feature.details.sitelink

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.account.usecase.ResolveNotificationAnimeIdUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class DetailsSiteLinkViewModelTest : BaseUnitTest() {
    @Test
    fun `resolution starts only after screen is shown and then replaces route`() {
        val resolve: ResolveNotificationAnimeIdUseCase = mockk()
        coEvery { resolve("anime-slug") } returns 42
        var replacedId: Int? = null
        var isCurrent = true
        val viewModel = DetailsSiteLinkViewModel(
            slug = "anime-slug",
            errorHandler = mockk<ErrorHandler>(relaxed = true),
            retryStorage = mockk<RetryStorage>(relaxed = true),
            back = { isCurrent = false },
            isCurrent = { isCurrent },
            replaceWithAnime = { replacedId = it },
            resolveAnimeId = resolve,
        )

        coVerify(exactly = 0) { resolve(any()) }
        viewModel.setEvent(DetailsSiteLinkState.Event.ScreenShown)
        testScheduler.runCurrent()

        coVerify(exactly = 1) { resolve("anime-slug") }
        assertEquals(42, replacedId)
    }
}
