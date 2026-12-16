package su.afk.yummy.downloads.data

import kotlinx.serialization.Serializable

@Serializable
enum class DownloadStatus {
    Queued, Running, Paused, Done, Failed, NeedsLink, NeedsFfmpeg, Missing,
}
