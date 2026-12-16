package su.afk.yummy.downloads.data

import kotlinx.serialization.Serializable

@Serializable
data class DownloadTask(
    val id: String,
    val title: String,
    val hls: Boolean,
    val status: DownloadStatus = DownloadStatus.Queued,
    val bytes: Long = 0,
    val total: Long? = null,
    val source: String? = null,
    val validator: String? = null,
) {
    internal fun restoredStatus(fileExists: Boolean, hasSource: Boolean): DownloadStatus = when {
        fileExists -> DownloadStatus.Done
        status == DownloadStatus.Done -> DownloadStatus.Missing
        !hasSource -> DownloadStatus.NeedsLink
        status == DownloadStatus.Running -> DownloadStatus.Queued
        else -> status
    }
}
