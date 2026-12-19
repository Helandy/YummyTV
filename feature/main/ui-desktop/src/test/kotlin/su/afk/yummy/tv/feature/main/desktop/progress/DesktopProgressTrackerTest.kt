package su.afk.yummy.tv.feature.main.desktop.progress

import kotlinx.coroutines.flow.MutableStateFlow
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavKey
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackState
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

    private data class Saved(val owner: Int, val player: DesktopNavKey.Player, val position: Long, val duration: Long)

    @Test
    fun snapshotsOnSwitchAndCloseStayWithOriginalAccount() {
        val engine = FakeEngine()
        val saved = mutableListOf<Saved>()
        var owner = 11
        val tracker = DesktopProgressTracker(engine, { owner }) { who, player, position, duration ->
            saved += Saved(who, player, position, duration)
        }
        val first = DesktopNavKey.Player("https://example.org/a", 123_456, 3, "1", 31, "A", "poster", "player", "dub", "shot")
        val second = DesktopNavKey.Player("https://example.org/b", animeId = 4, episode = "2")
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
        val player = DesktopNavKey.Player("https://example.org/video", animeId = 1, episode = "1")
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
        val player = DesktopNavKey.Player("https://example.org/video", animeId = 1, episode = "1")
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
        val player = DesktopNavKey.Player("https://example.org/video", animeId = 1, episode = "1")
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
    fun staleEngineStateAndManualFilesDoNotCreateMisattributedProgress() {
        val engine = FakeEngine()
        val saved = mutableListOf<Saved>()
        val tracker = DesktopProgressTracker(engine, { 10 }) { who, player, position, duration ->
            saved += Saved(who, player, position, duration)
        }
        tracker.open(DesktopNavKey.Player("a", animeId = 1, episode = "1"))
        engine.state.value = PlaybackState(ready = true, positionSeconds = 65.0, durationSeconds = 700.0, sessionId = 99)
        tracker.open(DesktopNavKey.Player("file:///movie.mp4"))
        engine.state.value = PlaybackState(ready = true, positionSeconds = 75.0, durationSeconds = 700.0, sessionId = 2)
        tracker.close()
        assertTrue(saved.isEmpty())
    }
}
