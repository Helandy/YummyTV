package su.afk.yummy.tv.feature.account.ui.mobile.profileedit.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileImageCropUtilsTest {
    @Test
    fun `float rounding at minimum scale centers image without crashing`() {
        val scaledImageSize = 512f
        val frameSize = 512.00006f
        // Тот же отрицательный предел, что в отчётах о падении версии 1.31.0.
        assertEquals(-3.0517578E-5f, (scaledImageSize - frameSize) / 2f, 0f)

        for (translation in listOf(-100f, 0f, 100f)) {
            assertEquals(0f, clampProfileImageCropTranslation(translation, scaledImageSize, frameSize), 0f)
        }
    }

    @Test
    fun `image matching frame cannot be panned`() {
        assertEquals(0f, clampProfileImageCropTranslation(20f, 512f, 512f), 0f)
    }

    @Test
    fun `zoomed image can move inside frame`() {
        assertEquals(30f, clampProfileImageCropTranslation(30f, 1024f, 512f), 0f)
        assertEquals(-30f, clampProfileImageCropTranslation(-30f, 1024f, 512f), 0f)
    }

    @Test
    fun `zoomed image stops at both frame edges`() {
        assertEquals(256f, clampProfileImageCropTranslation(1000f, 1024f, 512f), 0f)
        assertEquals(-256f, clampProfileImageCropTranslation(-1000f, 1024f, 512f), 0f)
    }
}
