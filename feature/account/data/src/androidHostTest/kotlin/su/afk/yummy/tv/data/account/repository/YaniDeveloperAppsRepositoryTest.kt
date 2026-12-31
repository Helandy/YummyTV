package su.afk.yummy.tv.data.account.repository

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.network.yani.YaniHttpClientProvider
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.domain.account.model.YaniDevAppException

class YaniDeveloperAppsRepositoryTest : BaseUnitTest() {

    private val analyticsTracker: AnalyticsTracker = mockk(relaxed = true)
    private val appClock: AppClock = mockk(relaxed = true)
    private val settingsStore: YaniAccountSettingsStore = mockk(relaxed = true) {
        every { yaniUserId } returns flowOf(1)
    }
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private fun buildRepository(engine: MockEngine): YaniDeveloperAppsRepository {
        val client = HttpClient(engine) {
            expectSuccess = true
            install(ContentNegotiation) { json(YaniApiJson) }
        }
        val provider = mockk<YaniHttpClientProvider> {
            coEvery { get() } returns client
        }
        val api = YaniAccountApi(provider::get, analyticsTracker, appClock)
        return YaniDeveloperAppsRepository(api, settingsStore)
    }

    @Test
    fun `getApps createApp and getAppById parse responses and send body`() = runTest {
        var capturedCreateBody = ""
        val engine = MockEngine { request ->
            when {
                request.method == HttpMethod.Get && request.url.encodedPath == "/apps" -> respond(
                    content = """
                        {
                          "response": [
                            { "app_id": 12, "name": "YummyTV", "description": "Client", "owner": { "id": 1, "nickname": "me" } },
                            { "app_id": 13, "name": "OtherUserApp", "description": "Foreign", "owner": { "id": 2, "nickname": "other" } }
                          ]
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )

                request.method == HttpMethod.Post && request.url.encodedPath == "/apps" -> {
                    capturedCreateBody = request.body.toByteArray().decodeToString()
                    respond(
                        content = """{"response": {"app_id": 99}}""",
                        status = HttpStatusCode.OK,
                        headers = jsonHeaders,
                    )
                }

                request.method == HttpMethod.Get && request.url.encodedPath == "/apps/99" -> respond(
                    content = """
                        {
                          "response": {
                            "app_id": 99,
                            "name": "YummyTV",
                            "description": "Personal",
                            "public_token": "pub_tok_99",
                            "private_access_token": "priv_99"
                          }
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )

                else -> error("Unexpected request: ${request.method} ${request.url}")
            }
        }
        val repo = buildRepository(engine)

        val apps = repo.getApps()
        assertEquals(1, apps.size)
        assertEquals(12, apps.first().appId)
        assertEquals("YummyTV", apps.first().name)

        val createdId = repo.createApp("YummyTV", "Personal")
        assertEquals(99, createdId)
        val payload = Json.parseToJsonElement(capturedCreateBody).jsonObject
        assertEquals("YummyTV", payload["name"]?.jsonPrimitive?.content)
        assertEquals("Personal", payload["description"]?.jsonPrimitive?.content)

        val details = repo.getAppById(99)
        assertEquals("pub_tok_99", details.publicToken)

        repo.saveApplicationToken(" pub_tok_99 ")
        coVerify(exactly = 1) { settingsStore.setYaniApplicationToken("pub_tok_99") }
        coVerify(exactly = 1) { settingsStore.setYaniAppTokenPromptDismissed(true) }
    }

    @Test
    fun `createApp maps server error to YaniDevAppException`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = """{"error": "Too many apps", "error_code": 400}""",
                status = HttpStatusCode.BadRequest,
                headers = jsonHeaders,
            )
        }
        val repo = buildRepository(engine)

        try {
            repo.createApp("YummyTV", "desc")
            fail("Expected YaniDevAppException")
        } catch (e: YaniDevAppException) {
            assertEquals("Too many apps", e.message)
        }
    }

    @Test
    fun `deleteApp calls DELETE endpoint and returns true`() = runTest {
        val engine = MockEngine { request ->
            if (request.method == HttpMethod.Delete && request.url.encodedPath == "/apps/42") {
                respond(
                    content = """{"response": true}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )
            } else {
                error("Unexpected request: ${request.method} ${request.url}")
            }
        }
        val repo = buildRepository(engine)

        assertEquals(true, repo.deleteApp(42))
    }

    @Test
    fun `getApps uses in-memory cache until forceRefresh`() = runTest {
        var requests = 0
        val engine = MockEngine { request ->
            requests++
            respond(
                content = """{"response": [{"app_id": 12, "name": "YummyTV", """ +
                    """"description": "", "owner": {"id": 1}}]}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders,
            )
        }
        val repo = buildRepository(engine)

        assertEquals(1, repo.getApps().size)
        assertEquals(1, repo.getApps().size)
        assertEquals(1, requests)

        assertEquals(1, repo.getApps(forceRefresh = true).size)
        assertEquals(2, requests)
    }

    @Test
    fun `getApps starts from saved offset and falls back to zero if empty`() = runTest {
        val offsets = mutableListOf<String?>()
        coEvery { settingsStore.getYaniDevAppsOffset(1) } returns 1000
        val engine = MockEngine { request ->
            val offset = request.url.parameters["offset"]
            offsets += offset
            val body = if (offset == "1000") {
                """{"response": [{"app_id": 1033, "name": "YummyTV", "description": "", "owner": {"id": 1}}]}"""
            } else {
                """{"response": []}"""
            }
            respond(content = body, status = HttpStatusCode.OK, headers = jsonHeaders)
        }
        val repo = buildRepository(engine)

        val apps = repo.getApps(forceRefresh = true)

        assertEquals(listOf("1000"), offsets)
        assertEquals(1033, apps.single().appId)
        coVerify(exactly = 1) { settingsStore.setYaniDevAppsOffset(1, 1000) }
    }
}
