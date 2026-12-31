package su.afk.yummy.tv.data.videodownload.utils

import android.net.Uri
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.ExportException
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.videodownload.worker.utils.exportFailureDetails
import su.afk.yummy.tv.data.videodownload.worker.utils.isMuxerTimeout
import su.afk.yummy.tv.data.videodownload.worker.utils.toSplitTracksComposition

@OptIn(UnstableApi::class)
class ExportFailureUtilsTest : BaseUnitTest() {

    @Before
    fun setUpSystemClock() {
        mockkStatic(SystemClock::class)
        every { SystemClock.elapsedRealtime() } returns 0L
    }

    @After
    fun tearDownSystemClock() {
        unmockkStatic(SystemClock::class)
    }

    @Test
    fun `таймаут муксера распознаётся как isMuxerTimeout`() {
        val cause = IllegalStateException("Abort: no output sample written in the last 10000 milliseconds.")
        val error = createMuxerExportException(cause, ExportException.ERROR_CODE_MUXING_TIMEOUT)

        assertTrue(error.isMuxerTimeout())
    }

    @Test
    fun `обычная ошибка муксера не считается таймаутом`() {
        val cause = IllegalStateException("writeSampleData failed")
        val error = createMuxerExportException(cause, ExportException.ERROR_CODE_MUXING_FAILED)

        assertFalse(error.isMuxerTimeout())
    }

    @Test
    fun `детали ошибки экспорта включают код ExportException и причину`() {
        val cause = IllegalStateException("Abort: no output sample written in the last 10000 milliseconds.")
        val error = createMuxerExportException(cause, ExportException.ERROR_CODE_MUXING_TIMEOUT)

        val details = error.exportFailureDetails()

        assertTrue(details.contains("ERROR_CODE_MUXING_TIMEOUT"))
        assertTrue(details.contains("Muxer error"))
        assertTrue(details.contains("Abort: no output sample written"))
    }

    @Test
    fun `toSplitTracksComposition разделяет видео и аудио на две трансмукс-последовательности`() {
        val mediaItem = MediaItem.Builder()
            .setUri(mockk<Uri>(relaxed = true))
            .setCustomCacheKey("cache-key-1")
            .build()

        val composition = mediaItem.toSplitTracksComposition()

        assertEquals(2, composition.sequences.size)
        assertTrue(composition.transmuxVideo)
        assertTrue(composition.transmuxAudio)
        val videoItem = composition.sequences[0].editedMediaItems.single()
        val audioItem = composition.sequences[1].editedMediaItems.single()
        assertTrue(videoItem.removeAudio)
        assertFalse(videoItem.removeVideo)
        assertTrue(audioItem.removeVideo)
        assertFalse(audioItem.removeAudio)
    }

    private fun createMuxerExportException(
        cause: Throwable,
        errorCode: Int,
    ): ExportException {
        val method = ExportException::class.java.getDeclaredMethod(
            "createForMuxer",
            Throwable::class.java,
            Int::class.javaPrimitiveType,
        )
        method.isAccessible = true
        return method.invoke(null, cause, errorCode) as ExportException
    }
}
