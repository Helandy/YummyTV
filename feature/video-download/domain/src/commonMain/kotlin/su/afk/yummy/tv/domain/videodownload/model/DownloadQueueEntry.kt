package su.afk.yummy.tv.domain.videodownload.model

sealed interface DownloadQueueEntry {
    val animeId: Int
    val episode: String
    val dubbing: String
}

val DownloadQueueEntry.queueStatus: VideoDownloadStatus
    get() = when (this) {
        is VideoDownloadItem -> status
        is DownloadTask -> when (status) {
            DownloadStatus.Queued -> VideoDownloadStatus.Queued
            DownloadStatus.Running -> VideoDownloadStatus.Downloading
            DownloadStatus.Done -> VideoDownloadStatus.Downloaded
            DownloadStatus.Paused -> VideoDownloadStatus.Paused
            DownloadStatus.Failed, DownloadStatus.Missing, DownloadStatus.NeedsFfmpeg,
            DownloadStatus.NeedsLink,
            -> VideoDownloadStatus.Failed
        }
    }
