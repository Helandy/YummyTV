package su.afk.yummy.tv.data.videodownload.repository

import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRestartStream
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStreamRefreshResult
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadStreamRefreshRepository
import su.afk.yummy.tv.domain.videodownload.usecase.PrepareVideoDownloadQualityOptionsUseCase
import su.afk.yummy.tv.domain.videodownload.utils.hasVideoQualityNumber
import su.afk.yummy.tv.domain.videodownload.utils.videoQualityNumber

class DefaultVideoDownloadStreamRefresher internal constructor(
    private val sources: suspend (VideoDownloadItem) -> List<AnimeVideo>,
    private val resolve: suspend (VideoDownloadItem, String, Boolean) -> DownloadStreamResolution,
    private val prepareDownloadQualities: PrepareVideoDownloadQualityOptionsUseCase,
) : VideoDownloadStreamRefreshRepository {

    override suspend fun refresh(
        item: VideoDownloadItem,
        autoQualityLabel: String,
        forceRefresh: Boolean,
    ): VideoDownloadStreamRefreshResult {
        val normalizedAutoLabel = autoQualityLabel.ifBlank { DEFAULT_AUTO_QUALITY_LABEL }
        val resolveQualityLabel = item.qualityLabel
            .takeIf { it.hasVideoQualityNumber() }
            ?: normalizedAutoLabel
        return runSuspendCatching {
            val source = item.refreshSource()
            val refreshedItem = item.copy(
                videoId = source.episode.id,
                playerName = source.playerName,
                playerId = source.episode.playerId,
                dubbing = source.dubbing,
                iframeUrl = source.episode.iframeUrl,
            )
            when (val result = resolve(refreshedItem, resolveQualityLabel, forceRefresh)) {
                is DownloadStreamResolution.Stream -> result.toRefreshResult(refreshedItem, normalizedAutoLabel)
                is DownloadStreamResolution.Failure -> VideoDownloadStreamRefreshResult.Failure(
                    message = result.message,
                    diagnostic = result.diagnostic,
                )
            }
        }.getOrElse { throwable ->
            VideoDownloadStreamRefreshResult.Failure(
                message = throwable.message.takeIf { message ->
                    message == DUBBING_UNAVAILABLE_MESSAGE
                } ?: REFRESH_ERROR_MESSAGE,
                diagnostic = "Exception ${throwable::class.simpleName}: ${throwable.message}",
                cause = throwable,
            )
        }
    }

    private suspend fun VideoDownloadItem.refreshSource(): RefreshedDownloadSource {
        val videos = sources(this)
        val candidates = videos.filter { candidate ->
            candidate.episode == episode &&
                candidate.player == playerName &&
                candidate.dubbing == dubbing &&
                candidate.iframeUrl.isNotBlank()
        }
        val refreshedEpisode = candidates.firstOrNull { it.id == videoId }
            ?: playerId?.let { previousPlayerId ->
                candidates.firstOrNull { it.playerId == previousPlayerId }
            }
            ?: candidates.firstOrNull()
            ?: error(DUBBING_UNAVAILABLE_MESSAGE)
        return RefreshedDownloadSource(
            playerName = refreshedEpisode.player,
            dubbing = refreshedEpisode.dubbing,
            episode = refreshedEpisode,
        )
    }

    private fun DownloadStreamResolution.Stream.toRefreshResult(
        item: VideoDownloadItem,
        autoQualityLabel: String,
    ): VideoDownloadStreamRefreshResult {
        if (url.isBlank()) {
            return VideoDownloadStreamRefreshResult.Failure(BLANK_REFRESH_MESSAGE)
        }

        val availableQualities = prepareDownloadQualities(
            streamUrl = url,
            qualityMap = qualities,
            qualityHeaders = qualityHeaders,
            numericQualitiesOnly = numericQualitiesOnly,
        )
        val requestedQualityNumber = item.qualityLabel.videoQualityNumber()
        val preferredQuality = availableQualities.firstOrNull { quality ->
            quality.label == item.qualityLabel
        } ?: requestedQualityNumber?.let { requested ->
            availableQualities.firstOrNull { quality ->
                quality.label.videoQualityNumber() == requested
            }
        } ?: availableQualities.lastOrNull().takeIf { allowsQualityFallbackToHighest }
        val fallbackHeaders = if (reusesHeadersOnRefresh) item.headers else emptyMap()

        val stream = if (preferredQuality != null) {
            val refreshedHeaders = preferredQuality.headers
                .ifEmpty { headers }
                .withReusableFallbackHeaders(fallbackHeaders)
            VideoDownloadRestartStream(
                videoId = item.videoId,
                playerName = item.playerName,
                playerId = item.playerId,
                dubbing = item.dubbing,
                iframeUrl = item.iframeUrl,
                qualityLabel = preferredQuality.label,
                url = preferredQuality.url,
                headers = refreshedHeaders,
            )
        } else {
            val refreshedHeaders = headers.withReusableFallbackHeaders(fallbackHeaders)
            VideoDownloadRestartStream(
                videoId = item.videoId,
                playerName = item.playerName,
                playerId = item.playerId,
                dubbing = item.dubbing,
                iframeUrl = item.iframeUrl,
                qualityLabel = item.qualityLabel.takeIf { requestedQualityNumber != null }
                    ?: autoQualityLabel,
                url = url,
                headers = refreshedHeaders,
            )
        }

        return VideoDownloadStreamRefreshResult.Success(stream)
    }

    private fun Map<String, String>.withReusableFallbackHeaders(
        fallbackHeaders: Map<String, String>,
    ): Map<String, String> {
        if (fallbackHeaders.isEmpty()) return this
        return buildMap {
            putAll(this@withReusableFallbackHeaders)
            fallbackHeaders.forEach { (key, value) ->
                if (
                    value.isNotBlank() &&
                    key.isReusableDownloadHeader() &&
                    keys.none { existing -> existing.equals(key, ignoreCase = true) }
                ) {
                    put(key, value)
                }
            }
        }
    }

    private fun String.isReusableDownloadHeader(): Boolean =
        !equals(ACCESS_CONTROL_REQUEST_HEADERS_HEADER, ignoreCase = true) &&
            !equals(ACCESS_CONTROL_REQUEST_METHOD_HEADER, ignoreCase = true) &&
            !equals(HOST_HEADER, ignoreCase = true) &&
            !equals(RANGE_HEADER, ignoreCase = true) &&
            !startsWith(SEC_FETCH_HEADER_PREFIX, ignoreCase = true)

    private companion object {
        const val DEFAULT_AUTO_QUALITY_LABEL = "Auto"
        const val BLANK_REFRESH_MESSAGE = "Resolved download link is empty"
        const val ACCESS_CONTROL_REQUEST_HEADERS_HEADER = "Access-Control-Request-Headers"
        const val ACCESS_CONTROL_REQUEST_METHOD_HEADER = "Access-Control-Request-Method"
        const val HOST_HEADER = "Host"
        const val RANGE_HEADER = "Range"
        const val SEC_FETCH_HEADER_PREFIX = "Sec-Fetch-"
    }

    private data class RefreshedDownloadSource(
        val playerName: String,
        val dubbing: String,
        val episode: AnimeVideo,
    )
}

internal const val REFRESH_ERROR_MESSAGE = "Could not refresh download link"
internal const val UNSUPPORTED_REFRESH_MESSAGE =
    "Download link refresh is unsupported for this player"
internal const val DUBBING_UNAVAILABLE_MESSAGE =
    "Sorry, the selected dubbing is unavailable. Try another one."
