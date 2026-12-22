package su.afk.yummy.tv.feature.main.ui.desktop.progress

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackState
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopProgressTrackerTest {
    private class FakeEngine : PlaybackEngine {
        override val state = MutableStateFlow(PlaybackState())
        val opened = mutableListOf<Triple<String, Double, Long>>()
        override fun open(url: String, headers: Map<String, String>, startSeconds: Double, sessionId: Long) {
            opened += Triple(url, startSeconds, sessionId)
        }

        override fun togglePause() = Unit
        override fun seek(seconds: Double) = Unit
        override fun setSpeed(speed: Double) = Unit
        override fun setVolume(volume: Int) = Unit
        override fun toggleFullscreen() = Unit
        override fun addSubtitle(url: String) = Unit
        override fun close() = Unit
    }

    private data class Saved(val owner: Int, val player: PlayerDestination, val position: Long, val duration: Long)

    @Test
    fun firstSessionWaitsForOwnerEvenWhenNextSessionHasOpened() {
        val engine = FakeEngine()
        val saved = mutableListOf<Saved>()
        val firstOwner = CompletableDeferred<Int>()
        var reads = 0
        val tracker = DesktopProgressTracker(engine, { if (++reads == 1) firstOwner.await() else 22 }) {
                owner, player, position, duration ->
            saved += Saved(owner, player, position, duration)
        }
        val first = PlayerDestination("a", "Title", "1", "player", animeId = 1)
        val second = first.copy(episode = "2", iframeUrl = "b")
        tracker.open(first)
        engine.state.value = PlaybackState(ready = true, positionSeconds = 5.0, durationSeconds = 100.0, sessionId = 1)
        tracker.open(second)
        engine.state.value = PlaybackState(ready = true, positionSeconds = 9.0, durationSeconds = 100.0, sessionId = 2)
        firstOwner.complete(11)
        tracker.close()
        assertEquals(2, reads)
        assertEquals(listOf(Saved(11, first, 5000, 100000), Saved(22, second, 9000, 100000)), saved.distinct())
    }

    @Test
    fun snapshotsOnSwitchAndCloseStayWithOriginalAccount() {
        val engine = FakeEngine()
        val saved = mutableListOf<Saved>()
        var owner = 11
        val tracker = DesktopProgressTracker(engine, { owner }) { who, player, position, duration ->
            saved += Saved(who, player, position, duration)
        }
        val first = PlayerDestination(
            iframeUrl = "https://example.org/a",
            animeTitle = "A",
            episode = "1",
            playerName = "player",
            dubbing = "dub",
            animeId = 3,
            posterUrl = "poster",
            selectedVideoId = 31,
            selectedScreenshotUrl = "shot",
            resumeFromMs = 123_456,
        )
        val second = PlayerDestination(
            iframeUrl = "https://example.org/b",
            animeTitle = "B",
            episode = "2",
            playerName = "player",
            animeId = 4,
        )
        tracker.open(first)
        assertEquals(123.456, engine.opened.single().second)
        engine.state.value = PlaybackState(ready = true, positionSeconds = 67.5, durationSeconds = 600.0, sessionId = 1)
        owner = 22
        tracker.open(second)
        engine.state.value = PlaybackState(ready = true, positionSeconds = 102.0, durationSeconds = 800.0, sessionId = 2)
        owner = 33
        tracker.close()
        assertTrue(saved.contains(Saved(11, first, 67_500, 600_000)))
        assertTrue(saved.contains(Saved(22, second, 102_000, 800_000)))
        assertEquals(22, saved.last().owner)
    }

    @Test
    fun retainsLastReadyPositionWhenEngineClearsStateAtEnd() {
        val engine = FakeEngine()
        val saved = mutableListOf<Saved>()
        val firstSave = CountDownLatch(1)
        val player = PlayerDestination("https://example.org/video", "Title", "1", "player", animeId = 1)
        val tracker = DesktopProgressTracker(engine, { 5 }) { who, target, position, duration ->
            saved += Saved(who, target, position, duration)
            firstSave.countDown()
        }
        tracker.open(player)
        engine.state.value = PlaybackState(ready = true, positionSeconds = 80.0, durationSeconds = 90.0, sessionId = 1)
        assertTrue(firstSave.await(5, TimeUnit.SECONDS))
        engine.state.value = PlaybackState(sessionId = 1)
        tracker.close()
        assertEquals(Saved(5, player, 80_000, 90_000), saved.last())
    }

    @Test
    fun naturalCompletionSavesFinalPositionImmediately() {
        val engine = FakeEngine()
        val saved = java.util.Collections.synchronizedList(mutableListOf<Saved>())
        val completedSave = CountDownLatch(1)
        val player = PlayerDestination("https://example.org/video", "Title", "1", "player", animeId = 1)
        val tracker = DesktopProgressTracker(engine, { 5 }) { who, target, position, duration ->
            saved += Saved(who, target, position, duration)
            if (position == 90_000L) completedSave.countDown()
        }
        try {
            tracker.open(player)
            engine.state.value = PlaybackState(
                positionSeconds = 90.0,
                durationSeconds = 90.0,
                sessionId = 1,
                completed = true,
            )
            assertTrue(completedSave.await(5, TimeUnit.SECONDS))
            assertEquals(Saved(5, player, 90_000, 90_000), saved.last())
        } finally {
            tracker.close()
        }
    }

    @Test
    fun completionCanPersistKnownPositionEvenWithoutDuration() {
        val engine = FakeEngine()
        val saved = java.util.Collections.synchronizedList(mutableListOf<Saved>())
        val completedSave = CountDownLatch(1)
        val player = PlayerDestination("https://example.org/video", "Title", "1", "player", animeId = 1)
        val tracker = DesktopProgressTracker(engine, { 5 }) { who, target, position, duration ->
            saved += Saved(who, target, position, duration)
            completedSave.countDown()
        }
        try {
            tracker.open(player)
            engine.state.value = PlaybackState(
                positionSeconds = 17.0,
                durationSeconds = 0.0,
                sessionId = 1,
                completed = true,
            )
            assertTrue(completedSave.await(5, TimeUnit.SECONDS))
            assertEquals(Saved(5, player, 17_000, 0), saved.single())
        } finally {
            tracker.close()
        }
    }

    @Test
    fun staleEngineStateEmptyRootAndManualFilesDoNotCreateMisattributedProgress() {
        val engine = FakeEngine()
        val saved = mutableListOf<Saved>()
        val tracker = DesktopProgressTracker(engine, { 10 }) { who, player, position, duration ->
            saved += Saved(who, player, position, duration)
        }
        tracker.open(PlayerDestination("", "", "", ""))
        assertTrue(engine.opened.isEmpty())
        tracker.open(PlayerDestination("a", "Title", "1", "player", animeId = 1))
        engine.state.value = PlaybackState(ready = true, positionSeconds = 65.0, durationSeconds = 700.0, sessionId = 99)
        tracker.open(PlayerDestination("", "", "", "", localFileUri = "file:///movie.mp4"))
        engine.state.value = PlaybackState(ready = true, positionSeconds = 75.0, durationSeconds = 700.0, sessionId = 2)
        tracker.close()
        assertTrue(saved.isEmpty())
    }
}
