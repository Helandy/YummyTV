package su.afk.yummy.desktop

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import okio.Path.Companion.toPath
import org.junit.Rule
import org.junit.Test
import org.koin.dsl.koinApplication
import su.afk.yummy.desktop.di.desktopMainArchitectureModules
import su.afk.yummy.desktop.downloads.DownloadManager
import su.afk.yummy.desktop.view.DesktopScreen
import su.afk.yummy.dreamerscast.DreamerscastResolver
import su.afk.yummy.playback.DesktopPlaybackEngine
import su.afk.yummy.settings.domain.repository.ClientSettingsRepository
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.preferences.auth.InMemoryDesktopSecretStore
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean

class DesktopNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun guestCanNavigateSearchAndOpenDetails() {
        val dir = Files.createTempDirectory("yummy-downloads")
        val firstSearch = AtomicBoolean(true)
        val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
        val client = HttpClient(MockEngine { request ->
            if (request.url.parameters["q"] == "Naruto" && firstSearch.getAndSet(false)) {
                return@MockEngine respond("", HttpStatusCode.ServiceUnavailable)
            }
            val path = request.url.encodedPath
            val body = when {
                path.endsWith("/anime/111") -> """{"response":{"anime_id":111,"title":"Naruto","year":2002,"description":"Ninja story"}}"""
                path.endsWith("/anime/111/videos") -> """{"response":[]}"""
                else -> """{"response":[{"anime_id":111,"title":"Naruto","year":2002}]}"""
            }
            respond(
                content = body,
                headers = jsonHeaders,
            )
        }) {
            install(ContentNegotiation) { json(YaniApiJson) }
        }
        val downloads = DownloadManager(dir.toFile())
        val engine = DesktopPlaybackEngine()
        val resolver = DreamerscastResolver(client)
        val graph = koinApplication {
            modules(
                desktopMainArchitectureModules(
                    httpClient = { client },
                    settingsPath = dir.resolve("settings.preferences_pb").toAbsolutePath().toString().toPath(),
                    dbFile = dir.resolve("cache.db").toFile(),
                    searchHistoryPath = dir.resolve("search_history.preferences_pb").toAbsolutePath().toString().toPath(),
                    secretStore = InMemoryDesktopSecretStore(),
                    env = { null },
                ),
            )
        }
        try {
            val services = DesktopServices(
                settings = graph.koin.get<ClientSettingsRepository>(),
                downloads = downloads,
            )
            compose.setContent {
                DesktopScreen(
                    koin = graph.koin,
                    resolver = resolver,
                    engine = engine,
                    services = services,
                )
            }
            fun click(tag: String) {
                compose.onNodeWithTag(tag).performScrollTo().performClick()
            }
            click("account")
            compose.onNodeWithTag("profileLogin").assertExists()
            click("library")
            click("downloads")
            compose.onNodeWithTag("downloadUrl").assertExists()
            click("settings")
            compose.onNodeWithTag("settingsCardSize").assertExists()
            click("catalog")
            compose.onNodeWithTag("orderPopular").performClick()
            compose.onNodeWithTag("search").performTextInput("Naruto")
            compose.waitUntil(10000) { runCatching { compose.onNodeWithTag("retry").assertExists() }.isSuccess }
            compose.onNodeWithTag("retry").performClick()
            compose.waitUntil(10000) { runCatching { compose.onNodeWithTag("title_111").assertExists() }.isSuccess }
            compose.onNodeWithTag("title_111").performClick()
            compose.onNodeWithTag("back").assertExists()
            compose.onNodeWithTag("title_comments").assertExists()
            compose.onNodeWithTag("title_reviews").assertExists()
        } finally {
            graph.close()
            engine.close()
            downloads.close()
            client.close()
            dir.toFile().deleteRecursively()
        }
    }
}
