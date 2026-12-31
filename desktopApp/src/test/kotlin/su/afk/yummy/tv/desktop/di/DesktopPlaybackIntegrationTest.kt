package su.afk.yummy.tv.desktop.di

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import okio.Path.Companion.toPath
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.common.storage.AppDirectories
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.auth.InMemoryDesktopSecretStore
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.repository.PlayerSourceRepository
import su.afk.yummy.tv.domain.player.repository.PlayerStreamRepository
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.PlayerViewModel
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Opt in with an absolute YUMMY_NATIVE_CLIP path (seekable file longer than 45s) or a live YUMMY_ANIME_ID. */
class DesktopPlaybackIntegrationTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun nativePlaybackPersistsEpisodeProgress() {
        val path = System.getenv("YUMMY_NATIVE_CLIP")
        assumeTrue(!path.isNullOrBlank())
        val clip = File(requireNotNull(path))
        require(clip.isFile)
        withGraph {
            val account = get<YaniAccountSettingsStore>()
            get<YaniAuthPreferences>().setRefreshToken("fixture")
            account.setYaniAccount(42, "fixture", null)
            val playerFactory = get<PlayerViewModel.Factory>()
            val engine = get<PlaybackEngine>()
            val storage = get<WatchProgressStorage>()
            withTimeout(5_000) { account.yaniUserId.first { it == 42 } }
            val destination = PlayerDestination(
                iframeUrl = "https://example.invalid/episode/3",
                animeTitle = "Playback test",
                episode = "3",
                playerName = "Native",
                animeId = 123,
                selectedVideoId = 456,
                localFileUri = clip.toURI().toASCIIString(),
            )
            val vm = playerFactory.create(destination)
            engine.open(clip.toURI().toASCIIString(), sessionId = 1L)
            val playing = withTimeout(20_000) {
                engine.state.first { it.error != null || (it.playing && it.positionSeconds >= 1.5) }
            }
            assertTrue(playing.ready && playing.durationSeconds > 45, playing.toString())
            // New progress is persisted only after 30 seconds of playback position.
            engine.seek(35.0)
            withTimeout(10_000) { engine.state.first { it.playing && it.positionSeconds >= 30.0 } }
            engine.togglePause()
            val paused = withTimeout(5_000) { engine.state.first { it.ready && !it.playing } }
            vm.setEvent(
                PlayerState.Event.PlaybackPositionChanged(
                    positionMs = (paused.positionSeconds * 1000).toLong(),
                    durationMs = (paused.durationSeconds * 1000).toLong(),
                    episodeUrl = destination.iframeUrl,
                    isPlayed = true,
                ),
            )
            val saved = withTimeout(5_000) {
                var found = storage.get(destination.animeId, destination.episode)
                while (found == null) {
                    kotlinx.coroutines.delay(100)
                    found = storage.get(destination.animeId, destination.episode)
                }
                found
            }
            assertNotNull(saved)
            assertEquals(42, saved.ownerId)
            assertEquals(destination.selectedVideoId, saved.videoId)
            assertEquals(destination.iframeUrl, saved.episodeUrl)
            assertEquals((paused.positionSeconds * 1000).toLong(), saved.positionMs)
            assertEquals((paused.durationSeconds * 1000).toLong(), saved.durationMs)
        }
    }

    @Test
    fun liveTitleResolvesPlayableStream() {
        val animeId = System.getenv("YUMMY_ANIME_ID")?.toInt()
        assumeTrue(animeId != null)
        withGraph {
            val videos = withTimeout(60_000) {
                get<PlayerSourceRepository>().getSources(requireNotNull(animeId), forceRefreshVideos = true).videos
            }
            val candidates = videos.filter { it.iframeUrl.isNotBlank() }.distinctBy { it.player }
            println("Available players: ${candidates.map { it.player }}")
            verifyPlayback(candidates.take(5).map { it.player to it.iframeUrl })
        }
    }

    @Test
    fun liveExtraSourceResolvesPlayableStream() {
        val animeId = System.getenv("YUMMY_EXTRA_ANIME_ID")?.toInt()
        assumeTrue(animeId != null)
        withGraph {
            val videos = withTimeout(60_000) {
                get<PlayerSourceRepository>().getSources(requireNotNull(animeId), forceRefreshVideos = true).videos
            }
            val sources = videos.filter { it.iframeUrl.startsWith("source://") }.distinctBy { it.player }
            println("Available extra players: ${sources.map { it.player }}")
            verifyPlayback(sources.map { it.player to it.iframeUrl })
        }
    }

    private suspend fun Koin.verifyPlayback(candidates: List<Pair<String, String>>) {
        val streams = get<PlayerStreamRepository>()
        val engine = get<PlaybackEngine>()
        try {
            for ((index, video) in candidates.withIndex()) {
                val result = withTimeoutOrNull(20_000) {
                    streams.resolve(PlayerStreamRequest(video.second, autoQualityLabel = "Auto"))
                }
                if (result == null) continue
                println("${video.first}: ${result::class.simpleName}")
                if (result is PlayerStreamResolveResult.Stream && result.url.startsWith("http")) {
                    println("Quality options: ${result.qualities?.keys}")
                    val sessionId = index.toLong() + 1
                    engine.open(result.url, result.headers, sessionId = sessionId)
                    val state = withTimeoutOrNull(15_000) {
                        engine.state.first {
                            it.sessionId == sessionId && (it.error != null || (it.playing && it.positionSeconds > 1))
                        }
                    }
                    println("Playback: $state")
                    if (state?.playing == true && state.ready) return
                }
            }
            error("No playable stream from ${candidates.size} players")
        } finally {
            streams.releaseStreamSessions()
        }
    }

    private fun withGraph(block: suspend Koin.() -> Unit) {
        val dir = temporaryFolder.root
        val app = koinApplication {
            allowOverride(false)
            modules(
                desktopMainArchitectureModules(
                    downloadDirectory = dir.resolve("downloads"),
                    settingsPath = dir.resolve("app_settings.preferences_pb").absolutePath.toPath(),
                    dbFile = dir.resolve("cache.db"),
                    searchHistoryPath = dir.resolve("search_history.preferences_pb").absolutePath.toPath(),
                    appDirectories = AppDirectories(dir.resolve("app"), dir.resolve("cache")),
                    secretStore = InMemoryDesktopSecretStore(),
                ),
            )
        }
        try {
            runBlocking { block(app.koin) }
        } finally {
            app.close()
        }
    }
}
