package su.afk.yummy.tv.domain.videodownload.model

import kotlinx.serialization.Serializable

@Serializable
enum class DownloadStatus {
    Queued,
    Running,
    Paused,
    Done,
    Failed,
    NeedsLink,
    NeedsFfmpeg,
    Missing,
}
