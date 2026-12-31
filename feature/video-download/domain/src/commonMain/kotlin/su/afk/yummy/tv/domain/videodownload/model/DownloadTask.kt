package su.afk.yummy.tv.domain.videodownload.model

import kotlinx.serialization.Serializable

@Serializable
data class DownloadTask(
    val id: Long,
    val title: String,
    val hls: Boolean,
    val status: DownloadStatus = DownloadStatus.Queued,
    val bytes: Long = 0,
    val total: Long? = null,
    val source: String? = null,
    val validator: String? = null,
    override val animeId: Int = 0,
    override val episode: String = "",
    override val dubbing: String = "",
    val videoId: Int? = null,
    val playerName: String = "",
    val maxHeight: Int? = null,
) : DownloadQueueEntry {
    fun restoredStatus(
        fileExists: Boolean,
        hasSource: Boolean,
    ): DownloadStatus = when {
        fileExists -> DownloadStatus.Done
        status == DownloadStatus.Done -> DownloadStatus.Missing
        !hasSource -> DownloadStatus.NeedsLink
        status == DownloadStatus.Running -> DownloadStatus.Queued
        else -> status
    }
}
