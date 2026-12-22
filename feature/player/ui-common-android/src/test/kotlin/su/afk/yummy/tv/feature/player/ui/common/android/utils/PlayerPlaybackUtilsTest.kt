package su.afk.yummy.tv.feature.player.ui.common.android.utils

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

@OptIn(UnstableApi::class)
class PlayerPlaybackUtilsTest : BaseUnitTest() {

    @Test
    fun `causeSummary and xVdHeader extract X-VD case-insensitively`() {
        val httpError = HttpDataSource.InvalidResponseCodeException(
            403,
            "Forbidden",
            null,
            mapOf(
                "Content-Type" to listOf("text/html"),
                "x-vd" to listOf("session_blocked"),
            ),
            mockk<DataSpec>(relaxed = true),
            ByteArray(0),
        )
        val error = playbackError(httpError)

        assertEquals(403, error.httpStatusCode())
        assertEquals("session_blocked", error.xVdHeader())
        assertEquals("HttpStatus(403, contentType=text/html, xVd=session_blocked)", error.causeSummary())
    }

    @Test
    fun `causeSummary omits xVd when header is absent`() {
        val httpError = HttpDataSource.InvalidResponseCodeException(
            403,
            "Forbidden",
            null,
            mapOf("Content-Type" to listOf("text/html")),
            mockk<DataSpec>(relaxed = true),
            ByteArray(0),
        )
        val error = playbackError(httpError)

        assertNull(error.xVdHeader())
        assertEquals("HttpStatus(403, contentType=text/html)", error.causeSummary())
    }

    private fun playbackError(cause: Throwable): PlaybackException = mockk {
        every { this@mockk.cause } returns cause
        every { this@mockk.stackTrace } returns emptyArray()
    }
}
