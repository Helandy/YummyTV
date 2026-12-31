package su.afk.yummy.tv.data.videodownload.worker

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.utils.analyticsParamsOf
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import java.util.concurrent.ConcurrentHashMap

class VideoDownloadAnalytics(
    private val tracker: AnalyticsTracker,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    // WorkManager runs each retry as a fresh Worker, and a broken player fails every queued
    // episode in the same way. Deduplicate reportError by (playerName, errorKey) within a TTL
    // window so one device cannot flood AppMetrica with dozens of identical errors.
    private val reportedFailureSignatures = ConcurrentHashMap<FailureSignature, Long>()

    /** Пользователь поставил серию в очередь скачивания (или перезапустил упавшую). */
    fun reportEnqueued(
        item: VideoDownloadItem,
        restarted: Boolean,
    ) {
        tracker.track(
            EVENT_ENQUEUED,
            item.analyticsParams() + analyticsParamsOf(PARAM_RESTARTED to restarted),
        )
    }

    fun reportSucceeded(item: VideoDownloadItem) {
        tracker.track(EVENT_SUCCEEDED, item.analyticsParams())
    }

    /**
     * Ожидаемый сбой (например, выбранная озвучка недоступна у источника): пишем обычное событие
     * вместо `reportError`, чтобы не засорять отчёты об ошибках.
     */
    fun reportExpectedFailure(
        item: VideoDownloadItem,
        reason: String,
    ) {
        tracker.track(
            EVENT_FAILED_EXPECTED,
            item.analyticsParams() + analyticsParamsOf(PARAM_REASON to reason),
        )
    }

    fun reportFailed(
        item: VideoDownloadItem,
        details: String,
        throwable: Throwable? = null,
    ) {
        val signature = FailureSignature(
            playerName = item.playerName,
            errorKey = failureErrorKey(details, throwable),
        )
        if (!shouldReportSignature(signature)) return
        val message = buildString {
            append("Video download failed (")
            append(item.analyticsParams().entries.joinToString { (key, value) -> "$key=$value" })
            append("): ")
            append(details)
        }
        tracker.reportError(
            message = message,
            throwable = throwable ?: IllegalStateException(details),
            groupIdentifier = ERROR_GROUP,
        )
    }

    private fun shouldReportSignature(signature: FailureSignature): Boolean {
        val now = clock()
        var shouldReport = false
        reportedFailureSignatures.compute(signature) { _, lastReportedAt ->
            if (lastReportedAt == null || now - lastReportedAt >= ERROR_DEDUP_WINDOW_MS) {
                shouldReport = true
                now
            } else {
                lastReportedAt
            }
        }
        return shouldReport
    }

    @OptIn(UnstableApi::class)
    private fun failureErrorKey(
        details: String,
        throwable: Throwable?,
    ): String {
        val httpError = throwable?.findDownloadFailureCause<HttpDataSource.InvalidResponseCodeException>()
        if (httpError != null) {
            return "http=${httpError.responseCode}"
        }
        if (throwable != null) {
            val type = throwable::class.java.simpleName.ifBlank { "Throwable" }
            val normalizedMessage = throwable.message
                ?.lineSequence()
                ?.firstOrNull()
                ?.trim()
                ?.take(MAX_ERROR_KEY_LENGTH)
                .orEmpty()
            return if (normalizedMessage.isEmpty()) type else "$type:$normalizedMessage"
        }
        return details.substringBefore(';').trim().take(MAX_ERROR_KEY_LENGTH)
    }

    private fun VideoDownloadItem.analyticsParams(): Map<String, String> = analyticsParamsOf(
        PARAM_DOWNLOAD_ID to id,
        PARAM_ANIME_ID to animeId,
        PARAM_ANIME_NAME to animeTitle,
        PARAM_ANIME_TITLE to animeTitle,
        PARAM_EPISODE to episode,
        PARAM_DUBBING to dubbing,
        PARAM_PLAYER to playerName,
        PARAM_PLAYER_ID to playerId,
        PARAM_QUALITY to qualityLabel,
    )

    private data class FailureSignature(
        val playerName: String,
        val errorKey: String,
    )

    internal companion object {
        const val EVENT_ENQUEUED = "video_download_enqueued"
        const val EVENT_SUCCEEDED = "video_download_succeeded"
        const val EVENT_FAILED_EXPECTED = "video_download_failed_expected"
        const val ERROR_GROUP = "video_download_failed"
        const val PARAM_REASON = "reason"
        const val REASON_DUBBING_UNAVAILABLE = "dubbing_unavailable"
        internal const val ERROR_DEDUP_WINDOW_MS = 6L * 60 * 60 * 1000
        private const val MAX_ERROR_KEY_LENGTH = 80
        private const val PARAM_RESTARTED = "restarted"
        private const val PARAM_DOWNLOAD_ID = "download_id"
        private const val PARAM_ANIME_ID = "anime_id"
        private const val PARAM_ANIME_NAME = "anime_name"
        private const val PARAM_ANIME_TITLE = "anime_title"
        private const val PARAM_EPISODE = "episode"
        private const val PARAM_DUBBING = "dubbing"
        private const val PARAM_PLAYER = "player"
        private const val PARAM_PLAYER_ID = "player_id"
        private const val PARAM_QUALITY = "quality"
    }
}
