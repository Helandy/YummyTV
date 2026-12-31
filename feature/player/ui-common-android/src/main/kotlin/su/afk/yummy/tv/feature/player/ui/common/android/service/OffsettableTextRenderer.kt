package su.afk.yummy.tv.feature.player.ui.common.android.service

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.text.TextRenderer

/**
 * Обёртка над [TextRenderer], сдвигающая позицию показа субтитров на величину [offsetUsProvider].
 *
 * Положительный сдвиг (например, `+500 мс`) задерживает субтитры (они появляются позже:
 * рендерер получает `positionUs - offsetUs`), отрицательный (`-500 мс`) — ускоряет их.
 * Работает одинаково для OpenSubtitles, Alloha и встроенных дорожек без переподготовки видео.
 */
@OptIn(UnstableApi::class)
internal class OffsettableTextRenderer(
    private val delegate: TextRenderer,
    private val offsetUsProvider: () -> Long,
) : Renderer by delegate {

    override fun render(
        positionUs: Long,
        elapsedRealtimeUs: Long,
    ) {
        delegate.render(shiftedPositionUs(positionUs), elapsedRealtimeUs)
    }

    override fun resetPosition(
        positionUs: Long,
        sampleStreamIsResetToKeyFrame: Boolean,
    ) {
        delegate.resetPosition(shiftedPositionUs(positionUs), sampleStreamIsResetToKeyFrame)
    }

    private fun shiftedPositionUs(positionUs: Long): Long = (positionUs - offsetUsProvider()).coerceAtLeast(0L)
}
