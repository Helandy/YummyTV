package su.afk.yummy.tv.feature.player.desktop.engine

import com.sun.jna.Memory
import com.sun.jna.Pointer
import com.sun.jna.StringArray
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPlaybackCompletionTest {
    private class FakeVlc : Vlc {
        private val instancePtr = Memory(8)
        private val mediaPtr = Memory(8)
        private val playerPtr = Memory(8)
        val stateCode = AtomicInteger(3) // Playing
        val timeMs = AtomicLong(85_000L)
        val lengthMs = AtomicLong(100_000L)
        val addedOptions = mutableListOf<String>()

        override fun libvlc_video_set_format_callbacks(
            player: Pointer,
            setup: SetupFormat,
            cleanup: CleanupFormat?,
        ) = Unit
        override fun libvlc_video_set_callbacks(
            player: Pointer,
            lock: LockFrame,
            unlock: Pointer?,
            display: DisplayFrame,
            opaque: Pointer?,
        ) = Unit
        override fun libvlc_video_set_format(
            player: Pointer,
            chroma: String,
            width: Int,
            height: Int,
            pitch: Int,
        ) = Unit
        override fun libvlc_new(
            argc: Int,
            argv: StringArray,
        ): Pointer = instancePtr
        override fun libvlc_release(instance: Pointer) = Unit
        override fun libvlc_media_new_location(
            instance: Pointer,
            url: String,
        ): Pointer = mediaPtr
        override fun libvlc_media_add_option(
            media: Pointer,
            option: String,
        ) {
            addedOptions += option
        }

        override fun libvlc_media_release(media: Pointer) = Unit
        override fun libvlc_media_player_new_from_media(media: Pointer): Pointer = playerPtr
        override fun libvlc_media_player_release(player: Pointer) = Unit
        override fun libvlc_media_player_play(player: Pointer): Int = 0
        override fun libvlc_media_player_pause(player: Pointer) = Unit
        override fun libvlc_media_player_stop(player: Pointer) = Unit
        override fun libvlc_media_player_get_state(player: Pointer): Int = stateCode.get()
        override fun libvlc_media_player_get_time(player: Pointer): Long = timeMs.get()
        override fun libvlc_media_player_get_length(player: Pointer): Long = lengthMs.get()
        override fun libvlc_media_player_set_time(
            player: Pointer,
            time: Long,
        ) {
            timeMs.set(time)
        }

        override fun libvlc_media_player_set_rate(
            player: Pointer,
            speed: Float,
        ): Int = 0
        override fun libvlc_audio_set_volume(
            player: Pointer,
            volume: Int,
        ): Int = 0
        override fun libvlc_media_player_add_slave(
            player: Pointer,
            type: Int,
            uri: String,
            select: Byte,
        ): Int = 0
    }

    private suspend fun ready(
        engine: DesktopPlaybackEngine,
        fake: FakeVlc,
    ) {
        fake.stateCode.set(3)
        engine.open("https://example.org/video", sessionId = 42)
        withTimeout(3_000) { engine.state.first { it.ready && it.durationSeconds == 100.0 } }
    }

    @Test
    fun pollingRunsOnlyDuringPlayback() = runBlocking {
        val fake = FakeVlc()
        val worker = ScheduledThreadPoolExecutor(1)
        DesktopPlaybackEngine({ fake }, headless = true, worker = worker).use { engine ->
            assertEquals(0, worker.poolSize)
            repeat(2) {
                ready(engine, fake)
                fake.stateCode.set(6) // Ended
                withTimeout(3_000) { engine.state.first { it.completed } }
                // Проверяем очередь на том же потоке после возврата из poll().
                assertTrue(worker.submit<Boolean> { worker.queue.isEmpty() }.get(3, TimeUnit.SECONDS))
            }
        }
        assertTrue(worker.awaitTermination(3, TimeUnit.SECONDS))
    }

    @Test
    fun naturalEofRetainsFinalPositionAndSession() = runBlocking {
        val fake = FakeVlc()
        DesktopPlaybackEngine({ fake }, headless = true).use { engine ->
            ready(engine, fake)
            fake.stateCode.set(6) // VLC Ended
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
        for (vlcState in listOf(5, 7)) {
            val fake = FakeVlc()
            DesktopPlaybackEngine({ fake }, headless = true).use { engine ->
                ready(engine, fake)
                fake.stateCode.set(vlcState)
                val final = withTimeout(3_000) {
                    engine.state.first { !it.ready && it.sessionId == 42L && (it.error != null || vlcState == 5) }
                }
                assertFalse(final.completed)
                if (vlcState == 7) assertEquals("stream", final.error)
            }
        }
    }

    @Test
    fun fullscreenTogglesInPlaybackState() = runBlocking {
        val fake = FakeVlc()
        DesktopPlaybackEngine({ fake }, headless = true).use { engine ->
            ready(engine, fake)
            assertFalse(engine.state.value.fullscreen)
            engine.toggleFullscreen()
            val entered = withTimeout(3_000) { engine.state.first { it.fullscreen } }
            assertTrue(entered.fullscreen)
            engine.toggleFullscreen()
            val exited = withTimeout(3_000) { engine.state.first { !it.fullscreen } }
            assertFalse(exited.fullscreen)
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
