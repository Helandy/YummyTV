package su.afk.yummy.tv.data.videodownload.desktop.mapper

import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadCacheKeyScheme
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus

internal fun DownloadTask.toVideoDownloadItem(localUri: String?): VideoDownloadItem {
    val totalBytes = total?.takeIf { it > 0L }
    val progress = when {
        status == DownloadStatus.Done -> 1f
        totalBytes != null -> (bytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    return VideoDownloadItem(
        id = id,
        animeId = animeId,
        animeTitle = title.substringBefore(" - ").ifBlank { title },
        posterUrl = "",
        episode = episode,
        videoId = videoId ?: 0,
        playerName = playerName,
        playerId = null,
        dubbing = dubbing,
        iframeUrl = "",
        screenshotUrl = "",
        qualityLabel = maxHeight?.let { "${it}p" }.orEmpty(),
        streamUrl = localUri ?: source.orEmpty(),
        headers = emptyMap(),
        cacheKey = localUri.orEmpty(),
        cacheKeyScheme = VideoDownloadCacheKeyScheme.Legacy,
        status = status.toVideoDownloadStatus(),
        progress = progress,
        bytesDownloaded = bytes,
        totalBytes = totalBytes,
        errorMessage = when (status) {
            DownloadStatus.Failed -> "Download failed"
            DownloadStatus.NeedsFfmpeg -> "ffmpeg is required for HLS"
            DownloadStatus.NeedsLink -> "Link expired"
            DownloadStatus.Missing -> "File missing"
            else -> null
        },
        exportStatus = VideoExportStatus.Idle,
        exportProgress = 0f,
        exportDirectoryUri = null,
        exportedFileUri = null,
        exportErrorMessage = null,
        createdAt = id,
        updatedAt = id,
    )
}

internal fun DownloadStatus.toVideoDownloadStatus(): VideoDownloadStatus = when (this) {
    DownloadStatus.Queued -> VideoDownloadStatus.Queued
    DownloadStatus.Running -> VideoDownloadStatus.Downloading
    DownloadStatus.Paused -> VideoDownloadStatus.Paused
    DownloadStatus.Done -> VideoDownloadStatus.Downloaded
    DownloadStatus.Failed,
    DownloadStatus.NeedsLink,
    DownloadStatus.NeedsFfmpeg,
    DownloadStatus.Missing,
    -> VideoDownloadStatus.Failed
}
