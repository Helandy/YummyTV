package su.afk.yummy.tv.feature.player.desktop.engine

import com.sun.jna.Memory
import com.sun.jna.Pointer
import com.sun.jna.StringArray
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPlaybackCompletionTest {
    private class FakeMpv : Mpv {
        private val handle = Memory(8)
        private val events = ConcurrentLinkedQueue<Pair<Int, Int?>>()
        private val event = Memory(24)
        private val endData = Memory(16)
        private val properties = mutableListOf<Memory>()

        fun emit(id: Int, reason: Int? = null) {
            events.add(id to reason)
        }

        override fun mpv_create(): Pointer = handle
        override fun mpv_set_option_string(handle: Pointer, name: String, value: String) = 0
        override fun mpv_initialize(handle: Pointer) = 0
        override fun mpv_command(handle: Pointer, args: StringArray) = 0
        override fun mpv_get_property_string(handle: Pointer, name: String): Pointer? {
            val value = when (name) {
                "pause" -> "no"
                "paused-for-cache" -> "no"
                "time-pos" -> "85"
                "duration" -> "100"
                else -> return null
            }
            return Memory(value.length + 1L).also { it.setString(0, value); properties.add(it) }
        }

        override fun mpv_free(data: Pointer) = Unit
        override fun mpv_wait_event(handle: Pointer, timeout: Double): Pointer {
            val next = events.poll()
            event.clear()
            event.setInt(0, next?.first ?: 0)
            if (next?.second != null) {
                endData.setInt(0, next.second!!)
                event.setPointer(16, endData)
            }
            return event
        }

        override fun mpv_terminate_destroy(handle: Pointer) = Unit
    }

    private suspend fun ready(engine: DesktopPlaybackEngine, fake: FakeMpv) {
        engine.open("https://example.org/video", sessionId = 42)
        fake.emit(8) // MPV_EVENT_FILE_LOADED
        withTimeout(3_000) { engine.state.first { it.ready && it.durationSeconds == 100.0 } }
    }

    @Test
    fun pollingRunsOnlyDuringPlayback() = runBlocking {
        val fake = FakeMpv()
        val worker = ScheduledThreadPoolExecutor(1)
        DesktopPlaybackEngine({ fake }, headless = true, worker = worker).use { engine ->
            assertEquals(0, worker.poolSize)
            repeat(2) {
                ready(engine, fake)
                fake.emit(7, 0)
                withTimeout(3_000) { engine.state.first { it.completed } }
                // Проверяем очередь на том же потоке после возврата из poll().
                assertTrue(worker.submit<Boolean> { worker.queue.isEmpty() }.get(3, TimeUnit.SECONDS))
            }
        }
        assertTrue(worker.awaitTermination(3, TimeUnit.SECONDS))
    }

    @Test
    fun naturalEofRetainsFinalPositionAndSession() = runBlocking {
        val fake = FakeMpv()
        DesktopPlaybackEngine({ fake }, headless = true).use { engine ->
            ready(engine, fake)
            fake.emit(7, 0) // MPV_END_FILE_REASON_EOF
            val final = withTimeout(3_000) { engine.state.first { it.completed } }
            assertEquals(100.0, final.positionSeconds)
            assertEquals(100.0, final.durationSeconds)
            assertEquals(42L, final.sessionId)
            assertFalse(final.playing)
            assertFalse(final.ready)
        }
    }

    @Test
    fun stopAndErrorNeverLookLikeNaturalCompletion() = runBlocking {
        for (reason in listOf(2, 4)) {
            val fake = FakeMpv()
            DesktopPlaybackEngine({ fake }, headless = true).use { engine ->
                ready(engine, fake)
                fake.emit(7, reason)
                val final = withTimeout(3_000) {
                    engine.state.first { !it.ready && it.sessionId == 42L && (it.error != null || reason == 2) }
                }
                assertFalse(final.completed)
                if (reason == 4) assertEquals("stream", final.error)
            }
        }
    }

    @Test
    fun completionWithoutDurationKeepsLastKnownPosition() {
        val final = PlaybackState(positionSeconds = 17.0, durationSeconds = 0.0, sessionId = 9).asCompleted()
        assertEquals(17.0, final.positionSeconds)
        assertTrue(final.completed)
        assertEquals(9L, final.sessionId)
    }
}
