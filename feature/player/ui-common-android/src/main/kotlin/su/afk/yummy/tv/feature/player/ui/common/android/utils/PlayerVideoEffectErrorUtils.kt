package su.afk.yummy.tv.feature.player.ui.common.android.utils

import androidx.media3.common.PlaybackException

private val VIDEO_EFFECT_ERROR_CODES = setOf(
    PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSOR_INIT_FAILED,
    PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED,
)

private const val COUNT_DOWN_LATCH_METHOD = "CountDownLatch.countDown"
private const val UPDATE_TEX_IMAGE_METHOD = "updateTexImage"

/**
 * Сбой GL-конвейера видеоэффектов Media3:
 * - штатные коды инициализации/обработки кадра ([PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSOR_INIT_FAILED],
 *   [PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED]);
 * - «отравляющие» сбои `ExternalTextureManager.removeAllSurfaceTextureFrames` (Media3 1.11.1): любой
 *   `RuntimeException` внутри него (NPE на `CountDownLatch.countDown()` после 500 мс таймаута,
 *   `NoSuchElementException` на `pendingFrames.remove()`, сбой `SurfaceTexture.updateTexImage()`) сохраняется в
 *   поле `releaseAllFramesException` без очистки и затем перевыбрасывается на каждом сбросе с кодом
 *   [PlaybackException.ERROR_CODE_UNSPECIFIED] до пересборки `ExoPlayer`.
 *
 * Имена классов/методов Media3 в релизе обфусцированы R8, поэтому опираемся только на системные типы и методы
 * (`CountDownLatch.countDown`, `NoSuchElementException`, `SurfaceTexture.updateTexImage`), которые не переименовываются.
 */
internal fun PlaybackException.isVideoEffectFailure(): Boolean {
    if (errorCode in VIDEO_EFFECT_ERROR_CODES) return true
    if (errorCode != PlaybackException.ERROR_CODE_UNSPECIFIED) return false
    var current: Throwable? = this
    while (current != null) {
        if (current.isExternalTextureManagerPoisonCause()) return true
        current = current.cause.takeIf { it !== current }
    }
    return false
}

private fun Throwable.isExternalTextureManagerPoisonCause(): Boolean = when {
    this is NullPointerException && message?.contains(COUNT_DOWN_LATCH_METHOD) == true -> true
    this is NoSuchElementException -> true
    this is RuntimeException && (
        message?.contains(UPDATE_TEX_IMAGE_METHOD) == true ||
            stackTrace.any { it.methodName == UPDATE_TEX_IMAGE_METHOD }
        ) -> true

    else -> false
}
