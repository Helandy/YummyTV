package su.afk.yummy.tv.feature.player.ui.common.android.service

import android.content.Context
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.exoplayer.text.TextRenderer

/**
 * [DefaultRenderersFactory] плеера: оборачивает [TextRenderer] в [OffsettableTextRenderer],
 * чтобы сдвиг тайминга субтитров (`±0.5 с`) применялся на лету для всех источников.
 */
@OptIn(UnstableApi::class)
internal class PlayerRenderersFactory(
    context: Context,
    private val playbackConfig: PlayerPlaybackConfig,
) : DefaultRenderersFactory(context) {

    override fun buildTextRenderers(
        context: Context,
        output: TextOutput,
        outputLooper: Looper,
        extensionRendererMode: Int,
        out: ArrayList<Renderer>,
    ) {
        val textRenderers = ArrayList<Renderer>()
        super.buildTextRenderers(context, output, outputLooper, extensionRendererMode, textRenderers)
        textRenderers.forEach { renderer ->
            if (renderer is TextRenderer) {
                out.add(
                    OffsettableTextRenderer(
                        delegate = renderer,
                        offsetUsProvider = { playbackConfig.subtitleSyncOffsetMs() * MICROS_PER_MS },
                    ),
                )
            } else {
                out.add(renderer)
            }
        }
    }

    private companion object {
        const val MICROS_PER_MS = 1_000L
    }
}
