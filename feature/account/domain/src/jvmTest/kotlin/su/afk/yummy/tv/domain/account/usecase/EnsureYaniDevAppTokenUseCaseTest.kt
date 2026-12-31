package su.afk.yummy.tv.domain.account.usecase

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.account.model.YaniDevAppDetails
import su.afk.yummy.tv.domain.account.model.YaniDevAppException
import su.afk.yummy.tv.domain.account.model.YaniDevAppSummary
import su.afk.yummy.tv.domain.account.model.YaniDevAppTokenResult
import su.afk.yummy.tv.domain.account.repository.DeveloperAppsRepository

class EnsureYaniDevAppTokenUseCaseTest : BaseUnitTest() {

    private class FakeDeveloperAppsRepository(
        var apps: List<YaniDevAppSummary> = emptyList(),
        var detailsById: MutableMap<Int, YaniDevAppDetails> = mutableMapOf(),
        var createResult: Result<Int> = Result.success(100),
    ) : DeveloperAppsRepository {
        var createCalls: Int = 0
        var savedToken: String? = null

        override suspend fun getApps(
            limit: Int,
            offset: Int,
            forceRefresh: Boolean,
        ): List<YaniDevAppSummary> = apps

        override suspend fun createApp(
            name: String,
            description: String,
        ): Int {
            createCalls++
            return createResult.getOrThrow()
        }

        override suspend fun getAppById(appId: Int): YaniDevAppDetails =
            detailsById[appId] ?: throw YaniDevAppException("Not found: $appId")

        override suspend fun deleteApp(appId: Int): Boolean = true

        override suspend fun saveApplicationToken(token: String) {
            savedToken = token
        }

        override suspend fun refreshQuota() = Unit
    }

    @Test
    fun `reuses existing YummyTV app without calling createApp`() = runTest {
        val repo = FakeDeveloperAppsRepository(
            apps = listOf(YaniDevAppSummary(appId = 7, name = "YummyTV", description = "client")),
            detailsById = mutableMapOf(
                7 to YaniDevAppDetails(7, "YummyTV", "client", "existing-token-7"),
            ),
        )

        val result = EnsureYaniDevAppTokenUseCase(repo)()

        assertEquals(YaniDevAppTokenResult.Reused("YummyTV", "existing-token-7"), result)
        assertEquals(0, repo.createCalls)
        assertEquals("existing-token-7", repo.savedToken)
    }

    @Test
    fun `creates new YummyTV app when none exists`() = runTest {
        val repo = FakeDeveloperAppsRepository(
            apps = emptyList(),
            createResult = Result.success(42),
            detailsById = mutableMapOf(
                42 to YaniDevAppDetails(42, "YummyTV", "Personal API token", "new-token-42"),
            ),
        )

        val result = EnsureYaniDevAppTokenUseCase(repo)()

        assertEquals(YaniDevAppTokenResult.Created("YummyTV", "new-token-42"), result)
        assertEquals(1, repo.createCalls)
        assertEquals("new-token-42", repo.savedToken)
    }

    @Test
    fun `falls back to existing app when createApp fails with limit error`() = runTest {
        val repo = FakeDeveloperAppsRepository(
            apps = listOf(YaniDevAppSummary(appId = 5, name = "MyOtherApp", description = "")),
            createResult = Result.failure(YaniDevAppException("App limit reached")),
            detailsById = mutableMapOf(
                5 to YaniDevAppDetails(5, "MyOtherApp", "", "fallback-token-5"),
            ),
        )

        val result = EnsureYaniDevAppTokenUseCase(repo)()

        assertEquals(YaniDevAppTokenResult.ReusedAfterLimit("MyOtherApp", "fallback-token-5"), result)
        assertEquals(1, repo.createCalls)
        assertEquals("fallback-token-5", repo.savedToken)
    }

    @Test
    fun `throws create error when createApp fails and no existing apps can be reused`() = runTest {
        val repo = FakeDeveloperAppsRepository(
            apps = emptyList(),
            createResult = Result.failure(YaniDevAppException("App limit reached")),
        )

        try {
            EnsureYaniDevAppTokenUseCase(repo)()
            fail("Expected YaniDevAppException")
        } catch (e: YaniDevAppException) {
            assertTrue(e.message?.contains("App limit reached") == true)
        }
        assertEquals(null, repo.savedToken)
    }
}
