package su.afk.yummy.tv.feature.player.handler

import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.ResolveDetail
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.usecase.ResolvePlayerStreamUseCase
import kotlin.concurrent.Volatile

/** Сохраняет переходы между потоками одной сессии и передаёт источнику живые метрики плеера. */
internal class StreamResolutionHandler(private val resolvePlayerStream: ResolvePlayerStreamUseCase) {
    /** Ссылка последнего разрешённого видео: источникам важно знать, откуда пришёл переход. */
    @Volatile
    private var lastResolvedIframeUrl: String? = null

    suspend fun resolve(
        iframeUrl: String,
        autoQualityLabel: String,
        forceRefresh: Boolean = false,
        onStatus: (PlayerStreamResolveStatus) -> Unit = {},
        onDetail: (ResolveDetail) -> Unit = {},
        positionMs: () -> Long = { 0L },
        durationMs: () -> Long = { 0L },
    ): PlayerStreamResolveResult {
        val request = PlayerStreamRequest(
            iframeUrl = iframeUrl,
            previousIframeUrl = lastResolvedIframeUrl.takeIf { it != iframeUrl },
            autoQualityLabel = autoQualityLabel,
            forceRefresh = forceRefresh,
            onStatus = onStatus,
            onDetail = onDetail,
            positionMs = positionMs,
            durationMs = durationMs,
        )
        lastResolvedIframeUrl = iframeUrl
        return resolvePlayerStream(request)
    }
}
