package su.afk.yummy.tv.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.sun.net.httpserver.HttpServer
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
import org.koin.dsl.module
import su.afk.yummy.tv.core.common.storage.AppDirectories
import su.afk.yummy.tv.core.model.anime.WatchedEpisodeRule
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.preferences.auth.InMemoryDesktopSecretStore
import su.afk.yummy.tv.desktop.di.desktopMainArchitectureModules
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRequest
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository
import su.afk.yummy.tv.feature.details.navigator.DetailsEpisodesDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkInputDestination
import su.afk.yummy.tv.feature.main.ui.desktop.DesktopScreen
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun guestCanNavigateSearchAndOpenDetails() = exerciseNavigation(1000)

    @Test
    fun guestCanNavigateInNarrowWindow() = exerciseNavigation(800)

    private fun exerciseNavigation(width: Int) {
        val dir = Files.createTempDirectory("yummy-downloads")
        val media = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/") { exchange ->
                exchange.responseHeaders.add("Content-Type", "video/mp4")
                exchange.sendResponseHeaders(200, 5)
                exchange.responseBody.use { it.write("video".toByteArray()) }
            }
            start()
        }
        val videos = (1..15).joinToString(",") { episode ->
            """{"video_id":$episode,"number":"$episode","iframe_url":"http://127.0.0.1:${media.address.port}/$episode.mp4","data":{"player":"MP4","dubbing":"Voice"}}"""
        }
        val detailsRequests = AtomicInteger()
        val firstSearch = AtomicBoolean(true)
        val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
        val client = HttpClient(
            MockEngine { request ->
                if (request.url.parameters["q"] == "Naruto" && firstSearch.getAndSet(false)) {
                    return@MockEngine respond("", HttpStatusCode.ServiceUnavailable)
                }
                val path = request.url.encodedPath
                if (path == "/anime/111") detailsRequests.incrementAndGet()
                val body = when {
                    "/comments/" in path ->
                        """{"response":{"comments":[{"id":1,"user_id":42,"name":"Viewer","text":"Hello"}]}}"""
                    request.url.host == "api.github.com" -> "[]"
                    path.endsWith(
                        "/anime/111",
                    ) -> """{"response":{"anime_id":111,"title":"Naruto","year":2002,"description":"Ninja story"}}"""
                    path.endsWith("/anime/111/videos") -> """{"response":[$videos]}"""
                    else -> """{"response":[{"anime_id":111,"title":"Naruto","year":2002}]}"""
                }
                respond(
                    content = body,
                    headers = jsonHeaders,
                )
            },
        ) {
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
                    searchHistoryPath = dir.resolve(
                        "search_history.preferences_pb",
                    ).toAbsolutePath().toString().toPath(),
                    appDirectories = AppDirectories(dir.resolve("app").toFile(), dir.resolve("cache").toFile()),
                    secretStore = InMemoryDesktopSecretStore(),
                    env = { null },
                ),
            )
        }
        try {
            // The catalog upgrades HTTP to HTTPS. Only the test server speaks plain HTTP.
            val downloads = graph.koin.get<VideoDownloadRepository>()
            graph.koin.loadModules(
                listOf(
                    module {
                        single<VideoDownloadRepository> {
                            object : VideoDownloadRepository by downloads {
                                override suspend fun submit(request: VideoDownloadRequest) {
                                    val url = request.quality.url
                                    check(url == "https://127.0.0.1:${media.address.port}/1.mp4")
                                    downloads.submit(
                                        request.copy(
                                            quality = request.quality.copy(url = url.replaceFirst("https:", "http:")),
                                        ),
                                    )
                                }
                            }
                        }
                    },
                ),
            )
            compose.setContent {
                Box(Modifier.requiredWidth(width.dp)) { DesktopScreen(koin = graph.koin) }
            }
            val nav = graph.koin.get<INavigationManager>()
            fun click(tag: String) {
                compose.onNodeWithTag(tag).performScrollTo().performClick()
            }
            compose.runOnIdle { nav.navigate(DetailsSiteLinkInputDestination) }
            compose.onNodeWithTag("siteLinkInput").performTextInput("invalid")
            compose.onNodeWithTag("siteLinkOpen").performClick()
            compose.onNodeWithTag("siteLinkInvalid").assertExists()
            compose.onNodeWithTag("siteLinkInputBack").performClick()
            click("account")
            compose.onNodeWithTag("profileLogin").assertExists()
            click("accountDownloads")
            compose.onNodeWithTag("downloadsTitle").assertExists()
            compose.runOnIdle { nav.back() }
            click("accountRegistration")
            compose.onNodeWithTag("registrationBack").performClick()
            click("accountPasswordReset")
            compose.onNodeWithTag("passwordResetBack").performClick()
            click("accountUserSearch")
            compose.onNodeWithTag("userSearchBack").performClick()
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
            click("communityPosts")
            compose.onNodeWithTag("postsBack").performClick()
            click("communityBloggerVideos")
            compose.onNodeWithTag("bloggerVideosBack").performClick()
            click("library")
            compose.onNodeWithTag("libraryListTransfer").performClick()
            compose.onNodeWithTag("listTransferBack").performClick()
            click("schedule")
            compose.onNodeWithTag("scheduleRefresh").assertExists()
            compose.runOnIdle { nav.switchRoot(RootTab.PLAYER) }
            compose.onNodeWithTag("player.videoSurface").assertExists()
            click("downloads")
            compose.onNodeWithTag("downloadsTitle").assertExists()
            click("watchLater")
            compose.onNodeWithTag("watchLaterEmpty").assertExists()
            click("settings")
            for (category in listOf("GENERAL", "API", "ABOUT", "NOTIFICATIONS", "TORRENT")) {
                click("settingsCategory_$category")
                if (category == "GENERAL") {
                    click("settingsLoginTv")
                    compose.onNodeWithTag("localAuthBack").performClick()
                }
                compose.onNodeWithTag("settingsCategoryBack").performClick()
            }
            click("settingsCategory_WATCH_PROGRESS")
            click("thresholdPlus_short")
            compose.waitUntil(5000) { WatchedEpisodeRule.thresholds.shortMinutes == 2 }
            click("thresholdMinus_short")
            compose.waitUntil(5000) { WatchedEpisodeRule.thresholds.shortMinutes == 1 }
            compose.onNodeWithTag("settingsCategoryBack").performClick()
            click("settingsCategory_APPEARANCE")
            compose.onNodeWithTag("settingsCardSize").assertExists()
            compose.onNodeWithTag("settingsCategoryBack").performClick()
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
            click("settingsCategory_APPEARANCE")
            click("catalogYear")
            click("catalogYear")
            compose.onNodeWithTag("settingsCategoryBack").performClick()
            click("settingsCategory_STORAGE")
            click("settingsTransfer")
            compose.onNodeWithTag("listTransferBack").performClick()
            click("wifiOnly")
            compose.waitUntil(5000) { runCatching { compose.onNodeWithTag("wifiOnly").assertIsOn() }.isSuccess }
            click("wifiOnly")
            compose.waitUntil(5000) { runCatching { compose.onNodeWithTag("wifiOnly").assertIsOff() }.isSuccess }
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
            click("title_full_details")
            compose.onNodeWithTag("detailsAuxBack").performClick()
            compose.onNodeWithTag("detailsList").performScrollToNode(hasTestTag("title_trailers"))
            click("title_trailers")
            compose.onNodeWithTag("detailsAuxBack").performClick()
            compose.onNodeWithTag("detailsList").performScrollToNode(hasTestTag("title_episodes"))
            click("title_episodes")
            compose.waitUntil(10000) {
                compose.onAllNodes(hasTestTag("episodeFilter_0")).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("episodesList").performScrollToNode(hasTestTag("episode_8"))
            compose.onNodeWithTag("episode_8").assertIsDisplayed()
            compose.onNodeWithTag("episodesBack").performClick()
            compose.runOnIdle { nav.navigate(DetailsEpisodesDestination(111, "9")) }
            compose.waitUntil(10000) {
                runCatching { compose.onNodeWithTag("episode_8").assertIsDisplayed() }.isSuccess
            }
            compose.onNodeWithTag("episodesBack").performClick()
            compose.onNodeWithTag("detailsList").performScrollToNode(hasTestTag("title_collections"))
            click("title_collections")
            compose.onNodeWithTag("detailsAuxBack").performClick()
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

            fun dialogClick(tag: String) {
                compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }
                val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
                val action = requireNotNull(node.config[SemanticsActions.OnClick].action)
                compose.runOnUiThread { assertTrue(action()) }
            }
            fun openEpisodes() {
                compose.runOnIdle { nav.navigate(DetailsEpisodesDestination(111, "1")) }
                compose.waitUntil(10_000) {
                    compose.onAllNodes(hasTestTag("episode_0")).fetchSemanticsNodes().isNotEmpty()
                }
            }
            openEpisodes()
            click("download_0")
            dialogClick("downloadDubbing_0")
            dialogClick("downloadVariant_1")
            dialogClick("downloadQuality_0")
            compose.waitUntil(10_000) {
                dir.resolve("downloads").toFile().listFiles().orEmpty().any {
                    it.extension == "mp4" &&
                        it.readText() == "video"
                }
            }
            compose.onNodeWithTag("downloadsTitle").assertExists()
            openEpisodes()
            compose.waitUntil(10_000) {
                compose.onAllNodes(hasTestTag("downloaded_0")).fetchSemanticsNodes().isNotEmpty()
            }
            click("downloaded_0")
            dialogClick("downloadAgain")
            dialogClick("downloadDismiss")
            click("downloaded_0")
            dialogClick("deleteEpisode")
            dialogClick("deleteEpisodeConfirm")
            compose.waitUntil(10_000) {
                compose.onAllNodes(hasTestTag("download_0")).fetchSemanticsNodes().isNotEmpty()
            }
            click("download_0")
            dialogClick("clearDownloadPreset")
            dialogClick("downloadDismiss")
        } finally {
            media.stop(0)
            graph.close()
            client.close()
            dir.toFile().deleteRecursively()
        }
    }
}
