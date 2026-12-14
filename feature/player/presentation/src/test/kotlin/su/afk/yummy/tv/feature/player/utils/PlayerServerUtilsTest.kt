package su.afk.yummy.tv.feature.player.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerServers
import java.net.SocketTimeoutException

class PlayerServerUtilsTest {
    @Test
    fun boundedFailover() {
        val streams = listOf("A", "B", "C").associateWith { linkedMapOf("720p" to it) }
        val state = PlayerState.State(
            servers = PlayerServers(streams, "A"),
            streamUrl = "A",
            streamQualityMap = streams.getValue("A"),
            resumeFromMs = 120000L,
        )
        val second = checkNotNull(state.switchServer(null, 0L))
        val third = checkNotNull(second.switchServer(null, 0L))
        assertEquals("C", third.servers?.selected)
        assertEquals(120000L, third.resumeFromMs)
        assertNull(third.switchServer(null, 0L))
        assertNull(third.switchServer("unknown", 0L))
        assertEquals("A", third.switchServer("A", 25L)?.servers?.selected)
    }

    @Test
    fun timeoutClassification() {
        val error = PlayerState.Event.PlaybackError("failure")
        assertFalse(error.isServerTimeout())
        assertTrue(error.copy(httpStatusCode = 504).isServerTimeout())
        assertTrue(error.copy(throwable = Exception(SocketTimeoutException())).isServerTimeout())
        assertFalse(error.copy(httpStatusCode = 403).isServerTimeout())
    }
}
