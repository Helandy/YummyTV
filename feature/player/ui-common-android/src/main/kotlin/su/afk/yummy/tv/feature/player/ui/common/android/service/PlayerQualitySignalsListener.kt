package su.afk.yummy.tv.feature.player.ui.common.android.service

import androidx.annotation.OptIn
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.dash.manifest.DashManifest
import su.afk.yummy.tv.feature.player.ui.common.android.DashCdnRoutes
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerQualitySignals

/** Передаёт в [PlayerQualitySignals] пропущенные кадры и оценку полосы для адаптивного качества. */
@OptIn(UnstableApi::class)
internal class PlayerQualitySignalsListener(private val signals: PlayerQualitySignals) : AnalyticsListener {

    private var lastManifest: DashManifest? = null

    override fun onTimelineChanged(
        eventTime: AnalyticsListener.EventTime,
        reason: Int,
    ) {
        val timeline = eventTime.currentTimeline
        val index = eventTime.currentWindowIndex
        val manifest = if (index in 0 until timeline.windowCount) {
            timeline.getWindow(index, Timeline.Window()).manifest as? DashManifest
        } else {
            null
        }
        if (manifest != null && manifest === lastManifest) return
        lastManifest = manifest
        signals.dashRoutes.value = manifest?.let { mpd ->
            DashCdnRoutes.fromRepresentations(
                (0 until mpd.periodCount).asSequence()
                    .flatMap { mpd.getPeriod(it).adaptationSets }
                    .flatMap { it.representations }
                    .map { representation ->
                        representation.baseUrls.sortedBy { it.priority }.map { it.url }
                    },
                previous = signals.dashRoutes.value,
            )
        }
    }

    override fun onDroppedVideoFrames(
        eventTime: AnalyticsListener.EventTime,
        droppedFrames: Int,
        elapsedMs: Long,
    ) {
        signals.emitDroppedFrames(droppedFrames)
    }

    override fun onBandwidthEstimate(
        eventTime: AnalyticsListener.EventTime,
        totalLoadTimeMs: Int,
        totalBytesLoaded: Long,
        bitrateEstimate: Long,
    ) {
        signals.emitBandwidth(bitrateEstimate)
    }
}
