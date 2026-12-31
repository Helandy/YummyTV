package su.afk.yummy.tv.data.update.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopReleasePageTest {
    @Test fun requestsTenReleasesAndHonoursNextPage() = runBlocking {
        HttpClient(
            MockEngine { request ->
                assertEquals("api.github.com", request.url.host)
                assertEquals("10", request.url.parameters["per_page"])
                assertEquals("2", request.url.parameters["page"])
                respond(
                    """[{"tag_name":"v1.32","body":"Notes"}]""",
                    headers = headersOf("Link", "<next>; rel=\"next\""),
                )
            },
        ).use { client ->
            val page = GitHubReleaseSource(client, GitHubReleaseParser(), Json).page(2)
            assertTrue(page.hasNext)
            assertEquals("Notes", page.releases.single().body)
        }
    }
}
