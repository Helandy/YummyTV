package su.afk.yummy.tv.feature.player.ui.common.android.utils

import android.os.Bundle
import androidx.media3.common.PlaybackException
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

/** Распознавание сбоев GL-конвейера видеоэффектов Media3, включая NPE в ExternalTextureManager. */
class PlayerVideoEffectErrorUtilsTest : BaseUnitTest() {

    @Test
    fun `frame processor init failure is recognized as video effect failure`() {
        val error = playbackError(PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSOR_INIT_FAILED)

        assertTrue(error.isVideoEffectFailure())
    }

    @Test
    fun `frame processing failure is recognized as video effect failure`() {
        val error = playbackError(PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED)

        assertTrue(error.isVideoEffectFailure())
    }

    @Test
    fun `unspecified error caused by CountDownLatch countDown NPE is recognized as video effect failure`() {
        val cause = NullPointerException(
            "Attempt to invoke virtual method 'void java.util.concurrent.CountDownLatch.countDown()' on a null object reference",
        )
        val error = playbackError(PlaybackException.ERROR_CODE_UNSPECIFIED, cause)

        assertTrue(error.isVideoEffectFailure())
    }

    @Test
    fun `unspecified error caused by NoSuchElementException is recognized as video effect failure`() {
        val error = playbackError(PlaybackException.ERROR_CODE_UNSPECIFIED, NoSuchElementException())

        assertTrue(error.isVideoEffectFailure())
    }

    @Test
    fun `unspecified error caused by updateTexImage failure is recognized as video effect failure`() {
        val cause = RuntimeException("Error during updateTexImage (see logcat for details)")
        val error = playbackError(PlaybackException.ERROR_CODE_UNSPECIFIED, cause)

        assertTrue(error.isVideoEffectFailure())
    }

    @Test
    fun `unspecified error caused by unrelated NPE is not a video effect failure`() {
        val cause = NullPointerException(
            "Attempt to invoke virtual method 'int java.lang.String.length()' on a null object reference",
        )
        val error = playbackError(PlaybackException.ERROR_CODE_UNSPECIFIED, cause)

        assertFalse(error.isVideoEffectFailure())
    }

    @Test
    fun `non-unspecified error code with CountDownLatch NPE is not a video effect failure`() {
        val cause = NullPointerException(
            "Attempt to invoke virtual method 'void java.util.concurrent.CountDownLatch.countDown()' on a null object reference",
        )
        val error = playbackError(PlaybackException.ERROR_CODE_IO_UNSPECIFIED, cause)

        assertFalse(error.isVideoEffectFailure())
    }

    private fun playbackError(
        errorCode: Int,
        cause: Throwable? = null,
    ): PlaybackException = object : PlaybackException(
        /* message = */
        null,
        cause,
        errorCode,
        mockk<Bundle>(),
        /* timestampMs = */
        0L,
    ) {}
}
