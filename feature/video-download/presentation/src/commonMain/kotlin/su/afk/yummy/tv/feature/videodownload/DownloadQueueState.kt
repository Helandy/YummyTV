package su.afk.yummy.tv.feature.videodownload

data class DownloadQueueState<Item : Any>(
    val link: String = "",
    val tasks: List<Item> = emptyList(),
    val pendingDelete: Item? = null,
)

sealed interface DownloadQueueEvent {
    data class LinkChanged(val value: String) : DownloadQueueEvent
    data object EnqueueClicked : DownloadQueueEvent
    data object PickLocalFileClicked : DownloadQueueEvent
    data class LocalFilePicked(val uri: String) : DownloadQueueEvent
    data class PauseClicked(val id: String) : DownloadQueueEvent
    data class ResumeClicked(val id: String) : DownloadQueueEvent
    data class OpenClicked(val id: String) : DownloadQueueEvent
    data class RequestDeleteClicked(val id: String) : DownloadQueueEvent
    data object ConfirmDeleteClicked : DownloadQueueEvent
    data object DismissDeleteClicked : DownloadQueueEvent
}

sealed interface DownloadQueueEffect {
    data object PickLocalFile : DownloadQueueEffect
    data class OpenMedia(val uri: String) : DownloadQueueEffect
}
