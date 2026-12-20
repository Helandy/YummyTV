package su.afk.yummy.tv.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.assertIsOff
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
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
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.common.storage.AppDirectories
import su.afk.yummy.tv.core.preferences.auth.InMemoryDesktopSecretStore
import su.afk.yummy.tv.desktop.di.desktopMainArchitectureModules
import su.afk.yummy.tv.feature.main.desktop.DesktopScreen
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean

class DesktopNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun guestCanNavigateSearchAndOpenDetails() {
        val dir = Files.createTempDirectory("yummy-downloads")
        val videos = (1..15).joinToString(",") { episode ->
            """{"video_id":$episode,"number":"$episode","iframe_url":"https://example.test/$episode.mp4","data":{"player":"MP4","dubbing":"Voice"}}"""
        }
        val detailsRequests = AtomicInteger()
        val firstSearch = AtomicBoolean(true)
        val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
        val client = HttpClient(MockEngine { request ->
            if (request.url.parameters["q"] == "Naruto" && firstSearch.getAndSet(false)) {
                return@MockEngine respond("", HttpStatusCode.ServiceUnavailable)
            }
            val path = request.url.encodedPath
            if (path == "/anime/111") detailsRequests.incrementAndGet()
            val body = when {
                "/comments/" in path -> """{"response":{"comments":[{"id":1,"user_id":42,"name":"Viewer","text":"Hello"}]}}"""
                request.url.host == "api.github.com" -> "[]"
                path.endsWith("/anime/111") -> """{"response":{"anime_id":111,"title":"Naruto","year":2002,"description":"Ninja story"}}"""
                path.endsWith("/anime/111/videos") -> """{"response":[$videos]}"""
                else -> """{"response":[{"anime_id":111,"title":"Naruto","year":2002}]}"""
            }
            respond(
                content = body,
                headers = jsonHeaders,
            )
        }) {
            install(ContentNegotiation) { json(YaniApiJson) }
        }
        val graph = koinApplication {
            modules(
                desktopMainArchitectureModules(
                    // The retry scenario uses only MockEngine. A live S3 fallback can satisfy the test's 503.
                    sourceModules = emptyList(),
                    httpClient = { client },
                    downloadDirectory = dir.resolve("downloads").toFile(),
                    settingsPath = dir.resolve("settings.preferences_pb").toAbsolutePath().toString().toPath(),
                    dbFile = dir.resolve("cache.db").toFile(),
                    searchHistoryPath = dir.resolve("search_history.preferences_pb").toAbsolutePath().toString().toPath(),
                    appDirectories = AppDirectories(dir.resolve("app").toFile(), dir.resolve("cache").toFile()),
                    secretStore = InMemoryDesktopSecretStore(),
                    env = { null },
                ),
            )
        }
        try {
            compose.setContent { DesktopScreen(koin = graph.koin) }
            fun click(tag: String) {
                compose.onNodeWithTag(tag).performScrollTo().performClick()
            }
            click("account")
            compose.onNodeWithTag("profileLogin").assertExists()
            click("accountGlossary")
            compose.onNodeWithTag("glossaryBack").performClick()
            click("accountFaq")
            compose.onNodeWithTag("faqBack").performClick()
            click("accountSitePages")
            compose.onNodeWithTag("sitePagesBack").performClick()
            click("community")
            compose.onNodeWithTag("communityMessages").performClick()
            compose.onNodeWithTag("dialogsBack").assertExists()
            compose.onNodeWithTag("dialogsBack").performClick()
            click("library")
            compose.onNodeWithTag("libraryListTransfer").performClick()
            compose.onNodeWithTag("listTransferBack").performClick()
            click("schedule")
            compose.onNodeWithTag("scheduleRefresh").assertExists()
            click("playback")
            compose.onNodeWithTag("streamUrl").assertExists()
            click("downloads")
            compose.onNodeWithTag("downloadUrl").assertExists()
            click("settings")
            compose.onNodeWithTag("settingsCardSize").assertExists()
            click("openUpdateHistory")
            compose.onNodeWithTag("updateBack").performClick()
            click("openHomeBlocksSettings")
            compose.onNodeWithTag("resetHomeBlocks").assertExists()
            compose.onNodeWithTag("homeBlock_HERO_enabled").performClick()
            compose.waitUntil(5000) {
                runCatching { compose.onNodeWithTag("homeBlock_HERO_enabled").assertIsOff() }.isSuccess
            }
            compose.onNodeWithTag("resetHomeBlocks").performClick()
            compose.waitUntil(5000) {
                runCatching { compose.onNodeWithTag("homeBlock_HERO_enabled").assertIsOn() }.isSuccess
            }
            compose.onNodeWithTag("settingsStructureBack").performClick()
            click("openDetailsSectionsSettings")
            compose.onNodeWithTag("resetDetailsSections").assertExists()
            compose.onNodeWithTag("settingsStructureBack").performClick()
            click("openLibraryTabOrderSettings")
            compose.onNodeWithTag("resetLibraryTabOrder").assertExists()
            compose.onNodeWithTag("settingsStructureBack").performClick()
            click("catalogYear")
            click("catalogYear")
            click("clearCaches")
            click("catalog")
            compose.onNodeWithTag("orderPopular").performClick()
            compose.onNodeWithTag("search").performTextInput("Naruto")
            compose.waitUntil(10000) { runCatching { compose.onNodeWithTag("retry").assertExists() }.isSuccess }
            compose.onNodeWithTag("retry").performClick()
            compose.waitUntil(10000) { runCatching { compose.onNodeWithTag("title_111").assertExists() }.isSuccess }
            compose.onNodeWithTag("title_111").performClick()
            compose.onNodeWithTag("back").assertExists()
            compose.waitUntil(10000) {
                runCatching { compose.onNodeWithTag("title_full_details").assertExists() }.isSuccess
            }
            compose.onNodeWithTag("detailsList").performScrollToNode(hasTestTag("episode_8"))
            compose.onNodeWithTag("episode_8").assertIsDisplayed()
            compose.onNodeWithTag("detailsList").performScrollToNode(hasTestTag("title_comments"))
            fun scroll() = compose.onNodeWithTag("detailsList").fetchSemanticsNode()
                .config[SemanticsProperties.VerticalScrollAxisRange].value()
            compose.onNodeWithTag("title_comments").performScrollTo().assertIsDisplayed()
            val before = scroll()
            assertTrue(before > 0f)
            val loads = detailsRequests.get()
            assertTrue(loads > 0)
            compose.onNodeWithTag("title_comments").performClick()
            compose.waitUntil(10000) {
                compose.onAllNodes(hasTestTag("discussion_author_42")).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("title_comments").assertIsDisplayed()
            assertEquals(before, scroll())
            // Native DialogWindow dispatches input on the Swing event thread.
            val author = compose.onNodeWithTag("discussion_author_42").fetchSemanticsNode()
            val clickAuthor = requireNotNull(author.config[SemanticsActions.OnClick].action)
            compose.runOnUiThread { assertTrue(clickAuthor()) }
            compose.waitUntil(10_000) {
                compose.onAllNodes(hasTestTag("userProfileBack")).fetchSemanticsNodes().isNotEmpty()
            }
            val profileBack = compose.onNodeWithTag("userProfileBack").assertIsDisplayed()
            val focus = requireNotNull(profileBack.fetchSemanticsNode().config[SemanticsActions.RequestFocus].action)
            compose.runOnUiThread { assertTrue(focus()) }
            profileBack.performKeyInput { pressKey(Key.Escape) }
            compose.waitUntil(10_000) {
                compose.onAllNodes(hasTestTag("userProfileBack")).fetchSemanticsNodes().isEmpty()
            }
            compose.onNodeWithTag("title_comments").assertIsDisplayed()
            compose.onNodeWithTag("discussion_close").assertDoesNotExist()
            assertEquals(before, scroll())
            assertEquals(loads, detailsRequests.get())
            compose.onNodeWithTag("detailsList").performScrollToNode(hasTestTag("title_reviews"))
            compose.onNodeWithTag("title_reviews").assertExists()
        } finally {
            graph.close()
            client.close()
            dir.toFile().deleteRecursively()
        }
    }
}
